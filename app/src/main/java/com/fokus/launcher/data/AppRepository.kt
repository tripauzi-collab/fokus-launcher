package com.fokus.launcher.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.Typeface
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
import kotlin.math.max
import kotlin.math.min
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
                val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
                    .ifEmpty { activityInfo.packageName }
                val cacheKey = "${activityInfo.packageName}/${activityInfo.name}|${iconStyle.name}"
                val cachedIcon = iconCache[cacheKey] ?: runCatching {
                    val bmp = if (iconStyle == IconStyle.MONOGRAM) {
                        renderMonogramIcon(label, ICON_SIZE_PX)
                    } else {
                        resolveInfo.loadIcon(pm)?.let { drawable ->
                            renderStyledIcon(drawable, iconStyle, ICON_SIZE_PX)
                        }
                    }
                    bmp?.asImageBitmap()
                }.getOrNull()?.also { iconCache[cacheKey] = it }

                AppInfo(
                    label = label,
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
            IconStyle.MONOGRAM -> renderMonogramIcon("A", size)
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
     * Ultra-clean minimalist circular thin-stroke monogram icon (100% uniform luxury look).
     */
    private fun renderMonogramIcon(label: String, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ICON_WHITE
            alpha = 180
            style = Paint.Style.STROKE
            strokeWidth = size * 0.042f
        }
        canvas.drawCircle(cx, cy, size * 0.42f, ringPaint)

        val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "•"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ICON_WHITE
            textAlign = Paint.Align.CENTER
            textSize = size * 0.44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bounds = Rect()
        textPaint.getTextBounds(initial, 0, initial.length, bounds)
        canvas.drawText(initial, cx, cy - bounds.exactCenterY(), textPaint)
        return bmp
    }

    /**
     * HyperOS-proof clean transparent-background white icon extractor:
     * 1. Android 13+ AdaptiveIconDrawable.monochrome -> pure official vector glyph
     * 2. AdaptiveIconDrawable.foreground -> discards solid background layer
     * 3. HyperOS Squircle / legacy icon -> walks inward from edges to detect & strip
     *    solid OR gradient squircle backgrounds, leaving ONLY the inner symbol, then
     *    auto-trims & re-centers it cleanly!
     */
    private fun renderCleanWhiteGlyph(drawable: Drawable, size: Int): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val pad = -(size * 0.18f).roundToInt()
                val cloned = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
                cloned.colorFilter = PorterDuffColorFilter(ICON_WHITE, PorterDuff.Mode.SRC_IN)
                cloned.setBounds(pad, pad, size - pad, size - pad)
                cloned.draw(canvas)
                return trimAndCenter(bmp, size, fillFraction = 0.84f)
            }
        }

        val inner = extractCleanInnerLogo(drawable, size)
        val cleanWhite = convertExtractedLogoToWhite(inner)
        return trimAndCenter(cleanWhite, size, fillFraction = 0.84f)
    }

    /**
     * Extracts ONLY the inner logo (squircle background removed FIRST!) and draws
     * a crisp thin white outline around its true silhouette and internal contours.
     */
    private fun renderOutlineGlyph(drawable: Drawable, size: Int): Bitmap {
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            drawable is AdaptiveIconDrawable &&
            drawable.monochrome != null
        ) {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val pad = -(size * 0.15f).roundToInt()
            val mono = drawable.monochrome!!
            val cloned = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
            cloned.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
            cloned.setBounds(pad, pad, size - pad, size - pad)
            cloned.draw(canvas)
            trimAndCenter(bmp, size, fillFraction = 0.78f)
        } else {
            val inner = extractCleanInnerLogo(drawable, size)
            trimAndCenter(inner, size, fillFraction = 0.78f)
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

                val strength = maxOf(gradA * 1.25f, gradL * 1.15f)
                val outAlpha = if (strength < 0.24f) {
                    0
                } else {
                    ((strength - 0.16f) * 255f * 1.35f).roundToInt().coerceIn(0, 255)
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

    /**
     * Renders foreground (if Adaptive) or full icon, then intelligently strips HyperOS
     * squircle/square backgrounds (both solid-color AND colorful-gradient squircles with white logos!).
     */
    private fun extractCleanInnerLogo(drawable: Drawable, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (drawable is AdaptiveIconDrawable && drawable.foreground != null) {
            val fg = drawable.foreground
            val cloned = fg.constantState?.newDrawable()?.mutate() ?: fg
            val pad = -(size * 0.18f).roundToInt()
            cloned.setBounds(pad, pad, size - pad, size - pad)
            cloned.draw(canvas)
        } else {
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
        }

        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        var opaqueCount = 0
        for (c in pixels) {
            if (((c ushr 24) and 0xFF) > 190) opaqueCount++
        }
        val opaqueRatio = opaqueCount.toFloat() / pixels.size.toFloat()
        // If already mostly transparent (clean floating foreground glyph), keep as-is!
        if (opaqueRatio < 0.56f) return bmp

        // Step A: Walk inward from all 4 cardinal midpoints to sample the true inner-rim
        // color of any Xiaomi HyperOS squircle or rounded-square icon!
        val rimSamples = collectInnerRimSamples(pixels, w, h)
        if (rimSamples.size >= 3) {
            val dominantBg = findMatchingRimColor(rimSamples)
            if (dominantBg != null) {
                val bgR = (dominantBg ushr 16) and 0xFF
                val bgG = (dominantBg ushr 8) and 0xFF
                val bgB = dominantBg and 0xFF

                var surviving = 0
                for (c in pixels) {
                    val a = (c ushr 24) and 0xFF
                    if (a < 80) continue
                    val dist = colorDist(c, bgR, bgG, bgB)
                    if (dist >= 44) surviving++
                }
                val surviveRatio = surviving.toFloat() / max(1, opaqueCount).toFloat()
                // Only strip if a genuine inner symbol remains (between 6% and 78% of the icon)
                if (surviveRatio in 0.06f..0.78f) {
                    for (i in pixels.indices) {
                        val c = pixels[i]
                        val a = (c ushr 24) and 0xFF
                        if (a == 0) continue
                        val dist = colorDist(c, bgR, bgG, bgB)
                        if (dist < 30) {
                            pixels[i] = 0
                        } else if (dist < 58) {
                            val keepA = ((dist - 30) / 28f * a).roundToInt().coerceIn(0, 255)
                            pixels[i] = (keepA shl 24) or (c and 0x00FFFFFF)
                        }
                    }
                    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
                    return bmp
                }
            }
        }

        // Step B: Gradient squircle fallback (e.g., Instagram, Messenger, TikTok, etc.):
        // If bright crisp white glyph sits on a colorful gradient squircle, extract ONLY the bright symbol!
        var brightNeutralCount = 0
        var coloredCount = 0
        for (c in pixels) {
            val a = (c ushr 24) and 0xFF
            if (a < 180) continue
            val lum = pixelLum(c)
            val sat = pixelSat(c)
            if (lum > 0.80f && sat < 0.24f) {
                brightNeutralCount++
            } else if (sat > 0.26f) {
                coloredCount++
            }
        }
        val brightRatio = brightNeutralCount.toFloat() / max(1, opaqueCount).toFloat()
        val coloredRatio = coloredCount.toFloat() / max(1, opaqueCount).toFloat()
        if (brightRatio in 0.06f..0.52f && coloredRatio > 0.35f) {
            for (i in pixels.indices) {
                val c = pixels[i]
                val a = (c ushr 24) and 0xFF
                if (a == 0) continue
                val lum = pixelLum(c)
                val sat = pixelSat(c)
                if (lum > 0.74f && sat < 0.30f) {
                    val strength = ((lum - 0.72f) / 0.16f).coerceIn(0f, 1f)
                    val keepA = (a * strength).roundToInt().coerceIn(0, 255)
                    pixels[i] = (keepA shl 24) or (ICON_WHITE and 0x00FFFFFF)
                } else {
                    pixels[i] = 0
                }
            }
            bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        }

        return bmp
    }

    private fun collectInnerRimSamples(pixels: IntArray, w: Int, h: Int): List<Int> {
        val samples = ArrayList<Int>(4)
        val cx = w / 2
        val cy = h / 2
        val inset = (w * 0.05f).roundToInt().coerceAtLeast(4)

        // Top-down along center X
        for (y in 0 until cy) {
            if (((pixels[y * w + cx] ushr 24) and 0xFF) > 210) {
                val sy = (y + inset).coerceAtMost(cy - 1)
                samples.add(pixels[sy * w + cx])
                break
            }
        }
        // Bottom-up along center X
        for (y in h - 1 downTo cy) {
            if (((pixels[y * w + cx] ushr 24) and 0xFF) > 210) {
                val sy = (y - inset).coerceAtLeast(cy + 1)
                samples.add(pixels[sy * w + cx])
                break
            }
        }
        // Left-right along center Y
        for (x in 0 until cx) {
            if (((pixels[cy * w + x] ushr 24) and 0xFF) > 210) {
                val sx = (x + inset).coerceAtMost(cx - 1)
                samples.add(pixels[cy * w + sx])
                break
            }
        }
        // Right-left along center Y
        for (x in w - 1 downTo cx) {
            if (((pixels[cy * w + x] ushr 24) and 0xFF) > 210) {
                val sx = (x - inset).coerceAtLeast(cx + 1)
                samples.add(pixels[cy * w + sx])
                break
            }
        }
        return samples
    }

    private fun findMatchingRimColor(samples: List<Int>): Int? {
        for (candidate in samples) {
            val r = (candidate ushr 16) and 0xFF
            val g = (candidate ushr 8) and 0xFF
            val b = candidate and 0xFF
            val matches = samples.count { colorDist(it, r, g, b) <= 44 }
            if (matches >= 3) return candidate
        }
        return null
    }

    private fun convertExtractedLogoToWhite(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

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
            contrast > 0.36f &&
            (brightPixels.toFloat() / visiblePixels.toFloat()) in 0.04f..0.40f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a == 0) continue

            val finalAlpha = if (hasSmallBrightCutout) {
                val lum = pixelLum(c)
                if (lum > 0.86f) (a * 0.12f).roundToInt() else a
            } else {
                a
            }
            pixels[i] = (finalAlpha shl 24) or (ICON_WHITE and 0x00FFFFFF)
        }

        src.setPixels(pixels, 0, w, 0, 0, w, h)
        return src
    }

    /**
     * Auto-crops tight bounding box of visible logo pixels and scales+centers it
     * consistently so every icon looks bold, uniform, and sharp.
     */
    private fun trimAndCenter(src: Bitmap, targetSize: Int, fillFraction: Float): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (((pixels[row + x] ushr 24) and 0xFF) > 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX <= minX || maxY <= minY) return src

        val bw = maxX - minX + 1
        val bh = maxY - minY + 1
        val maxDim = max(bw, bh).toFloat()
        val desiredDim = targetSize * fillFraction
        val scale = desiredDim / maxDim

        val dstW = (bw * scale).roundToInt().coerceIn(1, targetSize)
        val dstH = (bh * scale).roundToInt().coerceIn(1, targetSize)
        val dstLeft = (targetSize - dstW) / 2
        val dstTop = (targetSize - dstH) / 2

        val out = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            src,
            Rect(minX, minY, maxX + 1, maxY + 1),
            Rect(dstLeft, dstTop, dstLeft + dstW, dstTop + dstH),
            paint
        )
        src.recycle()
        return out
    }

    private fun colorDist(color: Int, r2: Int, g2: Int, b2: Int): Int {
        val dr = abs(((color ushr 16) and 0xFF) - r2)
        val dg = abs(((color ushr 8) and 0xFF) - g2)
        val db = abs((color and 0xFF) - b2)
        return (dr + dg + db) / 3
    }

    private fun pixelLum(color: Int): Float {
        val r = ((color ushr 16) and 0xFF) / 255f
        val g = ((color ushr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    private fun pixelSat(color: Int): Float {
        val r = ((color ushr 16) and 0xFF) / 255f
        val g = ((color ushr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        return if (mx <= 0.001f) 0f else (mx - mn) / mx
    }

    companion object {
        private const val ICON_SIZE_PX = 128
        private const val ICON_WHITE = 0xFFF6F4F0.toInt()
    }
}
