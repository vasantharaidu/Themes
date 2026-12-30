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
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.LaunchableAppItem
import com.example.engine.ShortcutIconPinner
import com.example.model.DarkModeOption
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.OsDesignStyle
import com.example.model.WallpaperTarget
import com.example.ui.components.CustomAccentColorDialog
import com.example.ui.components.LivePhonePreview
import com.example.ui.components.SaveThemeDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShortcutPinDialog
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
    onSelectOsStyle: (OsDesignStyle) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onSelectDarkMode: (DarkModeOption) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSelectAccentColor: (Color) -> Unit,
    onSelectFontPairing: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onSelectIconStyle: (IconPackStyle) -> Unit,
    onSelectIconShape: (IconShapeOption) -> Unit,
    onCreateFolder: (String) -> Unit,
    onSaveTheme: (name: String, folder: String) -> Unit,
    onApplyWallpaper: (WallpaperTarget) -> Unit,
    onOpenWallpapersTab: () -> Unit,
    onOpenPalettesView: () -> Unit,
    onLoadAppsForPinning: () -> Unit,
    onPinAppShortcut: (LaunchableAppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val theme = uiState.activeTheme
    var showColorPicker by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var fontFilter by remember { mutableStateOf("All") }

    val quickSwatches = remember(uiState.extractedPalette) {
        val base = listOf(
            parseHexColor("#2EB8FF"),
            parseHexColor("#D96B43"),
            parseHexColor("#1EC8A5"),
            parseHexColor("#5D5FEF"),
            parseHexColor("#4A7856"),
            parseHexColor("#E08E26"),
        )
        val extracted = uiState.extractedPalette?.swatches ?: emptyList()
        (extracted + base).distinctBy { it.toHexString() }.take(8)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Editorial Hero Header + Live Interactive Phone Preview
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = if (theme.liquidGlassEnabled) {
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                } else {
                    null
                },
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
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                                        text = theme.folder.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            Text(
                                text = theme.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            val activeFont = FontPairingId.fromId(theme.fontPairingId)
                            Text(
                                text = "${theme.osDesignStyle.label}\n${activeFont.displayLabel} · ${theme.iconPackStyle.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.primaryContainer,
                                ).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                    )
                                }
                            }

                            Button(
                                onClick = { showSaveDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("studio_save_theme_button"),
                            ) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save to Folder")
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

                        LivePhonePreview(
                            theme = theme,
                            proceduralBitmap = uiState.proceduralPreviewBitmap,
                            modifier = Modifier.width(152.dp),
                        )
                    }
                }
            }
        }

        // OS Original Design Presets (Realme Liquid Glass, Pixel, HyperOS, One UI, Nothing)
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
                        title = "OS Original Design Styles",
                        subtitle = "Signature aesthetics inspired by Realme Liquid Glass, Pixel, HyperOS, One UI & Nothing",
                        trailing = {
                            OutlinedButton(
                                onClick = onOpenPalettesView,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Palettes")
                            }
                        },
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(OsDesignStyle.entries) { style ->
                            val selected = theme.osDesignStyle == style
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .width(188.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectOsStyle(style) }
                                    .testTag("os_style_${style.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = style.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = style.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Realme Liquid Glass Refraction", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Translucent frosted widgets, white specular rims & glossy glass surfaces",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = theme.liquidGlassEnabled,
                            onCheckedChange = onToggleLiquidGlass,
                            modifier = Modifier.testTag("liquid_glass_switch"),
                        )
                    }
                }
            }
        }

        // Home Screen Icon Pack & Real Shortcut Pinner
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
                        title = "App Icons & Home Pinning",
                        subtitle = "Stock Android blocks overriding third-party launcher icons globally without root — pin matching themed shortcuts straight to your home screen below!",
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
                                    .width(122.dp)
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
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconShapeOption.entries.forEach { shapeOpt ->
                            FilterChip(
                                selected = theme.iconShape == shapeOpt,
                                onClick = { onSelectIconShape(shapeOpt) },
                                label = { Text(shapeOpt.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("icon_shape_${shapeOpt.name.lowercase()}"),
                            )
                        }
                    }

                    Button(
                        onClick = { showPinDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_home_icons_button"),
                    ) {
                        Icon(Icons.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pin ${theme.iconPackStyle.label} Icons to Home Screen")
                    }
                }
            }
        }

        // Accent Color + Swatches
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
                        subtitle = "Tap a swatch or pick any custom HSL color",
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
                        Text("Extract Colors & Add Live Effects")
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
                        subtitle = "OLED true black & tonal contrast across screens",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DarkModeOption.entries.forEach { option ->
                            FilterChip(
                                selected = theme.darkModeOption == option,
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

        // Unique Font Design Selector (Studio Google Fonts + Native Android System Fonts)
        item {
            val filteredFonts = remember(fontFilter) {
                when (fontFilter) {
                    "System" -> FontPairingId.entries.filter { it.isSystemFont }
                    "Studio" -> FontPairingId.entries.filter { !it.isSystemFont }
                    else -> FontPairingId.entries
                }
            }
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
                        title = "Fonts (System & Studio)",
                        subtitle = "Choose your phone's native system font or a bundled Google Font pairing",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("All", "System", "Studio").forEach { filterOption ->
                            FilterChip(
                                selected = fontFilter == filterOption,
                                onClick = { fontFilter = filterOption },
                                label = { Text(filterOption, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("font_filter_${filterOption.lowercase()}"),
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredFonts, key = { it.name }) { pairing ->
                            val selected = theme.fontPairingId == pairing.name
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .width(178.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectFontPairing(pairing.name) }
                                    .testTag("font_card_${pairing.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Aa 10:42",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = pairing.displayFamily),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = if (pairing.isSystemFont) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                        ) {
                                            Text(
                                                text = if (pairing.isSystemFont) "SYSTEM" else "STUDIO",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (pairing.isSystemFont) {
                                                    MaterialTheme.colorScheme.onTertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(text = pairing.title, style = MaterialTheme.typography.titleSmall)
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
                    OutlinedButton(
                        onClick = { ShortcutIconPinner.openDisplayThemeSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_phone_font_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Phone System Font & Display Settings")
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
            defaultFolder = theme.folder,
            availableFolders = uiState.customFolders,
            isSignedIn = uiState.authUser != null,
            onCreateFolder = onCreateFolder,
            onDismiss = { showSaveDialog = false },
            onSave = { name, folder ->
                onSaveTheme(name, folder)
                showSaveDialog = false
            },
        )
    }

    if (showPinDialog) {
        ShortcutPinDialog(
            theme = theme,
            apps = uiState.launchableApps,
            isLoading = uiState.isLoadingApps,
            onLoadApps = onLoadAppsForPinning,
            onPinApp = onPinAppShortcut,
            onDismiss = { showPinDialog = false },
        )
    }
}
