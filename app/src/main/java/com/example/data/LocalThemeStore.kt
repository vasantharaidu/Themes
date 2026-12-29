package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DarkModeOption
import com.example.model.HarmonyMode
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.ProceduralWallpaperStyle
import com.example.model.ThemeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.vasanthDataStore: DataStore<Preferences> by preferencesDataStore(name = "vasanth_themes_prefs")

data class LocalPersistedState(
    val activeTheme: ThemeConfig,
    val savedThemes: List<ThemeConfig>,
    val preferredDeviceBrand: String,
    val autoExtractOnPick: Boolean,
)

class LocalThemeStore(private val context: Context) {

    private object Keys {
        val ACTIVE_THEME_JSON = stringPreferencesKey("active_theme_json")
        val SAVED_THEMES_JSON = stringPreferencesKey("saved_themes_json")
        val DEVICE_BRAND = stringPreferencesKey("preferred_device_brand")
        val AUTO_EXTRACT = booleanPreferencesKey("auto_extract_on_pick")
        val DARK_MODE = stringPreferencesKey("dark_mode_option")
        val AMOLED = booleanPreferencesKey("amoled_black")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }

    val stateFlow: Flow<LocalPersistedState> = context.vasanthDataStore.data.map { prefs ->
        val activeJson = prefs[Keys.ACTIVE_THEME_JSON]
        val active = activeJson?.let { decodeTheme(it) } ?: ThemeConfig()
        val savedJson = prefs[Keys.SAVED_THEMES_JSON]
        val saved = savedJson?.let { decodeThemeList(it) } ?: emptyList()

        LocalPersistedState(
            activeTheme = active.copy(
                darkModeOption = DarkModeOption.fromName(prefs[Keys.DARK_MODE] ?: active.darkModeOption.name),
                amoledBlack = prefs[Keys.AMOLED] ?: active.amoledBlack,
                fontScale = prefs[Keys.FONT_SCALE] ?: active.fontScale,
            ),
            savedThemes = saved,
            preferredDeviceBrand = prefs[Keys.DEVICE_BRAND] ?: "pixel",
            autoExtractOnPick = prefs[Keys.AUTO_EXTRACT] ?: true,
        )
    }

    suspend fun saveActiveTheme(theme: ThemeConfig) {
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_THEME_JSON] = encodeTheme(theme).toString()
            prefs[Keys.DARK_MODE] = theme.darkModeOption.name
            prefs[Keys.AMOLED] = theme.amoledBlack
            prefs[Keys.FONT_SCALE] = theme.fontScale
        }
    }

    suspend fun saveThemesList(themes: List<ThemeConfig>) {
        val array = JSONArray()
        themes.forEach { array.put(encodeTheme(it)) }
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.SAVED_THEMES_JSON] = array.toString()
        }
    }

    suspend fun savePreferences(deviceBrand: String, autoExtract: Boolean) {
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.DEVICE_BRAND] = deviceBrand
            prefs[Keys.AUTO_EXTRACT] = autoExtract
        }
    }

    private fun encodeTheme(t: ThemeConfig): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("seedHex", t.seedHex)
        if (t.secondaryHex != null) put("secondaryHex", t.secondaryHex)
        if (t.tertiaryHex != null) put("tertiaryHex", t.tertiaryHex)
        put("harmonyMode", t.harmonyMode.name)
        put("darkModeOption", t.darkModeOption.name)
        put("amoledBlack", t.amoledBlack)
        put("contrastLevel", t.contrastLevel.toDouble())
        put("fontPairingId", t.fontPairingId)
        put("fontScale", t.fontScale.toDouble())
        put("iconPackStyle", t.iconPackStyle.name)
        put("iconShape", t.iconShape.name)
        put("wallpaperId", t.wallpaperId)
        if (t.customWallpaperUri != null) put("customWallpaperUri", t.customWallpaperUri)
        if (t.proceduralStyle != null) put("proceduralStyle", t.proceduralStyle.name)
    }

    private fun decodeTheme(raw: String): ThemeConfig? = runCatching {
        val o = JSONObject(raw)
        ThemeConfig(
            id = o.optString("id", "preset_terracotta"),
            name = o.optString("name", "Custom Theme"),
            seedHex = o.optString("seedHex", "#D96B43"),
            secondaryHex = o.optString("secondaryHex").takeIf { it.isNotBlank() },
            tertiaryHex = o.optString("tertiaryHex").takeIf { it.isNotBlank() },
            harmonyMode = HarmonyMode.fromName(o.optString("harmonyMode")),
            darkModeOption = DarkModeOption.fromName(o.optString("darkModeOption")),
            amoledBlack = o.optBoolean("amoledBlack", false),
            contrastLevel = o.optDouble("contrastLevel", 0.5).toFloat().coerceIn(0f, 1f),
            fontPairingId = o.optString("fontPairingId", "SYNE_JAKARTA"),
            fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.88f, 1.15f),
            iconPackStyle = IconPackStyle.fromName(o.optString("iconPackStyle")),
            iconShape = IconShapeOption.fromName(o.optString("iconShape")),
            wallpaperId = o.optString("wallpaperId", "wall_terracotta"),
            customWallpaperUri = o.optString("customWallpaperUri").takeIf { it.isNotBlank() },
            proceduralStyle = o.optString("proceduralStyle").takeIf { it.isNotBlank() }?.let { rawStyle ->
                ProceduralWallpaperStyle.entries.firstOrNull { it.name == rawStyle }
            },
        )
    }.getOrNull()

    private fun decodeThemeList(raw: String): List<ThemeConfig> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { idx ->
            decodeTheme(array.getJSONObject(idx).toString())
        }
    }.getOrDefault(emptyList())
}
