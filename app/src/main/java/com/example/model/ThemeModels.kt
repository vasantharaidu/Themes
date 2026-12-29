package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DarkModeOption(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): DarkModeOption =
            entries.firstOrNull { it.name == raw } ?: DARK
    }
}

enum class HarmonyMode(val label: String, val description: String) {
    TONAL_SPOT("Tonal Spot", "Balanced Material You harmony centered on your accent"),
    VIBRANT("Vibrant", "Higher chroma energy with crisp complementary contrast"),
    ANALOGOUS("Analogous", "Neighboring hues for calm, seamless gradients"),
    TRIADIC("Triadic", "Three evenly spaced hues for bold expressive accents"),
    MONOCHROME("Monochrome", "Editorial grayscale with subtle tinted surfaces"),
    EXPRESSIVE("Expressive", "Distinctive warm-cool pairing for standout widgets");

    companion object {
        fun fromName(raw: String?): HarmonyMode =
            entries.firstOrNull { it.name == raw } ?: TONAL_SPOT
    }
}

enum class IconPackStyle(val label: String, val description: String) {
    TINTED_GLASS("Tinted Glass", "Translucent themed backing with crisp centered glyph"),
    MONOCHROME("Monochrome", "Android 13+ style unified minimal glyph icons"),
    DUO_TONE("Duo-Tone", "Layered primary & secondary accent geometry"),
    OUTLINED_WIRE("Wireframe", "Fine hairline border matching your active font stroke"),
    VIVID_GLYPH("Vivid Solid", "High-contrast solid accent badges for OLED clarity");

    companion object {
        fun fromName(raw: String?): IconPackStyle =
            entries.firstOrNull { it.name == raw } ?: TINTED_GLASS
    }
}

enum class IconShapeOption(val label: String, val cornerFraction: Float) {
    SQUIRCLE("Squircle", 0.30f),
    ROUNDED_SQUARE("Rounded", 0.22f),
    CIRCLE("Circle", 0.50f),
    PEBBLE("Teardrop", 0.42f);

    companion object {
        fun fromName(raw: String?): IconShapeOption =
            entries.firstOrNull { it.name == raw } ?: SQUIRCLE
    }
}

enum class ExportFormat(val label: String, val extension: String) {
    COMPOSE("Compose Kotlin", "kt"),
    ANDROID_XML("Android XML", "xml"),
    JSON_TOKENS("JSON Tokens", "json"),
    CSS_VARS("CSS Variables", "css"),
}

enum class WallpaperTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock"),
}

enum class ProceduralWallpaperStyle(val label: String) {
    SILK_MESH("Silk Mesh"),
    SOLAR_ARCH("Geometric Arch"),
    PRISM_WAVE("OLED Wave"),
    DUOTONE_ORB("Soft Orb"),
}

data class ThemeConfig(
    val id: String = "preset_terracotta",
    val name: String = "Terracotta Dawn",
    val seedHex: String = "#D96B43",
    val secondaryHex: String? = "#8E6F52",
    val tertiaryHex: String? = "#4C7D7A",
    val harmonyMode: HarmonyMode = HarmonyMode.TONAL_SPOT,
    val darkModeOption: DarkModeOption = DarkModeOption.DARK,
    val amoledBlack: Boolean = false,
    val contrastLevel: Float = 0.5f,
    val fontPairingId: String = "SYNE_JAKARTA",
    val fontScale: Float = 1.0f,
    val iconPackStyle: IconPackStyle = IconPackStyle.TINTED_GLASS,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val wallpaperId: String = "wall_terracotta",
    val customWallpaperUri: String? = null,
    val proceduralStyle: ProceduralWallpaperStyle? = null,
)

/**
 * Firestore document model stored at /users/{userId}/themes/{themeId}.
 * Avoids `is`-prefixed Boolean fields and never writes `id` into document maps.
 */
@Keep
@IgnoreExtraProperties
data class SavedThemeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val seedHex: String = "#D96B43",
    val secondaryHex: String? = null,
    val tertiaryHex: String? = null,
    val harmonyMode: String = HarmonyMode.TONAL_SPOT.name,
    val darkModeOption: String = DarkModeOption.DARK.name,
    val amoledBlack: Boolean = false,
    val contrastLevel: Double = 0.5,
    val fontPairingId: String = "SYNE_JAKARTA",
    val fontScale: Double = 1.0,
    val iconPackStyle: String = IconPackStyle.TINTED_GLASS.name,
    val iconShape: String = IconShapeOption.SQUIRCLE.name,
    val wallpaperId: String = "wall_terracotta",
    val proceduralStyle: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toThemeConfig(): ThemeConfig = ThemeConfig(
        id = id.ifBlank { "theme_${name.hashCode()}" },
        name = name.ifBlank { "Custom Theme" },
        seedHex = seedHex,
        secondaryHex = secondaryHex,
        tertiaryHex = tertiaryHex,
        harmonyMode = HarmonyMode.fromName(harmonyMode),
        darkModeOption = DarkModeOption.fromName(darkModeOption),
        amoledBlack = amoledBlack,
        contrastLevel = contrastLevel.toFloat().coerceIn(0f, 1f),
        fontPairingId = fontPairingId,
        fontScale = fontScale.toFloat().coerceIn(0.88f, 1.15f),
        iconPackStyle = IconPackStyle.fromName(iconPackStyle),
        iconShape = IconShapeOption.fromName(iconShape),
        wallpaperId = wallpaperId,
        proceduralStyle = proceduralStyle?.let { raw ->
            ProceduralWallpaperStyle.entries.firstOrNull { it.name == raw }
        },
    )
}

/**
 * Firestore document model stored at /users/{userId}/preferences/settings.
 */
@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    val userId: String = "",
    val activeThemeId: String = "preset_terracotta",
    val preferredDarkMode: String = DarkModeOption.DARK.name,
    val amoledEnabled: Boolean = false,
    val preferredDeviceBrand: String = "pixel",
    val fontScale: Double = 1.0,
    val autoExtractOnPick: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CuratedPalette(
    val id: String,
    val name: String,
    val tag: String,
    val seedHex: String,
    val secondaryHex: String,
    val tertiaryHex: String,
    val fontPairingId: String,
    val wallpaperId: String,
    val iconPackStyle: IconPackStyle,
    val harmonyMode: HarmonyMode = HarmonyMode.TONAL_SPOT,
    val suggestedDark: Boolean = true,
)

data class WallpaperAsset(
    val id: String,
    val title: String,
    val mood: String,
    @DrawableRes val resId: Int,
    val fallbackSeedHex: String,
    val fallbackSecondaryHex: String,
    val fallbackTertiaryHex: String,
)

data class DeviceGuide(
    val id: String,
    val brand: String,
    val uiSkin: String,
    val dynamicColorSupport: String,
    val iconFontSteps: List<String>,
    val tips: String,
)
