package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudThemeRepository
import com.example.data.FirebaseConfigStatus
import com.example.data.FirebaseEnvironmentInfo
import com.example.data.LiveWallpaperPrefs
import com.example.data.LocalThemeStore
import com.example.engine.ColorEngine
import com.example.engine.ExtractedWallpaperPalette
import com.example.engine.InAppUpdateHelper
import com.example.engine.LaunchableAppItem
import com.example.engine.ShortcutIconPinner
import com.example.engine.SoundEffectsEngine
import com.example.engine.WallpaperApplier
import com.example.model.AppUpdatePrefs
import com.example.model.CuratedCatalog
import com.example.model.CuratedPalette
import com.example.model.DarkModeOption
import com.example.model.ExportFormat
import com.example.model.ExternalThemePack
import com.example.model.FingerprintCatalog
import com.example.model.HarmonyMode
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.OsDesignStyle
import com.example.model.ProceduralWallpaperStyle
import com.example.model.ThemeConfig
import com.example.model.ThemeFolders
import com.example.model.UpdateAnimationStyle
import com.example.model.UpdateChannelMode
import com.example.model.UpdateCheckState
import com.example.model.WallpaperAsset
import com.example.model.WallpaperEffect
import com.example.model.WallpaperTarget
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.toHexString
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class AuthAccountUi(
    val uid: String,
    val displayName: String,
    val email: String,
)

data class StudioUiState(
    val activeTheme: ThemeConfig = ThemeConfig(),
    val localSavedThemes: List<ThemeConfig> = emptyList(),
    val cloudSavedThemes: List<ThemeConfig> = emptyList(),
    val customFolders: List<String> = ThemeFolders.defaultFolders,
    val selectedFolderFilter: String = "All",
    val localPhotoGallery: List<String> = emptyList(),
    val loadedExternalPacks: List<ExternalThemePack> = emptyList(),
    val launchableApps: List<LaunchableAppItem> = emptyList(),
    val isLoadingApps: Boolean = false,
    val extractedPalette: ExtractedWallpaperPalette? = null,
    val proceduralPreviewBitmap: Bitmap? = null,
    val preferredDeviceBrand: String = "realme",
    val autoExtractOnPick: Boolean = true,
    val isExtractingColors: Boolean = false,
    val isApplyingWallpaper: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val cloudError: String? = null,
    val firebaseInfo: FirebaseEnvironmentInfo? = null,
    val authUser: AuthAccountUi? = null,
    val updatePrefs: AppUpdatePrefs = AppUpdatePrefs(),
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val showFingerprintOnWallpaper: Boolean = false,
    val fingerprintYFraction: Float = 0.84f,
) {
    /** Unified saved themes vault prioritizing live Firestore records when signed in. */
    val allSavedThemes: List<ThemeConfig>
        get() = if (authUser != null && cloudSavedThemes.isNotEmpty()) {
            cloudSavedThemes
        } else {
            localSavedThemes
        }
}

class ThemeStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val localStore = LocalThemeStore(appContext)
    private val cloudRepo = CloudThemeRepository(appContext)
    private val updateHelper = InAppUpdateHelper(appContext)

    private val _uiState = MutableStateFlow(
        StudioUiState(
            firebaseInfo = FirebaseConfigStatus.inspect(appContext),
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var cloudThemesJob: Job? = null
    private var cloudPrefsJob: Job? = null
    private var updatePreviewJob: Job? = null
    private var cachedAppUpdateInfo: AppUpdateInfo? = null
    private var hasRunStartupUpdateCheck = false

    init {
        updateHelper.registerInstallListener(
            onProgress = { progress, msg ->
                _uiState.update { it.copy(updateCheckState = UpdateCheckState.Downloading(progress, msg)) }
            },
            onDownloaded = {
                _uiState.update {
                    it.copy(updateCheckState = UpdateCheckState.DownloadedReady("Update downloaded! Restart to finish installing."))
                }
                _messages.tryEmit("Update downloaded — ready to restart & install")
            },
            onCanceledOrFailed = { errMsg ->
                _uiState.update { it.copy(updateCheckState = UpdateCheckState.Error(errMsg)) }
            },
        )
        viewModelScope.launch {
            localStore.stateFlow.collect { local ->
                LiveWallpaperPrefs.saveFromTheme(
                    context = appContext,
                    theme = local.activeTheme,
                    showFingerprintOnWallpaper = local.showFingerprintOnWallpaper,
                    fingerprintYFraction = local.fingerprintYFraction,
                )
                val dynamicFolders = (ThemeFolders.defaultFolders + local.customFolders +
                    local.savedThemes.map { it.folder }).filter { it.isNotBlank() }.distinct()
                _uiState.update { current ->
                    current.copy(
                        activeTheme = local.activeTheme,
                        localSavedThemes = local.savedThemes,
                        customFolders = dynamicFolders,
                        localPhotoGallery = local.localPhotoGallery,
                        preferredDeviceBrand = local.preferredDeviceBrand,
                        autoExtractOnPick = local.autoExtractOnPick,
                        updatePrefs = local.updatePrefs,
                        showFingerprintOnWallpaper = local.showFingerprintOnWallpaper,
                        fingerprintYFraction = local.fingerprintYFraction,
                    )
                }
                if (!hasRunStartupUpdateCheck) {
                    hasRunStartupUpdateCheck = true
                    if (local.updatePrefs.autoCheckOnLaunch) {
                        checkForAppUpdates(silent = true)
                    }
                }
            }
        }
        refreshFirebaseStatus()
        extractColorsFromBundledWallpaper(CuratedCatalog.wallpapers.first(), applyImmediately = false)
    }

    fun refreshFirebaseStatus() {
        val info = FirebaseConfigStatus.inspect(appContext)
        val user = if (info.isConfigured) {
            runCatching { Firebase.auth.currentUser }.getOrNull()?.toUi()
        } else {
            null
        }
        _uiState.update { it.copy(firebaseInfo = info, authUser = user) }
        if (user != null) {
            startCloudListeners(user.uid)
        } else {
            stopCloudListeners()
        }
    }

    fun onAuthChanged(user: FirebaseUser?) {
        val mapped = user?.toUi()
        _uiState.update { it.copy(authUser = mapped, cloudError = null) }
        if (mapped != null) {
            startCloudListeners(mapped.uid)
        } else {
            stopCloudListeners()
            _uiState.update { it.copy(cloudSavedThemes = emptyList()) }
        }
    }

    private fun startCloudListeners(uid: String) {
        if (uid.isBlank()) return
        stopCloudListeners()
        cloudThemesJob = viewModelScope.launch {
            cloudRepo.observeThemes(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val message = (firestoreError ?: error).localizedMessage
                        ?: "Could not sync themes from Firestore."
                    _uiState.update { it.copy(cloudError = message) }
                }
                .collect { themes ->
                    _uiState.update { current ->
                        val mergedFolders = (current.customFolders + themes.map { it.folder })
                            .filter { it.isNotBlank() }.distinct()
                        current.copy(
                            cloudSavedThemes = themes,
                            customFolders = mergedFolders,
                            cloudError = null,
                        )
                    }
                }
        }
        cloudPrefsJob = viewModelScope.launch {
            cloudRepo.observePreferences(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w("ThemeStudioVM", "Preferences listener stopped: ${error.message}")
                }
                .collect { prefs ->
                    if (prefs != null) {
                        _uiState.update { current ->
                            current.copy(
                                preferredDeviceBrand = prefs.preferredDeviceBrand.ifBlank { current.preferredDeviceBrand },
                                autoExtractOnPick = prefs.autoExtractOnPick,
                                activeTheme = current.activeTheme.copy(
                                    darkModeOption = DarkModeOption.fromName(prefs.preferredDarkMode),
                                    amoledBlack = prefs.amoledEnabled,
                                    fontScale = prefs.fontScale.toFloat().coerceIn(0.88f, 1.15f),
                                ),
                            )
                        }
                    }
                }
        }
    }

    private fun stopCloudListeners() {
        cloudThemesJob?.cancel()
        cloudThemesJob = null
        cloudPrefsJob?.cancel()
        cloudPrefsJob = null
    }

    private fun updateActive(transform: (ThemeConfig) -> ThemeConfig) {
        var updatedTheme: ThemeConfig? = null
        _uiState.update { current ->
            val next = transform(current.activeTheme)
            updatedTheme = next
            current.copy(activeTheme = next)
        }
        updatedTheme?.let { next ->
            val state = _uiState.value
            LiveWallpaperPrefs.saveFromTheme(
                context = appContext,
                theme = next,
                showFingerprintOnWallpaper = state.showFingerprintOnWallpaper,
                fingerprintYFraction = state.fingerprintYFraction,
            )
            viewModelScope.launch {
                localStore.saveActiveTheme(next)
            }
            if (next.proceduralStyle != null) {
                regenerateProceduralPreview(next)
            }
        }
    }

    fun applyOsDesignStyle(style: OsDesignStyle) {
        updateActive { current ->
            current.copy(
                osDesignStyle = style,
                liquidGlassEnabled = style.liquidGlass,
                iconPackStyle = style.iconStyle,
                iconShape = style.iconShape,
                fontPairingId = style.fontPairingId,
                seedHex = style.suggestedSeedHex,
                secondaryHex = null,
                tertiaryHex = null,
                wallpaperEffect = style.suggestedEffect,
                amoledBlack = style == OsDesignStyle.NOTHING_GLYPH,
            )
        }
        _messages.tryEmit("Applied ${style.label} style")
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        updateActive { current ->
            current.copy(
                liquidGlassEnabled = enabled,
                iconPackStyle = if (enabled && current.iconPackStyle == IconPackStyle.MONOCHROME) {
                    IconPackStyle.LIQUID_GLASS
                } else {
                    current.iconPackStyle
                },
            )
        }
    }

    fun applyCuratedPalette(palette: CuratedPalette) {
        updateActive { current ->
            current.copy(
                id = palette.id,
                name = palette.name,
                folder = palette.folder,
                seedHex = palette.seedHex,
                secondaryHex = palette.secondaryHex,
                tertiaryHex = palette.tertiaryHex,
                harmonyMode = palette.harmonyMode,
                fontPairingId = palette.fontPairingId,
                wallpaperId = palette.wallpaperId,
                customWallpaperUri = null,
                proceduralStyle = null,
                iconPackStyle = palette.iconPackStyle,
                wallpaperEffect = palette.wallpaperEffect,
                liquidGlassEnabled = palette.liquidGlass,
                darkModeOption = if (palette.suggestedDark) DarkModeOption.DARK else DarkModeOption.LIGHT,
            )
        }
        val wallpaper = CuratedCatalog.wallpaperById(palette.wallpaperId)
        extractColorsFromBundledWallpaper(wallpaper, applyImmediately = false)
        _messages.tryEmit("Applied ${palette.name} (${palette.folder})")
    }

    fun loadSavedTheme(theme: ThemeConfig) {
        updateActive { theme }
        _messages.tryEmit("Loaded \"${theme.name}\" into Studio")
    }

    fun setSeedColor(color: Color, clearOverrides: Boolean = true) {
        updateActive { current ->
            current.copy(
                seedHex = color.toHexString(),
                secondaryHex = if (clearOverrides) null else current.secondaryHex,
                tertiaryHex = if (clearOverrides) null else current.tertiaryHex,
            )
        }
    }

    fun setHarmonyMode(mode: HarmonyMode) {
        updateActive { it.copy(harmonyMode = mode, secondaryHex = null, tertiaryHex = null) }
    }

    fun setDarkMode(option: DarkModeOption) {
        updateActive { it.copy(darkModeOption = option) }
        syncPrefsIfSignedIn()
    }

    fun setAmoledBlack(enabled: Boolean) {
        updateActive { it.copy(amoledBlack = enabled) }
        syncPrefsIfSignedIn()
    }

    fun setContrastLevel(level: Float) {
        updateActive { it.copy(contrastLevel = level.coerceIn(0f, 1f)) }
    }

    fun setFontPairing(pairingId: String) {
        updateActive { it.copy(fontPairingId = pairingId) }
    }

    fun setFontScale(scale: Float) {
        updateActive { it.copy(fontScale = scale.coerceIn(0.88f, 1.15f)) }
        syncPrefsIfSignedIn()
    }

    fun setIconPackStyle(style: IconPackStyle) {
        updateActive { it.copy(iconPackStyle = style) }
    }

    fun setIconShape(shape: IconShapeOption) {
        updateActive { it.copy(iconShape = shape) }
    }

    fun setWallpaperEffect(effect: WallpaperEffect) {
        updateActive { it.copy(wallpaperEffect = effect) }
    }

    fun setEffectIntensity(intensity: Float) {
        updateActive { it.copy(effectIntensity = intensity.coerceIn(0f, 1f)) }
    }

    fun setEffectSpeed(speed: Float) {
        updateActive { it.copy(effectSpeed = speed.coerceIn(0.15f, 1.5f)) }
    }

    fun setWallpaperDim(dim: Float) {
        updateActive { it.copy(wallpaperDim = dim.coerceIn(0f, 0.7f)) }
    }

    fun selectFingerprintAnimation(animId: String, playSound: Boolean = true) {
        val design = FingerprintCatalog.byId(animId)
        updateActive { it.copy(fingerprintAnimId = design.id) }
        if (playSound && _uiState.value.activeTheme.fingerprintSoundEnabled) {
            SoundEffectsEngine.playBiometricSound(design)
        }
    }

    fun playActiveFingerprintSound() {
        val active = _uiState.value.activeTheme
        if (!active.fingerprintSoundEnabled) return
        val design = FingerprintCatalog.byId(active.fingerprintAnimId)
        SoundEffectsEngine.playBiometricSound(design)
    }

    fun setFingerprintSoundEnabled(enabled: Boolean) {
        updateActive { it.copy(fingerprintSoundEnabled = enabled) }
    }

    fun setShowFingerprintOnWallpaper(enabled: Boolean) {
        val y = _uiState.value.fingerprintYFraction
        _uiState.update { it.copy(showFingerprintOnWallpaper = enabled) }
        LiveWallpaperPrefs.saveFingerprintOverlay(appContext, enabled, y)
        viewModelScope.launch {
            localStore.saveFingerprintOverlay(enabled, y)
        }
        _messages.tryEmit(
            if (enabled) "Fingerprint animation enabled on Live Wallpaper"
            else "Fingerprint overlay hidden on Live Wallpaper"
        )
    }

    fun setFingerprintYFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0.68f, 0.92f)
        val enabled = _uiState.value.showFingerprintOnWallpaper
        _uiState.update { it.copy(fingerprintYFraction = clamped) }
        LiveWallpaperPrefs.saveFingerprintOverlay(appContext, enabled, clamped)
        viewModelScope.launch {
            localStore.saveFingerprintOverlay(enabled, clamped)
        }
    }

    fun setDeviceBrand(brandId: String) {
        _uiState.update { it.copy(preferredDeviceBrand = brandId) }
        viewModelScope.launch {
            localStore.savePreferences(brandId, _uiState.value.autoExtractOnPick)
            syncPrefsIfSignedIn()
        }
    }

    fun setAutoExtractOnPick(enabled: Boolean) {
        _uiState.update { it.copy(autoExtractOnPick = enabled) }
        viewModelScope.launch {
            localStore.savePreferences(_uiState.value.preferredDeviceBrand, enabled)
            syncPrefsIfSignedIn()
        }
    }

    fun selectBundledWallpaper(asset: WallpaperAsset, autoExtract: Boolean = true) {
        updateActive { current ->
            current.copy(
                wallpaperId = asset.id,
                customWallpaperUri = null,
                proceduralStyle = null,
            )
        }
        _uiState.update { it.copy(proceduralPreviewBitmap = null) }
        extractColorsFromBundledWallpaper(asset, applyImmediately = autoExtract)
    }

    fun extractColorsFromBundledWallpaper(asset: WallpaperAsset, applyImmediately: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingColors = true) }
            val bitmap = WallpaperApplier.loadBitmapFromDrawable(appContext, asset.resId, sampleSize = 4)
            if (bitmap != null) {
                val extracted = ColorEngine.extractPaletteFromBitmap(bitmap)
                bitmap.recycle()
                _uiState.update { it.copy(extractedPalette = extracted, isExtractingColors = false) }
                if (applyImmediately) {
                    applyExtractedPalette(extracted, "Extracted from ${asset.title}")
                }
            } else {
                _uiState.update { it.copy(isExtractingColors = false) }
            }
        }
    }

    /** Adds user-picked photo strictly to device-local DataStore & memory (NEVER stored in Firebase). */
    fun onCustomPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val uriStr = uri.toString()
            val updatedGallery = (listOf(uriStr) + _uiState.value.localPhotoGallery).distinct().take(24)
            localStore.saveLocalPhotos(updatedGallery)
            _uiState.update { it.copy(localPhotoGallery = updatedGallery) }
            applyLocalPhotoUri(uri, autoApplyMessage = "Device photo added locally (not stored in cloud)")
        }
    }

    fun selectLocalGalleryPhoto(uriString: String) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        viewModelScope.launch {
            applyLocalPhotoUri(uri, autoApplyMessage = "Loaded local device photo")
        }
    }

    fun removeLocalGalleryPhoto(uriString: String) {
        viewModelScope.launch {
            val nextGallery = _uiState.value.localPhotoGallery.filterNot { it == uriString }
            localStore.saveLocalPhotos(nextGallery)
            _uiState.update { it.copy(localPhotoGallery = nextGallery) }
            if (_uiState.value.activeTheme.customWallpaperUri == uriString) {
                updateActive { it.copy(customWallpaperUri = null) }
            }
            _messages.tryEmit("Removed local photo from gallery")
        }
    }

    private suspend fun applyLocalPhotoUri(uri: Uri, autoApplyMessage: String) {
        updateActive { current ->
            current.copy(
                customWallpaperUri = uri.toString(),
                proceduralStyle = null,
            )
        }
        _uiState.update { it.copy(proceduralPreviewBitmap = null, isExtractingColors = true) }
        val bitmap = WallpaperApplier.loadScaledBitmapFromUri(appContext, uri, maxDim = 512)
        if (bitmap != null) {
            val extracted = ColorEngine.extractPaletteFromBitmap(bitmap)
            bitmap.recycle()
            _uiState.update { it.copy(extractedPalette = extracted, isExtractingColors = false) }
            if (_uiState.value.autoExtractOnPick) {
                applyExtractedPalette(extracted, "Extracted palette from device photo")
            } else {
                _messages.tryEmit(autoApplyMessage)
            }
        } else {
            _uiState.update { it.copy(isExtractingColors = false) }
            _messages.tryEmit("Could not read colors from the selected photo")
        }
    }

    fun applyExtractedPalette(
        extracted: ExtractedWallpaperPalette? = _uiState.value.extractedPalette,
        toast: String = "Applied extracted Material You palette",
    ) {
        if (extracted == null) return
        updateActive { current ->
            current.copy(
                seedHex = extracted.vibrant.toHexString(),
                secondaryHex = extracted.secondary.toHexString(),
                tertiaryHex = extracted.tertiary.toHexString(),
            )
        }
        _messages.tryEmit(toast)
    }

    fun selectProceduralWallpaper(style: ProceduralWallpaperStyle) {
        updateActive { current ->
            current.copy(
                customWallpaperUri = null,
                proceduralStyle = style,
            )
        }
        regenerateProceduralPreview(_uiState.value.activeTheme)
        _messages.tryEmit("Generated matching ${style.label} wallpaper")
    }

    private fun regenerateProceduralPreview(theme: ThemeConfig) {
        val style = theme.proceduralStyle ?: return
        viewModelScope.launch {
            val scheme = ColorEngine.generateColorScheme(
                seedColor = parseHexColor(theme.seedHex),
                secondaryOverride = theme.secondaryHex?.let { parseHexColor(it) },
                tertiaryOverride = theme.tertiaryHex?.let { parseHexColor(it) },
                harmonyMode = theme.harmonyMode,
                isDark = theme.darkModeOption != DarkModeOption.LIGHT,
                amoledBlack = theme.amoledBlack,
                contrastLevel = theme.contrastLevel,
            )
            val bitmap = ColorEngine.generateProceduralWallpaper(
                width = 540,
                height = 1080,
                primary = scheme.primary,
                secondary = scheme.secondary,
                tertiary = scheme.tertiary,
                isDark = theme.darkModeOption != DarkModeOption.LIGHT,
                amoledBlack = theme.amoledBlack,
                style = style,
            )
            _uiState.update { it.copy(proceduralPreviewBitmap = bitmap) }
        }
    }

    fun applyCurrentWallpaperToSystem(target: WallpaperTarget) {
        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingWallpaper = true) }
            val theme = _uiState.value.activeTheme
            val bitmapResult = WallpaperApplier.loadBitmapForTheme(appContext, theme)
            bitmapResult.fold(
                onSuccess = { bitmap ->
                    val applyResult = WallpaperApplier.applyWallpaper(appContext, bitmap, target)
                    applyResult.fold(
                        onSuccess = {
                            _messages.tryEmit("Applied to ${target.label}! Android 12+ Material You colors will update.")
                        },
                        onFailure = { err ->
                            _messages.tryEmit(err.localizedMessage ?: "Failed to apply wallpaper.")
                        },
                    )
                },
                onFailure = { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Could not prepare wallpaper image.")
                },
            )
            _uiState.update { it.copy(isApplyingWallpaper = false) }
        }
    }

    fun selectFolderFilter(folder: String) {
        _uiState.update { it.copy(selectedFolderFilter = folder) }
    }

    fun createCustomFolder(folderName: String) {
        val clean = folderName.trim().take(28)
        if (clean.isBlank()) return
        viewModelScope.launch {
            val nextFolders = (_uiState.value.customFolders + clean).distinct()
            localStore.saveCustomFolders(nextFolders)
            _uiState.update { it.copy(customFolders = nextFolders) }
            _messages.tryEmit("Created folder \"$clean\"")
        }
    }

    fun saveCurrentTheme(customName: String, folder: String = _uiState.value.activeTheme.folder) {
        val trimmed = customName.trim().take(48)
        if (trimmed.isBlank()) {
            _messages.tryEmit("Please enter a theme name.")
            return
        }
        val cleanFolder = folder.trim().take(32).ifBlank { "Nature" }
        val toSave = _uiState.value.activeTheme.copy(
            id = "vt_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            name = trimmed,
            folder = cleanFolder,
            // Ensure device photo URI is never marked for cloud backup
        )
        viewModelScope.launch {
            val nextFolders = (_uiState.value.customFolders + cleanFolder).distinct()
            localStore.saveCustomFolders(nextFolders)

            val nextLocal = listOf(toSave) + _uiState.value.localSavedThemes.filterNot { it.id == toSave.id }
            localStore.saveThemesList(nextLocal)
            localStore.saveActiveTheme(toSave)
            _uiState.update {
                it.copy(
                    activeTheme = toSave,
                    localSavedThemes = nextLocal,
                    customFolders = nextFolders,
                )
            }

            if (_uiState.value.authUser != null) {
                _uiState.update { it.copy(isSyncingCloud = true) }
                cloudRepo.saveTheme(toSave).fold(
                    onSuccess = {
                        _messages.tryEmit("Saved \"$trimmed\" in $cleanFolder & synced to Firebase")
                    },
                    onFailure = { err ->
                        _uiState.update { it.copy(cloudError = err.localizedMessage) }
                        _messages.tryEmit("Saved locally in $cleanFolder. Cloud sync failed: ${err.localizedMessage}")
                    },
                )
                _uiState.update { it.copy(isSyncingCloud = false) }
            } else {
                _messages.tryEmit("Saved \"$trimmed\" inside $cleanFolder folder")
            }
        }
    }

    fun deleteTheme(theme: ThemeConfig) {
        viewModelScope.launch {
            val nextLocal = _uiState.value.localSavedThemes.filterNot { it.id == theme.id }
            localStore.saveThemesList(nextLocal)
            _uiState.update { it.copy(localSavedThemes = nextLocal) }

            if (_uiState.value.authUser != null) {
                cloudRepo.deleteTheme(theme.id).onFailure { err ->
                    _messages.tryEmit("Removed locally. Cloud delete failed: ${err.localizedMessage}")
                }
            }
            _messages.tryEmit("Deleted \"${theme.name}\"")
        }
    }

    fun importExternalThemePack(rawJson: String, saveAllToVault: Boolean = true) {
        ColorEngine.parseExternalThemePack(rawJson).fold(
            onSuccess = { pack ->
                _uiState.update {
                    it.copy(loadedExternalPacks = listOf(pack) + it.loadedExternalPacks)
                }
                val first = pack.themes.first()
                updateActive { first }

                if (saveAllToVault) {
                    viewModelScope.launch {
                        val merged = (pack.themes + _uiState.value.localSavedThemes).distinctBy { it.id }
                        localStore.saveThemesList(merged)
                        val folders = (_uiState.value.customFolders + pack.themes.map { it.folder }).distinct()
                        localStore.saveCustomFolders(folders)
                        _uiState.update { it.copy(localSavedThemes = merged, customFolders = folders) }
                    }
                }
                _messages.tryEmit("Loaded \"${pack.packName}\" (${pack.themes.size} theme(s))")
            },
            onFailure = { err ->
                _messages.tryEmit(err.localizedMessage ?: "Invalid theme pack JSON")
            },
        )
    }

    fun loadLaunchableApps() {
        if (_uiState.value.launchableApps.isNotEmpty() || _uiState.value.isLoadingApps) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = withContext(Dispatchers.IO) {
                ShortcutIconPinner.loadLaunchableApps(appContext)
            }
            _uiState.update { it.copy(launchableApps = apps, isLoadingApps = false) }
        }
    }

    fun pinThemedShortcut(app: LaunchableAppItem) {
        val result = ShortcutIconPinner.pinThemedAppShortcut(appContext, app, _uiState.value.activeTheme)
        result.fold(
            onSuccess = {
                _messages.tryEmit("Requested home shortcut for ${app.label} — confirm in launcher popup")
            },
            onFailure = { err ->
                _messages.tryEmit(err.localizedMessage ?: "Launcher could not pin shortcut")
            },
        )
    }

    fun syncLocalThemesToCloud() {
        val state = _uiState.value
        if (state.authUser == null) {
            _messages.tryEmit("Sign in with Google to sync themes to Firebase.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCloud = true, cloudError = null) }
            var uploaded = 0
            for (theme in state.localSavedThemes) {
                cloudRepo.saveTheme(theme).onSuccess { uploaded++ }
            }
            cloudRepo.savePreferences(
                activeTheme = state.activeTheme,
                preferredDeviceBrand = state.preferredDeviceBrand,
                autoExtractOnPick = state.autoExtractOnPick,
            )
            _uiState.update { it.copy(isSyncingCloud = false) }
            _messages.tryEmit(
                if (uploaded > 0) "Synced $uploaded theme(s) & preferences to Firebase"
                else "Preferences synced to Firebase"
            )
        }
    }

    private fun syncPrefsIfSignedIn() {
        val state = _uiState.value
        if (state.authUser == null) return
        viewModelScope.launch {
            cloudRepo.savePreferences(
                activeTheme = state.activeTheme,
                preferredDeviceBrand = state.preferredDeviceBrand,
                autoExtractOnPick = state.autoExtractOnPick,
            )
        }
    }

    fun setUpdateChannel(mode: UpdateChannelMode) {
        updateUpdatePrefs { it.copy(updateChannel = mode) }
    }

    fun setUpdateAnimationStyle(style: UpdateAnimationStyle) {
        updateUpdatePrefs { it.copy(animationStyle = style) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        updateUpdatePrefs { it.copy(autoCheckOnLaunch = enabled) }
    }

    fun setWifiOnlyUpdates(enabled: Boolean) {
        updateUpdatePrefs { it.copy(wifiOnlyDownload = enabled) }
    }

    fun setAutoRefreshCatalog(enabled: Boolean) {
        updateUpdatePrefs { it.copy(autoRefreshCatalog = enabled) }
    }

    private fun updateUpdatePrefs(transform: (AppUpdatePrefs) -> AppUpdatePrefs) {
        val next = transform(_uiState.value.updatePrefs)
        _uiState.update { it.copy(updatePrefs = next) }
        viewModelScope.launch {
            localStore.saveUpdatePrefs(next)
        }
    }

    fun checkForAppUpdates(silent: Boolean = false) {
        updatePreviewJob?.cancel()
        viewModelScope.launch {
            if (!silent) {
                _uiState.update {
                    it.copy(updateCheckState = UpdateCheckState.Checking("Checking Google Play & Theme Studio..."))
                }
                delay(750)
            }
            val outcome = updateHelper.checkForUpdate(_uiState.value.updatePrefs.updateChannel)
            cachedAppUpdateInfo = outcome.appUpdateInfo
            val checkedAt = System.currentTimeMillis()
            val updatedPrefs = _uiState.value.updatePrefs.copy(lastCheckedAtMillis = checkedAt)
            localStore.saveUpdatePrefs(updatedPrefs)
            _uiState.update {
                it.copy(
                    updatePrefs = updatedPrefs,
                    updateCheckState = outcome.state,
                )
            }
            if (!silent) {
                when (val s = outcome.state) {
                    is UpdateCheckState.UpdateAvailable -> _messages.tryEmit(s.message)
                    is UpdateCheckState.DownloadedReady -> _messages.tryEmit(s.message)
                    is UpdateCheckState.UpToDate -> _messages.tryEmit("Checked — ${s.versionLabel} active")
                    is UpdateCheckState.Error -> _messages.tryEmit(s.message)
                    else -> Unit
                }
            }
        }
    }

    fun previewUpdateAnimation() {
        updatePreviewJob?.cancel()
        updatePreviewJob = viewModelScope.launch {
            val styleName = _uiState.value.updatePrefs.animationStyle.label
            _uiState.update {
                it.copy(updateCheckState = UpdateCheckState.Checking("Previewing $styleName check phase..."))
            }
            delay(850)
            val steps = 20
            for (i in 1..steps) {
                val p = i / steps.toFloat()
                val pct = (p * 100).toInt()
                _uiState.update {
                    it.copy(
                        updateCheckState = UpdateCheckState.Downloading(
                            progress = p,
                            message = "$styleName animation preview ($pct%)",
                        )
                    )
                }
                delay(75)
            }
            _uiState.update {
                it.copy(
                    updateCheckState = UpdateCheckState.UpToDate(
                        versionLabel = updateHelper.currentVersionLabel(),
                        note = "$styleName animation preview complete · Studio ${updateHelper.currentVersionLabel()} ready.",
                    )
                )
            }
        }
    }

    fun launchPlayUpdateFlow(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val info = cachedAppUpdateInfo
        if (info == null) {
            checkForAppUpdates(silent = false)
            return
        }
        updateHelper.startUpdateFlow(
            info = info,
            channel = _uiState.value.updatePrefs.updateChannel,
            launcher = launcher,
        ).onFailure { err ->
            _uiState.update {
                it.copy(updateCheckState = UpdateCheckState.Error(err.localizedMessage ?: "Could not launch Google Play update flow."))
            }
        }
    }

    fun onPlayUpdateFlowResult(resultCode: Int) {
        if (resultCode != Activity.RESULT_OK) {
            _messages.tryEmit("In-app update canceled or deferred.")
            checkForAppUpdates(silent = true)
        }
    }

    fun completeFlexibleUpdate() {
        updateHelper.completeFlexibleUpdate().onFailure { err ->
            _messages.tryEmit(err.localizedMessage ?: "Could not finalize update.")
        }
    }

    fun openPlayStoreListing() {
        updateHelper.openPlayStoreListing().onFailure {
            _messages.tryEmit("Google Play Store app not available on this device.")
        }
    }

    fun exportBundle(format: ExportFormat): String =
        ColorEngine.buildExportBundle(_uiState.value.activeTheme, format)

    override fun onCleared() {
        updatePreviewJob?.cancel()
        updateHelper.unregisterInstallListener()
        stopCloudListeners()
        super.onCleared()
    }

    private fun FirebaseUser.toUi(): AuthAccountUi = AuthAccountUi(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: "Theme Creator",
        email = email.orEmpty(),
    )
}
