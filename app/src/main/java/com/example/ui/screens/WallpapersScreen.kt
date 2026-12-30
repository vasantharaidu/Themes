package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.ShortcutIconPinner
import com.example.model.CuratedCatalog
import com.example.model.ProceduralWallpaperStyle
import com.example.model.WallpaperAsset
import com.example.model.WallpaperEffect
import com.example.model.WallpaperTarget
import com.example.ui.components.LiveWallpaperEffectOverlay
import com.example.ui.components.SectionHeader
import com.example.ui.theme.toHexString
import com.example.viewmodel.StudioUiState

@Composable
fun WallpapersScreen(
    uiState: StudioUiState,
    onSelectBundledWallpaper: (WallpaperAsset) -> Unit,
    onPickCustomPhoto: (Uri) -> Unit,
    onSelectLocalPhoto: (String) -> Unit,
    onRemoveLocalPhoto: (String) -> Unit,
    onApplyExtractedPalette: () -> Unit,
    onSelectProceduralStyle: (ProceduralWallpaperStyle) -> Unit,
    onSelectWallpaperEffect: (WallpaperEffect) -> Unit,
    onEffectIntensityChange: (Float) -> Unit,
    onEffectSpeedChange: (Float) -> Unit,
    onWallpaperDimChange: (Float) -> Unit,
    onApplyWallpaperTarget: (WallpaperTarget) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val active = uiState.activeTheme
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) onPickCustomPhoto(uri)
        },
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Live Wallpaper Creator + Animated Effect Studio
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
                        title = "Live Wallpaper & Effects",
                        subtitle = "Tap the preview for touch ripples, then set as your real Android Live Wallpaper",
                    )

                    val activeAsset = CuratedCatalog.wallpaperById(active.wallpaperId)
                    val previewPainter = if (LocalInspectionMode.current) painterResource(activeAsset.resId) else null

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(20.dp)),
                    ) {
                        when {
                            active.proceduralStyle != null && uiState.proceduralPreviewBitmap != null -> {
                                Image(
                                    bitmap = uiState.proceduralPreviewBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_wallpaper_preview),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            !active.customWallpaperUri.isNullOrBlank() -> {
                                AsyncImage(
                                    model = active.customWallpaperUri,
                                    contentDescription = stringResource(R.string.cd_wallpaper_preview),
                                    contentScale = ContentScale.Crop,
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            else -> {
                                AsyncImage(
                                    model = activeAsset.resId,
                                    contentDescription = stringResource(R.string.cd_wallpaper_preview),
                                    contentScale = ContentScale.Crop,
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        LiveWallpaperEffectOverlay(
                            theme = active,
                            enableTouchRipple = true,
                            modifier = Modifier.fillMaxSize(),
                        )

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = "${active.wallpaperEffect.label} · Tap for ripple",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Effect Selector Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WallpaperEffect.entries) { effect ->
                            FilterChip(
                                selected = active.wallpaperEffect == effect,
                                onClick = { onSelectWallpaperEffect(effect) },
                                label = { Text(effect.label, maxLines = 1) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("effect_chip_${effect.name.lowercase()}"),
                            )
                        }
                    }

                    // Effect Sliders
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Effect Glow Intensity", style = MaterialTheme.typography.labelMedium)
                            Text("${(active.effectIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = active.effectIntensity,
                            onValueChange = onEffectIntensityChange,
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("effect_intensity_slider"),
                        )

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Animation Speed", style = MaterialTheme.typography.labelMedium)
                            Text("${String.format("%.1fx", active.effectSpeed)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = active.effectSpeed,
                            onValueChange = onEffectSpeedChange,
                            valueRange = 0.2f..1.5f,
                            modifier = Modifier.testTag("effect_speed_slider"),
                        )

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Wallpaper Dimming", style = MaterialTheme.typography.labelMedium)
                            Text("${(active.wallpaperDim * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = active.wallpaperDim,
                            onValueChange = onWallpaperDimChange,
                            valueRange = 0f..0.7f,
                            modifier = Modifier.testTag("wallpaper_dim_slider"),
                        )
                    }

                    Button(
                        onClick = {
                            ShortcutIconPinner.launchLiveWallpaperSetter(context).onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "Live wallpaper chooser unavailable on this device.")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("set_real_live_wallpaper_button"),
                    ) {
                        Icon(Icons.Filled.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Set Real Live Wallpaper (Home & Lock)")
                    }

                    // Static Wallpaper Targets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WallpaperTarget.entries.forEach { target ->
                            OutlinedButton(
                                onClick = { onApplyWallpaperTarget(target) },
                                enabled = !uiState.isApplyingWallpaper,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("apply_wallpaper_${target.name.lowercase()}"),
                            ) {
                                Text(
                                    text = when (target) {
                                        WallpaperTarget.HOME -> "Static Home"
                                        WallpaperTarget.LOCK -> "Static Lock"
                                        WallpaperTarget.BOTH -> "Static Both"
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Device-Only Local Photos + Material You Extractor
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
                        title = "Your Device Photos",
                        subtitle = "Add personal photos for live effects & color extraction",
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Local Only · Not in DB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_photo_button"),
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Photo")
                        }
                        OutlinedButton(
                            onClick = onApplyExtractedPalette,
                            enabled = uiState.extractedPalette != null && !uiState.isExtractingColors,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("apply_extracted_palette_button"),
                        ) {
                            if (uiState.isExtractingColors) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Use Palette")
                        }
                    }

                    if (uiState.localPhotoGallery.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(uiState.localPhotoGallery, key = { it }) { uriStr ->
                                val isActivePhoto = active.customWallpaperUri == uriStr
                                Box(
                                    modifier = Modifier
                                        .size(width = 92.dp, height = 132.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectLocalPhoto(uriStr) },
                                ) {
                                    AsyncImage(
                                        model = uriStr,
                                        contentDescription = "Local device wallpaper photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (isActivePhoto) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = "Selected photo",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveLocalPhoto(uriStr) },
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Remove local photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val extracted = uiState.extractedPalette
                    if (extracted != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            extracted.swatches.forEach { color ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(color),
                                    )
                                    Text(
                                        text = color.toHexString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Procedural Matching Wallpaper Synthesizer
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(
                        title = "Generate Matching Wallpaper",
                        subtitle = "Synthesize a crisp OLED wallpaper directly from your custom theme colors",
                        trailing = {
                            Icon(Icons.Filled.Gradient, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProceduralWallpaperStyle.entries.chunked(2).forEach { col ->
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                col.forEach { style ->
                                    FilterChip(
                                        selected = active.proceduralStyle == style,
                                        onClick = { onSelectProceduralStyle(style) },
                                        label = { Text(style.label, maxLines = 1) },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("procedural_${style.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Studio Art Wallpapers
        item {
            SectionHeader(
                title = "Studio Art Wallpapers",
                subtitle = "Tap any wallpaper to preview with Live FX & extract Material You colors",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                items(CuratedCatalog.wallpapers, key = { it.id }) { asset ->
                    val selected = active.wallpaperId == asset.id &&
                        active.customWallpaperUri == null &&
                        active.proceduralStyle == null
                    val previewPainter = if (LocalInspectionMode.current) painterResource(asset.resId) else null
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(168.dp)
                            .aspectRatio(0.62f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onSelectBundledWallpaper(asset) }
                            .testTag("wallpaper_card_${asset.id}"),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = asset.resId,
                                contentDescription = asset.title,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.55f to Color.Transparent,
                                                1f to Color.Black.copy(alpha = 0.78f),
                                            )
                                        )
                                    ),
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Active wallpaper",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                            ) {
                                Text(asset.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(asset.mood, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }
    }
}
