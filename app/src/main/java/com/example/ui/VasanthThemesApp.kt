package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.ui.screens.ApplyScreen
import com.example.ui.screens.CloudScreen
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
    PALETTES(R.string.tab_palettes, Icons.Filled.Palette, Icons.Outlined.Palette, "nav_palettes"),
    WALLPAPERS(R.string.tab_wallpapers, Icons.Filled.Wallpaper, Icons.Outlined.Wallpaper, "nav_wallpapers"),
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

    // Safe Firebase Auth listener (activates only when external google-services.json is configured)
    DisposableEffect(uiState.firebaseInfo?.isConfigured) {
        val isConfigured = uiState.firebaseInfo?.isConfigured == true
        if (isConfigured) {
            val auth = runCatching { Firebase.auth }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                viewModel.onAuthChanged(firebaseAuth.currentUser)
            }
            auth?.addAuthStateListener(listener)
            // Silent auto sign-in attempt on launch when configured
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
                                AppTab.STUDIO -> StudioScreen(
                                    uiState = uiState,
                                    onSelectDarkMode = viewModel::setDarkMode,
                                    onToggleAmoled = viewModel::setAmoledBlack,
                                    onContrastChange = viewModel::setContrastLevel,
                                    onSelectAccentColor = viewModel::setSeedColor,
                                    onSelectFontPairing = viewModel::setFontPairing,
                                    onFontScaleChange = viewModel::setFontScale,
                                    onSelectIconStyle = viewModel::setIconPackStyle,
                                    onSelectIconShape = viewModel::setIconShape,
                                    onSaveTheme = viewModel::saveCurrentTheme,
                                    onApplyWallpaper = viewModel::applyCurrentWallpaperToSystem,
                                    onOpenWallpapersTab = { currentTab = AppTab.WALLPAPERS },
                                )
                                AppTab.PALETTES -> PalettesScreen(
                                    uiState = uiState,
                                    onApplyPalette = viewModel::applyCuratedPalette,
                                    onSelectHarmony = viewModel::setHarmonyMode,
                                    onSelectCustomAccent = viewModel::setSeedColor,
                                )
                                AppTab.WALLPAPERS -> WallpapersScreen(
                                    uiState = uiState,
                                    onSelectBundledWallpaper = viewModel::selectBundledWallpaper,
                                    onPickCustomPhoto = viewModel::onCustomPhotoPicked,
                                    onApplyExtractedPalette = { viewModel.applyExtractedPalette() },
                                    onSelectProceduralStyle = viewModel::selectProceduralWallpaper,
                                    onApplyWallpaperTarget = viewModel::applyCurrentWallpaperToSystem,
                                )
                                AppTab.APPLY -> ApplyScreen(
                                    uiState = uiState,
                                    onSelectDeviceBrand = viewModel::setDeviceBrand,
                                    onApplyWallpaper = viewModel::applyCurrentWallpaperToSystem,
                                    onExportBundle = viewModel::exportBundle,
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
                                    onLoadTheme = { saved ->
                                        viewModel.loadSavedTheme(saved)
                                        currentTab = AppTab.STUDIO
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
        }
    }
}
