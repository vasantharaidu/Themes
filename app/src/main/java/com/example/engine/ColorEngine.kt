package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.model.DarkModeOption
import com.example.model.ExportFormat
import com.example.model.ExternalThemePack
import com.example.model.HarmonyMode
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.OsDesignStyle
import com.example.model.ProceduralWallpaperStyle
import com.example.model.ThemeConfig
import com.example.model.WallpaperEffect
import com.example.ui.theme.FontPairingId
import com.example.ui.theme.accessibleOnColor
import com.example.ui.theme.colorFromHsl
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.toHexString
import com.example.ui.theme.toHsl
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max

data class ExtractedWallpaperPalette(
    val dominant: Color,
    val vibrant: Color,
    val secondary: Color,
    val tertiary: Color,
    val muted: Color,
    val swatches: List<Color>,
)

object ColorEngine {

    /**
     * Pure-Kotlin Material You wallpaper color extractor.
     * Downscales the bitmap and scores hue buckets for vibrancy + prominence.
     */
    fun extractPaletteFromBitmap(bitmap: Bitmap): ExtractedWallpaperPalette {
        val sampleSize = 64
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleSize, sampleSize, true)

        val bucketCount = 24 // 15-degree hue buckets
        val scores = FloatArray(bucketCount)
        val counts = IntArray(bucketCount)
        val sumR = FloatArray(bucketCount)
        val sumG = FloatArray(bucketCount)
        val sumB = FloatArray(bucketCount)

        var fallbackSumR = 0f
        var fallbackSumG = 0f
        var fallbackSumB = 0f
        var fallbackCount = 0

