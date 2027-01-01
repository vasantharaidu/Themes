package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ShortcutIconPinner
import com.example.model.FingerprintAnimationDesign
import com.example.model.FingerprintCatalog
import com.example.model.FingerprintGeometry
import com.example.ui.components.SectionHeader
import com.example.viewmodel.StudioUiState
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun FingerprintStudioScreen(
    uiState: StudioUiState,
    onSelectAnimation: (String) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onPlaySound: () -> Unit,
    onToggleShowOnWallpaper: (Boolean) -> Unit,
    onFingerprintYChange: (Float) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val active = uiState.activeTheme
    var showGuideExpanded by remember { mutableStateOf(false) }
    val selectedDesign = remember(active.fingerprintAnimId) {
        FingerprintCatalog.byId(active.fingerprintAnimId)
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var isHoldingScanner by remember { mutableStateOf(false) }

    var timeSec by remember { mutableFloatStateOf(0f) }
    if (!LocalInspectionMode.current) {
        LaunchedEffect(Unit) {
            val start = System.nanoTime()
            while (isActive) {
                withFrameNanos { now ->
                    timeSec = (now - start) / 1_000_000_000f
                }
            }
        }
    }

    val filteredAnimations = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        FingerprintCatalog.animations.filter { item ->
            val catOk = selectedCategory == "All" || item.category == selectedCategory
            val qOk = q.isBlank() ||
                item.name.lowercase().contains(q) ||
                item.geometry.label.lowercase().contains(q) ||
                item.soundProfile.label.lowercase().contains(q) ||
                "#${item.number}".contains(q)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Interactive Hold-to-Test Scanner Pad
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0D14)),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = selectedDesign.primaryColor.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${selectedDesign.number.toString().padStart(3, '0')} · ${selectedDesign.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${selectedDesign.geometry.label} · ${selectedDesign.soundProfile.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = selectedDesign.secondaryColor.copy(alpha = 0.85f),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = selectedDesign.primaryColor.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = "${FingerprintCatalog.animations.size} Designs",
                                style = MaterialTheme.typography.labelSmall,
                                color = selectedDesign.primaryColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    val scannerScale by animateFloatAsState(
                        targetValue = if (isHoldingScanner) 1.12f else 1.0f,
                        animationSpec = spring(),
                        label = "scanner_scale",
                    )

                    // Scanner Canvas
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(CircleShape)
                            .pointerInput(selectedDesign.id, active.fingerprintSoundEnabled) {
                                detectTapGestures(
                                    onPress = {
                                        isHoldingScanner = true
                                        onPlaySound()
                                        tryAwaitRelease()
                                        isHoldingScanner = false
                                    }
                                )
                            }
                            .testTag("fingerprint_scanner_pad"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawFingerprintAnimation(
                                design = selectedDesign,
                                timeSec = timeSec,
                                boost = if (isHoldingScanner) 1.45f else 1.0f,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size((62 * scannerScale).dp)
                                .clip(CircleShape)
                                .background(selectedDesign.primaryColor.copy(alpha = if (isHoldingScanner) 0.30f else 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = "Tap and hold fingerprint sensor preview",
                                tint = Color.White,
                                modifier = Modifier.size((38 * scannerScale).dp),
                            )
                        }
                    }

                    Text(
                        text = if (isHoldingScanner) "Unlocking biometric pulse..." else "Tap & hold scanner to test animation + audio",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onPlaySound,
                            enabled = active.fingerprintSoundEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_biometric_sound_button"),
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Test Sound")
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (active.fingerprintSoundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Switch(
                                    checked = active.fingerprintSoundEnabled,
                                    onCheckedChange = onToggleSound,
                                    modifier = Modifier.testTag("biometric_sound_switch"),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Enable & Add Fingerprint Animation Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f),
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (uiState.showFingerprintOnWallpaper) {
                        selectedDesign.primaryColor.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleShowOnWallpaper(!uiState.showFingerprintOnWallpaper) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Enable on Live Wallpaper",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Shows #${selectedDesign.number} ${selectedDesign.name} at your screen's scanner spot & pulses on touch",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        Switch(
                            checked = uiState.showFingerprintOnWallpaper,
                            onCheckedChange = onToggleShowOnWallpaper,
                            modifier = Modifier.testTag("fp_enable_wallpaper_switch"),
                        )
                    }

                    if (uiState.showFingerprintOnWallpaper) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Scanner Height Position",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "${(uiState.fingerprintYFraction * 100).toInt()}% down",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Slider(
                                value = uiState.fingerprintYFraction,
                                onValueChange = onFingerprintYChange,
                                valueRange = 0.68f..0.92f,
                                modifier = Modifier.testTag("fp_y_position_slider"),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (!uiState.showFingerprintOnWallpaper) {
                                onToggleShowOnWallpaper(true)
                            }
                            ShortcutIconPinner.launchLiveWallpaperSetter(context).onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "Live wallpaper chooser unavailable")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fp_apply_live_wallpaper_button"),
                    ) {
                        Icon(Icons.Filled.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add to Home & Lock Live Wallpaper")
                    }

                    OutlinedButton(
                        onClick = {
                            ShortcutIconPinner.openSecurityFingerprintSettings(context).onFailure {
                                onShowMessage("Open Android Settings → Security & Fingerprint manually")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fp_open_security_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Phone Fingerprint Settings")
                    }

                    // Expandable OEM Guide
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showGuideExpanded = !showGuideExpanded }
                            .testTag("fp_guide_toggle"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "How to enable on your phone",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                }
                                Icon(
                                    imageVector = if (showGuideExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (showGuideExpanded) "Hide guide" else "Show guide",
                                )
                            }
                            if (showGuideExpanded) {
                                val guides = listOf(
                                    "1. Vasanth Live Wallpaper (Works on all phones)" to "Turn on 'Enable on Live Wallpaper' above, adjust height to match your optical scanner, then tap 'Add to Home & Lock Live Wallpaper'.",
                                    "2. Realme / OPPO / OnePlus" to "Settings → Wallpapers & style → Fingerprint animation to change the built-in system lockscreen animation.",
                                    "3. Xiaomi / Redmi / POCO (HyperOS)" to "Settings → Fingerprints, face data & screen lock → Fingerprint recognition → Fingerprint animation.",
                                    "4. Samsung Galaxy" to "Settings → Security & privacy → Biometrics → Fingerprints (system lock effects via Good Lock).",
                                    "5. Motorola / Nokia / Pixel" to "Android keeps system hardware unlock overlays locked to OEM firmware, so use the Live Wallpaper overlay above for custom animated scanner glows.",
                                )
                                guides.forEach { (title, body) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Tap for step-by-step instructions (Realme, Xiaomi, Samsung, Motorola, Nokia, Pixel & Live Wallpaper mode).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search & Filter
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(
                    title = "108 Fingerprint Effects (${filteredAnimations.size})",
                    subtitle = "Tap any design to activate & preview its synthesized audio profile",
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text("Search #1–108, Liquid, Cyber, Sound...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fingerprint_search_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FingerprintCatalog.categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("fp_cat_${cat.lowercase().replace(" ", "_")}"),
                        )
                    }
                }
            }
        }

        // 108 Animations List
        items(filteredAnimations, key = { it.id }) { design ->
            val selected = active.fingerprintAnimId == design.id
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) design.primaryColor else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectAnimation(design.id) }
                    .testTag("fp_item_${design.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0D14)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawFingerprintAnimation(
                                design = design,
                                timeSec = design.number * 0.35f,
                                boost = 0.9f,
                            )
                        }
                        Text(
                            text = "${design.number}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = design.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${design.geometry.label} · ${design.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Sound: ${design.soundProfile.label} (${String.format("%.2fx", design.pitchMultiplier)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected fingerprint animation",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawFingerprintAnimation(
    design: FingerprintAnimationDesign,
    timeSec: Float,
    boost: Float,
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = min(cx, cy) * 0.90f
    val t = timeSec * design.pulseSpeed * boost
    val pColor = design.primaryColor
    val sColor = design.secondaryColor

    // Ambient backdrop glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pColor.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(cx, cy),
            radius = maxR,
        ),
        radius = maxR,
        center = Offset(cx, cy),
    )

    when (design.geometry) {
        FingerprintGeometry.LIQUID_PRISM -> {
            for (r in 1..design.ringCount) {
                val frac = r.toFloat() / design.ringCount
                val radius = maxR * (0.36f + frac * 0.56f) + sin(t * 2.2f + r) * 5f
                drawCircle(
                    brush = Brush.sweepGradient(listOf(pColor, Color.White, sColor, pColor)),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.5f * boost),
                    alpha = 0.85f - frac * 0.25f,
                )
            }
        }
        FingerprintGeometry.QUANTUM_RIPPLE -> {
            for (i in 0 until design.ringCount) {
                val phase = ((t * 0.55f + i / design.ringCount.toFloat()) % 1f)
                val rad = maxR * (0.28f + phase * 0.70f)
                drawCircle(
                    color = if (i % 2 == 0) pColor else sColor,
                    radius = rad,
                    center = Offset(cx, cy),
                    alpha = (1f - phase) * 0.9f,
                    style = Stroke(width = 4f),
                )
            }
        }
        FingerprintGeometry.NEBULA_VORTEX, FingerprintGeometry.SAKURA_ORBIT -> {
            val count = design.particleCount.coerceAtLeast(10)
            for (i in 0 until count) {
                val angle = (i / count.toFloat()) * 2f * PI.toFloat() + t * design.spinFactor * 1.4f
                val ring = 0.42f + 0.45f * ((i % 4) / 3f) + 0.06f * sin(t * 3f + i)
                val px = cx + cos(angle) * maxR * ring
                val py = cy + sin(angle) * maxR * ring
                drawCircle(
                    color = if (i % 2 == 0) pColor else sColor,
                    radius = (3.5f + (i % 3) * 1.6f) * boost,
                    center = Offset(px, py),
                    alpha = 0.85f,
                )
            }
        }
        FingerprintGeometry.CYBER_HEX, FingerprintGeometry.CRYSTAL_SHARD -> {
            val sides = if (design.geometry == FingerprintGeometry.CYBER_HEX) 6 else 8
            for (ring in 1..design.ringCount) {
                val rad = maxR * (0.38f + (ring / design.ringCount.toFloat()) * 0.54f)
                val rot = t * design.spinFactor * (if (ring % 2 == 0) 0.9f else -0.7f)
                val path = Path()
                for (s in 0..sides) {
                    val ang = rot + (s / sides.toFloat()) * 2f * PI.toFloat()
                    val x = cx + cos(ang) * rad
                    val y = cy + sin(ang) * rad
                    if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = if (ring % 2 == 0) pColor else sColor,
                    style = Stroke(width = 3f, cap = StrokeCap.Round),
                    alpha = 0.85f,
                )
            }
        }
        FingerprintGeometry.AURORA_RIBBON, FingerprintGeometry.SOLAR_FLARE -> {
            val rays = design.particleCount.coerceIn(12, 32)
            for (i in 0 until rays) {
                val ang = (i / rays.toFloat()) * 2f * PI.toFloat() + t * design.spinFactor
                val inner = maxR * 0.36f
                val outer = maxR * (0.68f + 0.25f * sin(t * 3.2f + i * 0.8f))
                drawLine(
                    color = if (i % 2 == 0) pColor else sColor,
                    start = Offset(cx + cos(ang) * inner, cy + sin(ang) * inner),
                    end = Offset(cx + cos(ang) * outer, cy + sin(ang) * outer),
                    strokeWidth = 3f * boost,
                    cap = StrokeCap.Round,
                    alpha = 0.82f,
                )
            }
        }
        FingerprintGeometry.BIO_SCANNER -> {
            val scanOffset = sin(t * 2.8f) * maxR * 0.72f
            drawCircle(
                color = pColor.copy(alpha = 0.55f),
                radius = maxR * 0.82f,
                center = Offset(cx, cy),
                style = Stroke(width = 3.5f),
            )
            drawLine(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White, sColor, Color.Transparent)),
                start = Offset(cx - maxR * 0.82f, cy + scanOffset),
                end = Offset(cx + maxR * 0.82f, cy + scanOffset),
                strokeWidth = 5f * boost,
                cap = StrokeCap.Round,
            )
        }
        FingerprintGeometry.DOT_MATRIX -> {
            val rings = 3
            for (r in 1..rings) {
                val rad = maxR * (0.38f + r * 0.18f)
                val dots = 8 + r * 4
                for (d in 0 until dots) {
                    val ang = (d / dots.toFloat()) * 2f * PI.toFloat() + t * design.spinFactor * (if (r % 2 == 0) 0.6f else -0.6f)
                    val pulse = 0.4f + 0.6f * (0.5f + 0.5f * sin(t * 4f + d))
                    drawCircle(
                        color = if (d % 3 == 0) Color.White else pColor,
                        radius = 3.2f * boost,
                        center = Offset(cx + cos(ang) * rad, cy + sin(ang) * rad),
                        alpha = pulse,
                    )
                }
            }
        }
    }
}
