package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppUpdatePrefs
import com.example.model.DarkModeOption
import com.example.model.HarmonyMode
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.OsDesignStyle
import com.example.model.ProceduralWallpaperStyle
import com.example.model.ThemeConfig
import com.example.model.ThemeFolders
import com.example.model.UpdateAnimationStyle
import com.example.model.UpdateChannelMode
import com.example.model.WallpaperEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.vasanthDataStore: DataStore<Preferences> by preferencesDataStore(name = "vasanth_themes_prefs")

data class LocalPersistedState(
    val activeTheme: ThemeConfig,
    val savedThemes: List<ThemeConfig>,
    val customFolders: List<String>,
    val localPhotoGallery: List<String>,
    val preferredDeviceBrand: String,
    val autoExtractOnPick: Boolean,
    val updatePrefs: AppUpdatePrefs = AppUpdatePrefs(),
    val showFingerprintOnWallpaper: Boolean = false,
    val fingerprintYFraction: Float = 0.84f,
)

class LocalThemeStore(private val context: Context) {

    private object Keys {
        val ACTIVE_THEME_JSON = stringPreferencesKey("active_theme_json")
        val SAVED_THEMES_JSON = stringPreferencesKey("saved_themes_json")
        val CUSTOM_FOLDERS_JSON = stringPreferencesKey("custom_folders_json")
        val LOCAL_PHOTOS_JSON = stringPreferencesKey("local_photos_json")
        val DEVICE_BRAND = stringPreferencesKey("preferred_device_brand")
        val AUTO_EXTRACT = booleanPreferencesKey("auto_extract_on_pick")
        val DARK_MODE = stringPreferencesKey("dark_mode_option")
        val AMOLED = booleanPreferencesKey("amoled_black")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val UPDATE_CHANNEL = stringPreferencesKey("update_channel_mode")
        val UPDATE_ANIM_STYLE = stringPreferencesKey("update_anim_style")
        val UPDATE_AUTO_CHECK = booleanPreferencesKey("update_auto_check")
        val UPDATE_WIFI_ONLY = booleanPreferencesKey("update_wifi_only")
        val UPDATE_AUTO_CATALOG = booleanPreferencesKey("update_auto_catalog")
        val UPDATE_LAST_CHECKED = longPreferencesKey("update_last_checked_ms")
        val FP_ON_WALLPAPER = booleanPreferencesKey("fp_on_wallpaper")
        val FP_Y_FRACTION = floatPreferencesKey("fp_y_fraction")
    }

    val stateFlow: Flow<LocalPersistedState> = context.vasanthDataStore.data.map { prefs ->
        val activeJson = prefs[Keys.ACTIVE_THEME_JSON]
        val active = activeJson?.let { decodeTheme(it) } ?: ThemeConfig()
        val savedJson = prefs[Keys.SAVED_THEMES_JSON]
        val saved = savedJson?.let { decodeThemeList(it) } ?: emptyList()
        val folders = prefs[Keys.CUSTOM_FOLDERS_JSON]?.let { decodeStringList(it) } ?: emptyList()
        val photos = prefs[Keys.LOCAL_PHOTOS_JSON]?.let { decodeStringList(it) } ?: emptyList()

        LocalPersistedState(
            activeTheme = active.copy(
                darkModeOption = DarkModeOption.fromName(prefs[Keys.DARK_MODE] ?: active.darkModeOption.name),
                amoledBlack = prefs[Keys.AMOLED] ?: active.amoledBlack,
                fontScale = prefs[Keys.FONT_SCALE] ?: active.fontScale,
            ),
            savedThemes = saved,
            customFolders = (ThemeFolders.defaultFolders + folders).distinct(),
            localPhotoGallery = photos,
            preferredDeviceBrand = prefs[Keys.DEVICE_BRAND] ?: "realme",
            autoExtractOnPick = prefs[Keys.AUTO_EXTRACT] ?: true,
            updatePrefs = AppUpdatePrefs(
                updateChannel = UpdateChannelMode.fromName(prefs[Keys.UPDATE_CHANNEL]),
                animationStyle = UpdateAnimationStyle.fromName(prefs[Keys.UPDATE_ANIM_STYLE]),
                autoCheckOnLaunch = prefs[Keys.UPDATE_AUTO_CHECK] ?: true,
                wifiOnlyDownload = prefs[Keys.UPDATE_WIFI_ONLY] ?: true,
                autoRefreshCatalog = prefs[Keys.UPDATE_AUTO_CATALOG] ?: true,
                lastCheckedAtMillis = prefs[Keys.UPDATE_LAST_CHECKED] ?: 0L,
            ),
            showFingerprintOnWallpaper = prefs[Keys.FP_ON_WALLPAPER] ?: false,
            fingerprintYFraction = (prefs[Keys.FP_Y_FRACTION] ?: 0.84f).coerceIn(0.68f, 0.92f),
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

    suspend fun saveCustomFolders(folders: List<String>) {
        val array = JSONArray()
        folders.distinct().forEach { array.put(it) }
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_FOLDERS_JSON] = array.toString()
        }
    }

