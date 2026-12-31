package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Rect as AndroidRect
import android.graphics.Shader as AndroidShader
import android.graphics.Typeface
import android.view.ViewGroup
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.ui.theme.DisplayBoldFontFamily
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.OswaldFontFamily
import kotlinx.coroutines.delay

@Immutable
data class HomeClockData(
    val greetingText: String,
    val dayHeadlineText: String,
    val fullDateSubText: String,
    val timeSubText: String,
    val shortDateText: String,
    val dayOfMonthText: String,
    val dayPaddedText: String,
    val ordinalText: String,
    val weekdayShortText: String,
    val weekdayFullText: String,
    val monthShortText: String,
    val monthFullText: String,
    val monthNumberText: String,
    val hourText: String,
    val minuteText: String,
    val dayProgressFraction: Float = 0.5f,
    val hourProgressFraction: Float = 0.5f
)

private val CrimsonRed = Color(0xFFE53935)
private val NordicInkBlack = Color(0xFF0A0A0C)
private val QuietLuxuryGold = Color(0xFFE59344)
private val QuietLuxuryGoldSoft = Color(0xFFDAA05E)
private val QuietLuxuryGoldTrack = Color(0xFF2B1C0E)

@Composable
fun HomeScreen(
    clock: HomeClockData,
    batteryPercent: Int,
    isFlashlightOn: Boolean,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeTemplate: (Int) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val swipeThresholdPx = remember(density) { with(density) { 40.dp.toPx() } }
    val horizSwipeThresholdPx = remember(density) { with(density) { 54.dp.toPx() } }
    val edgeGuardPx = remember(density) { with(density) { 36.dp.toPx() } }

    var nestedAccumY by remember { mutableFloatStateOf(0f) }
    var nestedGestureFired by remember { mutableStateOf(false) }

    // Brief 1.3s floating template pill after horizontal swipe (0% idle CPU after fade-out)
    var templateSwipeTick by remember { mutableIntStateOf(0) }
    var lastSwipeDir by remember { mutableIntStateOf(1) }
    var showTemplatePill by remember { mutableStateOf(false) }

    LaunchedEffect(templateSwipeTick) {
        if (templateSwipeTick > 0) {
            showTemplatePill = true
            delay(1300L)
            showTemplatePill = false
        }
    }

    val homeNestedScroll = remember(swipeThresholdPx, onSwipeUp, onSwipeDown) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && !nestedGestureFired && available.y != 0f) {
                    nestedAccumY += available.y
                    if (nestedAccumY < -swipeThresholdPx) {
                        nestedGestureFired = true
                        onSwipeUp()
                    } else if (nestedAccumY > swipeThresholdPx) {
                        nestedGestureFired = true
                        onSwipeDown()
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                nestedAccumY = 0f
                nestedGestureFired = false
                return Velocity.Zero
            }
        }
    }

    val topSafeModifier = if (settings.hideStatusBar) {
        Modifier.windowInsetsPadding(WindowInsets.displayCutout)
    } else {
        Modifier.statusBarsPadding()
    }
    val bottomSafeModifier = if (settings.hideNavBar) {
        Modifier.padding(bottom = 12.dp)
    } else {
        Modifier.navigationBarsPadding()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) {
                            nestedAccumY = 0f
                            nestedGestureFired = false
                        }
                    }
                }
            }
            .pointerInput(settings.doubleTapAction, onDoubleTap, onOpenSettings) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onOpenSettings() }
                )
            }
            // Dedicated Horizontal Theme-Switch Swipe Zone (upper 62% of screen, safely inset from left/right edges)
            .pointerInput(settings.swipeSwitchTemplate, horizSwipeThresholdPx, edgeGuardPx, onSwipeTemplate) {
                if (!settings.swipeSwitchTemplate) return@pointerInput
                var totalX = 0f
                var inThemeZone = false
                var fired = false
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        totalX = 0f
                        fired = false
                        val inHorizSafe = startOffset.x > edgeGuardPx && startOffset.x < (size.width - edgeGuardPx)
                        val inUpperArea = startOffset.y < (size.height * 0.62f)
                        inThemeZone = inHorizSafe && inUpperArea
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (inThemeZone && !fired) {
                            totalX += dragAmount
                            if (totalX < -horizSwipeThresholdPx) {
                                fired = true
                                lastSwipeDir = 1
                                templateSwipeTick += 1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwipeTemplate(1)
                            } else if (totalX > horizSwipeThresholdPx) {
                                fired = true
                                lastSwipeDir = -1
                                templateSwipeTick += 1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwipeTemplate(-1)
                            }
                        }
                    },
                    onDragEnd = {
                        totalX = 0f
                        inThemeZone = false
                        fired = false
                    },
                    onDragCancel = {
                        totalX = 0f
                        inThemeZone = false
                        fired = false
                    }
                )
            }
            .pointerInput(settings.swipeUpAction, settings.swipeDownAction, swipeThresholdPx) {
                var dragTotal = 0f
                var dragFired = false
                detectVerticalDragGestures(
                    onDragStart = {
                        dragTotal = 0f
                        dragFired = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (!dragFired) {
                            dragTotal += dragAmount
                            if (dragTotal < -swipeThresholdPx) {
                                dragFired = true
                                onSwipeUp()
                            } else if (dragTotal > swipeThresholdPx) {
                                dragFired = true
                                onSwipeDown()
                            }
                        }
                    },
                    onDragEnd = {
                        dragTotal = 0f
                        dragFired = false
                    },
                    onDragCancel = {
                        dragTotal = 0f
                        dragFired = false
                    }
                )
            }
    ) {
        val safePadding = Modifier
            .then(topSafeModifier)
            .then(bottomSafeModifier)

        AnimatedContent(
            targetState = settings.template,
            transitionSpec = {
                val enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { width ->
                        (width * 0.10f * lastSwipeDir).toInt()
                    }
                val exit = fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { width ->
                        (-width * 0.08f * lastSwipeDir).toInt()
                    }
                enter togetherWith exit
            },
            label = "home_template_switch"
        ) { activeTemplate ->
            when (activeTemplate) {
                LauncherTemplate.COASTLINE_NOIR -> Box(modifier = Modifier.fillMaxSize().then(safePadding)) {
                    CoastlineNoirHome(
                        clock = clock,
                        favoriteApps = favoriteApps,
                        settings = settings,
                        widgetView = widgetView,
                        nestedScrollConnection = homeNestedScroll,
                        onLaunchApp = onLaunchApp,
                        onToggleFavorite = onToggleFavorite,
                        onHideApp = onHideApp,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstall
                    )
                }

                LauncherTemplate.CRIMSON_CARBON -> Box(modifier = Modifier.fillMaxSize().then(safePadding)) {
                    CrimsonCarbonHome(
                        clock = clock,
                        batteryPercent = batteryPercent,
                        favoriteApps = favoriteApps,
                        settings = settings,
                        widgetView = widgetView,
                        onLaunchApp = onLaunchApp,
                        onToggleFavorite = onToggleFavorite,
                        onHideApp = onHideApp,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstall
                    )
                }

                LauncherTemplate.NORDIC_FOG -> Box(modifier = Modifier.fillMaxSize().then(safePadding)) {
                    NordicFogHome(
                        clock = clock,
                        settings = settings,
                        widgetView = widgetView,
                        onMediaPrev = onMediaPrev,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext
                    )
                }

                LauncherTemplate.OBSIDIAN_PEAK -> Box(modifier = Modifier.fillMaxSize().then(safePadding)) {
                    ObsidianPeakHome(
                        clock = clock,
                        batteryPercent = batteryPercent,
                        favoriteApps = favoriteApps,
                        settings = settings,
                        widgetView = widgetView,
                        nestedScrollConnection = homeNestedScroll,
                        onLaunchApp = onLaunchApp,
                        onToggleFavorite = onToggleFavorite,
                        onHideApp = onHideApp,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstall
                    )
                }

                LauncherTemplate.CUPERTINO_GLASS -> CupertinoGlassHome(
                    clock = clock,
                    isFlashlightOn = isFlashlightOn,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
                    safePadding = safePadding,
                    onLaunchApp = onLaunchApp,
                    onToggleFavorite = onToggleFavorite,
                    onHideApp = onHideApp,
                    onAppInfo = onAppInfo,
                    onUninstall = onUninstall,
                    onToggleFlashlight = onToggleFlashlight,
                    onOpenCamera = onOpenCamera
                )

                LauncherTemplate.TITANIUM_DECK -> Box(modifier = Modifier.fillMaxSize().then(safePadding)) {
                    TitaniumDeckHome(
                        clock = clock,
                        batteryPercent = batteryPercent,
                        isFlashlightOn = isFlashlightOn,
                        favoriteApps = favoriteApps,
                        settings = settings,
                        widgetView = widgetView,
                        nestedScrollConnection = homeNestedScroll,
                        onLaunchApp = onLaunchApp,
                        onToggleFavorite = onToggleFavorite,
                        onHideApp = onHideApp,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstall,
                        onToggleFlashlight = onToggleFlashlight,
                        onOpenCamera = onOpenCamera
                    )
                }
            }
        }

        // Ultra-clean 1.3s floating pill showing active template name + micro dots right after swipe
        AnimatedVisibility(
            visible = showTemplatePill,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(bottomSafeModifier)
                .padding(bottom = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0A0B0F).copy(alpha = 0.82f),
                modifier = Modifier.border(
                    width = 0.8.dp,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(999.dp)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = settings.template.label,
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        LauncherTemplate.entries.forEach { t ->
                            val active = t == settings.template
                            Box(
                                modifier = Modifier
                                    .size(if (active) 6.dp else 4.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) Color.White else Color.White.copy(alpha = 0.34f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 1: COASTLINE NOIR — Pure vertical hero + favorites (zero hint clutter)
 * ========================================================================= */
@Composable
private fun CoastlineNoirHome(
    clock: HomeClockData,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 26.dp, end = 24.dp, top = 22.dp, bottom = 18.dp)
    ) {
        VerticalHeroWidget(
            greetingText = clock.greetingText,
            dayHeadlineText = clock.dayHeadlineText,
            fullDateSubText = clock.fullDateSubText,
            timeSubText = clock.timeSubText,
            textScale = scale,
            modifier = Modifier.padding(top = 4.dp, bottom = 22.dp)
        )

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        if (favoriteApps.isNotEmpty()) {
            Text(
                text = clock.shortDateText,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
                fontFamily = JakartaFontFamily,
                fontSize = (14f * scale).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
            )
        }

        FavoritesVerticalList(
            favoriteApps = favoriteApps,
            settings = settings,
            nestedScrollConnection = nestedScrollConnection,
            onLaunchApp = onLaunchApp,
            onToggleFavorite = onToggleFavorite,
            onHideApp = onHideApp,
            onAppInfo = onAppInfo,
            onUninstall = onUninstall,
            modifier = Modifier.weight(1f)
        )
    }
}

/* =========================================================================
 * TEMPLATE 2: CRIMSON CARBON — Clean carbon 3D wave + red day + hollow month (no hint text)
 * ========================================================================= */
@Composable
private fun CrimsonCarbonHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    val locationLabel = settings.locationTag.trim().ifBlank { "INDONESIA" }.uppercase()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f).padding(top = 6.dp, end = 16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = clock.dayOfMonthText,
                        color = Color.White,
                        fontFamily = OswaldFontFamily,
                        fontSize = (78f * scale).sp,
                        fontWeight = FontWeight.Light,
                        lineHeight = (76f * scale).sp
                    )
                    Text(
                        text = clock.ordinalText,
                        color = Color.White.copy(alpha = 0.88f),
                        fontFamily = OswaldFontFamily,
                        fontSize = (24f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 10.dp, start = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = clock.greetingText.lowercase().replaceFirstChar { it.uppercase() },
                    color = Color.White.copy(alpha = 0.78f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (12.5f * scale).sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp
                )
                Text(
                    text = "${clock.fullDateSubText.lowercase().replaceFirstChar { it.uppercase() }} • Battery $batteryPercent%",
                    color = Color.White.copy(alpha = 0.58f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (11f * scale).sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(top = 3.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.5.dp)
                            .clip(CircleShape)
                            .background(CrimsonRed)
                    )
                    Text(
                        text = locationLabel,
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = OswaldFontFamily,
                        fontSize = (15f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .width(58.dp)
                        .height(1.2.dp)
                        .background(Color.White.copy(alpha = 0.48f))
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                clock.weekdayShortText.uppercase().forEach { ch ->
                    Text(
                        text = ch.toString(),
                        color = CrimsonRed,
                        fontFamily = DisplayBoldFontFamily,
                        fontSize = (42f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (43f * scale).sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(4.5.dp)
                        .background(CrimsonRed)
                )
                Spacer(modifier = Modifier.height(10.dp))

                val strokeStyle = remember(scale) {
                    TextStyle(
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = DisplayBoldFontFamily,
                        fontSize = (42f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (43f * scale).sp,
                        drawStyle = Stroke(width = 4.2f, join = StrokeJoin.Round)
                    )
                }
                clock.monthShortText.uppercase().forEach { ch ->
                    Text(
                        text = ch.toString(),
                        style = strokeStyle
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = clock.timeSubText,
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = OswaldFontFamily,
                    fontSize = (16f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .width(12.dp)
                        .height(68.dp)
                ) {
                    val cx = size.width / 2f
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    val filledH = size.height * (batteryPercent.coerceIn(0, 100) / 100f)
                    val topY = size.height - filledH
                    drawLine(
                        color = Color.White.copy(alpha = 0.78f),
                        start = Offset(cx, topY),
                        end = Offset(cx, size.height),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = CrimsonRed,
                        radius = 5.2f,
                        center = Offset(cx, topY)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "$batteryPercent%",
                    color = Color.White.copy(alpha = 0.78f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (12f * scale).sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        if (favoriteApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                favoriteApps.take(5).forEach { app ->
                    DockIconButton(
                        app = app,
                        iconStyle = settings.iconStyle,
                        crimsonRing = true,
                        onClick = { onLaunchApp(app) },
                        onToggleFavorite = { onToggleFavorite(app.packageName) },
                        onHideApp = { onHideApp(app.packageName) },
                        onAppInfo = { onAppInfo(app.packageName) },
                        onUninstall = { onUninstall(app.packageName) }
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 3: NORDIC FOG — Ultra-clean poster: giant stacked clock + Media strip only
 * (No battery percentage ring, no app dock)
 * ========================================================================= */
@Composable
private fun NordicFogHome(
    clock: HomeClockData,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit
) {
    val scale = settings.heroScale
    val locationLabel = settings.locationTag.trim().ifBlank { "Indonesia" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = clock.dayPaddedText,
                    color = NordicInkBlack,
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (58f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-2.0).sp
                )
                Column {
                    Text(
                        text = locationLabel,
                        color = NordicInkBlack.copy(alpha = 0.88f),
                        fontFamily = JakartaFontFamily,
                        fontSize = (14.5f * scale).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = clock.greetingText.lowercase().replaceFirstChar { it.uppercase() },
                        color = NordicInkBlack.copy(alpha = 0.62f),
                        fontFamily = JakartaFontFamily,
                        fontSize = (12f * scale).sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(152.dp)
                        .height(2.5.dp)
                ) {
                    drawLine(
                        color = NordicInkBlack.copy(alpha = 0.72f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2.8f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                }
                Text(
                    text = clock.monthNumberText,
                    color = NordicInkBlack,
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (18f * scale).sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = clock.weekdayFullText.uppercase(),
                color = NordicInkBlack,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (17f * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.6.sp
            )
            Text(
                text = clock.monthShortText.uppercase(),
                color = NordicInkBlack,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (17f * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.6.sp,
                modifier = Modifier.padding(top = 3.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = clock.hourText,
                color = NordicInkBlack,
                fontFamily = OswaldFontFamily,
                fontSize = (126f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (114f * scale).sp
            )
            Text(
                text = clock.minuteText,
                color = NordicInkBlack,
                fontFamily = OswaldFontFamily,
                fontSize = (126f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (114f * scale).sp
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        // Clean bottom dark Media Control Card only (no battery % ring, no app dock)
        Surface(
            color = Color(0xFF0A0A0C).copy(alpha = 0.78f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
                .border(0.7.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Media Control",
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${clock.shortDateText} • Fokus Audio",
                        color = Color.White.copy(alpha = 0.56f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 11.5.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onMediaPrev, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_skip_prev),
                            contentDescription = "Sebelumnya",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onMediaPlayPause,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = "Putar / Jeda",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = onMediaNext, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_skip_next),
                            contentDescription = "Berikutnya",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 4: OBSIDIAN PEAK — Swiss Bold-Thin Split Clock + Clean List (no hint text)
 * ========================================================================= */
@Composable
private fun ObsidianPeakHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 26.dp, end = 24.dp, top = 26.dp, bottom = 18.dp)
    ) {
        Text(
            text = clock.greetingText.uppercase(),
            color = Color.White.copy(alpha = 0.56f),
            fontFamily = JakartaFontFamily,
            fontSize = (11.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.6.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = clock.hourText,
                color = Color.White,
                fontFamily = OswaldFontFamily,
                fontSize = (88f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (86f * scale).sp
            )
            Text(
                text = ":",
                color = Color.White.copy(alpha = 0.42f),
                fontFamily = OswaldFontFamily,
                fontSize = (76f * scale).sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
            )
            Text(
                text = clock.minuteText,
                color = Color.White.copy(alpha = 0.84f),
                fontFamily = OswaldFontFamily,
                fontSize = (88f * scale).sp,
                fontWeight = FontWeight.Light,
                lineHeight = (86f * scale).sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "${clock.weekdayFullText.uppercase()}  •  ${clock.dayPaddedText} ${clock.monthShortText.uppercase()}  •  $batteryPercent%",
            color = Color.White.copy(alpha = 0.72f),
            fontFamily = JakartaFontFamily,
            fontSize = (12.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .width(64.dp)
                .height(1.5.dp)
                .background(Color.White.copy(alpha = 0.35f))
        )

        Spacer(modifier = Modifier.height(22.dp))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        FavoritesVerticalList(
            favoriteApps = favoriteApps,
            settings = settings,
            nestedScrollConnection = nestedScrollConnection,
            onLaunchApp = onLaunchApp,
            onToggleFavorite = onToggleFavorite,
            onHideApp = onHideApp,
            onAppInfo = onAppInfo,
            onUninstall = onUninstall,
            modifier = Modifier.weight(1f)
        )
    }
}

/* =========================================================================
 * TEMPLATE 5: iOS 26 GLASS — Ultra-Tall Stretched Liquid Glass Clock + Real Pine Depth Mask
 * Layered architecture:
 *   1. MainActivity renders bg_cupertino_glass.jpg (full-bleed misty pine forest)
 *   2. Layer 1 renders crisp top date + giant stretched vector Liquid Glass clock
 *   3. Layer 2 renders bg_cupertino_glass_depth.webp (full-bleed foreground pine peaks IN FRONT of clock!)
 *   4. Layer 3 renders minimal optional favorites + functional Flashlight & Camera corner buttons
 * Zero standby GPU churn: Typeface, Paints, and LinearGradients cached inside drawWithCache.
 * ========================================================================= */
@Composable
private fun CupertinoGlassHome(
    clock: HomeClockData,
    isFlashlightOn: Boolean,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    safePadding: Modifier,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit
) {
    val scaleFactor = (settings.heroScale / 1.12f).coerceIn(0.78f, 1.18f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val clockHeight = (maxHeight * 0.43f * scaleFactor).coerceIn(250.dp, 430.dp)

        // LAYER 1: Top date + Giant Stretched iOS 26 Liquid Glass Clock (BEHIND foreground pine trees)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(safePadding)
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${clock.weekdayShortText}. ${clock.dayOfMonthText} ${clock.monthShortText}",
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.94f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (16f * scaleFactor.coerceIn(0.88f, 1.12f)).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.35f),
                        offset = Offset(0f, 2f),
                        blurRadius = 8f
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Ios26StretchedClock(
                hourText = clock.hourText,
                minuteText = clock.minuteText,
                fontRes = R.font.barlow_condensed_semibold,
                isLiquidGlass = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(clockHeight)
            )
        }

        // LAYER 2: REAL iOS 26 DEPTH EFFECT — foreground pine silhouettes drawn OVER the lower Liquid Glass clock!
        // Uses exact fillMaxSize() + ContentScale.Crop (no safePadding) for sub-pixel alignment with MainActivity background.
        if (settings.useBuiltInWallpaper) {
            Image(
                painter = painterResource(id = R.drawable.bg_cupertino_glass_depth),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // LAYER 3: Clean bottom interactive chrome (IN FRONT of foreground pine silhouettes)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(safePadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                PinnedAndroidWidgetSlot(widgetView = widgetView)
            }

            if (favoriteApps.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    favoriteApps.take(5).forEach { app ->
                        DockIconButton(
                            app = app,
                            iconStyle = settings.iconStyle,
                            crimsonRing = false,
                            onClick = { onLaunchApp(app) },
                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                            onHideApp = { onHideApp(app.packageName) },
                            onAppInfo = { onAppInfo(app.packageName) },
                            onUninstall = { onUninstall(app.packageName) }
                        )
                    }
                }
            }

            // Iconic iOS Lock Screen bottom-left Flashlight & bottom-right Camera buttons
            IosLockBottomCornerBar(
                isFlashlightOn = isFlashlightOn,
                onToggleFlashlight = onToggleFlashlight,
                onOpenCamera = onOpenCamera
            )
        }
    }
}

/* =========================================================================
 * TEMPLATE 6: NOIR GOLD — Quiet Luxury AMOLED Black + Stretched Amber-Gold iOS 26 Clock
 * Strictly 2 quiet-luxury tones (AMOLED Black + Warm Amber Gold), 3 minimalist gold widgets,
 * plus functional Flashlight & Camera corner buttons. 0% idle GPU.
 * ========================================================================= */
@Composable
private fun TitaniumDeckHome(
    clock: HomeClockData,
    batteryPercent: Int,
    isFlashlightOn: Boolean,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit
) {
    val scaleFactor = (settings.heroScale / 1.12f).coerceIn(0.78f, 1.16f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val clockHeight = (maxHeight * 0.365f * scaleFactor).coerceIn(220.dp, 365.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(18.dp))

            // Quiet-luxury warm gold date header (matching "Wednesday, May 20")
            Text(
                text = "${clock.weekdayFullText}, ${clock.monthShortText} ${clock.dayOfMonthText}",
                color = QuietLuxuryGoldSoft,
                fontFamily = JakartaFontFamily,
                fontSize = (16f * scaleFactor.coerceIn(0.88f, 1.12f)).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.25.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Giant Ultra-Tall Stretched Amber-Gold iOS 26 Clock
            Ios26StretchedClock(
                hourText = clock.hourText,
                minuteText = clock.minuteText,
                fontRes = R.font.barlow_condensed_medium,
                isLiquidGlass = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(clockHeight)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.padding(horizontal = 24.dp)) {
                PinnedAndroidWidgetSlot(widgetView = widgetView)
            }

            if (favoriteApps.isNotEmpty()) {
                FavoritesVerticalList(
                    favoriteApps = favoriteApps,
                    settings = settings,
                    nestedScrollConnection = nestedScrollConnection,
                    onLaunchApp = onLaunchApp,
                    onToggleFavorite = onToggleFavorite,
                    onHideApp = onHideApp,
                    onAppInfo = onAppInfo,
                    onUninstall = onUninstall,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 22.dp)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            // Signature Quiet Luxury Monochrome-Gold 3-Widget Lock Screen Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp)
                    .padding(bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Widget 1: Wide Power / Battery bar (quiet luxury warm gold)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(QuietLuxuryGold)
                        )
                        Text(
                            text = "POWER",
                            color = QuietLuxuryGoldSoft.copy(alpha = 0.86f),
                            fontFamily = JakartaFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                    }
                    Text(
                        text = "Battery $batteryPercent%",
                        color = QuietLuxuryGold,
                        fontFamily = JakartaFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(QuietLuxuryGoldTrack)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = batteryPercent.coerceIn(0, 100) / 100f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(QuietLuxuryGold)
                        )
                    }
                }

                // Widget 2: Concentric 3-ring warm gold progress dial (Battery / Day / Hour)
                NoirGoldConcentricRings(
                    outerFraction = batteryPercent.coerceIn(0, 100) / 100f,
                    middleFraction = clock.dayProgressFraction,
                    innerFraction = clock.hourProgressFraction,
                    modifier = Modifier.size(50.dp)
                )

                // Widget 3: Circular smoked-bronze Calendar badge (MON / 6)
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1F140A).copy(alpha = 0.90f))
                        .border(0.8.dp, QuietLuxuryGold.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = clock.weekdayShortText.uppercase(),
                            color = QuietLuxuryGoldSoft.copy(alpha = 0.84f),
                            fontFamily = JakartaFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            lineHeight = 10.sp
                        )
                        Text(
                            text = clock.dayOfMonthText,
                            color = QuietLuxuryGold,
                            fontFamily = JakartaFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Iconic iOS Lock Screen bottom-left Flashlight & bottom-right Camera buttons
            IosLockBottomCornerBar(
                isFlashlightOn = isFlashlightOn,
                onToggleFlashlight = onToggleFlashlight,
                onOpenCamera = onOpenCamera
            )
        }
    }
}

/**
 * Razor-sharp vector ultra-tall stretched iOS 26 Lock Screen clock.
 * Uses Android Paint's native vector textScaleX + drawWithCache so digits render at full
 * vertical pixel resolution (zero stretch blur), colon dots remain perfectly circular,
 * and all shaders/paints are cached per minute (0% standby GPU/CPU).
 */
@Composable
private fun Ios26StretchedClock(
    hourText: String,
    minuteText: String,
    fontRes: Int,
    isLiquidGlass: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val typeface = remember(context, fontRes) {
        runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val colonGap = (w * 0.115f).coerceIn(22.dp.toPx(), 42.dp.toPx())
            val slotW = ((w - colonGap) / 2f).coerceAtLeast(1f)

            val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
                this.typeface = typeface
                style = AndroidPaint.Style.FILL
                textSize = (h * 1.32f).coerceAtLeast(24f)
                textScaleX = 1f
            }

            val refPairW = fillPaint.measureText("88").coerceAtLeast(1f)
            var scaleX = (slotW / refPairW).coerceIn(0.36f, 0.80f)
            fillPaint.textScaleX = scaleX

            var actualHW = fillPaint.measureText(hourText)
            var actualMW = fillPaint.measureText(minuteText)
            val widest = maxOf(actualHW, actualMW)
            if (widest > slotW) {
                scaleX *= (slotW / widest)
                fillPaint.textScaleX = scaleX
                actualHW = fillPaint.measureText(hourText)
                actualMW = fillPaint.measureText(minuteText)
            }

            val refBounds = AndroidRect()
            fillPaint.getTextBounds("28", 0, 2, refBounds)
            val inkH = refBounds.height().toFloat().coerceAtLeast(1f)
            val baselineY = (h + inkH) / 2f - refBounds.bottom
            val inkTop = baselineY + refBounds.top
            val inkBottom = baselineY + refBounds.bottom

            val totalW = actualHW + colonGap + actualMW
            val startX = (w - totalW) / 2f
            val minStartX = startX + actualHW + colonGap
            val colonX = startX + actualHW + colonGap / 2f
            val dotR = (colonGap * 0.255f).coerceIn(5.dp.toPx(), 10.5.dp.toPx())
            val dotTopY = inkTop + inkH * 0.34f
            val dotBotY = inkTop + inkH * 0.66f

            if (isLiquidGlass) {
                // Luminous frosted white upper half -> crystal-clear refractive glass lower half (Ref 1!)
                fillPaint.shader = AndroidLinearGradient(
                    0f, inkTop,
                    0f, inkBottom,
                    intArrayOf(
                        0xF4FFFFFF.toInt(),
                        0xE2FAFCFF.toInt(),
                        0x80EDF2F8.toInt(),
                        0x28E2E8F0.toInt(),
                        0x4AEAF0F8.toInt()
                    ),
                    floatArrayOf(0f, 0.36f, 0.56f, 0.84f, 1f),
                    AndroidShader.TileMode.CLAMP
                )
            } else {
                // Quiet Luxury warm amber-gold editorial sheen (Ref 2!)
                fillPaint.shader = AndroidLinearGradient(
                    0f, inkTop,
                    0f, inkBottom,
                    intArrayOf(
                        0xFFEE9E4E.toInt(),
                        0xFFE59344.toInt(),
                        0xFFD68034.toInt()
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    AndroidShader.TileMode.CLAMP
                )
            }

            val rimPaint = if (isLiquidGlass) {
                AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.SUBPIXEL_TEXT_FLAG).apply {
                    this.typeface = typeface
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = 2.0.dp.toPx()
                    strokeJoin = AndroidPaint.Join.ROUND
                    textSize = fillPaint.textSize
                    textScaleX = scaleX
                    shader = AndroidLinearGradient(
                        startX, inkTop,
                        startX + totalW, inkBottom,
                        intArrayOf(
                            0x80FFFFFF.toInt(),
                            0xB2FFFFFF.toInt(),
                            0xE2FFFFFF.toInt(),
                            0xBDDDE4EE.toInt()
                        ),
                        floatArrayOf(0f, 0.45f, 0.80f, 1f),
                        AndroidShader.TileMode.CLAMP
                    )
                }
            } else {
                null
            }

            val glassDotStroke = Stroke(width = 1.6.dp.toPx())

            onDrawBehind {
                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    nc.drawText(hourText, startX, baselineY, fillPaint)
                    nc.drawText(minuteText, minStartX, baselineY, fillPaint)
                    if (rimPaint != null) {
                        nc.drawText(hourText, startX, baselineY, rimPaint)
                        nc.drawText(minuteText, minStartX, baselineY, rimPaint)
                    }
                }

                // Perfectly circular unstretched colon dots
                if (isLiquidGlass) {
                    // Upper dot: luminous frosted white
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = dotR,
                        center = Offset(colonX, dotTopY)
                    )
                    // Lower dot: crystal translucent glass bubble with crisp specular rim
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = dotR,
                        center = Offset(colonX, dotBotY)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.82f),
                        radius = dotR,
                        center = Offset(colonX, dotBotY),
                        style = glassDotStroke
                    )
                } else {
                    drawCircle(
                        color = QuietLuxuryGold,
                        radius = dotR,
                        center = Offset(colonX, dotTopY)
                    )
                    drawCircle(
                        color = QuietLuxuryGold,
                        radius = dotR,
                        center = Offset(colonX, dotBotY)
                    )
                }
            }
        }
    )
}

/**
 * Monochrome warm-gold 3-ring concentric dial (Battery / Day / Hour) matching Reference 2.
 */
@Composable
private fun NoirGoldConcentricRings(
    outerFraction: Float,
    middleFraction: Float,
    innerFraction: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val ringStroke = 4.2.dp.toPx()
        val gap = 2.6.dp.toPx()
        val rings = listOf(
            Triple(0f, outerFraction.coerceIn(0.04f, 1f), QuietLuxuryGold),
            Triple(ringStroke + gap, middleFraction.coerceIn(0.04f, 1f), QuietLuxuryGold.copy(alpha = 0.82f)),
            Triple((ringStroke + gap) * 2f, innerFraction.coerceIn(0.04f, 1f), QuietLuxuryGold.copy(alpha = 0.64f))
        )
        val strokeStyle = Stroke(width = ringStroke, cap = StrokeCap.Round)

        rings.forEach { (insetBase, fraction, activeColor) ->
            val inset = insetBase + ringStroke / 2f
            val diameter = (minOf(size.width, size.height) - inset * 2f).coerceAtLeast(4f)
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = QuietLuxuryGoldTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = strokeStyle
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = strokeStyle
            )
        }
    }
}

private enum class IosQuickIcon { FLASHLIGHT, CAMERA }

@Composable
private fun IosLockBottomCornerBar(
    isFlashlightOn: Boolean,
    onToggleFlashlight: () -> Unit,
    onOpenCamera: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosLockQuickButton(
                iconType = IosQuickIcon.FLASHLIGHT,
                active = isFlashlightOn,
                onClick = onToggleFlashlight
            )
            IosLockQuickButton(
                iconType = IosQuickIcon.CAMERA,
                active = false,
                onClick = onOpenCamera
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Subtle translucent iPhone Home Indicator pill
        Box(
            modifier = Modifier
                .width(114.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.24f))
        )
    }
}

@Composable
private fun IosLockQuickButton(
    iconType: IosQuickIcon,
    active: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val fillBg = if (active) Color.White.copy(alpha = 0.90f) else Color(0xFF141518).copy(alpha = 0.62f)
    val rimColor = if (active) Color.White else Color.White.copy(alpha = 0.26f)
    val iconTint = if (active) Color(0xFF0A0B0D) else Color.White.copy(alpha = 0.92f)

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(fillBg)
            .border(0.9.dp, rimColor, CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(21.dp)) {
            val s = size.width / 24f
            when (iconType) {
                IosQuickIcon.FLASHLIGHT -> {
                    // Clean iOS Lock Screen flashlight silhouette
                    drawRoundRect(
                        color = iconTint,
                        topLeft = Offset(7.2f * s, 2.2f * s),
                        size = Size(9.6f * s, 3.0f * s),
                        cornerRadius = CornerRadius(1.2f * s, 1.2f * s)
                    )
                    val neck = Path().apply {
                        moveTo(7.4f * s, 6.2f * s)
                        lineTo(16.6f * s, 6.2f * s)
                        lineTo(14.6f * s, 9.6f * s)
                        lineTo(9.4f * s, 9.6f * s)
                        close()
                    }
                    drawPath(neck, color = iconTint)
                    drawRoundRect(
                        color = iconTint,
                        topLeft = Offset(9.4f * s, 9.3f * s),
                        size = Size(5.2f * s, 12.2f * s),
                        cornerRadius = CornerRadius(2.0f * s, 2.0f * s)
                    )
                    // Micro switch button cutout
                    drawCircle(
                        color = if (active) Color.White else Color(0xFF141518),
                        radius = 1.15f * s,
                        center = Offset(12f * s, 13.6f * s)
                    )
                }

                IosQuickIcon.CAMERA -> {
                    // Clean iOS Lock Screen camera silhouette
                    val topHump = Path().apply {
                        moveTo(8.2f * s, 7.2f * s)
                        lineTo(9.5f * s, 4.6f * s)
                        lineTo(14.5f * s, 4.6f * s)
                        lineTo(15.8f * s, 7.2f * s)
                        close()
                    }
                    drawPath(topHump, color = iconTint)
                    drawRoundRect(
                        color = iconTint,
                        topLeft = Offset(2.6f * s, 6.8f * s),
                        size = Size(18.8f * s, 12.8f * s),
                        cornerRadius = CornerRadius(3.2f * s, 3.2f * s)
                    )
                    drawCircle(
                        color = Color(0xFF141518),
                        radius = 3.9f * s,
                        center = Offset(12f * s, 13.2f * s)
                    )
                    drawCircle(
                        color = iconTint,
                        radius = 2.5f * s,
                        center = Offset(12f * s, 13.2f * s)
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesVerticalList(
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep empty space 100% pure & uncluttered when no favorites are pinned
    if (favoriteApps.isEmpty()) {
        Spacer(modifier = modifier.fillMaxWidth())
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(nestedScrollConnection),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(
            items = favoriteApps,
            key = { it.id },
            contentType = { "app" }
        ) { app ->
            AppRow(
                app = app,
                isFavorite = true,
                showIcon = settings.showAppIcons,
                iconStyle = settings.iconStyle,
                iconSizeDp = settings.iconSizeDp,
                fontPreset = settings.fontPreset,
                fontWeightPreset = settings.fontWeightPreset,
                fontSizeSp = settings.menuFontSizeSp,
                animateIcons = settings.animateIcons,
                onClick = { onLaunchApp(app) },
                onToggleFavorite = { onToggleFavorite(app.packageName) },
                onHideApp = { onHideApp(app.packageName) },
                onAppInfo = { onAppInfo(app.packageName) },
                onUninstall = { onUninstall(app.packageName) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIconButton(
    app: AppInfo,
    iconStyle: IconStyle,
    crimsonRing: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var confirmHide by remember { mutableStateOf(false) }

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(if (crimsonRing) 56.dp else 48.dp)
                .clip(CircleShape)
                .then(
                    if (crimsonRing) {
                        Modifier
                            .background(Color.Black.copy(alpha = 0.58f))
                            .border(1.1.dp, CrimsonRed.copy(alpha = 0.48f), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                ),
            contentAlignment = Alignment.Center
        ) {
            FokusAppIcon(
                app = app,
                style = iconStyle,
                size = if (crimsonRing) 34.dp else 36.dp
            )
        }

        if (menuExpanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Hapus dari Favorit") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_pin),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Info Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_info_clean),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAppInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sembunyikan Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_hide),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        confirmHide = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("Uninstall") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_trash_clean),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onUninstall()
                    }
                )
            }
        }

        if (confirmHide) {
            AlertDialog(
                onDismissRequest = { confirmHide = false },
                title = { Text("Sembunyikan ${app.label}?") },
                text = {
                    Text("Aplikasi akan disembunyikan dari layar utama & App Drawer. Kamu bisa memunculkannya lagi kapan saja di Pengaturan → Widget & Aplikasi Tersembunyi.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmHide = false
                            onHideApp()
                        }
                    ) {
                        Text("Sembunyikan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmHide = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}

@Composable
private fun PinnedAndroidWidgetSlot(widgetView: AppWidgetHostView?) {
    if (widgetView != null) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            AndroidView(
                factory = {
                    (widgetView.parent as? ViewGroup)?.removeView(widgetView)
                    widgetView
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun VerticalHeroWidget(
    greetingText: String,
    dayHeadlineText: String,
    fullDateSubText: String,
    timeSubText: String,
    textScale: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .verticalLayout()
            .rotate(-90f)
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = greetingText.uppercase(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                fontFamily = JakartaFontFamily,
                fontSize = (11.5f * textScale).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.2.sp
            )
            Text(
                text = dayHeadlineText.uppercase(),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (46f * textScale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.8.sp,
                lineHeight = (48f * textScale).sp
            )
            Text(
                text = "$fullDateSubText  •  $timeSubText".uppercase(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.64f),
                fontFamily = JakartaFontFamily,
                fontSize = (10.5f * textScale).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp
            )
        }
    }
}

private fun Modifier.verticalLayout() = layout { measurable, constraints ->
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.minHeight,
            maxWidth = constraints.maxHeight,
            minHeight = constraints.minWidth,
            maxHeight = constraints.maxWidth
        )
    )
    layout(placeable.height, placeable.width) {
        placeable.place(
            x = -(placeable.width / 2 - placeable.height / 2),
            y = -(placeable.height / 2 - placeable.width / 2)
        )
    }
}
