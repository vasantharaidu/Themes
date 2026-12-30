package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.engine.LaunchableAppItem
import com.example.engine.ShortcutIconPinner
import com.example.model.ThemeConfig
import com.example.ui.theme.accessibleOnColor
import com.example.ui.theme.colorFromHsl
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.toHexString
import com.example.ui.theme.toHsl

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
                    Text("Custom Accent", style = MaterialTheme.typography.headlineSmall)
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                        )
                    }
                }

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
                            color = accessibleOnColor(selectedColor),
                        )
                        Text(
                            text = String.format("Dark %.1f:1 · Light %.1f:1", ratioOnDark, ratioOnLight),
                            style = MaterialTheme.typography.labelSmall,
                            color = accessibleOnColor(selectedColor).copy(alpha = 0.85f),
                        )
                    }
                }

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
    defaultFolder: String,
    availableFolders: List<String>,
    isSignedIn: Boolean,
    onCreateFolder: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, folder: String) -> Unit,
) {
    var name by remember { mutableStateOf(defaultName) }
    var selectedFolder by remember { mutableStateOf(defaultFolder.ifBlank { "Nature" }) }
    var newFolderInput by remember { mutableStateOf("") }
    var showNewFolderRow by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Save Theme to Folder", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = if (isSignedIn) {
                        "Syncs theme settings to Firebase Firestore. Device photos stay strictly local."
                    } else {
                        "Saves locally inside your selected folder for 1-tap switching."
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Folder", style = MaterialTheme.typography.titleSmall)
                    TextButton(
                        onClick = { showNewFolderRow = !showNewFolderRow },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Folder")
                    }
                }

                if (showNewFolderRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = newFolderInput,
                            onValueChange = { newFolderInput = it.take(26) },
                            label = { Text("Folder name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                val clean = newFolderInput.trim()
                                if (clean.isNotBlank()) {
                                    onCreateFolder(clean)
                                    selectedFolder = clean
                                    newFolderInput = ""
                                    showNewFolderRow = false
                                }
                            },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Add")
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableFolders.distinct()) { folder ->
                        FilterChip(
                            selected = selectedFolder.equals(folder, ignoreCase = true),
                            onClick = { selectedFolder = folder },
                            leadingIcon = {
                                Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            label = { Text(folder, maxLines = 1) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(name, selectedFolder) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("confirm_save_theme_button"),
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

/**
 * Lets the user browse installed apps, preview each app's themed icon rendered with the active
 * IconPackStyle (e.g. Liquid Glass), and pin real themed shortcuts onto their Android home screen.
 */
@Composable
fun ShortcutPinDialog(
    theme: ThemeConfig,
    apps: List<LaunchableAppItem>,
    isLoading: Boolean,
    onLoadApps: () -> Unit,
    onPinApp: (LaunchableAppItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onLoadApps()
    }

    val filteredApps = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) apps else apps.filter { it.label.lowercase().contains(q) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pin Home Icons", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Pins real ${theme.iconPackStyle.label} (${theme.iconShape.label}) app shortcuts directly to your home screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_sheet))
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text("Search installed apps") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shortcut_search_input"),
                )

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val themedBmp = remember(
                                app.packageName,
                                theme.iconPackStyle,
                                theme.iconShape,
                                theme.seedHex,
                                theme.darkModeOption,
                            ) {
                                ShortcutIconPinner.renderThemedShortcutBitmap(app, theme, 128)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Image(
                                        bitmap = themedBmp.asImageBitmap(),
                                        contentDescription = "${app.label} themed icon",
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedButton(
                                        onClick = { onPinApp(app) },
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("pin_app_${app.packageName}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddToHomeScreen,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pin")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
