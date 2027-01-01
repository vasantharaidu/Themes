package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.ShortcutIconPinner
import com.example.model.FingerprintCatalog
import com.example.model.ThemeConfig
import com.example.model.WallpaperTarget
import com.example.ui.theme.FontPairingId
import com.example.ui.theme.parseHexColor

/**
 * Unified one-stop "Apply Full Theme" wizard dialog for built-in curated themes,
 * the active Studio theme, and user-made themes saved in the Vault.
 */
@Composable
fun FullThemeApplyDialog(
    theme: ThemeConfig,
    showFingerprintOnWallpaper: Boolean,
    fingerprintYFraction: Float,
    isApplyingWallpaper: Boolean,
    onToggleFingerprintOnWallpaper: (Boolean) -> Unit,
    onFingerprintYChange: (Float) -> Unit,
    onApplyStaticWallpaper: (WallpaperTarget) -> Unit,
    onOpenPinIconsDialog: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val fpDesign = FingerprintCatalog.byId(theme.fingerprintAnimId)
    val fontPairing = FontPairingId.fromId(theme.fontPairingId)
    val seedColor = parseHexColor(theme.seedHex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "Apply Full Theme",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Enable wallpaper, scanner FX & icons in one place",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("full_apply_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                        )
                    }
                }

                // Active Theme Summary Banner
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, seedColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        seedColor.copy(alpha = 0.28f),
                                        MaterialTheme.colorScheme.surfaceContainerLowest,
                                        fpDesign.secondaryColor.copy(alpha = 0.16f),
                                    )
                                )
                            )
                            .padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(seedColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Theme active in Studio",
                                    tint = Color.White,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = theme.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = fontPairing.displayFamily),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${theme.osDesignStyle.label} · ${theme.folder}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${theme.iconPackStyle.label} · ${theme.wallpaperEffect.label} · #${fpDesign.number} ${fpDesign.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Step 1: In-App Theme Active Confirmation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "1. Theme Activated in Studio & Live FX",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Colors, ${fontPairing.displayLabel} font, ${theme.iconPackStyle.label} icons & #${fpDesign.number} biometric effect are ready.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider()

                // Step 2: Fingerprint Scanner Animation Overlay Toggle
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleFingerprintOnWallpaper(!showFingerprintOnWallpaper) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(fpDesign.primaryColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fingerprint,
                                    contentDescription = null,
                                    tint = fpDesign.primaryColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "2. Show Fingerprint Animation on Wallpaper",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Renders #${fpDesign.number} ${fpDesign.name} at the scanner zone on your Home & Lock screens.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = showFingerprintOnWallpaper,
                            onCheckedChange = onToggleFingerprintOnWallpaper,
                            modifier = Modifier.testTag("full_apply_fp_switch"),
                        )
                    }

                    if (showFingerprintOnWallpaper) {
                        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Scanner Vertical Position",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Text(
                                    text = "${(fingerprintYFraction * 100).toInt()}% from top",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = fingerprintYFraction,
                                onValueChange = onFingerprintYChange,
                                valueRange = 0.68f..0.92f,
                                modifier = Modifier.testTag("full_apply_fp_slider"),
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Step 3: Real Live Wallpaper (includes FX + Fingerprint overlay!)
                Button(
                    onClick = {
                        if (showFingerprintOnWallpaper) {
                            onShowMessage("Select Set Wallpaper in the system preview to enable #${fpDesign.number} scanner animation")
                        }
                        ShortcutIconPinner.launchLiveWallpaperSetter(context).onFailure { err ->
                            onShowMessage(err.localizedMessage ?: "Live wallpaper picker unavailable")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("full_apply_live_wallpaper_button"),
                ) {
                    Icon(Icons.Filled.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("3. Enable Live Wallpaper (Home & Lock)")
                }

                // Step 4 & 5: Static Wallpaper (Material You) + Pin Themed Home Icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onApplyStaticWallpaper(WallpaperTarget.BOTH) },
                        enabled = !isApplyingWallpaper,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("full_apply_static_wallpaper_button"),
                    ) {
                        Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isApplyingWallpaper) "Applying..." else "Static Both", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenPinIconsDialog()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("full_apply_pin_icons_button"),
                    ) {
                        Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Pin Icons", maxLines = 1)
                    }
                }

                // Step 6: System OEM Settings Shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            ShortcutIconPinner.openSecurityFingerprintSettings(context).onFailure {
                                onShowMessage("Open Settings → Security & fingerprint manually")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("full_apply_fp_settings_button"),
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("OEM Scanner", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            ShortcutIconPinner.openDisplayThemeSettings(context).onFailure {
                                onShowMessage("Open Settings → Wallpaper & style manually")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("full_apply_display_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Display & Font", maxLines = 1)
                    }
                }

                Text(
                    text = "Tip: Android reserves built-in lockscreen OEM fingerprint unlock animations & global launcher icons for your phone's Settings/Themes app. Enabling Live Wallpaper + Pin Icons applies your full custom look right away with zero root.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
