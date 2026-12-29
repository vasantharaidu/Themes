package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.engine.ColorEngine
import com.example.model.DarkModeOption
import com.example.model.HarmonyMode

val VasanthShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun VasanthThemesTheme(
    seedHex: String = "#D96B43",
    secondaryHex: String? = null,
    tertiaryHex: String? = null,
    harmonyMode: HarmonyMode = HarmonyMode.TONAL_SPOT,
    darkModeOption: DarkModeOption = DarkModeOption.DARK,
    amoledBlack: Boolean = false,
    contrastLevel: Float = 0.5f,
    fontPairing: FontPairingId = FontPairingId.SYNE_JAKARTA,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (darkModeOption) {
        DarkModeOption.SYSTEM -> systemDark
        DarkModeOption.DARK -> true
        DarkModeOption.LIGHT -> false
    }

    val colorScheme: ColorScheme = ColorEngine.generateColorScheme(
        seedColor = parseHexColor(seedHex, StudioSeedTerracotta),
        secondaryOverride = secondaryHex?.let { parseHexColorOrNull(it) },
        tertiaryOverride = tertiaryHex?.let { parseHexColorOrNull(it) },
        harmonyMode = harmonyMode,
        isDark = useDark,
        amoledBlack = amoledBlack,
        contrastLevel = contrastLevel,
    )

    val typography = buildTypography(fontPairing, fontScale)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = VasanthShapes,
        content = content,
    )
}
