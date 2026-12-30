package com.example.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R

val SyneFontFamily = FontFamily(
    Font(R.font.syne, FontWeight.Normal),
    Font(R.font.syne, FontWeight.Medium),
    Font(R.font.syne, FontWeight.SemiBold),
    Font(R.font.syne, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val PlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold),
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

val FrauncesFontFamily = FontFamily(
    Font(R.font.fraunces, FontWeight.Normal),
    Font(R.font.fraunces, FontWeight.Medium),
    Font(R.font.fraunces, FontWeight.SemiBold),
    Font(R.font.fraunces, FontWeight.Bold),
)

enum class FontPairingId(
    val title: String,
    val subtitle: String,
    val displayLabel: String,
    val bodyLabel: String,
    val displayFamily: FontFamily,
    val bodyFamily: FontFamily,
    val monoFamily: FontFamily = JetBrainsMonoFontFamily,
    val isSystemFont: Boolean = false,
) {
    SYSTEM_DEFAULT(
        title = "Device System",
        subtitle = "Uses your phone's active OEM / Android system font",
        displayLabel = "System Default",
        bodyLabel = "Device Font",
        displayFamily = FontFamily.Default,
        bodyFamily = FontFamily.Default,
        monoFamily = FontFamily.Monospace,
        isSystemFont = true,
    ),
    SYSTEM_SANS(
        title = "System Sans",
        subtitle = "Native Android Sans-Serif across headers & body",
        displayLabel = "Android Sans",
        bodyLabel = "Android Sans",
        displayFamily = FontFamily.SansSerif,
        bodyFamily = FontFamily.SansSerif,
        monoFamily = FontFamily.Monospace,
        isSystemFont = true,
    ),
    SYSTEM_SERIF(
        title = "System Serif",
        subtitle = "Native Android Serif headlines with clean Sans body",
        displayLabel = "Android Serif",
        bodyLabel = "Android Sans",
        displayFamily = FontFamily.Serif,
        bodyFamily = FontFamily.SansSerif,
        monoFamily = FontFamily.Monospace,
        isSystemFont = true,
    ),
    SYSTEM_MONO(
        title = "System Mono",
        subtitle = "Native Android Monospace typography",
        displayLabel = "Android Mono",
        bodyLabel = "Android Mono",
        displayFamily = FontFamily.Monospace,
        bodyFamily = FontFamily.Monospace,
        monoFamily = FontFamily.Monospace,
        isSystemFont = true,
    ),
    SYSTEM_CURSIVE(
        title = "System Script",
        subtitle = "Native Android Cursive display paired with System Sans",
        displayLabel = "Android Script",
        bodyLabel = "Android Sans",
        displayFamily = FontFamily.Cursive,
        bodyFamily = FontFamily.SansSerif,
        monoFamily = FontFamily.Monospace,
        isSystemFont = true,
    ),
    SYNE_JAKARTA(
        title = "Studio Grotesk",
        subtitle = "Bold geometric headlines paired with crisp humanist body text",
        displayLabel = "Syne",
        bodyLabel = "Plus Jakarta Sans",
        displayFamily = SyneFontFamily,
        bodyFamily = PlusJakartaSansFontFamily,
    ),
    FRAUNCES_OUTFIT(
        title = "Warm Editorial",
        subtitle = "Sculpted soft serif display with calm rounded sans readability",
        displayLabel = "Fraunces",
        bodyLabel = "Outfit",
        displayFamily = FrauncesFontFamily,
        bodyFamily = OutfitFontFamily,
    ),
    PLAYFAIR_JAKARTA(
        title = "Luxe Magazine",
        subtitle = "High-contrast serif elegance crafted for serene lock screens",
        displayLabel = "Playfair Display",
        bodyLabel = "Plus Jakarta Sans",
        displayFamily = PlayfairDisplayFontFamily,
        bodyFamily = PlusJakartaSansFontFamily,
    ),
    SPACE_OUTFIT(
        title = "Minimal Tech",
        subtitle = "Clean futuristic numerals and airy UI proportions",
        displayLabel = "Space Grotesk",
        bodyLabel = "Outfit",
        displayFamily = SpaceGroteskFontFamily,
        bodyFamily = OutfitFontFamily,
    ),
    MONO_SPACE(
        title = "Terminal Craft",
        subtitle = "Monospace precision with structured technical typography",
        displayLabel = "JetBrains Mono",
        bodyLabel = "Space Grotesk",
        displayFamily = JetBrainsMonoFontFamily,
        bodyFamily = SpaceGroteskFontFamily,
    ),
    OUTFIT_PURE(
        title = "Soft Modern",
        subtitle = "Approachable balanced sans across headers, clocks, and lists",
        displayLabel = "Outfit",
        bodyLabel = "Plus Jakarta Sans",
        displayFamily = OutfitFontFamily,
        bodyFamily = PlusJakartaSansFontFamily,
    );

    companion object {
        fun fromId(raw: String?): FontPairingId =
            entries.firstOrNull { it.name == raw } ?: SYNE_JAKARTA
    }
}
