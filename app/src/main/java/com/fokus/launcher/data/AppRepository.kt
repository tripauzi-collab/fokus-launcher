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
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.fokus.launcher.ui.MinimalVectorIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class AppRepository(private val context: Context) {

    private data class CachedAppVisual(
        val iconBitmap: ImageBitmap?,
        val monochromeBitmap: ImageBitmap?,
        val accentColorArgb: Int,
        val secondaryColorArgb: Int
    )

    private val visualCache = ConcurrentHashMap<String, CachedAppVisual>()

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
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
                val appInfo = activityInfo.applicationInfo
                val category = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appInfo.category
                } else {
                    -1
                }
                val label = resolveInfo.loadLabel(pm)?.toString()?.trim().orEmpty()
                    .ifEmpty { activityInfo.packageName }
                val cacheKey = "${activityInfo.packageName}/${activityInfo.name}"

                val visual = visualCache[cacheKey] ?: runCatching {
                    val drawable = resolveInfo.loadIcon(pm)
                    val fullBmp = drawable?.let { renderNormalizedOriginal(it, ICON_SIZE_PX) }
                    val monoBmp = drawable?.let { renderOfficialMonochrome(it, ICON_SIZE_PX) }
                    val (accent, secondary) = extractLuxuryColors(fullBmp, activityInfo.packageName)
                    CachedAppVisual(
                        iconBitmap = fullBmp?.asImageBitmap(),
                        monochromeBitmap = monoBmp?.asImageBitmap(),
                        accentColorArgb = accent,
                        secondaryColorArgb = secondary
                    )
                }.getOrDefault(
                    CachedAppVisual(
                        iconBitmap = null,
                        monochromeBitmap = null,
                        accentColorArgb = fallbackPalette(activityInfo.packageName).first,
                        secondaryColorArgb = fallbackPalette(activityInfo.packageName).second
                    )
                ).also { visualCache[cacheKey] = it }

                val orbVariant = abs(activityInfo.packageName.hashCode()) % ORB_VARIANT_COUNT
                val glyphKey = MinimalVectorIcons.resolveGlyphKey(
                    packageName = activityInfo.packageName,
                    label = label,
                    category = category
                )

                AppInfo(
                    label = label,
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    category = category,
                    accentColorArgb = visual.accentColorArgb,
                    secondaryColorArgb = visual.secondaryColorArgb,
                    glyphKey = glyphKey,
                    orbVariant = orbVariant,
                    iconBitmap = visual.iconBitmap,
                    monochromeBitmap = visual.monochromeBitmap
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

    /**
     * Renders the original icon and trims uneven transparent padding so every app icon
     * fills a clean, consistent bounding box when packaged inside Dark Glass or Squircle.
     */
    private fun renderNormalizedOriginal(drawable: Drawable, size: Int): Bitmap {
        val raw = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(raw)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return trimAndCenter(raw, size, fillFraction = 0.94f)
    }

    /**
     * Uses ONLY genuine Android 13+ Material You monochrome vectors supplied by the app.
     * Never uses destructive raster Sobel or HyperOS pixel-stripping hacks.
     */
    private fun renderOfficialMonochrome(drawable: Drawable, size: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        if (drawable !is AdaptiveIconDrawable) return null
        val mono = drawable.monochrome ?: return null

        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pad = -(size * 0.16f).roundToInt()
        val cloned = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
        cloned.colorFilter = PorterDuffColorFilter(ICON_WHITE, PorterDuff.Mode.SRC_IN)
        cloned.setBounds(pad, pad, size - pad, size - pad)
        cloned.draw(canvas)
        return trimAndCenter(bmp, size, fillFraction = 0.80f)
    }

    /**
     * Extracts the app's dominant vibrant hue and harmonizes it into a luminous
     * luxury jewel-tone gradient pair (primary + analogous +28° companion) for Orbit Bulat
     * and Dark Glass ambient glow. Neutral/monochrome apps receive a curated designer pair.
     */
    private fun extractLuxuryColors(bitmap: Bitmap?, packageName: String): Pair<Int, Int> {
        if (bitmap == null) return fallbackPalette(packageName)

        val small = Bitmap.createScaledBitmap(bitmap, 36, 36, true)
        val pixels = IntArray(36 * 36)
        small.getPixels(pixels, 0, 36, 0, 0, 36, 36)
        if (small !== bitmap) small.recycle()

        val hueWeights = FloatArray(36)
        val hueSatSum = FloatArray(36)
        val hsv = FloatArray(3)
        var totalVibrantWeight = 0f

        for (c in pixels) {
            val a = (c ushr 24) and 0xFF
            if (a < 180) continue
            Color.colorToHSV(c, hsv)
            val s = hsv[1]
            val v = hsv[2]
            if (s < 0.22f || v < 0.20f) continue
            val bin = ((hsv[0] / 10f).toInt()).coerceIn(0, 35)
            val weight = s * s * v
            hueWeights[bin] += weight
            hueSatSum[bin] += s * weight
            totalVibrantWeight += weight
        }

        if (totalVibrantWeight < 4.5f) {
            return fallbackPalette(packageName)
        }

        var bestBin = 0
        var bestWeight = -1f
        for (i in hueWeights.indices) {
            if (hueWeights[i] > bestWeight) {
                bestWeight = hueWeights[i]
                bestBin = i
            }
        }

        val primaryHue = (bestBin * 10f + 5f) % 360f
        val avgSat = if (bestWeight > 0f) hueSatSum[bestBin] / bestWeight else 0.72f
        val primarySat = avgSat.coerceIn(0.58f, 0.84f)
        val primaryVal = 0.94f

        val secondaryHue = (primaryHue + 30f) % 360f
        val secondarySat = (primarySat * 0.82f).coerceIn(0.45f, 0.76f)
        val secondaryVal = 0.76f

        val primary = Color.HSVToColor(floatArrayOf(primaryHue, primarySat, primaryVal))
        val secondary = Color.HSVToColor(floatArrayOf(secondaryHue, secondarySat, secondaryVal))
        return primary to secondary
    }

    private fun fallbackPalette(packageName: String): Pair<Int, Int> {
        val idx = abs(packageName.hashCode()) % LUXURY_NEUTRAL_PALETTE.size
        return LUXURY_NEUTRAL_PALETTE[idx]
    }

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

    companion object {
        private const val ICON_SIZE_PX = 128
        private const val ICON_WHITE = 0xFFF6F4F0.toInt()
        private const val ORB_VARIANT_COUNT = 8

        // Curated luminous designer tones for neutral/black-white app icons
        private val LUXURY_NEUTRAL_PALETTE = listOf(
            0xFFE2E8F0.toInt() to 0xFF94A3B8.toInt(), // Titanium Ice
            0xFF38BDF8.toInt() to 0xFF6366F1.toInt(), // Aurora Sky
            0xFFF43F5E.toInt() to 0xFFFB7185.toInt(), // Crimson Rose
            0xFF34D399.toInt() to 0xFF14B8A6.toInt(), // Emerald Mint
            0xFFFBBF24.toInt() to 0xFFF97316.toInt(), // Solar Amber
            0xFFA78BFA.toInt() to 0xFFEC4899.toInt(), // Amethyst Glow
            0xFF22D3EE.toInt() to 0xFF3B82F6.toInt(), // Glacier Cyan
            0xFFFB923C.toInt() to 0xFFE11D48.toInt()  // Sunset Coral
        )
    }
}
