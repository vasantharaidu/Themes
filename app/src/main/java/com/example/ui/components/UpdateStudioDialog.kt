package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.model.AppUpdatePrefs
import com.example.model.UpdateAnimationStyle
import com.example.model.UpdateChannelMode
import com.example.model.UpdateCheckState
import java.text.DateFormat
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun UpdateStudioDialog(
    updatePrefs: AppUpdatePrefs,
    updateCheckState: UpdateCheckState,
    onCheckForUpdates: () -> Unit,
    onPreviewAnimation: () -> Unit,
    onStartPlayUpdate: () -> Unit,
    onCompleteFlexibleUpdate: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onSelectChannel: (UpdateChannelMode) -> Unit,
    onSelectAnimationStyle: (UpdateAnimationStyle) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleAutoCatalog: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val targetProgress = when (updateCheckState) {
        is UpdateCheckState.Idle -> 0.25f
        is UpdateCheckState.Checking -> 0.35f
        is UpdateCheckState.Downloading -> updateCheckState.progress.coerceIn(0.05f, 1f)
        is UpdateCheckState.UpdateAvailable -> 0.72f
        is UpdateCheckState.DownloadedReady -> 1f
        is UpdateCheckState.UpToDate -> 1f
        is UpdateCheckState.Error -> 0.15f
    }
    val smoothProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 360),
        label = "update_progress",
    )

    val lastCheckedLabel = remember(updatePrefs.lastCheckedAtMillis) {
        if (updatePrefs.lastCheckedAtMillis <= 0L) {
            "Not checked yet"
        } else {
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(Date(updatePrefs.lastCheckedAtMillis))
        }
    }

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
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "In-App Updates & Animations",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · ${updatePrefs.updateChannel.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("update_dialog_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                        )
                    }
                }

                // 60fps Animated Update Visualizer
                UpdateVisualizerCard(
                    style = updatePrefs.animationStyle,
                    state = updateCheckState,
                    progress = smoothProgress,
                    lastCheckedLabel = lastCheckedLabel,
                )

                // Primary Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onCheckForUpdates,
                        enabled = updateCheckState !is UpdateCheckState.Checking,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("update_check_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (updateCheckState is UpdateCheckState.Checking) "Checking..." else "Check Updates",
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onPreviewAnimation,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("update_preview_anim_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Preview Anim", maxLines = 1)
                    }
                }

                if (updateCheckState is UpdateCheckState.UpdateAvailable) {
                    Button(
                        onClick = onStartPlayUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("update_install_button"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Install Play Update (v${updateCheckState.availableVersionCode})")
                    }
                } else if (updateCheckState is UpdateCheckState.DownloadedReady) {
                    Button(
                        onClick = onCompleteFlexibleUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("update_complete_button"),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Restart & Complete Install")
                    }
                }

                OutlinedButton(
                    onClick = onOpenPlayStore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("update_playstore_button"),
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Google Play Listing")
                }

                HorizontalDivider()

                // Update Animation Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Update Animation Style",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    UpdateAnimationStyle.entries.forEach { style ->
                        val selected = updatePrefs.animationStyle == style
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectAnimationStyle(style) }
                                .testTag("update_anim_${style.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Update Channel
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Google Play Update Mode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UpdateChannelMode.entries.forEach { mode ->
                            FilterChip(
                                selected = updatePrefs.updateChannel == mode,
                                onClick = { onSelectChannel(mode) },
                                label = { Text(mode.label, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("update_channel_${mode.name.lowercase()}"),
                            )
                        }
                    }
                    Text(
                        text = updatePrefs.updateChannel.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Toggles
                UpdateToggleRow(
                    title = "Auto-check on launch",
                    subtitle = "Verify Play Store releases when Vasanth Themes opens",
                    checked = updatePrefs.autoCheckOnLaunch,
                    onCheckedChange = onToggleAutoCheck,
                    testTag = "update_toggle_autocheck",
                )
                UpdateToggleRow(
                    title = "Download over Wi-Fi only",
                    subtitle = "Avoid mobile data charges for background downloads",
                    checked = updatePrefs.wifiOnlyDownload,
                    onCheckedChange = onToggleWifiOnly,
                    testTag = "update_toggle_wifi",
                )
                UpdateToggleRow(
                    title = "Auto-refresh Theme Catalog",
                    subtitle = "Sync fresh presets, fonts & palettes with app updates",
                    checked = updatePrefs.autoRefreshCatalog,
                    onCheckedChange = onToggleAutoCatalog,
                    testTag = "update_toggle_catalog",
                )
            }
        }
    }
}

