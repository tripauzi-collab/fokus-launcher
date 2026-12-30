package com.fokus.launcher.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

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
                val key = "${activityInfo.packageName}/${activityInfo.name}"
                val cachedIcon = iconCache[key] ?: runCatching {
                    resolveInfo.loadIcon(pm)?.toCompactImageBitmap(ICON_SIZE_PX)
                }.getOrNull()?.also { iconCache[key] = it }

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

    private fun Drawable.toCompactImageBitmap(maxSizePx: Int): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            if (bitmap.width <= maxSizePx && bitmap.height <= maxSizePx) {
                return bitmap.asImageBitmap()
            }
            val scaled = Bitmap.createScaledBitmap(bitmap, maxSizePx, maxSizePx, true)
            return scaled.asImageBitmap()
        }
        val bmp = Bitmap.createBitmap(maxSizePx, maxSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, maxSizePx, maxSizePx)
        draw(canvas)
        return bmp.asImageBitmap()
    }

    companion object {
        // 84px is crisp on 3x density (28dp) while keeping total RAM tiny (~2MB for 100 apps)
        private const val ICON_SIZE_PX = 84
    }
}
