package com.example.engine

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.example.model.CuratedCatalog
import com.example.model.ThemeConfig
import com.example.model.WallpaperTarget
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WallpaperApplier {

    suspend fun loadBitmapForTheme(context: Context, theme: ThemeConfig): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                when {
                    theme.proceduralStyle != null -> {
                        val metrics = context.resources.displayMetrics
                        val width = metrics.widthPixels.coerceIn(720, 1440)
                        val height = metrics.heightPixels.coerceIn(1280, 2800)
                        val scheme = ColorEngine.generateColorScheme(
                            seedColor = parseHexColor(theme.seedHex),
                            secondaryOverride = theme.secondaryHex?.let { parseHexColor(it) },
                            tertiaryOverride = theme.tertiaryHex?.let { parseHexColor(it) },
                            harmonyMode = theme.harmonyMode,
                            isDark = theme.darkModeOption != com.example.model.DarkModeOption.LIGHT,
                            amoledBlack = theme.amoledBlack,
                            contrastLevel = theme.contrastLevel,
                        )
                        ColorEngine.generateProceduralWallpaper(
                            width = width,
                            height = height,
                            primary = scheme.primary,
                            secondary = scheme.secondary,
                            tertiary = scheme.tertiary,
                            isDark = theme.darkModeOption != com.example.model.DarkModeOption.LIGHT,
                            amoledBlack = theme.amoledBlack,
                            style = theme.proceduralStyle,
                        )
                    }

                    !theme.customWallpaperUri.isNullOrBlank() -> {
                        loadScaledBitmapFromUri(context, Uri.parse(theme.customWallpaperUri), 1440)
                            ?: error("Could not read selected image.")
                    }

                    else -> {
                        val asset = CuratedCatalog.wallpaperById(theme.wallpaperId)
                        BitmapFactory.decodeResource(context.resources, asset.resId)
                            ?: error("Could not decode bundled wallpaper.")
                    }
                }
            }
        }

    suspend fun loadScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1080): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
                var sample = 1
                while (longest / (sample * 2) >= maxDim) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }.getOrNull()
        }

    suspend fun loadBitmapFromDrawable(context: Context, resId: Int, sampleSize: Int = 2): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                BitmapFactory.decodeResource(context.resources, resId, opts)
            }.getOrNull()
        }

    /**
     * Applies bitmap to Home Screen, Lock Screen, or Both via WallpaperManager.
     * Triggers Android 12+ Material You system palette recalculation automatically.
     */
    suspend fun applyWallpaper(
        context: Context,
        bitmap: Bitmap,
        target: WallpaperTarget,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val manager = WallpaperManager.getInstance(context.applicationContext)
            if (!manager.isWallpaperSupported) {
                error("Wallpaper changes are not supported on this device profile.")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val flags = when (target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                manager.setBitmap(bitmap, null, true, flags)
            } else {
                manager.setBitmap(bitmap)
            }
            Unit
        }
    }
}
