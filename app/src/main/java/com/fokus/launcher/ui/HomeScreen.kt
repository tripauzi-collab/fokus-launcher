package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.GestureAction
import com.fokus.launcher.data.HomeFavoritesStyle
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.data.PomodoroPhase
import com.fokus.launcher.ui.theme.DisplayBoldFontFamily
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.OswaldFontFamily
import com.fokus.launcher.ui.theme.SoraFontFamily
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily
import com.fokus.launcher.ui.theme.resolveFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
    val hour24: Int = 12,
    val minuteOfHour: Int = 0,
    val dayProgressFraction: Float = 0.5f,
    val hourProgressFraction: Float = 0.5f
)

private val CrimsonRed = Color(0xFFE53935)
private val NordicInkBlack = Color(0xFF0A0A0C)
private val SignalAmber = Color(0xFFE5A052)
private val KyotoVermilion = Color(0xFFC93B2B)
private val ChronoRed = Color(0xFFEF4444)

@Composable
fun HomeScreen(
    clock: HomeClockData,
    isActivityResumed: Boolean,
    batteryPercent: Int,
    ambientState: AmbientDeviceState,
    cornerFeedbackText: String?,
    focusTimerRemainingMins: Int?,
    focusSessionsTodayCount: Int,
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
    onUninstall: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPomodoroSettings: () -> Unit,
    onJumpToPomodoroTemplate: () -> Unit,
    onSelectPomodoroPhase: (PomodoroPhase) -> Unit,
    onNudgePomodoroMinutes: (Int) -> Unit,
    onStartFocusTimer: (Int, Boolean) -> Unit,
    onPauseFocusTimer: () -> Unit,
    onResumeFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onFocusSessionCompleted: () -> Unit,
    onSwipeTemplate: (Int) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onOpenMusicApp: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    onOpenAirplaneSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    onBottomLeftCornerAction: () -> Unit,
    onBottomRightCornerAction: () -> Unit,
    onTopLeftCornerAction: () -> Unit,
    onTopRightCornerAction: () -> Unit,
    onBottomSwipeLeft: () -> Unit,
    onBottomSwipeRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val swipeThresholdPx = remember(density) { with(density) { 40.dp.toPx() } }
    val horizSwipeThresholdPx = remember(density) { with(density) { 54.dp.toPx() } }
    val edgeGuardPx = remember(density) { with(density) { 36.dp.toPx() } }
    val cornerZoneWidthPx = remember(density) { with(density) { 114.dp.toPx() } }
    val cornerZoneHeightPx = remember(density) { with(density) { 126.dp.toPx() } }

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
        Modifier.padding(bottom = 10.dp)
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
            .pointerInput(
                settings.doubleTapAction,
                settings.cornerShortcutsEnabled,
                settings.bottomLeftCornerAction,
                settings.bottomRightCornerAction,
                settings.topLeftCornerAction,
                settings.topRightCornerAction,
                cornerZoneWidthPx,
                cornerZoneHeightPx,
                onDoubleTap,
                onBottomLeftCornerAction,
                onBottomRightCornerAction,
                onTopLeftCornerAction,
                onTopRightCornerAction,
                onOpenSettings
            ) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        val inBottomBand = tapOffset.y >= (size.height - cornerZoneHeightPx)
                        val inTopBand = tapOffset.y <= cornerZoneHeightPx
                        if (settings.cornerShortcutsEnabled && inBottomBand) {
                            when {
                                tapOffset.x <= cornerZoneWidthPx &&
                                    settings.bottomLeftCornerAction != GestureAction.NONE -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onBottomLeftCornerAction()
                                }
                                tapOffset.x >= (size.width - cornerZoneWidthPx) &&
                                    settings.bottomRightCornerAction != GestureAction.NONE -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onBottomRightCornerAction()
                                }
                                else -> onDoubleTap()
                            }
                        } else if (settings.cornerShortcutsEnabled && inTopBand) {
                            when {
                                tapOffset.x <= cornerZoneWidthPx &&
                                    settings.topLeftCornerAction != GestureAction.NONE -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTopLeftCornerAction()
                                }
                                tapOffset.x >= (size.width - cornerZoneWidthPx) &&
                                    settings.topRightCornerAction != GestureAction.NONE -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTopRightCornerAction()
                                }
                                else -> onDoubleTap()
                            }
                        } else {
                            onDoubleTap()
                        }
                    },
                    onLongPress = { onOpenSettings() }
                )
            }
            // Dedicated Horizontal Swipe Zones (inset 36.dp from left/right edges so Alphabet Rails & Back stay clear):
            // - Upper 62% (top of phone): ALWAYS switches templates consistently (including Portrait & Landscape Pomodoro!)
            // - Lower 38% (thumb zone): independently configurable Swipe-Left & Swipe-Right quick shortcuts!
            .pointerInput(
                settings.swipeSwitchTemplate,
                settings.bottomSwipeAction,
                settings.bottomSwipeRightAction,
                settings.template,
                horizSwipeThresholdPx,
                edgeGuardPx,
                onSwipeTemplate,
                onBottomSwipeLeft,
                onBottomSwipeRight
            ) {
                val canSwitchTemplate = settings.swipeSwitchTemplate
                val canBottomLeft = settings.bottomSwipeAction != GestureAction.NONE
                val canBottomRight = settings.bottomSwipeRightAction != GestureAction.NONE
                if (!canSwitchTemplate && !canBottomLeft && !canBottomRight) return@pointerInput
                var totalX = 0f
                var inUpperZone = false
                var inLowerZone = false
                var fired = false
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        totalX = 0f
                        fired = false
                        val inHorizSafe = startOffset.x > edgeGuardPx && startOffset.x < (size.width - edgeGuardPx)
                        val splitY = size.height * 0.62f
                        inUpperZone = inHorizSafe && canSwitchTemplate && startOffset.y < splitY
                        inLowerZone = inHorizSafe && (canBottomLeft || canBottomRight) && startOffset.y >= splitY
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (!fired) {
                            if (inUpperZone) {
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
                            } else if (inLowerZone) {
                                totalX += dragAmount
                                if (totalX < -horizSwipeThresholdPx && canBottomLeft) {
                                    fired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onBottomSwipeLeft()
                                } else if (totalX > horizSwipeThresholdPx && canBottomRight) {
                                    fired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onBottomSwipeRight()
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        totalX = 0f
                        inUpperZone = false
                        inLowerZone = false
                        fired = false
                    },
                    onDragCancel = {
                        totalX = 0f
                        inUpperZone = false
                        inLowerZone = false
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
            .then(topSafeModifier)
            .then(bottomSafeModifier)
    ) {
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
                LauncherTemplate.COASTLINE_NOIR -> CoastlineNoirHome(
                    clock = clock,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
                    nestedScrollConnection = homeNestedScroll,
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

                LauncherTemplate.CRIMSON_CARBON -> CrimsonCarbonHome(
                    clock = clock,
                    batteryPercent = batteryPercent,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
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

                LauncherTemplate.NORDIC_FOG -> NordicFogHome(
                    clock = clock,
                    settings = settings,
                    widgetView = widgetView,
                    onMediaPrev = onMediaPrev,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext
                )

                LauncherTemplate.NOIR_SIGNAL -> NoirSignalHome(
                    clock = clock,
                    batteryPercent = batteryPercent,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
                    nestedScrollConnection = homeNestedScroll,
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

                LauncherTemplate.KYOTO_PAPER -> KyotoPaperHome(
                    clock = clock,
                    batteryPercent = batteryPercent,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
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

                LauncherTemplate.CHRONO_NOIR -> ChronoNoirHome(
                    clock = clock,
                    batteryPercent = batteryPercent,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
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

                LauncherTemplate.DYNAMIC_SKY -> DynamicSkyHome(
                    clock = clock,
                    batteryPercent = batteryPercent,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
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

                LauncherTemplate.IOS_GLASS -> IosLiquidGlassHome(
                    clock = clock,
                    favoriteApps = favoriteApps,
                    settings = settings,
                    widgetView = widgetView,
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

                LauncherTemplate.POMODORO_PORTRAIT -> PomodoroPortraitHome(
                    clock = clock,
                    isActivityResumed = isActivityResumed,
                    sessionsTodayCount = focusSessionsTodayCount,
                    settings = settings,
                    onSelectPhase = onSelectPomodoroPhase,
                    onNudgeMinutes = onNudgePomodoroMinutes,
                    onStartTimer = onStartFocusTimer,
                    onPauseTimer = onPauseFocusTimer,
                    onResumeTimer = onResumeFocusTimer,
                    onResetTimer = onResetFocusTimer,
                    onSessionCompleted = onFocusSessionCompleted,
                    onOpenPomodoroSettings = onOpenPomodoroSettings
                )

                LauncherTemplate.POMODORO_LANDSCAPE -> PomodoroLandscapeHome(
                    clock = clock,
                    batteryPercent = batteryPercent,
                    isActivityResumed = isActivityResumed,
                    sessionsTodayCount = focusSessionsTodayCount,
                    settings = settings,
                    onSelectPhase = onSelectPomodoroPhase,
                    onNudgeMinutes = onNudgePomodoroMinutes,
                    onStartTimer = onStartFocusTimer,
                    onPauseTimer = onPauseFocusTimer,
                    onResumeTimer = onResumeFocusTimer,
                    onResetTimer = onResetFocusTimer,
                    onSessionCompleted = onFocusSessionCompleted,
                    onOpenPomodoroSettings = onOpenPomodoroSettings
                )
            }
        }

        // Top Contextual Ambient Whispers (Silent Status alerts + Smart Charging pill — 100% invisible when idle!)
        AmbientTopWhispers(
            ambient = ambientState,
            settings = settings,
            onOpenDndSettings = onOpenDndSettings,
            onOpenHotspotSettings = onOpenHotspotSettings,
            onOpenAirplaneSettings = onOpenAirplaneSettings,
            onOpenBatterySettings = onOpenBatterySettings,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Whisper-quiet active Focus Timer pill ONLY shown on NON-Pomodoro templates while timer runs
        if (focusTimerRemainingMins != null && !settings.template.isPomodoro) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 20.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF0A0B0F).copy(alpha = 0.78f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
                    .clickable { onJumpToPomodoroTemplate() }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF6EE7B7))
                )
                Text(
                    text = "FOKUS • ${focusTimerRemainingMins}m",
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = JakartaFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
            }
        }

        // Bottom Auto-Hide Dynamic Music Capsule (appears ONLY while music plays, hides cleanly when silent!)
        AmbientMusicCapsule(
            isMusicActive = ambientState.isMusicActive,
            settings = settings,
            onMediaPrev = onMediaPrev,
            onMediaPlayPause = onMediaPlayPause,
            onMediaNext = onMediaNext,
            onOpenMusicApp = onOpenMusicApp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Brief 1.1s whisper confirmation when an Invisible Corner Shortcut fires
        CornerActionWhisperToast(
            message = cornerFeedbackText,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Ultra-clean 1.3s floating pill showing active template name + micro dots right after swipe
        AnimatedVisibility(
            visible = showTemplatePill,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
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
    onMoveFavoriteByDelta: (String, Int) -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onToggleMindful: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    val dateScale = settings.dateScale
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
            dateScale = dateScale,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
        )

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        when (settings.homeFavoritesStyle) {
            HomeFavoritesStyle.CLASSIC -> {
                if (favoriteApps.isNotEmpty()) {
                    Text(
                        text = clock.shortDateText,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
                        fontFamily = JakartaFontFamily,
                        fontSize = (14f * dateScale).sp,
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
                    onMoveFavoriteByDelta = onMoveFavoriteByDelta,
                    onOpenReorderFavorites = onOpenReorderFavorites,
                    onToggleMindful = onToggleMindful,
                    onRenameApp = onRenameApp,
                    onHideApp = onHideApp,
                    onAppInfo = onAppInfo,
                    onUninstall = onUninstall,
                    modifier = Modifier.weight(1f)
                )
            }
            HomeFavoritesStyle.DOTS -> {
                Spacer(modifier = Modifier.weight(1f))
                MinimalDotShortcutBar(
                    favoriteApps = favoriteApps,
                    settings = settings,
                    dotColor = Color(0xFFF3F1EC),
                    ringColor = Color.White.copy(alpha = 0.22f),
                    accentColor = Color.White,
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
            HomeFavoritesStyle.HIDDEN -> {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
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
    onMoveFavoriteByDelta: (String, Int) -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onToggleMindful: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    val clockScale = settings.clockScale
    val dateScale = settings.dateScale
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
                        fontSize = (78f * dateScale).coerceIn(52f, 134f).sp,
                        fontWeight = FontWeight.Light,
                        lineHeight = (76f * dateScale).coerceIn(50f, 130f).sp
                    )
                    Text(
                        text = clock.ordinalText,
                        color = Color.White.copy(alpha = 0.88f),
                        fontFamily = OswaldFontFamily,
                        fontSize = (24f * dateScale).coerceIn(16f, 40f).sp,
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
                    fontSize = (11f * dateScale).coerceIn(9.5f, 18f).sp,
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

                Spacer(modifier = Modifier.height(18.dp))

                // Prominent independently scalable digital clock in Crimson Carbon
                Text(
                    text = "${clock.hourText}:${clock.minuteText}",
                    color = Color.White.copy(alpha = 0.95f),
                    fontFamily = OswaldFontFamily,
                    fontSize = (54f * clockScale).coerceIn(34f, 96f).sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = (54f * clockScale).coerceIn(34f, 96f).sp,
                    letterSpacing = 1.2.sp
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
                        fontSize = (42f * dateScale).coerceIn(28f, 68f).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (43f * dateScale).coerceIn(29f, 70f).sp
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

                val strokeStyle = remember(dateScale) {
                    TextStyle(
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = DisplayBoldFontFamily,
                        fontSize = (42f * dateScale).coerceIn(28f, 68f).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (43f * dateScale).coerceIn(29f, 70f).sp,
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
                    fontSize = (17f * clockScale).coerceIn(13f, 30f).sp,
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

        when (settings.homeFavoritesStyle) {
            HomeFavoritesStyle.DOTS -> {
                MinimalDotShortcutBar(
                    favoriteApps = favoriteApps,
                    settings = settings,
                    dotColor = Color(0xFFF5F3F0),
                    ringColor = CrimsonRed.copy(alpha = 0.44f),
                    accentColor = CrimsonRed,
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
                            if (settings.showAppIcons) 18.dp else 10.dp,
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
                                crimsonRing = true,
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
    val clockScale = settings.clockScale
    val dateScale = settings.dateScale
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
                    fontSize = (58f * dateScale).coerceIn(38f, 96f).sp,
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

            val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f) }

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
                        pathEffect = dashEffect
                    )
                }
                Text(
                    text = clock.monthNumberText,
                    color = NordicInkBlack,
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (18f * dateScale).coerceIn(13f, 30f).sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = clock.weekdayFullText.uppercase(),
                color = NordicInkBlack,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (17f * dateScale).coerceIn(12f, 29f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.6.sp
            )
            Text(
                text = clock.monthShortText.uppercase(),
                color = NordicInkBlack,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (17f * dateScale).coerceIn(12f, 29f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.6.sp,
                modifier = Modifier.padding(top = 3.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            val giantClockVal = (168f * clockScale).coerceIn(106f, 260f)
            val tightDigitGap = (giantClockVal * 0.032f).coerceIn(4f, 10f).dp
            TightOswaldNumber(
                text = clock.hourText,
                fontSizeSp = giantClockVal,
                color = NordicInkBlack
            )
            Spacer(modifier = Modifier.height(tightDigitGap))
            TightOswaldNumber(
                text = clock.minuteText,
                fontSizeSp = giantClockVal,
                color = NordicInkBlack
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
 * TEMPLATE 4: NOIR SIGNAL — Swiss Brutalist Solid+Hollow Poster + Amber Precision Gauge
 * Monumental solid HH + offset hollow MM + rotated vertical weekday + ribbed dark aluminum wave
 * ========================================================================= */
@Composable
private fun NoirSignalHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    nestedScrollConnection: NestedScrollConnection,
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
    val clockScale = settings.clockScale
    val dateScale = settings.dateScale
    val density = LocalDensity.current
    val strokePx = remember(density) { with(density) { 2.1.dp.toPx() } }
    val locationLabel = settings.locationTag.trim().ifBlank { "INDONESIA" }.uppercase()
    val yearText = clock.fullDateSubText.substringAfterLast(" ").ifBlank { "2026" }

    val clockSp = (114f * clockScale).coerceIn(78f, 196f)
    val clockLineSp = (100f * clockScale).coerceIn(68f, 174f)

    val hollowMinuteStyle = remember(clockSp, clockLineSp, strokePx) {
        TextStyle(
            color = Color.White.copy(alpha = 0.94f),
            fontFamily = OswaldFontFamily,
            fontSize = clockSp.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = clockLineSp.sp,
            letterSpacing = (-2).sp,
            drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 18.dp)
    ) {
        // Technical Swiss Masthead Bar: Solid Amber Date Pill + 10-Segment Battery Tick Meter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SignalAmber)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${clock.weekdayShortText.uppercase()} ${clock.dayPaddedText}",
                        color = Color(0xFF0A0A0C),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = (11.5f * dateScale).coerceIn(9.5f, 19f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                }
                Text(
                    text = "${clock.monthShortText.uppercase()} $yearText",
                    color = Color.White.copy(alpha = 0.80f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = (12f * dateScale).coerceIn(10f, 20f).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.0.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(48.dp)
                        .height(10.dp)
                ) {
                    val segments = 10
                    val gap = 2.4.dp.toPx()
                    val segW = (size.width - gap * (segments - 1)) / segments
                    val filled = ((batteryPercent.coerceIn(0, 100) + 5) / 10).coerceIn(1, segments)
                    for (i in 0 until segments) {
                        val x = i * (segW + gap)
                        val barColor = when {
                            i == filled - 1 -> SignalAmber
                            i < filled -> Color.White.copy(alpha = 0.84f)
                            else -> Color.White.copy(alpha = 0.18f)
                        }
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, 0f),
                            size = Size(segW, size.height),
                            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                        )
                    }
                }
                Text(
                    text = "$batteryPercent%",
                    color = Color.White.copy(alpha = 0.74f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Balanced 2-Column Poster Monument: Solid HH + Offset Hollow MM | Vertical Rotated Day + Amber Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = clock.hourText,
                    color = Color.White,
                    fontFamily = OswaldFontFamily,
                    fontSize = clockSp.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = clockLineSp.sp,
                    letterSpacing = (-2).sp
                )
                Text(
                    text = clock.minuteText,
                    style = hollowMinuteStyle,
                    modifier = Modifier.padding(start = 26.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(end = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(34.dp)
                        .background(SignalAmber)
                )
                Box(
                    modifier = Modifier
                        .verticalLayout()
                        .rotate(-90f)
                ) {
                    Text(
                        text = clock.weekdayFullText.uppercase(),
                        color = Color.White.copy(alpha = 0.88f),
                        fontFamily = DisplayBoldFontFamily,
                        fontSize = (17.5f * dateScale).coerceIn(13f, 28f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.0.sp,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(SignalAmber)
                )
                Box(
                    modifier = Modifier
                        .verticalLayout()
                        .rotate(-90f)
                ) {
                    Text(
                        text = locationLabel,
                        color = Color.White.copy(alpha = 0.50f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.4.sp,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Architectural Registration Crosshair Rule
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "+",
                color = SignalAmber,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(0.8.dp)
                    .background(Color.White.copy(alpha = 0.22f))
            )
            Text(
                text = "+",
                color = SignalAmber,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = clock.greetingText.uppercase(),
                color = Color.White.copy(alpha = 0.64f),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = clock.fullDateSubText.uppercase(),
                color = Color.White.copy(alpha = 0.46f),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.2.sp,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        when (settings.homeFavoritesStyle) {
            HomeFavoritesStyle.CLASSIC -> {
                FavoritesVerticalList(
                    favoriteApps = favoriteApps,
                    settings = settings,
                    nestedScrollConnection = nestedScrollConnection,
                    onLaunchApp = onLaunchApp,
                    onToggleFavorite = onToggleFavorite,
                    onMoveFavoriteByDelta = onMoveFavoriteByDelta,
                    onOpenReorderFavorites = onOpenReorderFavorites,
                    onToggleMindful = onToggleMindful,
                    onRenameApp = onRenameApp,
                    onHideApp = onHideApp,
                    onAppInfo = onAppInfo,
                    onUninstall = onUninstall,
                    modifier = Modifier.weight(1f)
                )
            }
            HomeFavoritesStyle.DOTS -> {
                Spacer(modifier = Modifier.weight(1f))
                MinimalDotShortcutBar(
                    favoriteApps = favoriteApps,
                    settings = settings,
                    dotColor = Color(0xFFF4F1EA),
                    ringColor = SignalAmber.copy(alpha = 0.44f),
                    accentColor = SignalAmber,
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
            HomeFavoritesStyle.HIDDEN -> {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 5: KYOTO PAPER — Gallery Japanese Sumi-e Light-to-Dark Editorial Poster
 * Oversized ink magazine date + vermilion hanko stamp + solid black time capsule + 24h sun ruler
 * Leaves the misty cedar mountains 100% unobstructed; favorite dock floats over obsidian lake
 * ========================================================================= */
@Composable
private fun KyotoPaperHome(
    clock: HomeClockData,
    batteryPercent: Int,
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
    val clockScale = settings.clockScale
    val dateScale = settings.dateScale
    val ink = Color(0xFF0C0D10)
    val locationLabel = settings.locationTag.trim().ifBlank { "INDONESIA" }.uppercase()
    val yearText = clock.fullDateSubText.substringAfterLast(" ").ifBlank { "2026" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Upper Alabaster Mist Editorial Masthead (high-contrast deep sumi ink)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = clock.dayPaddedText,
                color = ink,
                fontFamily = SoraFontFamily,
                fontSize = (98f * dateScale).coerceIn(66f, 152f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-5).sp,
                lineHeight = (88f * dateScale).coerceIn(60f, 138f).sp
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(KyotoVermilion)
                    )
                    Text(
                        text = clock.weekdayFullText.uppercase(),
                        color = ink,
                        fontFamily = DisplayBoldFontFamily,
                        fontSize = (15.5f * dateScale).coerceIn(12f, 25f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "${clock.monthFullText.uppercase()} $yearText",
                    color = ink.copy(alpha = 0.62f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = (11f * dateScale).coerceIn(9.5f, 18f).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.0.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )

                Spacer(modifier = Modifier.height(11.dp))

                // Solid Ink-Black Editorial Time Capsule (independently scalable via clockScale!)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ink)
                        .padding(horizontal = 13.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = clock.timeSubText,
                        color = Color(0xFFF6F4F0),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = (22f * clockScale).coerceIn(16f, 38f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Architectural 24-Hour Precision Sun Timeline with Vermilion Live Needle
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
        ) {
            val baseY = size.height * 0.80f
            drawLine(
                color = ink.copy(alpha = 0.30f),
                start = Offset(0f, baseY),
                end = Offset(size.width, baseY),
                strokeWidth = 1.dp.toPx()
            )
            for (h in 0..24) {
                val x = (h / 24f) * size.width
                val isMajor = h % 6 == 0
                val tickH = if (isMajor) 12.dp.toPx() else 5.5.dp.toPx()
                drawLine(
                    color = if (isMajor) ink.copy(alpha = 0.78f) else ink.copy(alpha = 0.32f),
                    start = Offset(x, baseY - tickH),
                    end = Offset(x, baseY),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val needleX = (size.width * clock.dayProgressFraction)
                .coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
            drawLine(
                color = KyotoVermilion,
                start = Offset(needleX, 5.dp.toPx()),
                end = Offset(needleX, baseY + 2.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = KyotoVermilion,
                radius = 3.8.dp.toPx(),
                center = Offset(needleX, 4.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("00", "06", "12", "18", "24").forEach { mark ->
                Text(
                    text = mark,
                    color = ink.copy(alpha = 0.52f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = locationLabel,
                color = ink.copy(alpha = 0.60f),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.2.sp
            )
            Text(
                text = "BATT $batteryPercent%",
                color = ink.copy(alpha = 0.60f),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp
            )
        }

        // Unobstructed misty Japanese mountain gallery breathing zone
        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        // Sleek Obsidian Lake Favorite Shortcut Bar (sits cleanly over the pitch-black water reflection)
        when (settings.homeFavoritesStyle) {
            HomeFavoritesStyle.DOTS -> {
                MinimalDotShortcutBar(
                    favoriteApps = favoriteApps,
                    settings = settings,
                    dotColor = Color(0xFFF6F4F0),
                    ringColor = Color.White.copy(alpha = 0.24f),
                    accentColor = KyotoVermilion,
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

/* =========================================================================
 * TEMPLATE 6: CHRONO NOIR — Bauhaus / Nomos Minimalist Titanium Chronograph
 * Aligned dead-center with the spun-titanium sunburst (y = 37%), 0% idle CPU/GPU static Canvas
 * ========================================================================= */
@Composable
private fun ChronoNoirHome(
    clock: HomeClockData,
    batteryPercent: Int,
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
    val s = settings.heroScale.coerceIn(0.84f, 1.24f)
    val clockScale = settings.clockScale
    val dateScale = settings.dateScale
    val locationLabel = settings.locationTag.trim().ifBlank { "INDONESIA" }.uppercase()
    val hourInt = clock.hourText.toIntOrNull() ?: 12
    val minuteInt = clock.minuteText.toIntOrNull() ?: 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        val dialSize = (232f * s).coerceIn(198f, 266f).dp
        val dialTopOffset = (maxHeight * 0.37f - dialSize / 2f).coerceAtLeast(88.dp)

        // Centered Watchmaker Signature Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.5.dp)
                        .clip(CircleShape)
                        .background(ChronoRed)
                )
                Text(
                    text = clock.weekdayFullText.uppercase(),
                    color = Color.White.copy(alpha = 0.90f),
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (14f * dateScale).coerceIn(11f, 24f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.6.sp
                )
            }
            Text(
                text = "${clock.dayPaddedText} ${clock.monthFullText.uppercase()}  •  $locationLabel",
                color = Color.White.copy(alpha = 0.46f),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = (10.5f * dateScale).coerceIn(9f, 18f).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.4.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }

        // Monumental Static Vector Bauhaus Chronograph Dial (aligned with spun-titanium sunburst!)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = dialTopOffset)
                .size(dialSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.minDimension / 2f - 5.dp.toPx()

                // Outer bezel hairline
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Live Battery Power-Reserve Arc around bezel
                val battFraction = batteryPercent.coerceIn(0, 100) / 100f
                val sweepDeg = battFraction * 360f
                drawArc(
                    color = Color.White.copy(alpha = 0.48f),
                    startAngle = -90f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                val arcTipRad = Math.toRadians(-90.0 + sweepDeg)
                drawCircle(
                    color = ChronoRed,
                    radius = 3.2.dp.toPx(),
                    center = Offset(
                        cx + (radius * cos(arcTipRad)).toFloat(),
                        cy + (radius * sin(arcTipRad)).toFloat()
                    )
                )

                // 60 Precision Dial Indices (double-baton at 12, bold cardinals at 3/6/9)
                for (i in 0 until 60) {
                    val deg = i * 6.0 - 90.0
                    val rad = Math.toRadians(deg)
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()

                    if (i == 0) {
                        val perpOffset = 2.6.dp.toPx()
                        val inner = radius * 0.80f
                        val outer = radius * 0.93f
                        for (sign in listOf(-1f, 1f)) {
                            val ox = -sinA * perpOffset * sign
                            val oy = cosA * perpOffset * sign
                            drawLine(
                                color = Color.White,
                                start = Offset(cx + cosA * inner + ox, cy + sinA * inner + oy),
                                end = Offset(cx + cosA * outer + ox, cy + sinA * outer + oy),
                                strokeWidth = 1.9.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    } else if (i % 15 == 0) {
                        drawLine(
                            color = Color.White,
                            start = Offset(cx + cosA * radius * 0.81f, cy + sinA * radius * 0.81f),
                            end = Offset(cx + cosA * radius * 0.93f, cy + sinA * radius * 0.93f),
                            strokeWidth = 2.3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    } else if (i % 5 == 0) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.80f),
                            start = Offset(cx + cosA * radius * 0.85f, cy + sinA * radius * 0.85f),
                            end = Offset(cx + cosA * radius * 0.93f, cy + sinA * radius * 0.93f),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    } else {
                        drawLine(
                            color = Color.White.copy(alpha = 0.24f),
                            start = Offset(cx + cosA * radius * 0.895f, cy + sinA * radius * 0.895f),
                            end = Offset(cx + cosA * radius * 0.93f, cy + sinA * radius * 0.93f),
                            strokeWidth = 0.9.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Subtle inner horological chapter ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = radius * 0.58f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.7.dp.toPx())
                )

                // Sculpted Bauhaus Hour & Minute Hands (redraws cleanly once per minute)
                val hour12 = (hourInt % 12) + (minuteInt / 60f)
                val hourRad = Math.toRadians((hour12 * 30.0) - 90.0)
                val minRad = Math.toRadians((minuteInt * 6.0) - 90.0)

                val hCos = cos(hourRad).toFloat()
                val hSin = sin(hourRad).toFloat()
                drawLine(
                    color = Color.White,
                    start = Offset(cx - hCos * radius * 0.11f, cy - hSin * radius * 0.11f),
                    end = Offset(cx + hCos * radius * 0.50f, cy + hSin * radius * 0.50f),
                    strokeWidth = 4.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val mCos = cos(minRad).toFloat()
                val mSin = sin(minRad).toFloat()
                drawLine(
                    color = Color.White.copy(alpha = 0.92f),
                    start = Offset(cx - mCos * radius * 0.15f, cy - mSin * radius * 0.15f),
                    end = Offset(cx + mCos * radius * 0.75f, cy + mSin * radius * 0.75f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Center titanium pinion + Swiss signal-red jewel cap
                drawCircle(
                    color = Color.White,
                    radius = 5.4.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = ChronoRed,
                    radius = 3.1.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            // Recessed 6 o'clock Date Window Aperture
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dialSize * 0.21f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0A0B0E).copy(alpha = 0.86f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = clock.dayPaddedText,
                    color = Color.White.copy(alpha = 0.90f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp
                )
            }
        }

        // Symmetrical Tabular Digital Companion + Power Reserve Readout below the dial
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = dialTopOffset + dialSize + 24.dp)
        ) {
            Text(
                text = "${clock.hourText} : ${clock.minuteText}",
                color = Color.White,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = (42f * clockScale).coerceIn(28f, 74f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.5.sp
            )
            Text(
                text = "POWER RESERVE  $batteryPercent%",
                color = Color.White.copy(alpha = 0.46f),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.6.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }

        // Bottom Pinned Widget + Minimalist Platinum Shortcut Dots
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            PinnedAndroidWidgetSlot(widgetView = widgetView)

            when (settings.homeFavoritesStyle) {
                HomeFavoritesStyle.DOTS -> {
                    MinimalDotShortcutBar(
                        favoriteApps = favoriteApps,
                        settings = settings,
                        dotColor = Color(0xFFE8ECF2),
                        ringColor = Color.White.copy(alpha = 0.22f),
                        accentColor = ChronoRed,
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
                            modifier = Modifier.fillMaxWidth(),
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
private fun FavoritesVerticalList(
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavoriteByDelta: (String, Int) -> Unit,
    onOpenReorderFavorites: () -> Unit,
    onToggleMindful: (String) -> Unit,
    onRenameApp: (String, String?) -> Unit,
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
        itemsIndexed(
            items = favoriteApps,
            key = { _, app -> app.id },
            contentType = { _, _ -> "app" }
        ) { idx, app ->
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
                isMindfulGuarded = app.packageName in settings.mindfulPackages,
                hasCustomName = app.packageName in settings.customAppLabels,
                onClick = { onLaunchApp(app) },
                onToggleFavorite = { onToggleFavorite(app.packageName) },
                onMoveUp = if (idx > 0) ({ onMoveFavoriteByDelta(app.packageName, -1) }) else null,
                onMoveDown = if (idx < favoriteApps.lastIndex) ({ onMoveFavoriteByDelta(app.packageName, 1) }) else null,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DockIconButton(
    app: AppInfo,
    showIcon: Boolean,
    iconStyle: IconStyle,
    fontPreset: com.fokus.launcher.data.FontPreset,
    crimsonRing: Boolean,
    isMindfulGuarded: Boolean,
    hasCustomName: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
    onOpenReorderFavorites: (() -> Unit)? = null,
    onToggleMindful: () -> Unit,
    onRenameApp: (String?) -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var confirmHide by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(app.label) { mutableStateOf(app.label) }
    val fontFamily = remember(fontPreset) { resolveFontFamily(fontPreset) }

    Box(contentAlignment = Alignment.Center) {
        if (showIcon) {
            Box(
                modifier = Modifier
                    .size(if (crimsonRing) 56.dp else 54.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = if (crimsonRing) 0.58f else 0.52f))
                    .border(
                        width = if (crimsonRing) 1.1.dp else 0.9.dp,
                        color = if (crimsonRing) CrimsonRed.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.20f),
                        shape = CircleShape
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
                    size = 34.dp
                )
            }
        } else {
            // Pure text-only pill chip when user disables app icons
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(
                        width = 0.9.dp,
                        color = if (crimsonRing) CrimsonRed.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = { menuExpanded = true }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.label,
                    color = Color.White.copy(alpha = 0.94f),
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (menuExpanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (onMoveLeft != null) {
                    DropdownMenuItem(
                        text = { Text("Geser ke Kiri ←") },
                        onClick = {
                            menuExpanded = false
                            onMoveLeft()
                        }
                    )
                }
                if (onMoveRight != null) {
                    DropdownMenuItem(
                        text = { Text("Geser ke Kanan →") },
                        onClick = {
                            menuExpanded = false
                            onMoveRight()
                        }
                    )
                }
                if (onOpenReorderFavorites != null) {
                    DropdownMenuItem(
                        text = { Text("Atur Urutan Favorit...") },
                        onClick = {
                            menuExpanded = false
                            onOpenReorderFavorites()
                        }
                    )
                }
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
                    text = { Text("Ubah Nama Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cat_font),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        renameDraft = app.label
                        showRenameDialog = true
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isMindfulGuarded) "Matikan Jeda Sadar" else "Aktifkan Jeda Sadar") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cat_gesture),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleMindful()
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

        if (showRenameDialog) {
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                title = { Text("Ubah Nama Aplikasi") },
                text = {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it.take(36) },
                        label = { Text("Nama tampilan baru") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showRenameDialog = false
                            onRenameApp(renameDraft.trim().ifEmpty { null })
                        }
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    Row {
                        if (hasCustomName) {
                            TextButton(
                                onClick = {
                                    showRenameDialog = false
                                    onRenameApp(null)
                                }
                            ) {
                                Text("Reset Asli")
                            }
                        }
                        TextButton(onClick = { showRenameDialog = false }) {
                            Text("Batal")
                        }
                    }
                }
            )
        }

        if (confirmHide) {
            AlertDialog(
                onDismissRequest = { confirmHide = false },
                title = { Text("Sembunyikan ${app.label}?") },
                text = {
                    Text("Aplikasi akan disembunyikan dari layar utama & App Drawer. Kamu bisa memunculkannya lagi kapan saja di Pengaturan → Widget & Aplikasi.")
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
internal fun PinnedAndroidWidgetSlot(widgetView: AppWidgetHostView?) {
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
    dateScale: Float = textScale,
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
                fontSize = (46f * dateScale).coerceIn(30f, 76f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.8.sp,
                lineHeight = (48f * dateScale).coerceIn(32f, 78f).sp
            )
            Text(
                text = "$fullDateSubText  •  $timeSubText".uppercase(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.64f),
                fontFamily = JakartaFontFamily,
                fontSize = (10.5f * dateScale).coerceIn(8.5f, 18f).sp,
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

/**
 * Renders Oswald Bold digits trimmed to their exact visual cap-height bounds
 * (oswald_bold.ttf: hhea ascender=1.193em, descender=-0.289em, capHeight=0.810em)
 * so stacked poster clocks sit dense and cohesive with zero glyph clipping.
 */
@Composable
private fun TightOswaldNumber(
    text: String,
    fontSizeSp: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = color,
        style = TextStyle(
            fontFamily = OswaldFontFamily,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-fontSizeSp * 0.018f).sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        ),
        maxLines = 1,
        softWrap = false,
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val fontPx = fontSizeSp.sp.toPx()
            val topTrim = (fontPx * 0.365f).roundToInt()
            val bottomTrim = (fontPx * 0.270f).roundToInt()
            val trimmedHeight = (placeable.height - topTrim - bottomTrim).coerceAtLeast(1)
            layout(placeable.width, trimmedHeight) {
                placeable.place(x = 0, y = -topTrim)
            }
        }
    )
}
