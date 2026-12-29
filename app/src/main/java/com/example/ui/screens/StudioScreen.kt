package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DarkModeOption
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.WallpaperTarget
import com.example.ui.components.CustomAccentColorDialog
import com.example.ui.components.LivePhonePreview
import com.example.ui.components.SaveThemeDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SwatchCircle
import com.example.ui.components.ThemedAppIcon
import com.example.ui.components.iconShapeFor
import com.example.ui.theme.FontPairingId
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.toHexString
import com.example.viewmodel.StudioUiState

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    onSelectDarkMode: (DarkModeOption) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSelectAccentColor: (androidx.compose.ui.graphics.Color) -> Unit,
    onSelectFontPairing: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onSelectIconStyle: (IconPackStyle) -> Unit,
    onSelectIconShape: (IconShapeOption) -> Unit,
    onSaveTheme: (String) -> Unit,
    onApplyWallpaper: (WallpaperTarget) -> Unit,
    onOpenWallpapersTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = uiState.activeTheme
    var showColorPicker by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val quickSwatches = remember(uiState.extractedPalette) {
        val base = listOf(
            parseHexColor("#D96B43"),
            parseHexColor("#1EC8A5"),
            parseHexColor("#5D5FEF"),
            parseHexColor("#4A7856"),
            parseHexColor("#E08E26"),
            parseHexColor("#9D4EDD"),
        )
        val extracted = uiState.extractedPalette?.swatches ?: emptyList()
        (extracted + base).distinctBy { it.toHexString() }.take(8)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Editorial Hero Header + Live Interactive Phone Preview
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "LIVE PREVIEW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            Text(
                                text = theme.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            val activeFont = FontPairingId.fromId(theme.fontPairingId)
                            Text(
                                text = "${activeFont.displayLabel} · ${theme.iconPackStyle.label}\n${theme.harmonyMode.label} harmony",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            // Live color tokens strip
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.primaryContainer,
                                ).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showSaveDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("studio_save_theme_button"),
                                ) {
                                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Theme")
                                }
                                OutlinedButton(
                                    onClick = { onApplyWallpaper(WallpaperTarget.BOTH) },
                                    enabled = !uiState.isApplyingWallpaper,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("studio_apply_wallpaper_button"),
                                ) {
                                    Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (uiState.isApplyingWallpaper) "Applying..." else "Set Wallpaper")
                                }
                            }
                        }

                        LivePhonePreview(
                            theme = theme,
                            proceduralBitmap = uiState.proceduralPreviewBitmap,
                            modifier = Modifier.width(156.dp),
                        )
                    }
                }
            }
        }

        // Accent Color + Material You Swatches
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
                        title = "Accent Color",
                        subtitle = if (uiState.extractedPalette != null) {
                            "Wallpaper-extracted swatches + custom HSL picker"
                        } else {
                            "Tap a swatch or pick any custom hex accent"
                        },
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showColorPicker = true }
                                    .testTag("open_custom_picker_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Colorize,
                                        contentDescription = "Open custom accent color picker",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = theme.seedHex,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        },
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(quickSwatches) { color ->
                            SwatchCircle(
                                color = color,
                                selected = color.toHexString().equals(theme.seedHex, ignoreCase = true),
                                onClick = { onSelectAccentColor(color) },
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenWallpapersTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_extract_wallpaper_cta"),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Extract Colors From Any Photo or Wallpaper")
                    }
                }
            }
        }

        // Appearance: Dark Mode + AMOLED + Contrast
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
                        title = "Appearance & Dark Mode",
                        subtitle = "Works seamlessly on OLED and LCD displays across all phone models",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DarkModeOption.entries.forEach { option ->
                            val selected = theme.darkModeOption == option
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDarkMode(option) },
                                label = { Text(option.label) },
                                leadingIcon = {
                                    val icon = when (option) {
                                        DarkModeOption.SYSTEM -> Icons.Filled.PhoneAndroid
                                        DarkModeOption.LIGHT -> Icons.Filled.LightMode
                                        DarkModeOption.DARK -> Icons.Filled.DarkMode
                                    }
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dark_mode_${option.name.lowercase()}"),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pure AMOLED Black", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Deep #000000 surfaces for battery savings in dark mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = theme.amoledBlack,
                            onCheckedChange = onToggleAmoled,
                            modifier = Modifier.testTag("amoled_switch"),
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.Contrast, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Tonal Contrast", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "${(theme.contrastLevel * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = theme.contrastLevel,
                            onValueChange = onContrastChange,
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("contrast_slider"),
                        )
                    }
                }
            }
        }

        // Unique Font Design Selector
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
                        title = "Unique Font Design",
                        subtitle = "Bundled Google Fonts applied live across headers, widgets & exports",
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(FontPairingId.entries) { pairing ->
                            val selected = theme.fontPairingId == pairing.name
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .width(172.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectFontPairing(pairing.name) }
                                    .testTag("font_card_${pairing.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Aa 10:42",
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = pairing.displayFamily,
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = pairing.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${pairing.displayLabel} + ${pairing.bodyLabel}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = pairing.bodyFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Typography Scale", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = String.format("%.2fx", theme.fontScale),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = theme.fontScale,
                            onValueChange = onFontScaleChange,
                            valueRange = 0.88f..1.15f,
                            modifier = Modifier.testTag("font_scale_slider"),
                        )
                    }
                }
            }
        }

        // Icon Pack Matching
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
                        title = "Matching Icon Pack",
                        subtitle = "Adaptive style & corner geometry synced with your active color palette",
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(IconPackStyle.entries) { style ->
                            val selected = theme.iconPackStyle == style
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .width(126.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectIconStyle(style) }
                                    .testTag("icon_style_${style.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ThemedAppIcon(
                                        icon = Icons.Filled.AutoAwesome,
                                        style = style,
                                        shape = iconShapeFor(theme.iconShape),
                                        size = 44.dp,
                                    )
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Text("Icon Shape", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconShapeOption.entries.forEach { shapeOpt ->
                            FilterChip(
                                selected = theme.iconShape == shapeOpt,
                                onClick = { onSelectIconShape(shapeOpt) },
                                label = {
                                    Text(
                                        text = shapeOpt.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("icon_shape_${shapeOpt.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        CustomAccentColorDialog(
            initialHex = theme.seedHex,
            onDismiss = { showColorPicker = false },
            onConfirm = { color ->
                onSelectAccentColor(color)
                showColorPicker = false
            },
        )
    }

    if (showSaveDialog) {
        SaveThemeDialog(
            defaultName = theme.name,
            isSignedIn = uiState.authUser != null,
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                onSaveTheme(name)
                showSaveDialog = false
            },
        )
    }
}