        val pixels = IntArray(sampleSize * sampleSize)
        scaled.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)

        val hsv = FloatArray(3)
        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 180) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            fallbackSumR += r
            fallbackSumG += g
            fallbackSumB += b
            fallbackCount++

            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val valBright = hsv[2]

            // Skip extreme blacks, pure whites, and ultra-flat grays
            if (valBright < 0.14f || (valBright > 0.94f && sat < 0.12f)) continue

            val bucket = ((hue / 360f) * bucketCount).toInt().coerceIn(0, bucketCount - 1)
            val weight = (0.35f + sat * 1.45f) * (0.4f + (1f - abs(valBright - 0.56f)))
            scores[bucket] += weight
            counts[bucket]++
            sumR[bucket] += r
            sumG[bucket] += g
            sumB[bucket] += b
        }

        if (scaled !== bitmap) {
            scaled.recycle()
        }

        val rankedBuckets = (0 until bucketCount)
            .filter { counts[it] > 0 }
            .sortedByDescending { scores[it] }

        fun bucketColor(index: Int): Color {
            val n = counts[index].coerceAtLeast(1)
            return Color(
                red = (sumR[index] / n / 255f).coerceIn(0f, 1f),
                green = (sumG[index] / n / 255f).coerceIn(0f, 1f),
                blue = (sumB[index] / n / 255f).coerceIn(0f, 1f),
                alpha = 1f,
            )
        }

        val fallback = if (fallbackCount > 0) {
            Color(
                red = (fallbackSumR / fallbackCount / 255f).coerceIn(0f, 1f),
                green = (fallbackSumG / fallbackCount / 255f).coerceIn(0f, 1f),
                blue = (fallbackSumB / fallbackCount / 255f).coerceIn(0f, 1f),
                alpha = 1f,
            )
        } else {
            Color(0xFFD96B43)
        }

        val selected = mutableListOf<Color>()
        val selectedHues = mutableListOf<Float>()

        for (bucket in rankedBuckets) {
            val candidate = bucketColor(bucket)
            val candHue = candidate.toHsl()[0]
            val tooClose = selectedHues.any { hueDistance(it, candHue) < 28f }
            if (!tooClose) {
                selected.add(candidate)
                selectedHues.add(candHue)
                if (selected.size >= 6) break
            }
        }

        // Fill up to 6 cohesive swatches using ranked leftovers or harmonic shifts
        val dominant = selected.firstOrNull() ?: fallback
        val domHsl = dominant.toHsl()

        val vibrant = selected
            .maxByOrNull { it.toHsl()[1] }
            ?.let { raw ->
                val hsl = raw.toHsl()
                colorFromHsl(hsl[0], max(hsl[1], 0.58f).coerceAtMost(0.86f), hsl[2].coerceIn(0.42f, 0.64f))
            } ?: colorFromHsl(domHsl[0], 0.66f, 0.54f)

        val secondary = selected.getOrNull(1)
            ?: colorFromHsl((domHsl[0] + 34f) % 360f, (domHsl[1] * 0.65f).coerceIn(0.18f, 0.52f), 0.50f)

        val tertiary = selected.getOrNull(2)
            ?: colorFromHsl((domHsl[0] + 150f) % 360f, (domHsl[1] * 0.8f).coerceIn(0.28f, 0.68f), 0.52f)

        val muted = colorFromHsl(domHsl[0], 0.16f, 0.42f)

        while (selected.size < 6) {
            val shift = selected.size * 42f
            selected.add(
                colorFromHsl(
                    (domHsl[0] + shift) % 360f,
                    (0.32f + (selected.size % 3) * 0.16f).coerceAtMost(0.75f),
                    (0.40f + (selected.size % 2) * 0.18f),
                )
            )
        }

        return ExtractedWallpaperPalette(
            dominant = dominant,
            vibrant = vibrant,
            secondary = secondary,
            tertiary = tertiary,
            muted = muted,
            swatches = selected.take(6),
        )
    }

    private fun hueDistance(a: Float, b: Float): Float {
        val diff = abs(a - b) % 360f
        return if (diff > 180f) 360f - diff else diff
    }

    /** Computes harmonic secondary & tertiary accents from a seed color and HarmonyMode. */
    fun deriveHarmonicTriad(
        seedColor: Color,
        mode: HarmonyMode,
    ): Triple<Color, Color, Color> {
        val hsl = seedColor.toHsl()
        val h = hsl[0]
        val s = hsl[1]
        val l = hsl[2]

        return when (mode) {
            HarmonyMode.TONAL_SPOT -> Triple(
                colorFromHsl(h, s.coerceIn(0.35f, 0.82f), l.coerceIn(0.38f, 0.60f)),
                colorFromHsl((h + 18f) % 360f, (s * 0.46f).coerceIn(0.14f, 0.40f), 0.48f),
                colorFromHsl((h + 58f) % 360f, (s * 0.72f).coerceIn(0.28f, 0.62f), 0.50f),
            )
            HarmonyMode.VIBRANT -> Triple(
                colorFromHsl(h, max(s, 0.72f).coerceAtMost(0.92f), l.coerceIn(0.44f, 0.60f)),
                colorFromHsl((h + 175f) % 360f, 0.68f, 0.52f),
                colorFromHsl((h + 38f) % 360f, 0.76f, 0.56f),
            )
            HarmonyMode.ANALOGOUS -> Triple(
                colorFromHsl(h, s.coerceIn(0.36f, 0.78f), l.coerceIn(0.40f, 0.58f)),
                colorFromHsl((h + 30f) % 360f, (s * 0.78f).coerceIn(0.26f, 0.66f), 0.52f),
                colorFromHsl((h + 330f) % 360f, (s * 0.72f).coerceIn(0.24f, 0.64f), 0.50f),
            )
            HarmonyMode.TRIADIC -> Triple(
                colorFromHsl(h, max(s, 0.56f).coerceAtMost(0.86f), l.coerceIn(0.42f, 0.58f)),
                colorFromHsl((h + 120f) % 360f, 0.58f, 0.48f),
                colorFromHsl((h + 240f) % 360f, 0.58f, 0.52f),
            )
            HarmonyMode.MONOCHROME -> Triple(
                colorFromHsl(h, 0.08f, 0.48f),
                colorFromHsl(h, 0.06f, 0.36f),
                colorFromHsl(h, 0.14f, 0.60f),
            )
            HarmonyMode.EXPRESSIVE -> Triple(
                colorFromHsl(h, max(s, 0.58f).coerceAtMost(0.86f), l.coerceIn(0.42f, 0.58f)),
                colorFromHsl((h + 145f) % 360f, 0.52f, 0.50f),
                colorFromHsl((h + 290f) % 360f, 0.62f, 0.56f),
            )
        }
    }

    /** Generates a full, high-contrast Material 3 ColorScheme (Light or Dark + optional OLED black). */
    fun generateColorScheme(
        seedColor: Color,
        secondaryOverride: Color? = null,
        tertiaryOverride: Color? = null,
        harmonyMode: HarmonyMode = HarmonyMode.TONAL_SPOT,
        isDark: Boolean = true,
        amoledBlack: Boolean = false,
        contrastLevel: Float = 0.5f,
    ): ColorScheme {
        val (derivedPrimary, derivedSecondary, derivedTertiary) = deriveHarmonicTriad(seedColor, harmonyMode)
        val pHsl = derivedPrimary.toHsl()
        val sHsl = (secondaryOverride ?: derivedSecondary).toHsl()
        val tHsl = (tertiaryOverride ?: derivedTertiary).toHsl()

        val contrastBoost = (contrastLevel.coerceIn(0f, 1f) - 0.5f) * 0.12f
        val neutralSat = if (harmonyMode == HarmonyMode.MONOCHROME) 0.03f else (pHsl[1] * 0.14f).coerceIn(0.04f, 0.12f)
        val neutralVarSat = if (harmonyMode == HarmonyMode.MONOCHROME) 0.05f else (pHsl[1] * 0.22f).coerceIn(0.07f, 0.18f)

        return if (isDark) {
            val primary = colorFromHsl(pHsl[0], pHsl[1].coerceAtMost(0.88f), (0.72f + contrastBoost * 0.6f).coerceIn(0.62f, 0.84f))
            val primaryContainer = colorFromHsl(pHsl[0], (pHsl[1] * 0.72f).coerceAtMost(0.70f), (0.24f - contrastBoost * 0.4f).coerceIn(0.16f, 0.30f))
            val secondary = colorFromHsl(sHsl[0], sHsl[1].coerceAtMost(0.70f), (0.72f + contrastBoost * 0.5f).coerceIn(0.64f, 0.82f))
            val secondaryContainer = colorFromHsl(sHsl[0], (sHsl[1] * 0.52f).coerceAtMost(0.50f), 0.25f)
            val tertiary = colorFromHsl(tHsl[0], tHsl[1].coerceAtMost(0.76f), (0.73f + contrastBoost * 0.5f).coerceIn(0.64f, 0.84f))
            val tertiaryContainer = colorFromHsl(tHsl[0], (tHsl[1] * 0.62f).coerceAtMost(0.58f), 0.24f)

            val bg = if (amoledBlack) Color.Black else colorFromHsl(pHsl[0], neutralSat, 0.075f)
            val surface = if (amoledBlack) Color.Black else colorFromHsl(pHsl[0], neutralSat, 0.085f)
            val surfaceDim = if (amoledBlack) Color.Black else colorFromHsl(pHsl[0], neutralSat, 0.06f)
            val surfaceLowest = if (amoledBlack) Color.Black else colorFromHsl(pHsl[0], neutralSat, 0.05f)
            val surfaceLow = if (amoledBlack) Color(0xFF0A0A0C) else colorFromHsl(pHsl[0], neutralSat, 0.115f)
            val surfaceContainer = if (amoledBlack) Color(0xFF121216) else colorFromHsl(pHsl[0], neutralSat, 0.145f)
            val surfaceHigh = if (amoledBlack) Color(0xFF1A1A20) else colorFromHsl(pHsl[0], neutralSat, 0.185f)
            val surfaceHighest = if (amoledBlack) Color(0xFF23232A) else colorFromHsl(pHsl[0], neutralSat, 0.225f)
            val surfaceBright = colorFromHsl(pHsl[0], neutralSat, 0.25f)

            darkColorScheme(
                primary = primary,
                onPrimary = accessibleOnColor(primary),
                primaryContainer = primaryContainer,
                onPrimaryContainer = colorFromHsl(pHsl[0], pHsl[1].coerceAtMost(0.78f), 0.90f),
                secondary = secondary,
                onSecondary = accessibleOnColor(secondary),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = colorFromHsl(sHsl[0], sHsl[1].coerceAtMost(0.62f), 0.90f),
                tertiary = tertiary,
                onTertiary = accessibleOnColor(tertiary),
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = colorFromHsl(tHsl[0], tHsl[1].coerceAtMost(0.70f), 0.91f),
                background = bg,
                onBackground = colorFromHsl(pHsl[0], neutralSat * 0.5f, 0.93f),
                surface = surface,
                onSurface = colorFromHsl(pHsl[0], neutralSat * 0.5f, 0.93f),
                surfaceVariant = colorFromHsl(pHsl[0], neutralVarSat, 0.22f),
                onSurfaceVariant = colorFromHsl(pHsl[0], neutralVarSat * 0.8f, 0.78f),
                surfaceDim = surfaceDim,
                surfaceBright = surfaceBright,
                surfaceContainerLowest = surfaceLowest,
                surfaceContainerLow = surfaceLow,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceHigh,
                surfaceContainerHighest = surfaceHighest,
                outline = colorFromHsl(pHsl[0], neutralVarSat, 0.50f),
                outlineVariant = colorFromHsl(pHsl[0], neutralVarSat, 0.26f),
                error = Color(0xFFFFB4AB),
                onError = Color(0xFF690005),
                errorContainer = Color(0xFF93000A),
                onErrorContainer = Color(0xFFFFDAD6),
            )
        } else {
            val primary = colorFromHsl(pHsl[0], pHsl[1].coerceAtMost(0.84f), (0.40f - contrastBoost * 0.6f).coerceIn(0.30f, 0.48f))
            val primaryContainer = colorFromHsl(pHsl[0], (pHsl[1] * 0.82f).coerceAtMost(0.78f), 0.90f)
            val secondary = colorFromHsl(sHsl[0], sHsl[1].coerceAtMost(0.62f), (0.41f - contrastBoost * 0.4f).coerceIn(0.32f, 0.48f))
            val secondaryContainer = colorFromHsl(sHsl[0], (sHsl[1] * 0.58f).coerceAtMost(0.58f), 0.90f)
            val tertiary = colorFromHsl(tHsl[0], tHsl[1].coerceAtMost(0.72f), (0.40f - contrastBoost * 0.4f).coerceIn(0.30f, 0.48f))
            val tertiaryContainer = colorFromHsl(tHsl[0], (tHsl[1] * 0.70f).coerceAtMost(0.66f), 0.90f)

            lightColorScheme(
                primary = primary,
                onPrimary = accessibleOnColor(primary),
                primaryContainer = primaryContainer,
                onPrimaryContainer = colorFromHsl(pHsl[0], pHsl[1].coerceAtMost(0.85f), 0.16f),
                secondary = secondary,
                onSecondary = accessibleOnColor(secondary),
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = colorFromHsl(sHsl[0], sHsl[1].coerceAtMost(0.70f), 0.17f),
                tertiary = tertiary,
                onTertiary = accessibleOnColor(tertiary),
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = colorFromHsl(tHsl[0], tHsl[1].coerceAtMost(0.78f), 0.16f),
                background = colorFromHsl(pHsl[0], neutralSat * 0.85f, 0.975f),
                onBackground = colorFromHsl(pHsl[0], neutralSat * 0.9f, 0.12f),
                surface = colorFromHsl(pHsl[0], neutralSat * 0.85f, 0.975f),
                onSurface = colorFromHsl(pHsl[0], neutralSat * 0.9f, 0.12f),
                surfaceVariant = colorFromHsl(pHsl[0], neutralVarSat, 0.90f),
                onSurfaceVariant = colorFromHsl(pHsl[0], neutralVarSat, 0.30f),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = colorFromHsl(pHsl[0], neutralSat * 0.9f, 0.955f),
                surfaceContainer = colorFromHsl(pHsl[0], neutralSat * 0.9f, 0.93f),
                surfaceContainerHigh = colorFromHsl(pHsl[0], neutralSat, 0.905f),
                surfaceContainerHighest = colorFromHsl(pHsl[0], neutralSat, 0.88f),
                outline = colorFromHsl(pHsl[0], neutralVarSat, 0.48f),
                outlineVariant = colorFromHsl(pHsl[0], neutralVarSat, 0.80f),
                error = Color(0xFFBA1A1A),
                onError = Color.White,
                errorContainer = Color(0xFFFFDAD6),
                onErrorContainer = Color(0xFF410002),
            )
        }
    }

    /** Synthesizes a high-resolution custom wallpaper matching the user's exact palette. */
    fun generateProceduralWallpaper(
        width: Int,
        height: Int,
        primary: Color,
        secondary: Color,
        tertiary: Color,
        isDark: Boolean,
        amoledBlack: Boolean,
        style: ProceduralWallpaperStyle,
    ): Bitmap {
        val w = width.coerceIn(360, 1440)
        val h = height.coerceIn(640, 3200)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val pHsl = primary.toHsl()
        val baseTop = if (amoledBlack && isDark) {
            android.graphics.Color.BLACK
        } else if (isDark) {
            colorFromHsl(pHsl[0], 0.16f, 0.06f).toArgb()
        } else {
            colorFromHsl(pHsl[0], 0.20f, 0.95f).toArgb()
        }
        val baseBottom = if (isDark) {
            colorFromHsl(pHsl[0], 0.26f, 0.14f).toArgb()
        } else {
            colorFromHsl(pHsl[0], 0.28f, 0.84f).toArgb()
        }

        paint.shader = LinearGradient(
            0f, 0f, w * 0.3f, h.toFloat(),
            intArrayOf(baseTop, baseBottom),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        when (style) {
            ProceduralWallpaperStyle.SILK_MESH -> {
                drawGlowOrb(canvas, w * 0.18f, h * 0.70f, w * 0.95f, primary.copy(alpha = if (isDark) 0.58f else 0.45f))
                drawGlowOrb(canvas, w * 0.86f, h * 0.82f, w * 0.88f, secondary.copy(alpha = if (isDark) 0.52f else 0.42f))
                drawGlowOrb(canvas, w * 0.52f, h * 0.54f, w * 0.74f, tertiary.copy(alpha = if (isDark) 0.36f else 0.34f))
            }
            ProceduralWallpaperStyle.SOLAR_ARCH -> {
                paint.shader = null
                paint.color = tertiary.copy(alpha = if (isDark) 0.35f else 0.28f).toArgb()
                canvas.drawCircle(w * 0.5f, h * 0.58f, w * 0.52f, paint)

                paint.color = primary.copy(alpha = if (isDark) 0.72f else 0.58f).toArgb()
                val arch1 = Path().apply {
                    moveTo(-w * 0.1f, h.toFloat())
                    quadTo(w * 0.35f, h * 0.42f, w * 1.1f, h * 0.86f)
                    lineTo(w * 1.1f, h.toFloat())
                    close()
                }
                canvas.drawPath(arch1, paint)

                paint.color = secondary.copy(alpha = if (isDark) 0.80f else 0.65f).toArgb()
                val arch2 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.88f)
                    quadTo(w * 0.68f, h * 0.48f, w * 1.15f, h.toFloat())
                    lineTo(-w * 0.1f, h.toFloat())
                    close()
                }
                canvas.drawPath(arch2, paint)
            }
            ProceduralWallpaperStyle.PRISM_WAVE -> {
                val waves = listOf(
                    Triple(0.56f, tertiary, 0.34f),
                    Triple(0.66f, secondary, 0.48f),
                    Triple(0.76f, primary, 0.72f),
                )
                paint.shader = null
                waves.forEachIndexed { idx, (yFrac, color, alpha) ->
                    paint.color = color.copy(alpha = alpha).toArgb()
                    val path = Path().apply {
                        moveTo(0f, h * yFrac)
                        cubicTo(
                            w * 0.32f, h * (yFrac - 0.10f + idx * 0.02f),
                            w * 0.68f, h * (yFrac + 0.11f),
                            w.toFloat(), h * (yFrac - 0.04f),
                        )
                        lineTo(w.toFloat(), h.toFloat())
                        lineTo(0f, h.toFloat())
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
            }
            ProceduralWallpaperStyle.DUOTONE_ORB -> {
                drawGlowOrb(canvas, w * 0.50f, h * 0.56f, w * 0.76f, primary.copy(alpha = if (isDark) 0.70f else 0.56f))
                drawGlowOrb(canvas, w * 0.36f, h * 0.66f, w * 0.48f, tertiary.copy(alpha = if (isDark) 0.52f else 0.42f))
                drawGlowOrb(canvas, w * 0.72f, h * 0.78f, w * 0.56f, secondary.copy(alpha = if (isDark) 0.46f else 0.38f))
            }
        }
        return bitmap
    }

    private fun drawGlowOrb(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Color) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(color.toArgb(), color.copy(alpha = 0f).toArgb()),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    /** Generates a shareable theme export bundle in Compose, XML, JSON, or CSS format. */
    fun buildExportBundle(theme: ThemeConfig, format: ExportFormat): String {
        val seed = parseHexColor(theme.seedHex)
        val light = generateColorScheme(
            seedColor = seed,
            secondaryOverride = theme.secondaryHex?.let { parseHexColor(it) },
            tertiaryOverride = theme.tertiaryHex?.let { parseHexColor(it) },
            harmonyMode = theme.harmonyMode,
            isDark = false,
            amoledBlack = false,
            contrastLevel = theme.contrastLevel,
        )
        val dark = generateColorScheme(
            seedColor = seed,
            secondaryOverride = theme.secondaryHex?.let { parseHexColor(it) },
            tertiaryOverride = theme.tertiaryHex?.let { parseHexColor(it) },
            harmonyMode = theme.harmonyMode,
            isDark = true,
            amoledBlack = theme.amoledBlack,
            contrastLevel = theme.contrastLevel,
        )
        val font = FontPairingId.fromId(theme.fontPairingId)
        val slug = theme.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "vasanth_theme" }

        return when (format) {
            ExportFormat.COMPOSE -> """
                // Vasanth Themes — ${theme.name}
                // Font Pairing: ${font.displayLabel} + ${font.bodyLabel}
                // Icon Style: ${theme.iconPackStyle.label} (${theme.iconShape.label})
                // Harmony: ${theme.harmonyMode.label}

                val ${slug}DarkColors = darkColorScheme(
                    primary = Color(0xFF${dark.primary.toHexString().removePrefix("#")}),
                    onPrimary = Color(0xFF${dark.onPrimary.toHexString().removePrefix("#")}),
                    secondary = Color(0xFF${dark.secondary.toHexString().removePrefix("#")}),
                    tertiary = Color(0xFF${dark.tertiary.toHexString().removePrefix("#")}),
                    background = Color(0xFF${dark.background.toHexString().removePrefix("#")}),
                    surface = Color(0xFF${dark.surface.toHexString().removePrefix("#")}),
                    surfaceContainer = Color(0xFF${dark.surfaceContainer.toHexString().removePrefix("#")}),
                )

                val ${slug}LightColors = lightColorScheme(
                    primary = Color(0xFF${light.primary.toHexString().removePrefix("#")}),
                    onPrimary = Color(0xFF${light.onPrimary.toHexString().removePrefix("#")}),
                    secondary = Color(0xFF${light.secondary.toHexString().removePrefix("#")}),
                    tertiary = Color(0xFF${light.tertiary.toHexString().removePrefix("#")}),
                    background = Color(0xFF${light.background.toHexString().removePrefix("#")}),
                    surface = Color(0xFF${light.surface.toHexString().removePrefix("#")}),
                    surfaceContainer = Color(0xFF${light.surfaceContainer.toHexString().removePrefix("#")}),
                )
            """.trimIndent()

            ExportFormat.ANDROID_XML -> """
                <!-- Vasanth Themes: ${theme.name} -->
                <resources>
                    <color name="${slug}_seed">${theme.seedHex}</color>
                    <color name="${slug}_dark_primary">${dark.primary.toHexString()}</color>
                    <color name="${slug}_dark_secondary">${dark.secondary.toHexString()}</color>
                    <color name="${slug}_dark_tertiary">${dark.tertiary.toHexString()}</color>
                    <color name="${slug}_dark_background">${dark.background.toHexString()}</color>
                    <color name="${slug}_light_primary">${light.primary.toHexString()}</color>
                    <color name="${slug}_light_secondary">${light.secondary.toHexString()}</color>
                    <color name="${slug}_light_tertiary">${light.tertiary.toHexString()}</color>
                    <color name="${slug}_light_background">${light.background.toHexString()}</color>
                </resources>
            """.trimIndent()

            ExportFormat.JSON_TOKENS -> JSONObject().apply {
                put("packName", "${theme.name} Pack")
                put("author", "Vasanth Themes Studio")
                put("themes", JSONArray().apply {
                    put(JSONObject().apply {
                        put("name", theme.name)
                        put("folder", theme.folder)
                        put("seedHex", theme.seedHex)
                        if (theme.secondaryHex != null) put("secondaryHex", theme.secondaryHex)
                        if (theme.tertiaryHex != null) put("tertiaryHex", theme.tertiaryHex)
                        put("harmonyMode", theme.harmonyMode.name)
                        put("darkModeOption", theme.darkModeOption.name)
                        put("amoledBlack", theme.amoledBlack)
                        put("fontPairingId", theme.fontPairingId)
                        put("iconPackStyle", theme.iconPackStyle.name)
                        put("iconShape", theme.iconShape.name)
                        put("osDesignStyle", theme.osDesignStyle.name)
                        put("liquidGlassEnabled", theme.liquidGlassEnabled)
                        put("wallpaperEffect", theme.wallpaperEffect.name)
                        put("fingerprintAnimId", theme.fingerprintAnimId)
                        put("darkPrimary", dark.primary.toHexString())
                        put("lightPrimary", light.primary.toHexString())
                    })
                })
            }.toString(2)

            ExportFormat.CSS_VARS -> """
                /* Vasanth Themes — ${theme.name} */
                :root {
                  --vt-display-font: "${font.displayLabel}", sans-serif;
                  --vt-body-font: "${font.bodyLabel}", sans-serif;
                  --vt-primary: ${dark.primary.toHexString()};
                  --vt-secondary: ${dark.secondary.toHexString()};
                  --vt-tertiary: ${dark.tertiary.toHexString()};
                  --vt-bg: ${dark.background.toHexString()};
                  --vt-surface: ${dark.surfaceContainer.toHexString()};
                }
                @media (prefers-color-scheme: light) {
                  :root {
                    --vt-primary: ${light.primary.toHexString()};
                    --vt-secondary: ${light.secondary.toHexString()};
                    --vt-tertiary: ${light.tertiary.toHexString()};
                    --vt-bg: ${light.background.toHexString()};
                    --vt-surface: ${light.surfaceContainer.toHexString()};
                  }
                }
            """.trimIndent()
        }
    }

    /**
     * Parses external JSON theme packs (either single theme JSON or { "packName": "...", "themes": [...] })
     * with safe defaults so third-party or shared packs load reliably without crashes.
     */
    fun parseExternalThemePack(rawJson: String): Result<ExternalThemePack> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Theme pack JSON is empty." }

        val root = JSONObject(trimmed)
        val packName = root.optString("packName")
            .ifBlank { root.optString("name", "Imported Theme Pack") }
            .take(50)
        val author = root.optString("author", "External Creator").take(40)

        val themeJsonList = mutableListOf<JSONObject>()
        val themesArray = root.optJSONArray("themes")
        if (themesArray != null) {
            for (i in 0 until themesArray.length()) {
                themesArray.optJSONObject(i)?.let { themeJsonList.add(it) }
            }
        } else {
            themeJsonList.add(root)
        }
        require(themeJsonList.isNotEmpty()) { "No themes found inside this pack." }

        val parsedThemes = themeJsonList.mapIndexed { idx, obj ->
            val rawSeed = obj.optString("seedHex")
                .ifBlank { obj.optString("primary", "#2EB8FF") }
            val seedColor = parseHexColorOrNull(rawSeed) ?: Color(0xFF2EB8FF)
            val secondary = obj.optString("secondaryHex").takeIf { parseHexColorOrNull(it) != null }
            val tertiary = obj.optString("tertiaryHex").takeIf { parseHexColorOrNull(it) != null }
            val themeName = obj.optString("name", "$packName ${idx + 1}").take(48)

            ThemeConfig(
                id = "pack_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                name = themeName,
                folder = obj.optString("folder", "Imported Packs").take(32).ifBlank { "Imported Packs" },
                seedHex = seedColor.toHexString(),
                secondaryHex = secondary,
                tertiaryHex = tertiary,
                harmonyMode = HarmonyMode.fromName(obj.optString("harmonyMode")),
                darkModeOption = DarkModeOption.fromName(obj.optString("darkModeOption")),
                amoledBlack = obj.optBoolean("amoledBlack", false),
                contrastLevel = obj.optDouble("contrastLevel", 0.55).toFloat().coerceIn(0f, 1f),
                fontPairingId = obj.optString("fontPairingId", "OUTFIT_PURE"),
                fontScale = obj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.88f, 1.15f),
                iconPackStyle = IconPackStyle.fromName(obj.optString("iconPackStyle")),
                iconShape = IconShapeOption.fromName(obj.optString("iconShape")),
                osDesignStyle = OsDesignStyle.fromName(obj.optString("osDesignStyle")),
                liquidGlassEnabled = obj.optBoolean("liquidGlassEnabled", true),
                wallpaperId = obj.optString("wallpaperId", "wall_aurora"),
                customWallpaperUri = null,
                proceduralStyle = obj.optString("proceduralStyle").takeIf { it.isNotBlank() }?.let { raw ->
                    ProceduralWallpaperStyle.entries.firstOrNull { it.name == raw }
                },
                wallpaperEffect = WallpaperEffect.fromName(obj.optString("wallpaperEffect")),
                effectIntensity = obj.optDouble("effectIntensity", 0.65).toFloat().coerceIn(0f, 1f),
                effectSpeed = obj.optDouble("effectSpeed", 0.60).toFloat().coerceIn(0.1f, 1.5f),
                wallpaperDim = obj.optDouble("wallpaperDim", 0.12).toFloat().coerceIn(0f, 0.7f),
                fingerprintAnimId = obj.optString("fingerprintAnimId", "fp_001"),
                fingerprintSoundEnabled = obj.optBoolean("fingerprintSoundEnabled", true),
            )
        }

        ExternalThemePack(
            packId = "ext_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            packName = packName,
            author = author,
            themes = parsedThemes,
        )
    }
}
