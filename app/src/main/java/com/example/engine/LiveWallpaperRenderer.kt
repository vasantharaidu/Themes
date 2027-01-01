package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.model.FingerprintAnimationDesign
import com.example.model.FingerprintGeometry
import com.example.model.WallpaperEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Unified Android Canvas renderer shared by the real WallpaperService
 * and the in-app Live Wallpaper Effects preview.
 */
object LiveWallpaperRenderer {

    private val dstRect = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val effectPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    fun drawFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        baseBitmap: Bitmap?,
        primary: Color,
        secondary: Color,
        tertiary: Color,
        effect: WallpaperEffect,
        intensity: Float,
        speed: Float,
        dimAmount: Float,
        timeSec: Float,
        touchX: Float = -1f,
        touchY: Float = -1f,
        touchAgeSec: Float = 99f,
        drawBase: Boolean = true,
        fingerprintDesign: FingerprintAnimationDesign? = null,
        fingerprintYFraction: Float = 0.84f,
    ) {
        if (width <= 0 || height <= 0) return
        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Base Bitmap (center-crop) or Fallback Gradient
        if (drawBase) {
            if (baseBitmap != null && !baseBitmap.isRecycled) {
                val scale = max(w / baseBitmap.width.toFloat(), h / baseBitmap.height.toFloat())
                val drawW = baseBitmap.width * scale
                val drawH = baseBitmap.height * scale
                val left = (w - drawW) / 2f
                val top = (h - drawH) / 2f
                dstRect.set(left, top, left + drawW, top + drawH)
                canvas.drawBitmap(baseBitmap, null, dstRect, null)
            } else {
                paint.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(primary.copy(alpha = 0.85f).toArgb(), secondary.copy(alpha = 0.9f).toArgb()),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = null
            }
        }

        // 2. Dimming Scrim
        if (dimAmount > 0.01f) {
            paint.shader = null
            paint.color = android.graphics.Color.argb((dimAmount.coerceIn(0f, 0.75f) * 255).toInt(), 0, 0, 0)
            canvas.drawRect(0f, 0f, w, h, paint)
        }

        val t = timeSec * speed.coerceIn(0.15f, 1.8f)
        val alphaBoost = intensity.coerceIn(0f, 1f)

        // 3. Animated Live Effects
        if (alphaBoost > 0.02f) {
            when (effect) {
                WallpaperEffect.NONE -> Unit
                WallpaperEffect.LIQUID_GLASS_CAUSTICS -> drawLiquidGlassCaustics(canvas, w, h, primary, secondary, tertiary, t, alphaBoost)
                WallpaperEffect.AURORA_GLOW -> drawAuroraSilk(canvas, w, h, primary, secondary, tertiary, t, alphaBoost)
                WallpaperEffect.STARDUST_PARALLAX -> drawStardust(canvas, w, h, primary, secondary, t, alphaBoost)
                WallpaperEffect.BOKEH_LIGHTS -> drawBokeh(canvas, w, h, primary, secondary, tertiary, t, alphaBoost)
                WallpaperEffect.RAIN_GLASS -> drawRainGlass(canvas, w, h, primary, t, alphaBoost)
                WallpaperEffect.MATRIX_DOTS -> drawDotMatrix(canvas, w, h, primary, secondary, t, alphaBoost)
                WallpaperEffect.RETRO_SCANLINES -> drawPrismShimmer(canvas, w, h, primary, tertiary, t, alphaBoost)
            }
        }

        // 4. Optional In-Display Fingerprint Scanner Animation Overlay
        if (fingerprintDesign != null) {
            val fpCx = w / 2f
            val fpCy = h * fingerprintYFraction.coerceIn(0.68f, 0.92f)
            val isNearSensor = touchX >= 0f && touchY >= 0f &&
                touchAgeSec in 0f..1.4f &&
                hypot(touchX - fpCx, touchY - fpCy) <= min(w, h) * 0.24f
            drawFingerprintOverlay(
                canvas = canvas,
                cx = fpCx,
                cy = fpCy,
                maxR = min(w, h) * 0.165f,
                design = fingerprintDesign,
                timeSec = timeSec,
                boost = if (isNearSensor) 1.55f else 1.0f,
                touchProgress = if (isNearSensor) (1f - touchAgeSec / 1.4f).coerceIn(0f, 1f) else 0f,
            )
        }

        // 5. Interactive Touch Liquid Ripple (plays when touching live wallpaper)
        if (touchX >= 0f && touchY >= 0f && touchAgeSec in 0f..1.35f) {
            val progress = (touchAgeSec / 1.35f).coerceIn(0f, 1f)
            val maxR = min(w, h) * 0.42f
            val r = maxR * progress
            val ringAlpha = (1f - progress) * 0.65f
            effectPaint.shader = RadialGradient(
                touchX, touchY, max(r, 4f),
                intArrayOf(
                    android.graphics.Color.TRANSPARENT,
                    primary.copy(alpha = ringAlpha).toArgb(),
                    Color.White.copy(alpha = ringAlpha * 0.7f).toArgb(),
                    android.graphics.Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.55f, 0.85f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(touchX, touchY, max(r, 4f), effectPaint)
            effectPaint.shader = null
        }
    }

    private fun drawFingerprintOverlay(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        maxR: Float,
        design: FingerprintAnimationDesign,
        timeSec: Float,
        boost: Float,
        touchProgress: Float,
    ) {
        val t = timeSec * design.pulseSpeed * boost
        val pColor = design.primaryColor
        val sColor = design.secondaryColor
        val glowAlpha = (0.30f + 0.35f * touchProgress).coerceIn(0.25f, 0.7f)

        effectPaint.style = Paint.Style.FILL
        effectPaint.shader = RadialGradient(
            cx, cy, max(maxR * 1.15f, 8f),
            intArrayOf(
                pColor.copy(alpha = glowAlpha).toArgb(),
                sColor.copy(alpha = glowAlpha * 0.4f).toArgb(),
                android.graphics.Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, maxR * 1.15f, effectPaint)
        effectPaint.shader = null

        // Subtle sensor core ring so users see where to tap
        effectPaint.style = Paint.Style.STROKE
        effectPaint.strokeWidth = (2.5f + touchProgress * 2f)
        effectPaint.color = Color.White.copy(alpha = 0.28f + 0.45f * touchProgress).toArgb()
        canvas.drawCircle(cx, cy, maxR * 0.34f, effectPaint)

        when (design.geometry) {
            FingerprintGeometry.LIQUID_PRISM -> {
                for (r in 1..design.ringCount) {
                    val frac = r.toFloat() / design.ringCount
                    val radius = maxR * (0.36f + frac * 0.56f) + sin(t * 2.2f + r) * 5f
                    effectPaint.color = (if (r % 2 == 0) pColor else sColor)
                        .copy(alpha = (0.72f - frac * 0.22f + touchProgress * 0.2f).coerceIn(0.15f, 1f))
                        .toArgb()
                    effectPaint.strokeWidth = 3f * boost
                    canvas.drawCircle(cx, cy, radius, effectPaint)
                }
            }
            FingerprintGeometry.QUANTUM_RIPPLE -> {
                for (i in 0 until design.ringCount) {
                    val phase = ((t * 0.55f + i / design.ringCount.toFloat()) % 1f)
                    val rad = maxR * (0.28f + phase * 0.72f)
                    effectPaint.color = (if (i % 2 == 0) pColor else sColor)
                        .copy(alpha = ((1f - phase) * (0.75f + 0.25f * touchProgress)).coerceIn(0.05f, 1f))
                        .toArgb()
                    effectPaint.strokeWidth = 3.2f
                    canvas.drawCircle(cx, cy, rad, effectPaint)
                }
            }
            FingerprintGeometry.NEBULA_VORTEX, FingerprintGeometry.SAKURA_ORBIT -> {
                effectPaint.style = Paint.Style.FILL
                val count = design.particleCount.coerceAtLeast(10)
                for (i in 0 until count) {
                    val angle = (i / count.toFloat()) * 2f * PI.toFloat() + t * design.spinFactor * 1.4f
                    val ring = 0.42f + 0.45f * ((i % 4) / 3f) + 0.06f * sin(t * 3f + i)
                    val px = cx + cos(angle) * maxR * ring
                    val py = cy + sin(angle) * maxR * ring
                    effectPaint.color = (if (i % 2 == 0) pColor else sColor)
                        .copy(alpha = (0.78f + 0.2f * touchProgress).coerceIn(0.2f, 1f))
                        .toArgb()
                    canvas.drawCircle(px, py, (3f + (i % 3) * 1.4f) * boost, effectPaint)
                }
            }
            FingerprintGeometry.CYBER_HEX, FingerprintGeometry.CRYSTAL_SHARD -> {
                val sides = if (design.geometry == FingerprintGeometry.CYBER_HEX) 6 else 8
                for (ring in 1..design.ringCount) {
                    val rad = maxR * (0.38f + (ring / design.ringCount.toFloat()) * 0.54f)
                    val rot = t * design.spinFactor * (if (ring % 2 == 0) 0.9f else -0.7f)
                    path.reset()
                    for (s in 0..sides) {
                        val ang = rot + (s / sides.toFloat()) * 2f * PI.toFloat()
                        val x = cx + cos(ang) * rad
                        val y = cy + sin(ang) * rad
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    effectPaint.color = (if (ring % 2 == 0) pColor else sColor)
                        .copy(alpha = (0.76f + 0.2f * touchProgress).coerceIn(0.2f, 1f))
                        .toArgb()
                    effectPaint.strokeWidth = 2.8f
                    canvas.drawPath(path, effectPaint)
                }
            }
            FingerprintGeometry.AURORA_RIBBON, FingerprintGeometry.SOLAR_FLARE -> {
                val rays = design.particleCount.coerceIn(12, 28)
                for (i in 0 until rays) {
                    val ang = (i / rays.toFloat()) * 2f * PI.toFloat() + t * design.spinFactor
                    val inner = maxR * 0.36f
                    val outer = maxR * (0.68f + 0.24f * sin(t * 3.2f + i * 0.8f))
                    effectPaint.color = (if (i % 2 == 0) pColor else sColor)
                        .copy(alpha = (0.72f + 0.25f * touchProgress).coerceIn(0.2f, 1f))
                        .toArgb()
                    effectPaint.strokeWidth = 2.8f * boost
                    canvas.drawLine(
                        cx + cos(ang) * inner, cy + sin(ang) * inner,
                        cx + cos(ang) * outer, cy + sin(ang) * outer,
                        effectPaint,
                    )
                }
            }
            FingerprintGeometry.BIO_SCANNER -> {
                val scanOffset = sin(t * 2.8f) * maxR * 0.72f
                effectPaint.color = pColor.copy(alpha = 0.6f).toArgb()
                effectPaint.strokeWidth = 3f
                canvas.drawCircle(cx, cy, maxR * 0.82f, effectPaint)
                effectPaint.shader = LinearGradient(
                    cx - maxR * 0.82f, cy, cx + maxR * 0.82f, cy,
                    intArrayOf(
                        android.graphics.Color.TRANSPARENT,
                        Color.White.toArgb(),
                        sColor.toArgb(),
                        android.graphics.Color.TRANSPARENT,
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
                effectPaint.strokeWidth = 4.5f * boost
                canvas.drawLine(cx - maxR * 0.82f, cy + scanOffset, cx + maxR * 0.82f, cy + scanOffset, effectPaint)
                effectPaint.shader = null
            }
            FingerprintGeometry.DOT_MATRIX -> {
                effectPaint.style = Paint.Style.FILL
                val rings = 3
                for (r in 1..rings) {
                    val rad = maxR * (0.38f + r * 0.18f)
                    val dots = 8 + r * 4
                    for (d in 0 until dots) {
                        val ang = (d / dots.toFloat()) * 2f * PI.toFloat() + t * design.spinFactor * (if (r % 2 == 0) 0.6f else -0.6f)
                        val pulse = (0.35f + 0.65f * (0.5f + 0.5f * sin(t * 4f + d))).coerceIn(0.1f, 1f)
                        effectPaint.color = (if (d % 3 == 0) Color.White else pColor).copy(alpha = pulse).toArgb()
                        canvas.drawCircle(cx + cos(ang) * rad, cy + sin(ang) * rad, 3f * boost, effectPaint)
                    }
                }
            }
        }
        effectPaint.style = Paint.Style.FILL
    }

    private fun drawLiquidGlassCaustics(
        canvas: Canvas, w: Float, h: Float,
        primary: Color, secondary: Color, tertiary: Color,
        t: Float, intensity: Float,
    ) {
        // Specular sweeping diagonal glass bands + floating glossy highlights
        val bandColors = listOf(primary, tertiary, secondary)
        for (i in 0 until 3) {
            val phase = t * (0.45f + i * 0.16f) + i * 2.1f
            val cx = w * (0.5f + 0.32f * sin(phase))
            val cy = h * (0.28f + i * 0.22f + 0.08f * cos(phase * 0.8f))
            val radius = min(w, h) * (0.55f + 0.15f * sin(phase * 0.6f))
            val c = bandColors[i]
            effectPaint.shader = RadialGradient(
                cx, cy, max(radius, 8f),
                intArrayOf(
                    Color.White.copy(alpha = 0.22f * intensity).toArgb(),
                    c.copy(alpha = 0.26f * intensity).toArgb(),
                    android.graphics.Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, max(radius, 8f), effectPaint)
        }
        // Subtle diagonal glass refraction arc
        effectPaint.shader = null
        effectPaint.style = Paint.Style.STROKE
        effectPaint.strokeWidth = 2.5f
        for (k in 0 until 2) {
            val shift = sin(t * 0.7f + k * 1.4f) * h * 0.06f
            path.reset()
            path.moveTo(-w * 0.1f, h * (0.34f + k * 0.26f) + shift)
            path.cubicTo(
                w * 0.32f, h * (0.22f + k * 0.26f) - shift,
                w * 0.68f, h * (0.46f + k * 0.26f) + shift,
                w * 1.1f, h * (0.30f + k * 0.26f) - shift,
            )
            effectPaint.color = Color.White.copy(alpha = 0.26f * intensity).toArgb()
            canvas.drawPath(path, effectPaint)
        }
        effectPaint.style = Paint.Style.FILL
    }

    private fun drawAuroraSilk(
        canvas: Canvas, w: Float, h: Float,
        primary: Color, secondary: Color, tertiary: Color,
        t: Float, intensity: Float,
    ) {
        val colors = listOf(primary, tertiary, secondary)
        for (i in 0 until 3) {
            val yBase = h * (0.35f + i * 0.18f)
            val amp = h * 0.07f
            path.reset()
            path.moveTo(0f, h)
            path.lineTo(0f, yBase)
            val steps = 8
            for (s in 0..steps) {
                val x = (s / steps.toFloat()) * w
                val y = yBase + sin(t * 0.9f + s * 0.7f + i * 1.4f) * amp
                path.lineTo(x, y)
            }
            path.lineTo(w, h)
            path.close()
            effectPaint.shader = LinearGradient(
                0f, yBase - amp, 0f, h,
                colors[i].copy(alpha = 0.32f * intensity).toArgb(),
                android.graphics.Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(path, effectPaint)
        }
        effectPaint.shader = null
    }

    private fun drawStardust(
        canvas: Canvas, w: Float, h: Float,
        primary: Color, secondary: Color,
        t: Float, intensity: Float,
    ) {
        effectPaint.shader = null
        val count = 34
        for (i in 0 until count) {
            val seed = i * 1.6180339f
            val px = ((seed * 73.1f + sin(t * 0.35f + seed) * 18f) % w + w) % w
            val speedY = 18f + (i % 5) * 9f
            val py = h - (((t * speedY + i * 97f) % (h + 40f)))
            val twinkle = 0.45f + 0.55f * sin(t * 2.2f + seed * 3f)
            val r = (1.8f + (i % 4) * 1.1f) * (0.7f + 0.3f * intensity)
            val baseColor = if (i % 3 == 0) Color.White else if (i % 2 == 0) primary else secondary
            effectPaint.color = baseColor.copy(alpha = (0.35f + 0.55f * twinkle) * intensity).toArgb()
            canvas.drawCircle(px, py, r, effectPaint)
        }
    }

    private fun drawBokeh(
        canvas: Canvas, w: Float, h: Float,
        primary: Color, secondary: Color, tertiary: Color,
        t: Float, intensity: Float,
    ) {
        effectPaint.shader = null
        val palette = listOf(primary, secondary, tertiary, Color.White)
        for (i in 0 until 12) {
            val phase = t * (0.25f + (i % 4) * 0.08f) + i * 1.7f
            val cx = w * (0.12f + ((i * 29) % 78) / 100f) + sin(phase) * w * 0.06f
            val cy = h * (0.15f + ((i * 41) % 72) / 100f) + cos(phase * 0.8f) * h * 0.05f
            val radius = min(w, h) * (0.05f + (i % 4) * 0.025f)
            val c = palette[i % palette.size]
            effectPaint.color = c.copy(alpha = 0.16f * intensity).toArgb()
            canvas.drawCircle(cx, cy, radius, effectPaint)
        }
    }

    private fun drawRainGlass(
        canvas: Canvas, w: Float, h: Float,
        primary: Color, t: Float, intensity: Float,
    ) {
        effectPaint.shader = null
        effectPaint.style = Paint.Style.STROKE
        for (i in 0 until 26) {
            val x = ((i * 43.7f) % w)
            val dropSpeed = 190f + (i % 5) * 45f
            val y = ((t * dropSpeed + i * 83f) % (h + 80f)) - 40f
            val len = 16f + (i % 4) * 10f
            effectPaint.strokeWidth = 1.6f
            effectPaint.color = Color.White.copy(alpha = 0.34f * intensity).toArgb()
            canvas.drawLine(x, y, x - 3f, y + len, effectPaint)
            effectPaint.color = primary.copy(alpha = 0.30f * intensity).toArgb()
            canvas.drawCircle(x - 3f, y + len + 2f, 2.2f, effectPaint)
        }
        effectPaint.style = Paint.Style.FILL
    }

    private fun drawDotMatrix(
        canvas: Canvas, w: Float, h: Float,
        primary: Color, secondary: Color,
        t: Float, intensity: Float,
    ) {
        effectPaint.shader = null
        val cols = 10
        val rows = 18
        val dx = w / (cols + 1)
        val dy = h / (rows + 1)
        for (r in 1..rows) {
            for (c in 1..cols) {
                val wave = sin(t * 2.1f + c * 0.55f + r * 0.45f)
                val alpha = ((0.18f + 0.35f * (wave * 0.5f + 0.5f)) * intensity).coerceIn(0.05f, 0.7f)
                effectPaint.color = (if ((r + c) % 3 == 0) primary else secondary).copy(alpha = alpha).toArgb()
                canvas.drawCircle(c * dx, r * dy, 2.4f + wave * 0.9f, effectPaint)
            }
        }
    }

    private fun drawPrismShimmer(
        canvas: Canvas, w: Float, h: Float,
        primary: Color, tertiary: Color,
        t: Float, intensity: Float,
    ) {
        effectPaint.shader = null
        val sweepY = ((t * 140f) % (h * 1.4f)) - h * 0.2f
        effectPaint.shader = LinearGradient(
            0f, sweepY - h * 0.15f, w, sweepY + h * 0.15f,
            intArrayOf(
                android.graphics.Color.TRANSPARENT,
                primary.copy(alpha = 0.22f * intensity).toArgb(),
                Color.White.copy(alpha = 0.18f * intensity).toArgb(),
                tertiary.copy(alpha = 0.22f * intensity).toArgb(),
                android.graphics.Color.TRANSPARENT,
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, effectPaint)
        effectPaint.shader = null
    }
}
