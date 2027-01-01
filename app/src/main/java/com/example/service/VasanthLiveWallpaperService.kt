package com.example.service

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.data.LiveWallpaperConfig
import com.example.data.LiveWallpaperPrefs
import com.example.engine.ColorEngine
import com.example.engine.LiveWallpaperRenderer
import com.example.engine.WallpaperApplier
import com.example.model.CuratedCatalog
import com.example.model.FingerprintCatalog
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Real Android Live Wallpaper service applying the user's chosen photo/art/procedural
 * wallpaper with animated Liquid Glass, Aurora, Stardust, Bokeh, Rain, or Dot Matrix effects
 * and interactive touch ripples directly on the Home & Lock screens.
 */
class VasanthLiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = VasanthEngine()

    inner class VasanthEngine : Engine() {

        private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val handler = Handler(Looper.getMainLooper())

        private var visible = false
        private var width = 0
        private var height = 0
        private var startTimeMs = System.currentTimeMillis()

        private var config = LiveWallpaperConfig()
        private var cachedBitmap: Bitmap? = null
        private var lastLoadedKey: String? = null

        private var touchX = -1f
        private var touchY = -1f
        private var touchDownMs = 0L

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 33L)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            refreshConfigAndBitmap()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(drawRunnable)
            if (visible) {
                refreshConfigAndBitmap()
                handler.post(drawRunnable)
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width
            this.height = height
            refreshConfigAndBitmap(forceProceduralReload = true)
            drawFrame()
        }

        override fun onTouchEvent(event: MotionEvent?) {
            if (event != null && (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE)) {
                touchX = event.x
                touchY = event.y
                touchDownMs = System.currentTimeMillis()
            }
            super.onTouchEvent(event)
        }

        override fun onDestroy() {
            visible = false
            handler.removeCallbacks(drawRunnable)
            serviceScope.cancel()
            cachedBitmap?.recycle()
            cachedBitmap = null
            super.onDestroy()
        }

        private fun refreshConfigAndBitmap(forceProceduralReload: Boolean = false) {
            val latest = LiveWallpaperPrefs.load(applicationContext)
            config = latest
            val loadKey = "${latest.wallpaperId}|${latest.customWallpaperUri}|${latest.proceduralStyle}|${latest.seedHex}|${latest.isDark}|${latest.amoledBlack}|${width}x$height"
            if (!forceProceduralReload && loadKey == lastLoadedKey && cachedBitmap != null) return
            lastLoadedKey = loadKey

            serviceScope.launch {
                val bmp = when {
                    latest.proceduralStyle != null && width > 0 && height > 0 -> {
                        val scheme = ColorEngine.generateColorScheme(
                            seedColor = parseHexColor(latest.seedHex),
                            secondaryOverride = latest.secondaryHex?.let { parseHexColor(it) },
                            tertiaryOverride = latest.tertiaryHex?.let { parseHexColor(it) },
                            harmonyMode = latest.harmonyMode,
                            isDark = latest.isDark,
                            amoledBlack = latest.amoledBlack,
                        )
                        ColorEngine.generateProceduralWallpaper(
                            width = width.coerceIn(480, 1080),
                            height = height.coerceIn(800, 2400),
                            primary = scheme.primary,
                            secondary = scheme.secondary,
                            tertiary = scheme.tertiary,
                            isDark = latest.isDark,
                            amoledBlack = latest.amoledBlack,
                            style = latest.proceduralStyle,
                        )
                    }
                    !latest.customWallpaperUri.isNullOrBlank() -> {
                        WallpaperApplier.loadScaledBitmapFromUri(
                            applicationContext,
                            Uri.parse(latest.customWallpaperUri),
                            1440,
                        )
                    }
                    else -> {
                        val asset = CuratedCatalog.wallpaperById(latest.wallpaperId)
                        BitmapFactory.decodeResource(applicationContext.resources, asset.resId)
                    }
                }
                if (bmp != null) {
                    val prev = cachedBitmap
                    cachedBitmap = bmp
                    if (prev != null && prev !== bmp) prev.recycle()
                }
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            if (width <= 0 || height <= 0) return
            var canvas = try {
                holder.lockCanvas()
            } catch (_: Exception) {
                null
            } ?: return

            try {
                val scheme = ColorEngine.generateColorScheme(
                    seedColor = parseHexColor(config.seedHex),
                    secondaryOverride = config.secondaryHex?.let { parseHexColor(it) },
                    tertiaryOverride = config.tertiaryHex?.let { parseHexColor(it) },
                    harmonyMode = config.harmonyMode,
                    isDark = config.isDark,
                    amoledBlack = config.amoledBlack,
                )
                val nowMs = System.currentTimeMillis()
                val timeSec = (nowMs - startTimeMs) / 1000f
                val touchAge = if (touchDownMs > 0L) (nowMs - touchDownMs) / 1000f else 99f

                val fpDesign = if (config.showFingerprintOnWallpaper) {
                    FingerprintCatalog.byId(config.fingerprintAnimId)
                } else {
                    null
                }

                LiveWallpaperRenderer.drawFrame(
                    canvas = canvas,
                    width = width,
                    height = height,
                    baseBitmap = cachedBitmap,
                    primary = scheme.primary,
                    secondary = scheme.secondary,
                    tertiary = scheme.tertiary,
                    effect = config.effect,
                    intensity = config.effectIntensity,
                    speed = config.effectSpeed,
                    dimAmount = config.wallpaperDim,
                    timeSec = timeSec,
                    touchX = touchX,
                    touchY = touchY,
                    touchAgeSec = touchAge,
                    fingerprintDesign = fpDesign,
                    fingerprintYFraction = config.fingerprintYFraction,
                )
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }
    }
}