@Composable
private fun UpdateToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun UpdateVisualizerCard(
    style: UpdateAnimationStyle,
    state: UpdateCheckState,
    progress: Float,
    lastCheckedLabel: String,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceDeep = MaterialTheme.colorScheme.surfaceContainerLowest

    val transition = rememberInfiniteTransition(label = "update_anim_loop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "update_phase",
    )

    val statusHeadline = when (state) {
        is UpdateCheckState.Idle -> "${style.label} Ready"
        is UpdateCheckState.Checking -> "Checking Releases..."
        is UpdateCheckState.Downloading -> "Updating ${(progress * 100).toInt()}%"
        is UpdateCheckState.UpdateAvailable -> "Update Available"
        is UpdateCheckState.DownloadedReady -> "Ready to Restart"
        is UpdateCheckState.UpToDate -> "Up to Date · ${state.versionLabel}"
        is UpdateCheckState.Error -> "Update Notice"
    }

    val statusSubtitle = when (state) {
        is UpdateCheckState.Idle -> "Last checked: $lastCheckedLabel"
        is UpdateCheckState.Checking -> state.message
        is UpdateCheckState.Downloading -> state.message
        is UpdateCheckState.UpdateAvailable -> state.message
        is UpdateCheckState.DownloadedReady -> state.message
        is UpdateCheckState.UpToDate -> state.note
        is UpdateCheckState.Error -> state.message
    }

    val isCompleteState = state is UpdateCheckState.UpToDate || state is UpdateCheckState.DownloadedReady

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceDeep),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawUpdateAnimationCanvas(
                        style = style,
                        phase = phase,
                        progress = progress,
                        isComplete = isCompleteState,
                        primary = primary,
                        secondary = secondary,
                        tertiary = tertiary,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                if (state is UpdateCheckState.Downloading) {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = statusSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun DrawScope.drawUpdateAnimationCanvas(
    style: UpdateAnimationStyle,
    phase: Float,
    progress: Float,
    isComplete: Boolean,
    primary: Color,
    secondary: Color,
    tertiary: Color,
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = min(size.width, size.height) * 0.36f
    val twoPi = (2.0 * PI).toFloat()

    // Soft ambient backdrop aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = 0.28f),
                secondary.copy(alpha = 0.12f),
                Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = radius * 1.9f,
        ),
        radius = radius * 1.9f,
        center = Offset(cx, cy),
    )

    when (style) {
        UpdateAnimationStyle.LIQUID_PULSE -> {
            // Outer glass bezel
            drawCircle(
                color = primary.copy(alpha = 0.22f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx()),
            )
            val orbPath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        cx - radius,
                        cy - radius,
                        cx + radius,
                        cy + radius,
                    )
                )
            }
            clipPath(orbPath) {
                val fillTop = cy + radius - (2f * radius * progress.coerceIn(0.08f, 1f))
                val wavePath = Path().apply {
                    moveTo(cx - radius, cy + radius)
                    val steps = 28
                    for (i in 0..steps) {
                        val frac = i / steps.toFloat()
                        val x = (cx - radius) + frac * (2f * radius)
                        val wave = sin(frac * twoPi * 1.6f + phase * twoPi) * (radius * 0.11f)
                        val y = fillTop + wave
                        lineTo(x, y)
                    }
                    lineTo(cx + radius, cy + radius)
                    close()
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(tertiary.copy(alpha = 0.9f), primary, secondary),
                        startY = cy - radius,
                        endY = cy + radius,
                    ),
                )
                // Specular glass highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = radius * 0.42f,
                    center = Offset(cx - radius * 0.36f, cy - radius * 0.38f),
                )
            }
            // Ripple ring
            val pulseFrac = (phase * 1.2f) % 1f
            drawCircle(
                color = primary.copy(alpha = (1f - pulseFrac) * 0.45f),
                radius = radius * (1f + pulseFrac * 0.45f),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        UpdateAnimationStyle.ORBITAL_SYNC -> {
            drawCircle(
                color = primary.copy(alpha = 0.18f),
                radius = radius * 1.15f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Primary progress arc
            drawArc(
                brush = Brush.sweepGradient(listOf(primary, tertiary, secondary, primary)),
                startAngle = phase * 360f - 90f,
                sweepAngle = 290f * progress.coerceAtLeast(0.2f),
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
            // Inner counter-rotating arc
            val r2 = radius * 0.68f
            drawArc(
                color = secondary.copy(alpha = 0.85f),
                startAngle = -phase * 360f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - r2, cy - r2),
                size = Size(r2 * 2f, r2 * 2f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
            )
            // Orbiting satellites
            for (k in 0..2) {
                val angle = phase * twoPi + k * (twoPi / 3f)
                val orbitR = radius * 1.15f
                val sx = cx + cos(angle) * orbitR
                val sy = cy + sin(angle) * orbitR
                drawCircle(
                    color = if (k == 0) tertiary else primary,
                    radius = 5.dp.toPx(),
                    center = Offset(sx, sy),
                )
            }
        }

        UpdateAnimationStyle.QUANTUM_WAVE -> {
            val bands = 4
            for (b in 0 until bands) {
                val waveColor = when (b % 3) {
                    0 -> primary
                    1 -> tertiary
                    else -> secondary
                }
                val path = Path()
                val samples = 48
                for (i in 0..samples) {
                    val x = (i / samples.toFloat()) * size.width
                    val amp = (14.dp.toPx() + b * 4.dp.toPx()) * (0.55f + 0.45f * progress)
                    val freq = 2.0f + b * 0.45f
                    val y = cy + sin((i / samples.toFloat()) * twoPi * freq + phase * twoPi + b * 0.9f) * amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = waveColor.copy(alpha = 0.82f - b * 0.14f),
                    style = Stroke(width = (3.5f - b * 0.5f).dp.toPx(), cap = StrokeCap.Round),
                )
            }
            // Progress bar horizon
            val barW = size.width * 0.62f
            val startX = cx - barW / 2f
            val barY = size.height - 20.dp.toPx()
            drawLine(
                color = primary.copy(alpha = 0.25f),
                start = Offset(startX, barY),
                end = Offset(startX + barW, barY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = tertiary,
                start = Offset(startX, barY),
                end = Offset(startX + barW * progress, barY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        UpdateAnimationStyle.NORDIC_MINIMAL -> {
            // Crisp radial dial ticks (Nokia / Motorola inspired precision)
            val tickCount = 24
            for (i in 0 until tickCount) {
                val angle = (i / tickCount.toFloat()) * twoPi - (PI / 2f).toFloat()
                val active = (i / tickCount.toFloat()) <= progress
                val innerR = radius * 0.88f
                val outerR = radius * 1.04f
                drawLine(
                    color = if (active) primary else primary.copy(alpha = 0.20f),
                    start = Offset(cx + cos(angle) * innerR, cy + sin(angle) * innerR),
                    end = Offset(cx + cos(angle) * outerR, cy + sin(angle) * outerR),
                    strokeWidth = if (active) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // Sweeping arc
            drawArc(
                color = tertiary,
                startAngle = -90f + (if (isComplete) 0f else phase * 360f),
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(cx - radius * 0.68f, cy - radius * 0.68f),
                size = Size(radius * 1.36f, radius * 1.36f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
            if (isComplete) {
                val check = Path().apply {
                    moveTo(cx - radius * 0.25f, cy + radius * 0.02f)
                    lineTo(cx - radius * 0.05f, cy + radius * 0.22f)
                    lineTo(cx + radius * 0.28f, cy - radius * 0.16f)
                }
                drawPath(
                    path = check,
                    color = primary,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}