    /** Device-only photo URIs — NEVER uploaded or stored in Firebase Firestore. */
    suspend fun saveLocalPhotos(uris: List<String>) {
        val array = JSONArray()
        uris.distinct().take(24).forEach { array.put(it) }
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.LOCAL_PHOTOS_JSON] = array.toString()
        }
    }

    suspend fun savePreferences(deviceBrand: String, autoExtract: Boolean) {
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.DEVICE_BRAND] = deviceBrand
            prefs[Keys.AUTO_EXTRACT] = autoExtract
        }
    }

    suspend fun saveUpdatePrefs(updatePrefs: AppUpdatePrefs) {
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.UPDATE_CHANNEL] = updatePrefs.updateChannel.name
            prefs[Keys.UPDATE_ANIM_STYLE] = updatePrefs.animationStyle.name
            prefs[Keys.UPDATE_AUTO_CHECK] = updatePrefs.autoCheckOnLaunch
            prefs[Keys.UPDATE_WIFI_ONLY] = updatePrefs.wifiOnlyDownload
            prefs[Keys.UPDATE_AUTO_CATALOG] = updatePrefs.autoRefreshCatalog
            prefs[Keys.UPDATE_LAST_CHECKED] = updatePrefs.lastCheckedAtMillis
        }
    }

    suspend fun saveFingerprintOverlay(enabled: Boolean, yFraction: Float) {
        context.vasanthDataStore.edit { prefs ->
            prefs[Keys.FP_ON_WALLPAPER] = enabled
            prefs[Keys.FP_Y_FRACTION] = yFraction.coerceIn(0.68f, 0.92f)
        }
    }

    private fun encodeTheme(t: ThemeConfig): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("folder", t.folder)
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
        put("osDesignStyle", t.osDesignStyle.name)
        put("liquidGlassEnabled", t.liquidGlassEnabled)
        put("wallpaperId", t.wallpaperId)
        if (t.customWallpaperUri != null) put("customWallpaperUri", t.customWallpaperUri)
        if (t.proceduralStyle != null) put("proceduralStyle", t.proceduralStyle.name)
        put("wallpaperEffect", t.wallpaperEffect.name)
        put("effectIntensity", t.effectIntensity.toDouble())
        put("effectSpeed", t.effectSpeed.toDouble())
        put("wallpaperDim", t.wallpaperDim.toDouble())
        put("fingerprintAnimId", t.fingerprintAnimId)
        put("fingerprintSoundEnabled", t.fingerprintSoundEnabled)
    }

    private fun decodeTheme(raw: String): ThemeConfig? = runCatching {
        val o = JSONObject(raw)
        ThemeConfig(
            id = o.optString("id", "preset_liquid_glass"),
            name = o.optString("name", "Custom Theme"),
            folder = o.optString("folder", "Liquid Glass").ifBlank { "Liquid Glass" },
            seedHex = o.optString("seedHex", "#2EB8FF"),
            secondaryHex = o.optString("secondaryHex").takeIf { it.isNotBlank() },
            tertiaryHex = o.optString("tertiaryHex").takeIf { it.isNotBlank() },
            harmonyMode = HarmonyMode.fromName(o.optString("harmonyMode")),
            darkModeOption = DarkModeOption.fromName(o.optString("darkModeOption")),
            amoledBlack = o.optBoolean("amoledBlack", false),
            contrastLevel = o.optDouble("contrastLevel", 0.55).toFloat().coerceIn(0f, 1f),
            fontPairingId = o.optString("fontPairingId", "OUTFIT_PURE"),
            fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.88f, 1.15f),
            iconPackStyle = IconPackStyle.fromName(o.optString("iconPackStyle")),
            iconShape = IconShapeOption.fromName(o.optString("iconShape")),
            osDesignStyle = OsDesignStyle.fromName(o.optString("osDesignStyle")),
            liquidGlassEnabled = o.optBoolean("liquidGlassEnabled", true),
            wallpaperId = o.optString("wallpaperId", "wall_aurora"),
            customWallpaperUri = o.optString("customWallpaperUri").takeIf { it.isNotBlank() },
            proceduralStyle = o.optString("proceduralStyle").takeIf { it.isNotBlank() }?.let { rawStyle ->
                ProceduralWallpaperStyle.entries.firstOrNull { it.name == rawStyle }
            },
            wallpaperEffect = WallpaperEffect.fromName(o.optString("wallpaperEffect")),
            effectIntensity = o.optDouble("effectIntensity", 0.65).toFloat().coerceIn(0f, 1f),
            effectSpeed = o.optDouble("effectSpeed", 0.60).toFloat().coerceIn(0.1f, 1.5f),
            wallpaperDim = o.optDouble("wallpaperDim", 0.12).toFloat().coerceIn(0f, 0.7f),
            fingerprintAnimId = o.optString("fingerprintAnimId", "fp_001"),
            fingerprintSoundEnabled = o.optBoolean("fingerprintSoundEnabled", true),
        )
    }.getOrNull()

    private fun decodeThemeList(raw: String): List<ThemeConfig> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { idx ->
            decodeTheme(array.getJSONObject(idx).toString())
        }
    }.getOrDefault(emptyList())

    private fun decodeStringList(raw: String): List<String> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { idx ->
            array.optString(idx).takeIf { it.isNotBlank() }
        }
    }.getOrDefault(emptyList())
}
