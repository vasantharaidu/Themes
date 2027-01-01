package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.FirebaseAuthHelper
import com.example.data.FirebaseConfigStatus
import com.example.model.DarkModeOption
import com.example.model.UpdateCheckState
import com.example.ui.components.FullThemeApplyDialog
import com.example.ui.components.ShortcutPinDialog
import com.example.ui.components.UpdateStudioDialog
import com.example.ui.screens.ApplyScreen
import com.example.ui.screens.CloudScreen
import com.example.ui.screens.FingerprintStudioScreen
import com.example.ui.screens.PalettesScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.WallpapersScreen
import com.example.ui.theme.FontPairingId
import com.example.ui.theme.VasanthThemesTheme
import com.example.viewmodel.ThemeStudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    STUDIO(R.string.tab_studio, Icons.Filled.Tune, Icons.Outlined.Tune, "nav_studio"),
    WALLPAPERS(R.string.tab_wallpapers, Icons.Filled.Wallpaper, Icons.Outlined.Wallpaper, "nav_wallpapers"),
    FINGERPRINT(R.string.tab_fingerprint, Icons.Filled.Fingerprint, Icons.Outlined.Fingerprint, "nav_fingerprint"),
    APPLY(R.string.tab_apply, Icons.Filled.PhoneAndroid, Icons.Outlined.PhoneAndroid, "nav_apply"),
    CLOUD(R.string.tab_cloud, Icons.Filled.Cloud, Icons.Outlined.Cloud, "nav_cloud"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VasanthThemesApp(
    viewModel: ThemeStudioViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.STUDIO) }
    var showPalettesSubView by rememberSaveable { mutableStateOf(false) }
    var showUpdatesDialog by rememberSaveable { mutableStateOf(false) }
    var showFullApplyDialog by rememberSaveable { mutableStateOf(false) }
    var showGlobalPinDialog by rememberSaveable { mutableStateOf(false) }

    val playUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.onPlayUpdateFlowResult(result.resultCode)
    }

    DisposableEffect(uiState.firebaseInfo?.isConfigured) {
        val isConfigured = uiState.firebaseInfo?.isConfigured == true
        if (isConfigured) {
            val auth = runCatching { Firebase.auth }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                viewModel.onAuthChanged(firebaseAuth.currentUser)
            }
            auth?.addAuthStateListener(listener)
            val credentialManager = CredentialManager.create(context)
            FirebaseAuthHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { viewModel.onAuthChanged(runCatching { Firebase.auth.currentUser }.getOrNull()) },
                onUnauthenticated = { },
                scope = scope,
            )
            onDispose { auth?.removeAuthStateListener(listener) }
        } else {
            onDispose { }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val active = uiState.activeTheme
    val fontPairing = remember(active.fontPairingId) {
        FontPairingId.fromId(active.fontPairingId)
    }

    VasanthThemesTheme(
        seedHex = active.seedHex,
        secondaryHex = active.secondaryHex,
        tertiaryHex = active.tertiaryHex,
        harmonyMode = active.harmonyMode,
        darkModeOption = active.darkModeOption,
        amoledBlack = active.amoledBlack,
        contrastLevel = active.contrastLevel,
        fontPairing = fontPairing,
        fontScale = active.fontScale,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        },
                        actions = {
                            val hasPendingUpdate = uiState.updateCheckState is UpdateCheckState.UpdateAvailable ||
                                uiState.updateCheckState is UpdateCheckState.DownloadedReady
                            IconButton(
                                onClick = { showUpdatesDialog = true },
                                modifier = Modifier.testTag("topbar_updates_button"),
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (hasPendingUpdate) {
                                            Badge()
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SystemUpdate,
                                        contentDescription = stringResource(R.string.cd_open_updates),
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val next = if (active.darkModeOption == DarkModeOption.LIGHT) {
                                        DarkModeOption.DARK
                                    } else {
                                        DarkModeOption.LIGHT
                                    }
                                    viewModel.setDarkMode(next)
                                },
                                modifier = Modifier.testTag("topbar_dark_mode_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (active.darkModeOption == DarkModeOption.LIGHT) {
                                        Icons.Filled.DarkMode
                                    } else {
                                        Icons.Filled.LightMode
                                    },
                                    contentDescription = stringResource(R.string.cd_toggle_dark_mode),
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            maxLines = 1,
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_content",
                        ) { tab ->
                            when (tab) {
                                AppTab.STUDIO -> {
                                    if (showPalettesSubView) {
                                        BackHandler { showPalettesSubView = false }
                                    }
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            FilterChip(
                                                selected = !showPalettesSubView,
                                                onClick = { showPalettesSubView = false },
                                                label = { Text("Theme Studio") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("studio_mode_studio"),
                                            )
                                            FilterChip(
                                                selected = showPalettesSubView,
                                                onClick = { showPalettesSubView = true },
                                                label = { Text("Palettes & Harmony") },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("studio_mode_palettes"),
                                            )
                                        }
                                        if (showPalettesSubView) {
                                            PalettesScreen(
                                                uiState = uiState,
                                                onApplyPalette = viewModel::applyCuratedPalette,
                                                onApplyFullPalette = { palette ->
                                                    viewModel.applyCuratedPalette(palette)
                                                    showFullApplyDialog = true
                                                },
                                                onSelectHarmony = viewModel::setHarmonyMode,
                                                onSelectCustomAccent = viewModel::setSeedColor,
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            StudioScreen(
                                                uiState = uiState,
                                                onSelectOsStyle = viewModel::applyOsDesignStyle,
                                                onToggleLiquidGlass = viewModel::setLiquidGlassEnabled,
                                                onSelectDarkMode = viewModel::setDarkMode,
                                                onToggleAmoled = viewModel::setAmoledBlack,
                                                onContrastChange = viewModel::setContrastLevel,
                                                onSelectAccentColor = viewModel::setSeedColor,
                                                onSelectFontPairing = viewModel::setFontPairing,
                                                onFontScaleChange = viewModel::setFontScale,
                                                onSelectIconStyle = viewModel::setIconPackStyle,
                                                onSelectIconShape = viewModel::setIconShape,
                                                onCreateFolder = viewModel::createCustomFolder,
                                                onSaveTheme = viewModel::saveCurrentTheme,
                                                onApplyWallpaper = viewModel::applyCurrentWallpaperToSystem,
                                                onOpenWallpapersTab = { currentTab = AppTab.WALLPAPERS },
                                                onOpenPalettesView = { showPalettesSubView = true },
                                                onOpenFullApply = { showFullApplyDialog = true },
                                                onLoadAppsForPinning = viewModel::loadLaunchableApps,
                                                onPinAppShortcut = viewModel::pinThemedShortcut,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                                AppTab.WALLPAPERS -> WallpapersScreen(
                                    uiState = uiState,
                                    onSelectBundledWallpaper = viewModel::selectBundledWallpaper,
                                    onPickCustomPhoto = viewModel::onCustomPhotoPicked,
                                    onSelectLocalPhoto = viewModel::selectLocalGalleryPhoto,
                                    onRemoveLocalPhoto = viewModel::removeLocalGalleryPhoto,
                                    onApplyExtractedPalette = { viewModel.applyExtractedPalette() },
                                    onSelectProceduralStyle = viewModel::selectProceduralWallpaper,
                                    onSelectWallpaperEffect = viewModel::setWallpaperEffect,
                                    onEffectIntensityChange = viewModel::setEffectIntensity,
                                    onEffectSpeedChange = viewModel::setEffectSpeed,
                                    onWallpaperDimChange = viewModel::setWallpaperDim,
                                    onApplyWallpaperTarget = viewModel::applyCurrentWallpaperToSystem,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                                AppTab.FINGERPRINT -> FingerprintStudioScreen(
                                    uiState = uiState,
                                    onSelectAnimation = { animId ->
                                        viewModel.selectFingerprintAnimation(animId, playSound = true)
                                    },
                                    onToggleSound = viewModel::setFingerprintSoundEnabled,
                                    onPlaySound = viewModel::playActiveFingerprintSound,
                                    onToggleShowOnWallpaper = viewModel::setShowFingerprintOnWallpaper,
                                    onFingerprintYChange = viewModel::setFingerprintYFraction,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                                AppTab.APPLY -> ApplyScreen(
                                    uiState = uiState,
                                    onSelectDeviceBrand = viewModel::setDeviceBrand,
                                    onApplyWallpaper = viewModel::applyCurrentWallpaperToSystem,
                                    onExportBundle = viewModel::exportBundle,
                                    onLoadAppsForPinning = viewModel::loadLaunchableApps,
                                    onPinAppShortcut = viewModel::pinThemedShortcut,
                                    onOpenUpdatesDialog = { showUpdatesDialog = true },
                                    onOpenFullApply = { showFullApplyDialog = true },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                                AppTab.CLOUD -> CloudScreen(
                                    uiState = uiState,
                                    onRefreshFirebase = viewModel::refreshFirebaseStatus,
                                    onAuthSuccess = {
                                        if (FirebaseConfigStatus.inspect(context).isConfigured) {
                                            viewModel.onAuthChanged(runCatching { Firebase.auth.currentUser }.getOrNull())
                                        }
                                    },
                                    onSignedOut = { viewModel.onAuthChanged(null) },
                                    onSyncNow = viewModel::syncLocalThemesToCloud,
                                    onToggleAutoExtract = viewModel::setAutoExtractOnPick,
                                    onSelectFolder = viewModel::selectFolderFilter,
                                    onCreateFolder = viewModel::createCustomFolder,
                                    onImportThemePack = viewModel::importExternalThemePack,
                                    onLoadTheme = { saved ->
                                        viewModel.loadSavedTheme(saved)
                                        currentTab = AppTab.STUDIO
                                        showPalettesSubView = false
                                    },
                                    onApplyUserTheme = { saved ->
                                        viewModel.loadSavedTheme(saved)
                                        showFullApplyDialog = true
                                    },
                                    onDeleteTheme = viewModel::deleteTheme,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (showUpdatesDialog) {
                UpdateStudioDialog(
                    updatePrefs = uiState.updatePrefs,
                    updateCheckState = uiState.updateCheckState,
                    onCheckForUpdates = { viewModel.checkForAppUpdates(silent = false) },
                    onPreviewAnimation = viewModel::previewUpdateAnimation,
                    onStartPlayUpdate = { viewModel.launchPlayUpdateFlow(playUpdateLauncher) },
                    onCompleteFlexibleUpdate = viewModel::completeFlexibleUpdate,
                    onOpenPlayStore = viewModel::openPlayStoreListing,
                    onSelectChannel = viewModel::setUpdateChannel,
                    onSelectAnimationStyle = viewModel::setUpdateAnimationStyle,
                    onToggleAutoCheck = viewModel::setAutoCheckUpdates,
                    onToggleWifiOnly = viewModel::setWifiOnlyUpdates,
                    onToggleAutoCatalog = viewModel::setAutoRefreshCatalog,
                    onDismiss = { showUpdatesDialog = false },
                )
            }

            if (showFullApplyDialog) {
                FullThemeApplyDialog(
                    theme = uiState.activeTheme,
                    showFingerprintOnWallpaper = uiState.showFingerprintOnWallpaper,
                    fingerprintYFraction = uiState.fingerprintYFraction,
                    isApplyingWallpaper = uiState.isApplyingWallpaper,
                    onToggleFingerprintOnWallpaper = viewModel::setShowFingerprintOnWallpaper,
                    onFingerprintYChange = viewModel::setFingerprintYFraction,
                    onApplyStaticWallpaper = viewModel::applyCurrentWallpaperToSystem,
                    onOpenPinIconsDialog = { showGlobalPinDialog = true },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onDismiss = { showFullApplyDialog = false },
                )
            }

            if (showGlobalPinDialog) {
                ShortcutPinDialog(
                    theme = uiState.activeTheme,
                    apps = uiState.launchableApps,
                    isLoading = uiState.isLoadingApps,
                    onLoadApps = viewModel::loadLaunchableApps,
                    onPinApp = viewModel::pinThemedShortcut,
                    onDismiss = { showGlobalPinDialog = false },
                )
            }
        }
    }
}
