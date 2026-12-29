package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudThemeRepository
import com.example.data.FirebaseConfigStatus
import com.example.data.FirebaseEnvironmentInfo
import com.example.data.LocalThemeStore
import com.example.engine.ColorEngine
import com.example.engine.ExtractedWallpaperPalette
import com.example.engine.WallpaperApplier
import com.example.model.CuratedCatalog
import com.example.model.CuratedPalette
import com.example.model.DarkModeOption
import com.example.model.ExportFormat
import com.example.model.HarmonyMode
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.ProceduralWallpaperStyle
import com.example.model.ThemeConfig
import com.example.model.WallpaperAsset
import com.example.model.WallpaperTarget
import com.example.ui.theme.toHexString
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val extractedPalette: ExtractedWallpaperPalette? = null,
    val proceduralPreviewBitmap: Bitmap? = null,
    val preferredDeviceBrand: String = "pixel",
    val autoExtractOnPick: Boolean = true,
    val isExtractingColors: Boolean = false,
    val isApplyingWallpaper: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val cloudError: String? = null,
    val firebaseInfo: FirebaseEnvironmentInfo? = null,
    val authUser: AuthAccountUi? = null,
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

    private val _uiState = MutableStateFlow(
        StudioUiState(
            firebaseInfo = FirebaseConfigStatus.inspect(appContext),
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var cloudThemesJob: Job? = null
    private var cloudPrefsJob: Job? = null

    init {
        viewModelScope.launch {
            localStore.stateFlow.collect { local ->
                _uiState.update { current ->
                    current.copy(
                        activeTheme = local.activeTheme,
                        localSavedThemes = local.savedThemes,
                        preferredDeviceBrand = local.preferredDeviceBrand,
                        autoExtractOnPick = local.autoExtractOnPick,
                    )
                }
            }
        }
        refreshFirebaseStatus()
        // Initial wallpaper palette extraction on startup for live Material You preview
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
                    _uiState.update { it.copy(cloudSavedThemes = themes, cloudError = null) }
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
            viewModelScope.launch {
                localStore.saveActiveTheme(next)
            }
            if (next.proceduralStyle != null) {
                regenerateProceduralPreview(next)
            }
        }
    }

    fun applyCuratedPalette(palette: CuratedPalette) {
        updateActive { current ->
            current.copy(
                id = palette.id,
                name = palette.name,
                seedHex = palette.seedHex,
                secondaryHex = palette.secondaryHex,
                tertiaryHex = palette.tertiaryHex,
                harmonyMode = palette.harmonyMode,
                fontPairingId = palette.fontPairingId,
                wallpaperId = palette.wallpaperId,
                customWallpaperUri = null,
                proceduralStyle = null,
                iconPackStyle = palette.iconPackStyle,
                darkModeOption = if (palette.suggestedDark) DarkModeOption.DARK else DarkModeOption.LIGHT,
            )
        }
        val wallpaper = CuratedCatalog.wallpaperById(palette.wallpaperId)
        extractColorsFromBundledWallpaper(wallpaper, applyImmediately = false)
        _messages.tryEmit("Applied ${palette.name} theme")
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

    fun onCustomPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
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
                    applyExtractedPalette(extracted, "Material You palette extracted from photo")
                } else {
                    _messages.tryEmit("Photo loaded — tap Extract Colors to match theme")
                }
            } else {
                _uiState.update { it.copy(isExtractingColors = false) }
                _messages.tryEmit("Could not read colors from the selected photo")
            }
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
                seedColor = com.example.ui.theme.parseHexColor(theme.seedHex),
                secondaryOverride = theme.secondaryHex?.let { com.example.ui.theme.parseHexColor(it) },
                tertiaryOverride = theme.tertiaryHex?.let { com.example.ui.theme.parseHexColor(it) },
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

    fun saveCurrentTheme(customName: String) {
        val trimmed = customName.trim().take(48)
        if (trimmed.isBlank()) {
            _messages.tryEmit("Please enter a theme name.")
            return
        }
        val toSave = _uiState.value.activeTheme.copy(
            id = "vt_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            name = trimmed,
        )
        viewModelScope.launch {
            // 1. Always save locally for instant offline access
            val nextLocal = listOf(toSave) + _uiState.value.localSavedThemes.filterNot { it.id == toSave.id }
            localStore.saveThemesList(nextLocal)
            localStore.saveActiveTheme(toSave)
            _uiState.update { it.copy(activeTheme = toSave, localSavedThemes = nextLocal) }

            // 2. Sync to Firestore if signed in to user's external Firebase project
            if (_uiState.value.authUser != null) {
                _uiState.update { it.copy(isSyncingCloud = true) }
                cloudRepo.saveTheme(toSave).fold(
                    onSuccess = {
                        _messages.tryEmit("Saved \"$trimmed\" locally & synced to Firebase")
                    },
                    onFailure = { err ->
                        _uiState.update { it.copy(cloudError = err.localizedMessage) }
                        _messages.tryEmit("Saved locally. Cloud sync failed: ${err.localizedMessage}")
                    },
                )
                _uiState.update { it.copy(isSyncingCloud = false) }
            } else {
                _messages.tryEmit("Saved \"$trimmed\" to your local vault")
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

    fun exportBundle(format: ExportFormat): String =
        ColorEngine.buildExportBundle(_uiState.value.activeTheme, format)

    override fun onCleared() {
        stopCloudListeners()
        super.onCleared()
    }

    private fun FirebaseUser.toUi(): AuthAccountUi = AuthAccountUi(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: "Theme Creator",
        email = email.orEmpty(),
    )
}
