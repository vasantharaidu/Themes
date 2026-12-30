package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.LiveWallpaperRenderer
import com.example.model.CuratedCatalog
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.ThemeConfig
import com.example.model.WallpaperEffect
import kotlinx.coroutines.isActive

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
 * Interactive animated overlay rendering the exact LiveWallpaperRenderer effects
 * (Liquid Glass, Aurora, Stardust, Bokeh, Rain, Dot Matrix, Prism) plus touch ripples.
 */
@Composable
fun LiveWallpaperEffectOverlay(
    theme: ThemeConfig,
    enableTouchRipple: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var timeSec by remember { mutableFloatStateOf(0f) }
    var touchX by remember { mutableFloatStateOf(-1f) }
    var touchY by remember { mutableFloatStateOf(-1f) }
    var touchStartSec by remember { mutableFloatStateOf(-99f) }

    val shouldAnimate = theme.wallpaperEffect != WallpaperEffect.NONE || enableTouchRipple
    if (shouldAnimate && !LocalInspectionMode.current) {
        LaunchedEffect(theme.wallpaperEffect, enableTouchRipple) {
            val startNanos = System.nanoTime()
            while (isActive) {
                withFrameNanos { frameNanos ->
                    timeSec = (frameNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }

    val gestureMod = if (enableTouchRipple) {
        Modifier.pointerInput(Unit) {
            detectTapGestures { offset ->
                touchX = offset.x
                touchY = offset.y
                touchStartSec = timeSec
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.then(gestureMod)) {
        drawIntoCanvas { canvas ->
            LiveWallpaperRenderer.drawFrame(
                canvas = canvas.nativeCanvas,
                width = size.width.toInt(),
                height = size.height.toInt(),
                baseBitmap = null,
                primary = cs.primary,
                secondary = cs.secondary,
                tertiary = cs.tertiary,
                effect = theme.wallpaperEffect,
                intensity = theme.effectIntensity,
                speed = theme.effectSpeed,
                dimAmount = theme.wallpaperDim,
                timeSec = timeSec,
                touchX = touchX,
                touchY = touchY,
                touchAgeSec = (timeSec - touchStartSec).coerceAtLeast(0f),
                drawBase = false,
            )
        }
    }
}

/**
 * Interactive Phone Home-Screen Preview displaying live wallpaper, Live FX overlay,
 * Realme Liquid Glass frosted widgets, dynamic font pairing, and adaptive icon pack.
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
                width = if (theme.liquidGlassEnabled) 2.5.dp else 4.dp,
                color = if (theme.liquidGlassEnabled) {
                    Color.White.copy(alpha = 0.48f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                },
                shape = RoundedCornerShape(30.dp),
            ),
    ) {
        // Wallpaper Background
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

        // Animated Live Wallpaper Effect Layer
        LiveWallpaperEffectOverlay(
            theme = theme,
            enableTouchRipple = false,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle legibility scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.34f),
                            0.35f to Color.Black.copy(alpha = 0.12f),
                            0.72f to Color.Black.copy(alpha = 0.24f),
                            1f to Color.Black.copy(alpha = 0.60f),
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
            // Status bar mock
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

            // Live Clock + Date + Widget Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = "TUE · DEC 29",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = "10:42",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 44.sp,
                        lineHeight = 44.sp,
                    ),
                    color = Color.White,
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (theme.liquidGlassEnabled) {
                        Color.White.copy(alpha = 0.20f)
                    } else {
                        surfaceColor.copy(alpha = 0.86f)
                    },
                    border = if (theme.liquidGlassEnabled) {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.48f))
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(iconShape)
                                .background(primaryColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = theme.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (theme.liquidGlassEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${theme.osDesignStyle.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = if (theme.liquidGlassEnabled) {
                                    Color.White.copy(alpha = 0.82f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Adaptive Icon Pack Grid
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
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
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            ThemedAppIcon(
                                icon = icon,
                                style = theme.iconPackStyle,
                                shape = iconShape,
                                size = 32.dp,
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.5.sp),
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }

                // Search Pill Bar
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (theme.liquidGlassEnabled) {
                        Color.White.copy(alpha = 0.22f)
                    } else {
                        surfaceColor.copy(alpha = 0.88f)
                    },
                    border = if (theme.liquidGlassEnabled) {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.42f))
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                                tint = if (theme.liquidGlassEnabled) Color.White else primaryColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "Search phone",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp),
                                color = if (theme.liquidGlassEnabled) {
                                    Color.White.copy(alpha = 0.86f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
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
                            size = 32.dp,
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
        IconPackStyle.LIQUID_GLASS -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                cs.primary.copy(alpha = 0.72f),
                                cs.primaryContainer.copy(alpha = 0.85f),
                                cs.tertiary.copy(alpha = 0.74f),
                            )
                        )
                    )
                    .border(
                        BorderStroke(
                            width = 1.4.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.78f),
                                    Color.White.copy(alpha = 0.16f),
                                )
                            ),
                        ),
                        shape = shape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Top specular glass highlight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(size * 0.45f)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.36f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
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
