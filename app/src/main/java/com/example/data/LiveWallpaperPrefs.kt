package com.example.data

import android.content.Context
import com.example.model.DarkModeOption
import com.example.model.HarmonyMode
import com.example.model.ProceduralWallpaperStyle
import com.example.model.ThemeConfig
import com.example.model.WallpaperEffect

data class LiveWallpaperConfig(
    val seedHex: String = "#2EB8FF",
    val secondaryHex: String? = "#6C7DF7",
    val tertiaryHex: String? = "#22D3B6",
    val harmonyMode: HarmonyMode = HarmonyMode.VIBRANT,
    val isDark: Boolean = true,
    val amoledBlack: Boolean = false,
    val wallpaperId: String = "wall_aurora",
    val customWallpaperUri: String? = null,
    val proceduralStyle: ProceduralWallpaperStyle? = null,
    val effect: WallpaperEffect = WallpaperEffect.LIQUID_GLASS_CAUSTICS,
    val effectIntensity: Float = 0.65f,
    val effectSpeed: Float = 0.60f,
    val wallpaperDim: Float = 0.12f,
    val fingerprintAnimId: String = "fp_001",
    val showFingerprintOnWallpaper: Boolean = false,
    val fingerprintYFraction: Float = 0.84f,
    val updatedTimestamp: Long = 0L,
)

/**
 * Fast SharedPreferences bridge read by VasanthLiveWallpaperService and updated by the ViewModel.
 */
object LiveWallpaperPrefs {
    private const val PREF_NAME = "vasanth_live_wallpaper_prefs"

    fun saveFromTheme(
        context: Context,
        theme: ThemeConfig,
        showFingerprintOnWallpaper: Boolean? = null,
        fingerprintYFraction: Float? = null,
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("seedHex", theme.seedHex)
            putString("secondaryHex", theme.secondaryHex)
            putString("tertiaryHex", theme.tertiaryHex)
            putString("harmonyMode", theme.harmonyMode.name)
            putBoolean("isDark", theme.darkModeOption != DarkModeOption.LIGHT)
            putBoolean("amoledBlack", theme.amoledBlack)
            putString("wallpaperId", theme.wallpaperId)
            putString("customWallpaperUri", theme.customWallpaperUri)
            putString("proceduralStyle", theme.proceduralStyle?.name)
            putString("effect", theme.wallpaperEffect.name)
            putFloat("effectIntensity", theme.effectIntensity)
            putFloat("effectSpeed", theme.effectSpeed)
            putFloat("wallpaperDim", theme.wallpaperDim)
            putString("fingerprintAnimId", theme.fingerprintAnimId)
            if (showFingerprintOnWallpaper != null) {
                putBoolean("showFingerprintOnWallpaper", showFingerprintOnWallpaper)
            }
            if (fingerprintYFraction != null) {
                putFloat("fingerprintYFraction", fingerprintYFraction.coerceIn(0.68f, 0.92f))
            }
            putLong("updatedAt", System.currentTimeMillis())
        }.apply()
    }

    fun saveFingerprintOverlay(
        context: Context,
        enabled: Boolean,
        yFraction: Float,
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("showFingerprintOnWallpaper", enabled)
            .putFloat("fingerprintYFraction", yFraction.coerceIn(0.68f, 0.92f))
            .putLong("updatedAt", System.currentTimeMillis())
            .apply()
    }

    fun load(context: Context): LiveWallpaperConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return LiveWallpaperConfig(
            seedHex = prefs.getString("seedHex", "#2EB8FF") ?: "#2EB8FF",
            secondaryHex = prefs.getString("secondaryHex", "#6C7DF7"),
            tertiaryHex = prefs.getString("tertiaryHex", "#22D3B6"),
            harmonyMode = HarmonyMode.fromName(prefs.getString("harmonyMode", null)),
            isDark = prefs.getBoolean("isDark", true),
            amoledBlack = prefs.getBoolean("amoledBlack", false),
            wallpaperId = prefs.getString("wallpaperId", "wall_aurora") ?: "wall_aurora",
            customWallpaperUri = prefs.getString("customWallpaperUri", null),
            proceduralStyle = prefs.getString("proceduralStyle", null)?.let { raw ->
                ProceduralWallpaperStyle.entries.firstOrNull { it.name == raw }
            },
            effect = WallpaperEffect.fromName(prefs.getString("effect", null)),
            effectIntensity = prefs.getFloat("effectIntensity", 0.65f).coerceIn(0f, 1f),
            effectSpeed = prefs.getFloat("effectSpeed", 0.60f).coerceIn(0.1f, 1.5f),
            wallpaperDim = prefs.getFloat("wallpaperDim", 0.12f).coerceIn(0f, 0.7f),
            fingerprintAnimId = prefs.getString("fingerprintAnimId", "fp_001") ?: "fp_001",
            showFingerprintOnWallpaper = prefs.getBoolean("showFingerprintOnWallpaper", false),
            fingerprintYFraction = prefs.getFloat("fingerprintYFraction", 0.84f).coerceIn(0.68f, 0.92f),
            updatedTimestamp = prefs.getLong("updatedAt", 0L),
        )
    }
}
