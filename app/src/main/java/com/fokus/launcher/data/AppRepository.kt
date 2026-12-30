package com.fokus.launcher.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

class AppRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun loadInstalledApps(iconStyle: IconStyle): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        resolveInfos
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val cacheKey = "${activityInfo.packageName}/${activityInfo.name}|${iconStyle.name}"
                val cachedIcon = iconCache[cacheKey] ?: runCatching {
                    resolveInfo.loadIcon(pm)?.let { drawable ->
                        renderStyledIcon(drawable, iconStyle, ICON_SIZE_PX).asImageBitmap()
                    }
                }.getOrNull()?.also { iconCache[cacheKey] = it }

                AppInfo(
                    label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
                        .ifEmpty { activityInfo.packageName },
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    iconBitmap = cachedIcon
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(app: AppInfo) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName(app.packageName, app.activityName)
            }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(launchIntent) }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun renderStyledIcon(drawable: Drawable, style: IconStyle, size: Int): Bitmap {
        return when (style) {
            IconStyle.ORIGINAL -> renderOriginal(drawable, size)
            IconStyle.CLEAN_WHITE -> renderCleanWhiteGlyph(drawable, size)
            IconStyle.OUTLINE -> renderOutlineGlyph(drawable, size)
        }
    }

    private fun renderOriginal(drawable: Drawable, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bmp
    }

    /**
     * Extracts a clean transparent-background white glyph with NO square background box:
     * 1. Android 13+ AdaptiveIconDrawable.monochrome (official vector silhouette)
     * 2. AdaptiveIconDrawable.foreground (strips the solid square background layer!)
     * 3. Legacy icon with smart border-background removal & luminance detail preservation
     */
    private fun renderCleanWhiteGlyph(drawable: Drawable, size: Int): Bitmap {
        // Priority 1: Android 13+ official monochrome themed glyph (pure crisp transparent silhouette)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                // AdaptiveIcon safe zone is 72/108 -> expand by 22% so glyph fills the icon nicely
                val pad = -(size * 0.22f).roundToInt()
                val cloned = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
                cloned.colorFilter = PorterDuffColorFilter(ICON_WHITE, PorterDuff.Mode.SRC_IN)
                cloned.setBounds(pad, pad, size - pad, size - pad)
                cloned.draw(canvas)
                return bmp
            }
        }

        // Priority 2: Extract foreground layer only (discarding opaque square background!)
        val raw = extractForegroundSource(drawable, size, expandForAdaptive = true)
        return convertSourceToCleanWhite(raw)
    }

    /**
     * Produces a crisp hollow white line-art / outline icon following the exact shape
     * of the app's logo using a fast 3x3 Sobel edge filter on alpha + luminance.
     */
    private fun renderOutlineGlyph(drawable: Drawable, size: Int): Bitmap {
        // First get clean glyph shape with slight 6px margin so outer contours never clip
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            drawable is AdaptiveIconDrawable &&
            drawable.monochrome != null
        ) {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val pad = -(size * 0.16f).roundToInt()
            val mono = drawable.monochrome!!
            val cloned = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
            cloned.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
            cloned.setBounds(pad, pad, size - pad, size - pad)
            cloned.draw(canvas)
            bmp
        } else {
            val src = extractForegroundSource(drawable, size, expandForAdaptive = true)
            stripOpaqueBoxIfNeeded(src)
        }

        val w = base.width
        val h = base.height
        val pixels = IntArray(w * h)
        base.getPixels(pixels, 0, w, 0, 0, w, h)

        val alphaField = FloatArray(w * h)
        val lumField = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = ((c ushr 24) and 0xFF) / 255f
            val r = ((c ushr 16) and 0xFF) / 255f
            val g = ((c ushr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            alphaField[i] = a
            lumField[i] = (0.299f * r + 0.587f * g + 0.114f * b) * a
        }

        val outPixels = IntArray(w * h)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val gaX = -alphaField[idx - w - 1] + alphaField[idx - w + 1] -
                    2f * alphaField[idx - 1] + 2f * alphaField[idx + 1] -
                    alphaField[idx + w - 1] + alphaField[idx + w + 1]
                val gaY = -alphaField[idx - w - 1] - 2f * alphaField[idx - w] - alphaField[idx - w + 1] +
                    alphaField[idx + w - 1] + 2f * alphaField[idx + w] + alphaField[idx + w + 1]
                val gradA = hypot(gaX, gaY)

                val glX = -lumField[idx - w - 1] + lumField[idx - w + 1] -
                    2f * lumField[idx - 1] + 2f * lumField[idx + 1] -
                    lumField[idx + w - 1] + lumField[idx + w + 1]
                val glY = -lumField[idx - w - 1] - 2f * lumField[idx - w] - lumField[idx - w + 1] +
                    lumField[idx + w - 1] + 2f * lumField[idx + w] + lumField[idx + w + 1]
                val gradL = hypot(glX, glY)

                // Strongest contour from silhouette edge or crisp internal color boundary
                val strength = maxOf(gradA * 1.15f, gradL * 1.25f)
                val outAlpha = if (strength < 0.22f) {
                    0
                } else {
                    ((strength - 0.15f) * 255f * 1.25f).roundToInt().coerceIn(0, 255)
                }

                if (outAlpha > 0) {
                    outPixels[idx] = (outAlpha shl 24) or (ICON_WHITE and 0x00FFFFFF)
                }
            }
        }

        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(outPixels, 0, w, 0, 0, w, h)
        base.recycle()
        return result
    }

    private fun extractForegroundSource(
        drawable: Drawable,
        size: Int,
        expandForAdaptive: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (drawable is AdaptiveIconDrawable && drawable.foreground != null) {
            val fg = drawable.foreground
            val cloned = fg.constantState?.newDrawable()?.mutate() ?: fg
            val pad = if (expandForAdaptive) -(size * 0.20f).roundToInt() else 0
            cloned.setBounds(pad, pad, size - pad, size - pad)
            cloned.draw(canvas)
        } else {
            val pad = (size * 0.06f).roundToInt()
            drawable.setBounds(pad, pad, size - pad, size - pad)
            drawable.draw(canvas)
        }
        return bmp
    }

    /**
     * If a legacy icon or foreground fills almost the entire square solidly,
     * strip pixels matching the corner background color so only the inner logo remains.
     */
    private fun stripOpaqueBoxIfNeeded(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        var opaqueCount = 0
        for (c in pixels) {
            if (((c ushr 24) and 0xFF) > 200) opaqueCount++
        }
        val opaqueRatio = opaqueCount.toFloat() / pixels.size.toFloat()
        if (opaqueRatio < 0.78f) return src

        // Sample 4 near-corner pixels to detect solid box background color
        val s = (w * 0.08f).roundToInt().coerceAtLeast(1)
        val bg = pixels[s * w + s]
        val bgA = (bg ushr 24) and 0xFF
        if (bgA < 180) return src
        val bgR = (bg ushr 16) and 0xFF
        val bgG = (bg ushr 8) and 0xFF
        val bgB = bg and 0xFF

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a == 0) continue
            val dr = abs(((c ushr 16) and 0xFF) - bgR)
            val dg = abs(((c ushr 8) and 0xFF) - bgG)
            val db = abs((c and 0xFF) - bgB)
            val dist = (dr + dg + db) / 3
            if (dist < 28) {
                pixels[i] = 0
            } else if (dist < 56) {
                val keepA = ((dist - 28) / 28f * a).roundToInt().coerceIn(0, 255)
                pixels[i] = (keepA shl 24) or (c and 0x00FFFFFF)
            }
        }
        src.setPixels(pixels, 0, w, 0, 0, w, h)
        return src
    }

    private fun convertSourceToCleanWhite(src: Bitmap): Bitmap {
        val stripped = stripOpaqueBoxIfNeeded(src)
        val w = stripped.width
        val h = stripped.height
        val pixels = IntArray(w * h)
        stripped.getPixels(pixels, 0, w, 0, 0, w, h)

        var minLum = 1f
        var maxLum = 0f
        var brightPixels = 0
        var visiblePixels = 0

        for (c in pixels) {
            val a = (c ushr 24) and 0xFF
            if (a < 40) continue
            visiblePixels++
            val lum = pixelLum(c)
            if (lum < minLum) minLum = lum
            if (lum > maxLum) maxLum = lum
            if (lum > 0.88f) brightPixels++
        }

        val contrast = maxLum - minLum
        val hasSmallBrightCutout = visiblePixels > 0 &&
            contrast > 0.35f &&
            (brightPixels.toFloat() / visiblePixels.toFloat()) in 0.04f..0.42f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a == 0) continue

            val finalAlpha = if (hasSmallBrightCutout) {
                // Carve bright inner details (e.g. YouTube white play triangle, Chrome inner ring)
                // cleanly into transparent/soft cutouts so the logo stays iconic & recognizable!
                val lum = pixelLum(c)
                if (lum > 0.86f) {
                    (a * 0.12f).roundToInt()
                } else {
                    a
                }
            } else {
                a
            }
            pixels[i] = (finalAlpha shl 24) or (ICON_WHITE and 0x00FFFFFF)
        }

        stripped.setPixels(pixels, 0, w, 0, 0, w, h)
        return stripped
    }

    private fun pixelLum(color: Int): Float {
        val r = ((color ushr 16) and 0xFF) / 255f
        val g = ((color ushr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    companion object {
        // Sharp 128px bitmap looks razor-clean at 38dp on 3x Poco F6 displays
        private const val ICON_SIZE_PX = 128
        private const val ICON_WHITE = 0xFFF6F4F0.toInt()
    }
}
