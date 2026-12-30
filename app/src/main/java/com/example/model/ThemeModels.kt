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
    LIQUID_GLASS("Liquid Glass", "Realme-style glossy translucent glass with specular rim"),
    TINTED_GLASS("Tinted Glass", "Translucent themed backing with crisp centered glyph"),
    MONOCHROME("Monochrome", "Android 13+ style unified minimal glyph icons"),
    DUO_TONE("Duo-Tone", "Layered primary & secondary accent geometry"),
    OUTLINED_WIRE("Wireframe", "Fine hairline border matching your active font stroke"),
    VIVID_GLYPH("Vivid Solid", "High-contrast solid accent badges for OLED clarity");

    companion object {
        fun fromName(raw: String?): IconPackStyle =
            entries.firstOrNull { it.name == raw } ?: LIQUID_GLASS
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

enum class OsDesignStyle(
    val label: String,
    val badge: String,
    val description: String,
    val liquidGlass: Boolean,
    val iconStyle: IconPackStyle,
    val iconShape: IconShapeOption,
    val fontPairingId: String,
    val suggestedSeedHex: String,
    val suggestedEffect: WallpaperEffect,
) {
    REALME_LIQUID_GLASS(
        label = "Realme Liquid Glass",
        badge = "ColorOS / Realme UI",
        description = "Specular glass refraction, fluid caustics & glossy translucent icons",
        liquidGlass = true,
        iconStyle = IconPackStyle.LIQUID_GLASS,
        iconShape = IconShapeOption.SQUIRCLE,
        fontPairingId = "OUTFIT_PURE",
        suggestedSeedHex = "#2EB8FF",
        suggestedEffect = WallpaperEffect.LIQUID_GLASS_CAUSTICS,
    ),
    PIXEL_MATERIAL_YOU(
        label = "Pixel Material You",
        badge = "Stock Android",
        description = "Dynamic pastel tonal surfaces & adaptive pill geometry",
        liquidGlass = false,
        iconStyle = IconPackStyle.MONOCHROME,
        iconShape = IconShapeOption.CIRCLE,
        fontPairingId = "SYNE_JAKARTA",
        suggestedSeedHex = "#D96B43",
        suggestedEffect = WallpaperEffect.AURORA_GLOW,
    ),
    HYPEROS_DEPTH(
        label = "HyperOS Magazine",
        badge = "Xiaomi HyperOS",
        description = "Editorial lock-screen typography with layered bokeh depth",
        liquidGlass = true,
        iconStyle = IconPackStyle.TINTED_GLASS,
        iconShape = IconShapeOption.ROUNDED_SQUARE,
        fontPairingId = "PLAYFAIR_JAKARTA",
        suggestedSeedHex = "#5D5FEF",
        suggestedEffect = WallpaperEffect.BOKEH_LIGHTS,
    ),
    ONEUI_FROST(
        label = "One UI Vivid Frost",
        badge = "Samsung One UI",
        description = "Rich squircle iconography, bold high-contrast tiles & frosted blur",
        liquidGlass = true,
        iconStyle = IconPackStyle.VIVID_GLYPH,
        iconShape = IconShapeOption.SQUIRCLE,
        fontPairingId = "SPACE_OUTFIT",
        suggestedSeedHex = "#1EC8A5",
        suggestedEffect = WallpaperEffect.STARDUST_PARALLAX,
    ),
    NOTHING_GLYPH(
        label = "Nothing Dot Matrix",
        badge = "Nothing OS",
        description = "OLED monochrome precision, wireframe glyphs & technical mono font",
        liquidGlass = false,
        iconStyle = IconPackStyle.OUTLINED_WIRE,
        iconShape = IconShapeOption.CIRCLE,
        fontPairingId = "MONO_SPACE",
        suggestedSeedHex = "#D94343",
        suggestedEffect = WallpaperEffect.MATRIX_DOTS,
    ),
    MOTOROLA_HELLO_UI(
        label = "Motorola Hello UI",
        badge = "Moto Hello UI · MyUX",
        description = "Edge-lit cobalt glow, clean Moto pill widgets & rounded pebble icons",
        liquidGlass = true,
        iconStyle = IconPackStyle.DUO_TONE,
        iconShape = IconShapeOption.PEBBLE,
        fontPairingId = "SPACE_OUTFIT",
        suggestedSeedHex = "#0077FF",
        suggestedEffect = WallpaperEffect.AURORA_GLOW,
    ),
    NOKIA_PURE_NORDIC(
        label = "Nokia Pure Nordic",
        badge = "Nokia Pure · Heritage",
        description = "Signature Nordic cyan, clean crisp tiles & distraction-free pure font",
        liquidGlass = false,
        iconStyle = IconPackStyle.VIVID_GLYPH,
        iconShape = IconShapeOption.ROUNDED_SQUARE,
        fontPairingId = "SYSTEM_DEFAULT",
        suggestedSeedHex = "#0091EA",
        suggestedEffect = WallpaperEffect.STARDUST_PARALLAX,
    );

    companion object {
        fun fromName(raw: String?): OsDesignStyle =
            entries.firstOrNull { it.name == raw } ?: REALME_LIQUID_GLASS
    }
}

enum class WallpaperEffect(val label: String, val subtitle: String) {
    NONE("Clean Original", "No overlay effect"),
    LIQUID_GLASS_CAUSTICS("Liquid Glass", "Realme-style shimmering glass light waves"),
    AURORA_GLOW("Aurora Silk", "Drifting atmospheric gradient ribbons"),
    STARDUST_PARALLAX("Stardust Particles", "Floating luminous cosmic motes"),
    BOKEH_LIGHTS("Cinema Bokeh", "Soft out-of-focus drifting light orbs"),
    RAIN_GLASS("Rain on Glass", "Glistening rain droplets & vertical streaks"),
    MATRIX_DOTS("Dot Matrix", "Pulsing minimal geometric grid"),
    RETRO_SCANLINES("Prism Shimmer", "Subtle diagonal prism & holographic glow");

    companion object {
        fun fromName(raw: String?): WallpaperEffect =
            entries.firstOrNull { it.name == raw } ?: LIQUID_GLASS_CAUSTICS
    }
}

enum class ExportFormat(val label: String, val extension: String) {
    COMPOSE("Compose Kotlin", "kt"),
    ANDROID_XML("Android XML", "xml"),
    JSON_TOKENS("JSON Theme Pack", "json"),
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

object ThemeFolders {
    val defaultFolders = listOf(
        "Nature",
        "Movies",
        "Sci-Fi",
        "Liquid Glass",
        "Minimal",
        "Anime & Art",
        "AMOLED",
    )
}

data class ThemeConfig(
    val id: String = "preset_liquid_glass",
    val name: String = "Liquid Prism",
    val folder: String = "Liquid Glass",
    val seedHex: String = "#2EB8FF",
    val secondaryHex: String? = "#6C7DF7",
    val tertiaryHex: String? = "#22D3B6",
    val harmonyMode: HarmonyMode = HarmonyMode.VIBRANT,
    val darkModeOption: DarkModeOption = DarkModeOption.DARK,
    val amoledBlack: Boolean = false,
    val contrastLevel: Float = 0.55f,
    val fontPairingId: String = "OUTFIT_PURE",
    val fontScale: Float = 1.0f,
    val iconPackStyle: IconPackStyle = IconPackStyle.LIQUID_GLASS,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val osDesignStyle: OsDesignStyle = OsDesignStyle.REALME_LIQUID_GLASS,
    val liquidGlassEnabled: Boolean = true,
    val wallpaperId: String = "wall_aurora",
    // Device-only photo URI — NEVER uploaded or stored in Firebase Firestore
    val customWallpaperUri: String? = null,
    val proceduralStyle: ProceduralWallpaperStyle? = null,
    val wallpaperEffect: WallpaperEffect = WallpaperEffect.LIQUID_GLASS_CAUSTICS,
    val effectIntensity: Float = 0.65f,
    val effectSpeed: Float = 0.60f,
    val wallpaperDim: Float = 0.12f,
    val fingerprintAnimId: String = "fp_001",
    val fingerprintSoundEnabled: Boolean = true,
)

/**
 * Firestore document model stored at /users/{userId}/themes/{themeId}.
 * Local user photos (customWallpaperUri) are intentionally excluded so photos are NEVER stored in the DB.
 */
@Keep
@IgnoreExtraProperties
data class SavedThemeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val folder: String = "Nature",
    val seedHex: String = "#2EB8FF",
    val secondaryHex: String? = null,
    val tertiaryHex: String? = null,
    val harmonyMode: String = HarmonyMode.TONAL_SPOT.name,
    val darkModeOption: String = DarkModeOption.DARK.name,
    val amoledBlack: Boolean = false,
    val contrastLevel: Double = 0.5,
    val fontPairingId: String = "SYNE_JAKARTA",
    val fontScale: Double = 1.0,
    val iconPackStyle: String = IconPackStyle.LIQUID_GLASS.name,
    val iconShape: String = IconShapeOption.SQUIRCLE.name,
    val osDesignStyle: String = OsDesignStyle.REALME_LIQUID_GLASS.name,
    val liquidGlassEnabled: Boolean = true,
    val wallpaperId: String = "wall_aurora",
    val proceduralStyle: String? = null,
    val wallpaperEffect: String = WallpaperEffect.LIQUID_GLASS_CAUSTICS.name,
    val effectIntensity: Double = 0.65,
    val effectSpeed: Double = 0.6,
    val wallpaperDim: Double = 0.12,
    val fingerprintAnimId: String = "fp_001",
    val fingerprintSoundEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toThemeConfig(): ThemeConfig = ThemeConfig(
        id = id.ifBlank { "theme_${name.hashCode()}" },
        name = name.ifBlank { "Custom Theme" },
        folder = folder.ifBlank { "Nature" },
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
        osDesignStyle = OsDesignStyle.fromName(osDesignStyle),
        liquidGlassEnabled = liquidGlassEnabled,
        wallpaperId = wallpaperId,
        customWallpaperUri = null,
        proceduralStyle = proceduralStyle?.let { raw ->
            ProceduralWallpaperStyle.entries.firstOrNull { it.name == raw }
        },
        wallpaperEffect = WallpaperEffect.fromName(wallpaperEffect),
        effectIntensity = effectIntensity.toFloat().coerceIn(0f, 1f),
        effectSpeed = effectSpeed.toFloat().coerceIn(0.1f, 1.5f),
        wallpaperDim = wallpaperDim.toFloat().coerceIn(0f, 0.7f),
        fingerprintAnimId = fingerprintAnimId.ifBlank { "fp_001" },
        fingerprintSoundEnabled = fingerprintSoundEnabled,
    )
}

/**
 * Firestore document model stored at /users/{userId}/preferences/settings.
 */
@Keep
@IgnoreExtraProperties
data class UserPreferencesDoc(
    val userId: String = "",
    val activeThemeId: String = "preset_liquid_glass",
    val preferredDarkMode: String = DarkModeOption.DARK.name,
    val amoledEnabled: Boolean = false,
    val preferredDeviceBrand: String = "pixel",
    val fontScale: Double = 1.0,
    val autoExtractOnPick: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ExternalThemePack(
    val packId: String,
    val packName: String,
    val author: String,
    val themes: List<ThemeConfig>,
)

data class CuratedPalette(
    val id: String,
    val name: String,
    val tag: String,
    val folder: String,
    val seedHex: String,
    val secondaryHex: String,
    val tertiaryHex: String,
    val fontPairingId: String,
    val wallpaperId: String,
    val iconPackStyle: IconPackStyle,
    val harmonyMode: HarmonyMode = HarmonyMode.TONAL_SPOT,
    val wallpaperEffect: WallpaperEffect = WallpaperEffect.AURORA_GLOW,
    val liquidGlass: Boolean = false,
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

enum class UpdateChannelMode(val label: String, val subtitle: String) {
    FLEXIBLE("Flexible", "Download updates in the background while keeping your studio open"),
    IMMEDIATE("Immediate", "Full-screen priority install as soon as a release is published");

    companion object {
        fun fromName(raw: String?): UpdateChannelMode =
            entries.firstOrNull { it.name == raw } ?: FLEXIBLE
    }
}

enum class UpdateAnimationStyle(val label: String, val subtitle: String) {
    LIQUID_PULSE("Liquid Pulse", "Realme-style rising liquid glass wave & specular glow"),
    ORBITAL_SYNC("Orbital Sync", "Dual rotating plasma rings with orbiting starlight"),
    QUANTUM_WAVE("Quantum Wave", "Harmonic multi-band energy wave progress"),
    NORDIC_MINIMAL("Nordic Minimal", "Crisp Nokia/Moto geometric arc & burst checkmark");

    companion object {
        fun fromName(raw: String?): UpdateAnimationStyle =
            entries.firstOrNull { it.name == raw } ?: LIQUID_PULSE
    }
}

data class AppUpdatePrefs(
    val updateChannel: UpdateChannelMode = UpdateChannelMode.FLEXIBLE,
    val animationStyle: UpdateAnimationStyle = UpdateAnimationStyle.LIQUID_PULSE,
    val autoCheckOnLaunch: Boolean = true,
    val wifiOnlyDownload: Boolean = true,
    val autoRefreshCatalog: Boolean = true,
    val lastCheckedAtMillis: Long = 0L,
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data class Checking(val message: String = "Checking Google Play & Theme Studio...") : UpdateCheckState
    data class Downloading(val progress: Float, val message: String) : UpdateCheckState
    data class UpdateAvailable(val availableVersionCode: Int, val message: String) : UpdateCheckState
    data class DownloadedReady(val message: String) : UpdateCheckState
    data class UpToDate(val versionLabel: String, val note: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}
