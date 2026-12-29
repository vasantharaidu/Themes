package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Default studio brand seed (Terracotta Dawn)
val StudioSeedTerracotta = Color(0xFFD96B43)
val StudioSeedAurora = Color(0xFF1CC8A0)
val StudioSeedBotanical = Color(0xFF4F7A5B)
val StudioSeedSolar = Color(0xFF536DFE)

val DarkObsidian = Color(0xFF0E1218)
val PureAmoledBlack = Color(0xFF000000)
val WarmPaper = Color(0xFFFAF6F1)

/** Formats a Compose Color to uppercase #RRGGBB hex string. */
fun Color.toHexString(): String {
    val argb = this.toArgb() and 0x00FFFFFF
    return String.format("#%06X", argb)
}

/** Parses #RRGGBB or RRGGBB safely, returning null if malformed. */
fun parseHexColorOrNull(input: String): Color? {
    val cleaned = input.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val value = cleaned.toLongOrNull(16) ?: return null
    return Color((0xFF000000L or value).toInt())
}

/** Parses hex with a fallback default color. */
fun parseHexColor(input: String, fallback: Color = StudioSeedTerracotta): Color {
    return parseHexColorOrNull(input) ?: fallback
}

/** Computes WCAG 2.1 contrast ratio between two colors (1.0 to 21.0). */
fun contrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/** Picks an accessible black or white foreground color for a background swatch. */
fun accessibleOnColor(background: Color): Color {
    val whiteContrast = contrastRatio(Color.White, background)
    val darkContrast = contrastRatio(Color(0xFF111318), background)
    return if (whiteContrast >= darkContrast) Color.White else Color(0xFF111318)
}

/** Converts RGB color to HSL array [hue (0..360), saturation (0..1), lightness (0..1)]. */
fun Color.toHsl(): FloatArray {
    val r = red
    val g = green
    val b = blue
    val cMax = max(r, max(g, b))
    val cMin = min(r, min(g, b))
    val delta = cMax - cMin

    val l = (cMax + cMin) / 2f
    val s = if (delta == 0f) {
        0f
    } else {
        delta / (1f - abs(2f * l - 1f))
    }

    val h = when {
        delta == 0f -> 0f
        cMax == r -> 60f * (((g - b) / delta) % 6f)
        cMax == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    return floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

/** Creates a Compose Color from HSL values. */
fun colorFromHsl(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)

    val c = (1f - abs(2f * l - 1f)) * s
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f

    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}
