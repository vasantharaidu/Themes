package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CuratedCatalog
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.ThemeConfig
import com.example.ui.theme.colorFromHsl
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.toHexString
import com.example.ui.theme.toHsl

fun iconShapeFor(option: IconShapeOption): Shape = when (option) {
    IconShapeOption.SQUIRCLE -> RoundedCornerShape(percent = 30)
    IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(percent = 20)
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.PEBBLE -> RoundedCornerShape(
        topStartPercent = 48,
        topEndPercent = 48,
        bottomEndPercent = 48,
        bottomStartPercent = 18,
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Interactive Phone Home-Screen Preview displaying live wallpaper,
 * matching Material You widgets, dynamic font pairing, and adaptive icon pack.
 */
@Composable
fun LivePhonePreview(
    theme: ThemeConfig,
    proceduralBitmap: Bitmap?,
    modifier: Modifier = Modifier,
) {
    val wallpaperAsset = remember(theme.wallpaperId) {
        CuratedCatalog.wallpaperById(theme.wallpaperId)
    }
    val iconShape = remember(theme.iconShape) { iconShapeFor(theme.iconShape) }
    val primaryColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = spring(),
        label = "preview_primary",
    )
    val surfaceColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = spring(),
        label = "preview_surface",
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(wallpaperAsset.resId)
    } else {
        null
    }

    Box(
        modifier = modifier
            .aspectRatio(0.56f)
            .clip(RoundedCornerShape(30.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(
                width = 4.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(30.dp),
            ),
    ) {
        // Live Wallpaper Background
        when {
            proceduralBitmap != null && theme.proceduralStyle != null -> {
                Image(
                    bitmap = proceduralBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_wallpaper_preview),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            !theme.customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = theme.customWallpaperUri,
                    contentDescription = stringResource(R.string.cd_wallpaper_preview),
                    contentScale = ContentScale.Crop,
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                AsyncImage(
                    model = wallpaperAsset.resId,
                    contentDescription = stringResource(R.string.cd_wallpaper_preview),
                    contentScale = ContentScale.Crop,
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Subtle scrim for crisp icon/clock legibility across light & dark wallpapers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.36f),
                            0.35f to Color.Black.copy(alpha = 0.14f),
                            0.72f to Color.Black.copy(alpha = 0.25f),
                            1f to Color.Black.copy(alpha = 0.62f),
                        )
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Status bar mock + punch hole
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "9:41",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f)),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Wifi,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                    Icon(
                        imageVector = Icons.Outlined.BatteryChargingFull,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }

            // Live Clock + Date in Active Font Pairing
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = "TUE · DEC 29",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.86f),
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = "10:42",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 46.sp,
                        lineHeight = 46.sp,
                    ),
                    color = Color.White,
                )
                Spacer(Modifier.height(8.dp))
                // Mini Material You Music / Status Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = surfaceColor.copy(alpha = 0.86f),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(iconShape)
                                .background(primaryColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = theme.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${theme.harmonyMode.label} · ${theme.seedHex}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Adaptive Icon Pack Grid (2 rows x 4 cols)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val topIcons = listOf(
                    Icons.Outlined.CalendarToday to "Cal",
                    Icons.Outlined.Explore to "Maps",
                    Icons.Filled.MusicNote to "Audio",
                    Icons.Outlined.Folder to "Files",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    topIcons.forEach { (icon, label) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            ThemedAppIcon(
                                icon = icon,
                                style = theme.iconPackStyle,
                                shape = iconShape,
                                size = 34.dp,
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp),
                                color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                // Search Pill Bar
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = surfaceColor.copy(alpha = 0.88f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Search phone",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary),
                        )
                    }
                }

                // Dock Icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf(
                        Icons.Filled.Call,
                        Icons.Filled.ChatBubble,
                        Icons.Filled.CameraAlt,
                        Icons.Filled.Settings,
                    ).forEach { icon ->
                        ThemedAppIcon(
                            icon = icon,
                            style = theme.iconPackStyle,
                            shape = iconShape,
                            size = 34.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThemedAppIcon(
    icon: ImageVector,
    style: IconPackStyle,
    shape: Shape,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    when (style) {
        IconPackStyle.TINTED_GLASS -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(cs.primaryContainer.copy(alpha = 0.88f))
                    .border(1.dp, cs.primary.copy(alpha = 0.35f), shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
        IconPackStyle.MONOCHROME -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(cs.surfaceContainerHighest.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
        IconPackStyle.DUO_TONE -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(cs.primaryContainer, cs.tertiaryContainer)
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(size * 0.54f),
                )
            }
        }
        IconPackStyle.OUTLINED_WIRE -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(cs.surface.copy(alpha = 0.72f))
                    .border(1.6.dp, cs.primary, shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(size * 0.50f),
                )
            }
        }
        IconPackStyle.VIVID_GLYPH -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(cs.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.onPrimary,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
    }
}

