package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.HomeFavoritesStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.JakartaFontFamily

/* =========================================================================
 * TEMPLATE 8: LIQUID GLASS (iOS 26 STYLE) — Monumental Stretched Refractive Glass Clock
 * - Crisp top-center date ("Thu 31 Dec") + giant elongated "HH.MM" liquid-glass numerals
 * - Authentic optical refraction of bg_ios_liquid_glass clipped inside stretched vector glyphs,
 *   layered with smoked crystal sheen, inner 3D glass bevel & gleaming specular rim
 * - ZERO bottom camera / Gemini icons (pure clean sculptural obsidian-amber folds)
 * - 0% standby CPU (pure static hardware-accelerated draw, updates 1x/min on ACTION_TIME_TICK)
 * ========================================================================= */
@Composable
fun IosLiquidGlassHome(
    clock: HomeClockData,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavoriteByDelta: (String, Int) -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onToggleMindful: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val dateScale = settings.dateScale
    val clockFactor = (settings.clockScale / 1.22f).coerceIn(0.66f, 1.34f)
    val density = LocalDensity.current

    // Exact iOS lock-screen date format: "Thu 31 Dec"
    val iosDateLine = "${clock.weekdayShortText} ${clock.dayOfMonthText} ${clock.monthShortText}"

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }

        val topSpacerDp = (maxHeight * 0.042f).coerceIn(22.dp, 46.dp)
        val dateHeightApproxDp = (26f * dateScale).coerceIn(20f, 40.dp.value).dp
        val dateToClockGapDp = 8.dp
        val horizPadDp = 18.dp
        val clockBoxHeightDp = (maxHeight * 0.455f * clockFactor).coerceIn(210.dp, maxHeight * 0.62f)

        val clockLeftPx = with(density) { horizPadDp.toPx() }
        val clockTopPx = with(density) { (topSpacerDp + dateHeightApproxDp + dateToClockGapDp).toPx() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizPadDp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(topSpacerDp))

            Text(
                text = iosDateLine,
                color = Color(0xFFF7F7FA),
                style = TextStyle(
                    fontFamily = JakartaFontFamily,
                    fontSize = (20f * dateScale).coerceIn(13f, 32f).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 2f),
                        blurRadius = 10f
                    )
                ),
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(dateToClockGapDp))

            LiquidGlassClockCanvas(
                hourText = clock.hourText,
                minuteText = clock.minuteText,
                useBuiltInWallpaper = settings.useBuiltInWallpaper,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                clockLeftPx = clockLeftPx,
                clockTopPx = clockTopPx,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(clockBoxHeightDp)
            )

            Spacer(modifier = Modifier.weight(1f))

            PinnedAndroidWidgetSlot(widgetView = widgetView)

            when (settings.homeFavoritesStyle) {
                HomeFavoritesStyle.DOTS -> {
                    MinimalDotShortcutBar(
                        favoriteApps = favoriteApps,
                        settings = settings,
                        dotColor = Color(0xFFF4F4F7),
                        ringColor = Color.White.copy(alpha = 0.22f),
                        accentColor = Color(0xFFFF7A3D),
                        onLaunchApp = onLaunchApp,
                        onToggleFavorite = onToggleFavorite,
                        onMoveFavoriteByDelta = onMoveFavoriteByDelta,
                        onOpenReorderFavorites = onOpenReorderFavorites,
                        onToggleMindful = onToggleMindful,
                        onRenameApp = onRenameApp,
                        onHideApp = onHideApp,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstall
                    )
                }
                HomeFavoritesStyle.CLASSIC -> {
                    if (favoriteApps.isNotEmpty()) {
                        val dockApps = favoriteApps.take(if (settings.showAppIcons) 5 else 4)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(
                                if (settings.showAppIcons) 16.dp else 10.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dockApps.forEachIndexed { idx, app ->
                                DockIconButton(
                                    app = app,
                                    showIcon = settings.showAppIcons,
                                    iconStyle = settings.iconStyle,
                                    fontPreset = settings.fontPreset,
                                    crimsonRing = false,
                                    isMindfulGuarded = app.packageName in settings.mindfulPackages,
                                    hasCustomName = app.packageName in settings.customAppLabels,
                                    onClick = { onLaunchApp(app) },
                                    onToggleFavorite = { onToggleFavorite(app.packageName) },
                                    onMoveLeft = if (idx > 0) ({ onMoveFavoriteByDelta(app.packageName, -1) }) else null,
                                    onMoveRight = if (idx < favoriteApps.lastIndex) ({ onMoveFavoriteByDelta(app.packageName, 1) }) else null,
                                    onOpenReorderFavorites = if (favoriteApps.size > 1) onOpenReorderFavorites else null,
                                    onToggleMindful = { onToggleMindful(app.packageName) },
                                    onRenameApp = { newName -> onRenameApp(app.packageName, newName) },
                                    onHideApp = { onHideApp(app.packageName) },
                                    onAppInfo = { onAppInfo(app.packageName) },
                                    onUninstall = { onUninstall(app.packageName) }
                                )
                            }
                        }
                    }
                }
                HomeFavoritesStyle.HIDDEN -> Unit
            }
        }
    }
}

