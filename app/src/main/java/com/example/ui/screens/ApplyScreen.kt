package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.engine.LaunchableAppItem
import com.example.engine.ShortcutIconPinner
import com.example.model.CuratedCatalog
import com.example.model.ExportFormat
import com.example.model.UpdateCheckState
import com.example.model.WallpaperTarget
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShortcutPinDialog
import com.example.viewmodel.StudioUiState

@Composable
fun ApplyScreen(
    uiState: StudioUiState,
    onSelectDeviceBrand: (String) -> Unit,
    onApplyWallpaper: (WallpaperTarget) -> Unit,
    onExportBundle: (ExportFormat) -> String,
    onLoadAppsForPinning: () -> Unit,
    onPinAppShortcut: (LaunchableAppItem) -> Unit,
    onOpenUpdatesDialog: () -> Unit,
    onOpenFullApply: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedFormat by remember { mutableStateOf(ExportFormat.JSON_TOKENS) }
    var showPinDialog by remember { mutableStateOf(false) }

    val selectedGuide = remember(uiState.preferredDeviceBrand) {
        CuratedCatalog.deviceGuides.firstOrNull { it.id == uiState.preferredDeviceBrand }
            ?: CuratedCatalog.deviceGuides.first()
    }
    val exportedText = remember(uiState.activeTheme, selectedFormat) {
        onExportBundle(selectedFormat)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Real Device Apply Hub (Honest Android System Capabilities)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Apply Directly on Device",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Text(
                        text = "What changes directly without root: (1) Real Live Wallpapers & Liquid Glass effects, (2) Static wallpapers triggering Material You system accents on Android 12+, and (3) Home-screen themed app icon shortcuts. System-wide OEM lockscreen fingerprint overlays & global default launcher icon overrides require your phone's built-in Themes app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f),
                    )

                    Button(
                        onClick = onOpenFullApply,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_tab_full_theme_button"),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Apply Full Theme (${uiState.activeTheme.name})", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            ShortcutIconPinner.launchLiveWallpaperSetter(context).onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "Live wallpaper chooser unavailable")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_tab_live_wallpaper_button"),
                    ) {
                        Icon(Icons.Filled.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Set Real Live Wallpaper")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showPinDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("apply_tab_pin_icons_button"),
                        ) {
                            Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Pin Home Icons", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onApplyWallpaper(WallpaperTarget.BOTH) },
                            enabled = !uiState.isApplyingWallpaper,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("apply_tab_set_wallpaper_button"),
                        ) {
                            Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (uiState.isApplyingWallpaper) "Applying..." else "Static Both", maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            ShortcutIconPinner.openDisplayThemeSettings(context).onFailure {
                                onShowMessage("Open Android Settings → Wallpaper & style manually")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_tab_system_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Phone Display & Wallpaper Settings")
                    }
                }
            }
        }

        // In-App Updates & Animations Card
        item {
            val updateStatusSummary = when (val s = uiState.updateCheckState) {
                is UpdateCheckState.UpdateAvailable -> "New Play update ready (Build ${s.availableVersionCode})"
                is UpdateCheckState.DownloadedReady -> "Downloaded — tap to restart & install"
                is UpdateCheckState.UpToDate -> s.versionLabel
                is UpdateCheckState.Checking -> "Checking releases..."
                else -> "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
            }
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(
                        title = "In-App Updates & Animations",
                        subtitle = "Status: $updateStatusSummary · Animation: ${uiState.updatePrefs.animationStyle.label}",
                        trailing = {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                    Text(
                        text = "Configure Google Play Flexible or Immediate updates, auto-check preferences, and preview Liquid Pulse, Orbital Sync, Quantum Wave, or Nordic Minimal animations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onOpenUpdatesDialog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_tab_open_updates_button"),
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Update Studio & Animations")
                    }
                }
            }
        }

        // Phone Brand Guide Picker
        item {
            SectionHeader(
                title = "Choose Your Phone Model",
                subtitle = "Realme UI, Pixel, Samsung, HyperOS, Nothing, Motorola, Nokia & custom launchers",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                items(CuratedCatalog.deviceGuides, key = { it.id }) { guide ->
                    val selected = guide.id == selectedGuide.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDeviceBrand(guide.id) },
                        label = { Text(guide.brand, maxLines = 1) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("device_chip_${guide.id}"),
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(selectedGuide.brand, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${selectedGuide.uiSkin} · ${selectedGuide.dynamicColorSupport}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    selectedGuide.iconFontSteps.forEachIndexed { idx, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp),
                            )
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = selectedGuide.tips,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        // Export Theme Bundle / Shareable Theme Pack Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionHeader(
                        title = "Export Theme Pack & Tokens",
                        subtitle = "Share JSON Theme Packs that anyone can import in Vault, or copy Compose/XML/CSS",
                        trailing = {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ExportFormat.entries) { format ->
                            FilterChip(
                                selected = selectedFormat == format,
                                onClick = { selectedFormat = format },
                                label = { Text(format.label) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("export_format_${format.name.lowercase()}"),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(exportedText))
                                onShowMessage("Copied ${selectedFormat.label}")
                            },
                    ) {
                        Text(
                            text = exportedText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(exportedText))
                                onShowMessage("Copied ${selectedFormat.label} to clipboard")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_export_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Vasanth Theme: ${uiState.activeTheme.name}")
                                    putExtra(Intent.EXTRA_TEXT, exportedText)
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "Share ${uiState.activeTheme.name}")
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_export_button"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        ShortcutPinDialog(
            theme = uiState.activeTheme,
            apps = uiState.launchableApps,
            isLoading = uiState.isLoadingApps,
            onLoadApps = onLoadAppsForPinning,
            onPinApp = onPinAppShortcut,
            onDismiss = { showPinDialog = false },
        )
    }
}
