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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CuratedCatalog
import com.example.model.CuratedPalette
import com.example.model.HarmonyMode
import com.example.ui.components.CustomAccentColorDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.FontPairingId
import com.example.ui.theme.accessibleOnColor
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.StudioUiState

@Composable
fun PalettesScreen(
    uiState: StudioUiState,
    onApplyPalette: (CuratedPalette) -> Unit,
    onApplyFullPalette: (CuratedPalette) -> Unit,
    onSelectHarmony: (HarmonyMode) -> Unit,
    onSelectCustomAccent: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = uiState.activeTheme
    var showPicker by remember { mutableStateOf(false) }

    val primaryContrast = contrastRatio(MaterialTheme.colorScheme.onPrimary, MaterialTheme.colorScheme.primary)
    val surfaceContrast = contrastRatio(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surface)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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
                        title = "Color Harmony Engine",
                        subtitle = "Choose how secondary & tertiary Material You tones are generated",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HarmonyMode.entries.chunked(2).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowModes.forEach { mode ->
                                    FilterChip(
                                        selected = active.harmonyMode == mode,
                                        onClick = { onSelectHarmony(mode) },
                                        label = { Text(mode.label, maxLines = 1) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("harmony_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = active.harmonyMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ContrastBadge(
                            label = "Primary WCAG",
                            ratio = primaryContrast,
                            modifier = Modifier.weight(1f),
                        )
                        ContrastBadge(
                            label = "Surface WCAG",
                            ratio = surfaceContrast,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Button(
                        onClick = { showPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("palettes_custom_picker_button"),
                    ) {
                        Icon(Icons.Filled.Colorize, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Custom Accent Picker (${active.seedHex})")
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Predefined Color Palettes",
                subtitle = "Curated full-theme bundles pairing colors, typography, wallpaper & icon style",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            )
        }

        items(CuratedCatalog.palettes, key = { it.id }) { palette ->
            val selected = active.id == palette.id
            val font = FontPairingId.fromId(palette.fontPairingId)
            val seedColor = parseHexColor(palette.seedHex)
            val secondaryColor = parseHexColor(palette.secondaryHex)
            val tertiaryColor = parseHexColor(palette.tertiaryHex)

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onApplyPalette(palette) }
                    .testTag("palette_card_${palette.id}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Tri-color stacked swatch capsule
                        Row(
                            modifier = Modifier
                                .height(58.dp)
                                .width(82.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .fillMaxSize()
                                    .background(seedColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected palette",
                                        tint = accessibleOnColor(seedColor),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(0.9f)
                                    .fillMaxSize(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(secondaryColor),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(tertiaryColor),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = palette.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = font.displayFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = palette.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${font.displayLabel} · ${palette.iconPackStyle.label} · ${palette.harmonyMode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${palette.seedHex}  ${palette.secondaryHex}  ${palette.tertiaryHex}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = { onApplyFullPalette(palette) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("apply_full_palette_${palette.id}"),
                    ) {
                        Text("Apply Full Theme", maxLines = 1)
                    }
                }
            }
        }
    }

    if (showPicker) {
        CustomAccentColorDialog(
            initialHex = active.seedHex,
            onDismiss = { showPicker = false },
            onConfirm = { color ->
                onSelectCustomAccent(color)
                showPicker = false
            },
        )
    }
}

@Composable
private fun ContrastBadge(
    label: String,
    ratio: Float,
    modifier: Modifier = Modifier,
) {
    val grade = when {
        ratio >= 7.0f -> "AAA"
        ratio >= 4.5f -> "AA"
        else -> "AA Large"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(String.format("%.1f : 1", ratio), style = MaterialTheme.typography.titleSmall)
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = grade,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
    }
}