@Composable
private fun LiquidGlassClockCanvas(
    hourText: String,
    minuteText: String,
    useBuiltInWallpaper: Boolean,
    screenWidthPx: Float,
    screenHeightPx: Float,
    clockLeftPx: Float,
    clockTopPx: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Decode lightweight 1/2-scale wallpaper bitmap ONCE for real optical glass refraction
    val refractionBitmap: Bitmap? = remember(context, useBuiltInWallpaper) {
        if (!useBuiltInWallpaper) return@remember null
        runCatching {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 2
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.bg_ios_liquid_glass, opts)
        }.getOrNull()
    }

    val glassTypeface: Typeface = remember(context) {
        runCatching {
            ResourcesCompat.getFont(context, R.font.oswald_bold)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }

    // Memoized Android Paints (zero per-frame allocations!)
    val measurePaint = remember(glassTypeface) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = glassTypeface
            textSize = 240f
        }
    }
    val bitmapPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
    }
    val shadowPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
            color = android.graphics.Color.argb(112, 0, 0, 0)
        }
    }
    val sheenPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.FILL
        }
    }
    val innerBevelPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
        }
    }
    val rimPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
        }
    }

    val hhRaw = remember { AndroidPath() }
    val mmRaw = remember { AndroidPath() }
    val clockPath = remember { AndroidPath() }
    val shadowPath = remember { AndroidPath() }
    val pathMatrix = remember { Matrix() }
    val hhBounds = remember { RectF() }
    val mmBounds = remember { RectF() }
    val bmpSrcRect = remember { Rect() }
    val bmpDstRect = remember { RectF() }

    Canvas(modifier = modifier) {
        val cw = size.width
        val ch = size.height
        if (cw <= 8f || ch <= 8f) return@Canvas

        // 1. Extract exact vector glyph paths for HH and MM
        hhRaw.reset()
        mmRaw.reset()
        measurePaint.getTextPath(hourText, 0, hourText.length, 0f, 0f, hhRaw)
        measurePaint.getTextPath(minuteText, 0, minuteText.length, 0f, 0f, mmRaw)
        hhRaw.computeBounds(hhBounds, true)
        mmRaw.computeBounds(mmBounds, true)
        if (hhBounds.width() <= 1f || mmBounds.width() <= 1f || hhBounds.height() <= 1f) return@Canvas

        val padX = 4.dp.toPx()
        val padY = 4.dp.toPx()
        val availW = (cw - padX * 2f).coerceAtLeast(10f)
        val availH = (ch - padY * 2f).coerceAtLeast(10f)

        // Perfect circular baseline glass dot (like iOS 26 "23.11")
        val dotRadius = (availW * 0.044f).coerceIn(10.dp.toPx(), 18.dp.toPx())
        val dotTotalW = dotRadius * 2f
        val dotSideGap = (availW * 0.022f).coerceIn(5.dp.toPx(), 11.dp.toPx())

        val digitsAvailW = (availW - dotTotalW - dotSideGap * 2f).coerceAtLeast(10f)
        val rawDigitsW = hhBounds.width() + mmBounds.width()
        val rawDigitsH = maxOf(hhBounds.height(), mmBounds.height())

        // Independent horizontal & vertical scaling produces the iconic ultra-tall stretched iOS 26 silhouette!
        val scaleX = digitsAvailW / rawDigitsW
        val scaleY = availH / rawDigitsH

        val hhScaledW = hhBounds.width() * scaleX
        val mmScaledW = mmBounds.width() * scaleX
        val totalClusterW = hhScaledW + dotSideGap + dotTotalW + dotSideGap + mmScaledW
        val startX = (cw - totalClusterW) / 2f
        val targetTopY = padY
        val baselineY = padY + availH

        clockPath.reset()

        // Transform HH into final tall stretched position
        pathMatrix.reset()
        pathMatrix.postTranslate(-hhBounds.left, -hhBounds.top)
        pathMatrix.postScale(scaleX, scaleY)
        pathMatrix.postTranslate(startX, targetTopY)
        hhRaw.transform(pathMatrix)
        clockPath.addPath(hhRaw)

        // Add perfectly round baseline Liquid Glass period dot "."
        val dotCx = startX + hhScaledW + dotSideGap + dotRadius
        val dotCy = baselineY - dotRadius
        clockPath.addCircle(dotCx, dotCy, dotRadius, AndroidPath.Direction.CW)

        // Transform MM into final tall stretched position
        val mmStartX = startX + hhScaledW + dotSideGap + dotTotalW + dotSideGap
        pathMatrix.reset()
        pathMatrix.postTranslate(-mmBounds.left, -mmBounds.top)
        pathMatrix.postScale(scaleX, scaleY)
        pathMatrix.postTranslate(mmStartX, targetTopY)
        mmRaw.transform(pathMatrix)
        clockPath.addPath(mmRaw)

        drawIntoCanvas { composeCanvas ->
            val native = composeCanvas.nativeCanvas

            // 2. Soft Ambient Depth Shadow Behind Glass Numerals
            shadowPath.reset()
            shadowPath.set(clockPath)
            shadowPath.offset(2.5.dp.toPx(), 6.dp.toPx())
            native.drawPath(shadowPath, shadowPaint)

            // 3. Clip to Glass Numerals + Draw Optically Refracted & Magnified Wallpaper Inside!
            native.save()
            native.clipPath(clockPath)

            if (refractionBitmap != null && screenWidthPx > 0f && screenHeightPx > 0f) {
                val bw = refractionBitmap.width.toFloat()
                val bh = refractionBitmap.height.toFloat()
                // Match ContentScale.Crop of full screen, then apply subtle 1.10x optical glass magnification + bend!
                val cropScale = maxOf(screenWidthPx / bw, screenHeightPx / bh)
                val glassZoom = 1.10f
                val drawW = bw * cropScale * glassZoom
                val drawH = bh * cropScale * glassZoom

                val screenLeftInCanvas = -clockLeftPx - (drawW - screenWidthPx) / 2f + 12.dp.toPx()
                val screenTopInCanvas = -clockTopPx - (drawH - screenHeightPx) / 2f - 10.dp.toPx()

                bmpSrcRect.set(0, 0, refractionBitmap.width, refractionBitmap.height)
                bmpDstRect.set(
                    screenLeftInCanvas,
                    screenTopInCanvas,
                    screenLeftInCanvas + drawW,
                    screenTopInCanvas + drawH
                )
                native.drawBitmap(refractionBitmap, bmpSrcRect, bmpDstRect, bitmapPaint)
            }

            // 4. Smoked Translucent Liquid Glass Sheen (frosted depth + internal reflection bands)
            sheenPaint.shader = LinearGradient(
                0f,
                0f,
                cw * 0.25f,
                ch,
                intArrayOf(
                    android.graphics.Color.argb(if (refractionBitmap != null) 84 else 112, 245, 248, 255),
                    android.graphics.Color.argb(if (refractionBitmap != null) 58 else 82, 165, 174, 190),
                    android.graphics.Color.argb(if (refractionBitmap != null) 94 else 118, 22, 25, 32),
                    android.graphics.Color.argb(if (refractionBitmap != null) 62 else 88, 128, 136, 152),
                    android.graphics.Color.argb(if (refractionBitmap != null) 78 else 104, 232, 238, 248)
                ),
                floatArrayOf(0f, 0.20f, 0.52f, 0.80f, 1f),
                Shader.TileMode.CLAMP
            )
            native.drawRect(0f, 0f, cw, ch, sheenPaint)

            // 5. Inner 3D Glass Bevel Thickness (gives authentic thick Apple Liquid Glass edge refraction!)
            innerBevelPaint.strokeWidth = 5.5.dp.toPx()
            innerBevelPaint.shader = LinearGradient(
                0f,
                0f,
                cw * 0.7f,
                ch,
                intArrayOf(
                    android.graphics.Color.argb(72, 255, 255, 255),
                    android.graphics.Color.argb(24, 255, 255, 255),
                    android.graphics.Color.argb(56, 0, 0, 0),
                    android.graphics.Color.argb(46, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            native.drawPath(clockPath, innerBevelPaint)

            native.restore()

            // 6. Razor-Sharp Specular Liquid Glass Outer Rim Highlight
            rimPaint.strokeWidth = 1.45.dp.toPx()
            rimPaint.shader = LinearGradient(
                0f,
                0f,
                cw,
                ch,
                intArrayOf(
                    android.graphics.Color.argb(205, 255, 255, 255),
                    android.graphics.Color.argb(95, 218, 224, 235),
                    android.graphics.Color.argb(48, 148, 158, 174),
                    android.graphics.Color.argb(120, 236, 240, 248),
                    android.graphics.Color.argb(185, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.26f, 0.52f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
            native.drawPath(clockPath, rimPaint)
        }
    }
}
