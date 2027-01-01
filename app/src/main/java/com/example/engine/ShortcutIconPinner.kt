package com.example.engine

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.model.DarkModeOption
import com.example.model.IconPackStyle
import com.example.model.IconShapeOption
import com.example.model.ThemeConfig
import com.example.service.VasanthLiveWallpaperService
import com.example.ui.theme.parseHexColor

data class LaunchableAppItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val iconDrawable: Drawable?,
)

object ShortcutIconPinner {

    fun loadLaunchableApps(context: Context): List<LaunchableAppItem> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                LaunchableAppItem(
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    label = info.loadLabel(pm).toString(),
                    iconDrawable = runCatching { info.loadIcon(pm) }.getOrNull(),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Renders a crisp themed app icon bitmap matching the user's selected IconPackStyle,
     * IconShapeOption, and active Material You / Liquid Glass color scheme.
     */
    fun renderThemedShortcutBitmap(
        app: LaunchableAppItem,
        theme: ThemeConfig,
        sizePx: Int = 192,
    ): Bitmap {
        val scheme = ColorEngine.generateColorScheme(
            seedColor = parseHexColor(theme.seedHex),
            secondaryOverride = theme.secondaryHex?.let { parseHexColor(it) },
            tertiaryOverride = theme.tertiaryHex?.let { parseHexColor(it) },
            harmonyMode = theme.harmonyMode,
            isDark = theme.darkModeOption != DarkModeOption.LIGHT,
            amoledBlack = theme.amoledBlack,
            contrastLevel = theme.contrastLevel,
        )

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(4f, 4f, sizePx - 4f, sizePx - 4f)
        val clipPath = buildShapePath(rect, theme.iconShape)

        canvas.save()
        canvas.clipPath(clipPath)

        when (theme.iconPackStyle) {
            IconPackStyle.LIQUID_GLASS -> {
                paint.shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    intArrayOf(
                        scheme.primary.copy(alpha = 0.92f).toArgb(),
                        scheme.primaryContainer.toArgb(),
                        scheme.tertiary.copy(alpha = 0.85f).toArgb(),
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(rect, paint)
                paint.shader = null
                // Specular top glass sheen
                paint.shader = LinearGradient(
                    0f, 0f, 0f, sizePx * 0.55f,
                    Color.White.copy(alpha = 0.42f).toArgb(),
                    android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(rect, paint)
                paint.shader = null
            }
            IconPackStyle.TINTED_GLASS -> {
                paint.color = scheme.primaryContainer.toArgb()
                canvas.drawRect(rect, paint)
            }
            IconPackStyle.MONOCHROME -> {
                paint.color = scheme.surfaceContainerHighest.toArgb()
                canvas.drawRect(rect, paint)
            }
            IconPackStyle.DUO_TONE -> {
                paint.shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    scheme.primaryContainer.toArgb(),
                    scheme.tertiaryContainer.toArgb(),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(rect, paint)
                paint.shader = null
            }
            IconPackStyle.OUTLINED_WIRE -> {
                paint.color = scheme.surface.toArgb()
                canvas.drawRect(rect, paint)
            }
            IconPackStyle.VIVID_GLYPH -> {
                paint.color = scheme.primary.toArgb()
                canvas.drawRect(rect, paint)
            }
        }

        // Draw foreground app icon tinted to harmonize with the pack
        val drawable = app.iconDrawable
        if (drawable != null) {
            val inset = (sizePx * 0.22f).toInt()
            val iconBmp = Bitmap.createBitmap(sizePx - inset * 2, sizePx - inset * 2, Bitmap.Config.ARGB_8888)
            val iconCanvas = Canvas(iconBmp)
            drawable.setBounds(0, 0, iconCanvas.width, iconCanvas.height)
            drawable.draw(iconCanvas)

            val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            when (theme.iconPackStyle) {
                IconPackStyle.MONOCHROME, IconPackStyle.OUTLINED_WIRE -> {
                    val desat = ColorMatrix().apply { setSaturation(0f) }
                    fgPaint.colorFilter = ColorMatrixColorFilter(desat)
                }
                IconPackStyle.VIVID_GLYPH -> {
                    fgPaint.colorFilter = PorterDuffColorFilter(scheme.onPrimary.toArgb(), PorterDuff.Mode.SRC_ATOP)
                }
                else -> Unit
            }
            canvas.drawBitmap(iconBmp, inset.toFloat(), inset.toFloat(), fgPaint)
            iconBmp.recycle()
        }

        canvas.restore()

        // Rim border for Liquid Glass / Wireframe
        if (theme.iconPackStyle == IconPackStyle.LIQUID_GLASS || theme.iconPackStyle == IconPackStyle.OUTLINED_WIRE) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = if (theme.iconPackStyle == IconPackStyle.LIQUID_GLASS) 4f else 6f
                color = if (theme.iconPackStyle == IconPackStyle.LIQUID_GLASS) {
                    Color.White.copy(alpha = 0.55f).toArgb()
                } else {
                    scheme.primary.toArgb()
                }
            }
            canvas.drawPath(clipPath, borderPaint)
        }

        return bitmap
    }

    private fun buildShapePath(rect: RectF, shape: IconShapeOption): Path {
        val path = Path()
        val size = rect.width()
        when (shape) {
            IconShapeOption.CIRCLE -> path.addOval(rect, Path.Direction.CW)
            IconShapeOption.SQUIRCLE -> {
                val r = size * 0.30f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconShapeOption.ROUNDED_SQUARE -> {
                val r = size * 0.20f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconShapeOption.PEBBLE -> {
                val big = size * 0.46f
                val small = size * 0.16f
                path.addRoundRect(
                    rect,
                    floatArrayOf(big, big, big, big, big, big, small, small),
                    Path.Direction.CW,
                )
            }
        }
        return path
    }

    fun pinThemedAppShortcut(context: Context, app: LaunchableAppItem, theme: ThemeConfig): Result<Unit> =
        runCatching {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                error("Your current home launcher does not support pinned shortcuts.")
            }
            val launchIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            val themedBitmap = renderThemedShortcutBitmap(app, theme, 192)
            val shortcut = ShortcutInfoCompat.Builder(
                context,
                "vt_${app.packageName}_${theme.iconPackStyle.name}_${System.currentTimeMillis()}",
            )
                .setShortLabel(app.label)
                .setLongLabel("${app.label} (${theme.name})")
                .setIcon(IconCompat.createWithBitmap(themedBitmap))
                .setIntent(launchIntent)
                .build()

            val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (!ok) {
                error("Launcher declined the pinned shortcut request.")
            }
        }

    fun launchLiveWallpaperSetter(context: Context): Result<Unit> = runCatching {
        val component = ComponentName(context, VasanthLiveWallpaperService::class.java)
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            val chooser = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun openDisplayThemeSettings(context: Context): Result<Unit> = runCatching {
        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openSecurityFingerprintSettings(context: Context): Result<Unit> = runCatching {
        val securityIntent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (securityIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(securityIntent)
        } else {
            context.startActivity(fallbackIntent)
        }
    }
}