@Composable
fun CustomAccentColorDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
) {
    val startHsl = remember(initialHex) { parseHexColor(initialHex).toHsl() }
    var hue by remember { mutableFloatStateOf(startHsl[0]) }
    var saturation by remember { mutableFloatStateOf(startHsl[1].coerceAtLeast(0.35f)) }
    var lightness by remember { mutableFloatStateOf(startHsl[2].coerceIn(0.28f, 0.72f)) }
    var hexText by remember { mutableStateOf(colorFromHsl(hue, saturation, lightness).toHexString()) }

    val selectedColor = remember(hue, saturation, lightness) {
        colorFromHsl(hue, saturation, lightness)
    }
    val ratioOnDark = remember(selectedColor) { contrastRatio(selectedColor, Color(0xFF12151C)) }
    val ratioOnLight = remember(selectedColor) { contrastRatio(selectedColor, Color.White) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Custom Accent",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                        )
                    }
                }

                // Preview Swatch Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(selectedColor)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = selectedColor.toHexString(),
                            style = MaterialTheme.typography.titleLarge,
                            color = com.example.ui.theme.accessibleOnColor(selectedColor),
                        )
                        Text(
                            text = String.format("Dark %.1f:1 · Light %.1f:1", ratioOnDark, ratioOnLight),
                            style = MaterialTheme.typography.labelSmall,
                            color = com.example.ui.theme.accessibleOnColor(selectedColor).copy(alpha = 0.85f),
                        )
                    }
                }

                // Rainbow Hue Strip Indicator + Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Hue (${hue.toInt()}°)", style = MaterialTheme.typography.labelMedium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFFF4D4D),
                                        Color(0xFFFFD84D),
                                        Color(0xFF4DFF88),
                                        Color(0xFF4DE2FF),
                                        Color(0xFF5D5FEF),
                                        Color(0xFFFF4DC4),
                                        Color(0xFFFF4D4D),
                                    )
                                )
                            ),
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            hexText = colorFromHsl(hue, saturation, lightness).toHexString()
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(thumbColor = selectedColor, activeTrackColor = selectedColor),
                        modifier = Modifier.testTag("accent_hue_slider"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Saturation (${(saturation * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = saturation,
                        onValueChange = {
                            saturation = it
                            hexText = colorFromHsl(hue, saturation, lightness).toHexString()
                        },
                        valueRange = 0.05f..1f,
                        modifier = Modifier.testTag("accent_saturation_slider"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Lightness (${(lightness * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = lightness,
                        onValueChange = {
                            lightness = it
                            hexText = colorFromHsl(hue, saturation, lightness).toHexString()
                        },
                        valueRange = 0.18f..0.82f,
                        modifier = Modifier.testTag("accent_lightness_slider"),
                    )
                }

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        hexText = raw.take(7)
                        parseHexColorOrNull(raw)?.let { parsed ->
                            val hsl = parsed.toHsl()
                            hue = hsl[0]
                            saturation = hsl[1]
                            lightness = hsl[2]
                        }
                    },
                    label = { Text("Hex Code") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accent_hex_input"),
                )

                Button(
                    onClick = { onConfirm(selectedColor) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_accent_button"),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use ${selectedColor.toHexString()}")
                }
            }
        }
    }
}

@Composable
fun SaveThemeDialog(
    defaultName: String,
    isSignedIn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf(defaultName) }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Save Theme", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = if (isSignedIn) {
                        "Saves to your local vault and syncs immediately to Firebase Firestore."
                    } else {
                        "Saves locally on this device. Connect Firebase in the Cloud tab to sync across phones."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(48) },
                    label = { Text("Theme name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_theme_name_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    androidx.compose.material3.TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(name) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.testTag("confirm_save_theme_button"),
                    ) {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun SwatchCircle(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
                .border(
                    BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.cd_theme_swatch),
                    tint = com.example.ui.theme.accessibleOnColor(color),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
