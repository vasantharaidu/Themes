package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CuratedCatalog
import com.example.model.ProceduralWallpaperStyle
import com.example.model.WallpaperAsset
import com.example.model.WallpaperTarget
import com.example.ui.components.SectionHeader
import com.example.ui.theme.toHexString
import com.example.viewmodel.StudioUiState

@Composable
fun WallpapersScreen(
    uiState: StudioUiState,
    onSelectBundledWallpaper: (WallpaperAsset) -> Unit,
    onPickCustomPhoto: (android.net.Uri) -> Unit,
    onApplyExtractedPalette: () -> Unit,
    onSelectProceduralStyle: (ProceduralWallpaperStyle) -> Unit,
    onApplyWallpaperTarget: (WallpaperTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = uiState.activeTheme
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onPickCustomPhoto(uri)
            }
        },
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Material You Extractor Card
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
                        title = "Material You Extractor",
                        subtitle = "Pick any photo to extract a dynamic palette and set it system-wide",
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
                            Text("Pick Photo")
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

                    // Extracted swatches row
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
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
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

        // Apply Directly via WallpaperManager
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
                        title = "Apply Active Wallpaper",
                        subtitle = "Android 12+ updates system colors automatically from your applied wallpaper",
                    )

                    if (active.proceduralStyle != null && uiState.proceduralPreviewBitmap != null) {
                        Image(
                            bitmap = uiState.proceduralPreviewBitmap.asImageBitmap(),
                            contentDescription = "Generated custom wallpaper preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        )
                    } else if (!active.customWallpaperUri.isNullOrBlank()) {
                        AsyncImage(
                            model = active.customWallpaperUri,
                            contentDescription = stringResource(R.string.cd_wallpaper_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WallpaperTarget.entries.forEach { target ->
                            Button(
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
                                        WallpaperTarget.HOME -> "Home"
                                        WallpaperTarget.LOCK -> "Lock"
                                        WallpaperTarget.BOTH -> "Both"
                                    },
                                    maxLines = 1,
                                )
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
                            Icon(
                                imageVector = Icons.Filled.Gradient,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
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

        // Curated Art Wallpapers
        item {
            SectionHeader(
                title = "Studio Art Wallpapers",
                subtitle = "Tap any wallpaper to preview & automatically extract Material You colors",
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
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(asset.resId)
                    } else {
                        null
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(174.dp)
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
                                Text(
                                    text = asset.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                                Text(
                                    text = asset.mood,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
