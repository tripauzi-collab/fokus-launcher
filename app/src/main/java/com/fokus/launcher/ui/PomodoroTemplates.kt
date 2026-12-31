package com.fokus.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.PomodoroPhase
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.OswaldFontFamily
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

// Palette A — Lumina Pomodoro (Portrait): Warm Champagne-Gold & Porcelain on Warm Espresso-Obsidian
private val LuminaPorcelain = Color(0xFFFAF5EC)
private val LuminaGold = Color(0xFFE6C282)
private val LuminaMint = Color(0xFF75DFB5)
private val LuminaSky = Color(0xFF8CC8F8)

// Palette B — Braun Desk Pomodoro (Landscape): Pure Signal White & Braun Signal Red on Pitch-Black AMOLED
private val BraunWhite = Color(0xFFFFFFFF)
private val BraunSignalRed = Color(0xFFFF3B30)
private val BraunIceCyan = Color(0xFF38BDF8)
private val BraunAmber = Color(0xFFF59E0B)

@Immutable
private data class PomodoroUiState(
    val minsText: String,
    val secsText: String,
    val formattedText: String,
    val progressFraction: Float,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val justCompleted: Boolean,
    val statusHeadline: String
)

/**
 * Shared thermal-safe Pomodoro state controller:
 * - Ticks 1x/sec STRICTLY while Activity is resumed AND Home is foreground AND timer is running.
 * - Immediately cancels on screen-off, app switch, or when paused/idle -> 0.0% background CPU.
 */
@Composable
private fun rememberPomodoroUiState(
    settings: LauncherSettings,
    isActivityResumed: Boolean,
    onSessionCompleted: () -> Unit
): PomodoroUiState {
    val haptic = LocalHapticFeedback.current
    var tickNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var justCompleted by remember { mutableStateOf(false) }

    val endMillis = settings.focusTimerEndMillis
    val pausedRemaining = settings.focusTimerPausedRemainingMs
    val totalMs = (settings.focusTimerTotalMinutes.coerceIn(1, 120) * 60_000L)

    LaunchedEffect(endMillis, isActivityResumed) {
        if (isActivityResumed && endMillis > 0L) {
            justCompleted = false
            tickNow = System.currentTimeMillis()
            while (true) {
                val now = System.currentTimeMillis()
                tickNow = now
                val rem = endMillis - now
                if (rem <= 0L) {
                    justCompleted = true
                    if (settings.pomodoroVibrateOnFinish) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onSessionCompleted()
                    break
                }
                delay(1000L)
            }
        } else {
            tickNow = System.currentTimeMillis()
        }
    }

    val liveRemainingMs = if (endMillis > 0L) (endMillis - tickNow).coerceAtLeast(0L) else 0L
    val isRunning = endMillis > 0L && liveRemainingMs > 0L
    val isPaused = !isRunning && pausedRemaining > 0L
    val displayRemainingMs = when {
        isRunning -> liveRemainingMs
        isPaused -> pausedRemaining
        else -> totalMs
    }

    val totalSec = ((displayRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
    val minsPart = totalSec / 60
    val secsPart = totalSec % 60
    val minsText = "%02d".format(minsPart)
    val secsText = "%02d".format(secsPart)
    val progressFraction = (displayRemainingMs.toFloat() / totalMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val statusHeadline = when {
        isRunning && settings.focusTimerPhase == PomodoroPhase.FOCUS -> "DEEP FOCUS"
        isRunning && settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK -> "ISTIRAHAT"
        isRunning && settings.focusTimerPhase == PomodoroPhase.LONG_BREAK -> "REHAT PANJANG"
        isPaused -> "TERJEDA"
        justCompleted -> "SESI SELESAI"
        else -> settings.focusTimerPhase.label
    }

    return PomodoroUiState(
        minsText = minsText,
        secsText = secsText,
        formattedText = "$minsText:$secsText",
        progressFraction = progressFraction,
        isRunning = isRunning,
        isPaused = isPaused,
        justCompleted = justCompleted,
        statusHeadline = statusHeadline
    )
}

/* =========================================================================
 * TEMPLATE 7: LUMINA POMODORO (PORTRAIT) — Warm Champagne Horological 60-Tick Dial
 * Completely distinct visual identity from Landscape:
 * - Warm espresso-obsidian studio atmosphere + champagne-gold precision 60-tick bezel
 * - Centered circular dial readout + minimalist underlined text tabs + circular transport deck
 * - 100% distraction-free (ZERO apps, ZERO dots, ZERO widgets)
 * ========================================================================= */
@Composable
fun PomodoroPortraitHome(
    clock: HomeClockData,
    isActivityResumed: Boolean,
    sessionsTodayCount: Int,
    settings: LauncherSettings,
    onSelectPhase: (PomodoroPhase) -> Unit,
    onNudgeMinutes: (Int) -> Unit,
    onStartTimer: (minutes: Int, isBreak: Boolean) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSessionCompleted: () -> Unit,
    onOpenPomodoroSettings: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val ui = rememberPomodoroUiState(
        settings = settings,
        isActivityResumed = isActivityResumed,
        onSessionCompleted = onSessionCompleted
    )
    val isIdle = !ui.isRunning && !ui.isPaused
    val dailyGoal = settings.pomodoroDailyGoal.coerceIn(1, 12)
    val focusLabel = settings.pomodoroFocusLabel.trim()
    val digitScale = (settings.clockScale / 1.22f).coerceIn(0.82f, 1.28f)

    val dialAccent = when {
        ui.isPaused -> Color(0xFFF3B263)
        settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK -> LuminaMint
        settings.focusTimerPhase == PomodoroPhase.LONG_BREAK -> LuminaSky
        else -> LuminaGold
    }

    val toggleStartPause = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when {
            ui.isRunning -> onPauseTimer()
            ui.isPaused -> onResumeTimer()
            else -> onStartTimer(
                settings.focusTimerTotalMinutes,
                settings.focusTimerPhase != PomodoroPhase.FOCUS
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Editorial Top Header: Session Ribbon | Wall Clock + Pomodoro Settings Gear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "LUMINA POMODORO",
                    color = LuminaPorcelain.copy(alpha = 0.56f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.8.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SESI %02d / %02d".format(sessionsTodayCount, dailyGoal),
                        color = dialAccent.copy(alpha = 0.92f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    val shownDots = dailyGoal.coerceAtMost(6)
                    val litDots = sessionsTodayCount.coerceAtMost(shownDots)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.5.dp)) {
                        for (i in 0 until shownDots) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (i < litDots) dialAccent else LuminaPorcelain.copy(alpha = 0.20f)
                                    )
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = clock.timeSubText,
                    color = LuminaPorcelain.copy(alpha = 0.54f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(LuminaGold.copy(alpha = 0.10f))
                        .border(0.8.dp, LuminaGold.copy(alpha = 0.30f), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPomodoroSettings()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_cat_pomodoro),
                        contentDescription = "Pengaturan Pomodoro",
                        tint = LuminaPorcelain.copy(alpha = 0.90f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // CENTERPIECE: 60-Tick Luxury Horological Radial Dial (tap dial to Start/Pause)
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val dialSize = (maxWidth * 0.88f).coerceIn(256.dp, 316.dp)
            val activeTicks = (ui.progressFraction * 60f).toInt().coerceIn(0, 60)

            Box(
                modifier = Modifier
                    .size(dialSize)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = toggleStartPause
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = size.minDimension / 2f - 4.dp.toPx()

                    // Subtle outer halo hairline
                    drawCircle(
                        color = LuminaPorcelain.copy(alpha = 0.08f),
                        radius = outerR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.8.dp.toPx())
                    )

                    // 60 Precision Radial Graduated Ticks (extinguishing clockwise as countdown runs)
                    for (i in 0 until 60) {
                        val deg = i * 6.0 - 90.0
                        val rad = Math.toRadians(deg)
                        val cosA = cos(rad).toFloat()
                        val sinA = sin(rad).toFloat()
                        val isCardinal = i % 15 == 0
                        val isMajor = i % 5 == 0
                        val isLit = i < activeTicks || (isIdle && ui.progressFraction >= 0.99f)

                        val innerRatio = when {
                            isCardinal -> 0.83f
                            isMajor -> 0.865f
                            else -> 0.905f
                        }
                        val outerRatio = 0.965f
                        val tickColor = when {
                            isLit && isCardinal -> dialAccent
                            isLit && isMajor -> dialAccent.copy(alpha = 0.86f)
                            isLit -> dialAccent.copy(alpha = 0.56f)
                            isMajor -> LuminaPorcelain.copy(alpha = 0.16f)
                            else -> LuminaPorcelain.copy(alpha = 0.09f)
                        }
                        val strokeW = when {
                            isCardinal -> 2.4.dp.toPx()
                            isMajor -> 1.7.dp.toPx()
                            else -> 1.0.dp.toPx()
                        }

                        drawLine(
                            color = tickColor,
                            start = Offset(cx + cosA * outerR * innerRatio, cy + sinA * outerR * innerRatio),
                            end = Offset(cx + cosA * outerR * outerRatio, cy + sinA * outerR * outerRatio),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }

                    // Inner fine watchmaker chapter ring
                    drawCircle(
                        color = dialAccent.copy(alpha = if (ui.isRunning) 0.24f else 0.11f),
                        radius = outerR * 0.76f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 0.9.dp.toPx())
                    )

                    // Glowing live beacon dot at exact remaining progress angle
                    val tipDeg = (ui.progressFraction * 360.0) - 90.0
                    val tipRad = Math.toRadians(tipDeg)
                    val tipR = outerR * 0.76f
                    drawCircle(
                        color = dialAccent.copy(alpha = 0.28f),
                        radius = 7.dp.toPx(),
                        center = Offset(cx + (tipR * cos(tipRad)).toFloat(), cy + (tipR * sin(tipRad)).toFloat())
                    )
                    drawCircle(
                        color = dialAccent,
                        radius = 3.5.dp.toPx(),
                        center = Offset(cx + (tipR * cos(tipRad)).toFloat(), cy + (tipR * sin(tipRad)).toFloat())
                    )
                }

                // Centered Horological Readout Inside Dial
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    if (focusLabel.isNotEmpty()) {
                        Text(
                            text = focusLabel.uppercase(),
                            color = dialAccent.copy(alpha = 0.78f),
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Text(
                        text = ui.formattedText,
                        color = LuminaPorcelain,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = (58f * digitScale).coerceIn(48f, 70f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(1.dp)
                            .background(dialAccent.copy(alpha = 0.45f))
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.5.dp)
                                .clip(CircleShape)
                                .background(dialAccent)
                        )
                        Text(
                            text = ui.statusHeadline,
                            color = LuminaPorcelain.copy(alpha = 0.72f),
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1.05f))

        // Minimalist Underlined Editorial Phase Tabs (ZERO boxy cards!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorialPhaseTab(
                title = "Fokus",
                mins = "${settings.pomodoroFocusMinutes}m",
                selected = settings.focusTimerPhase == PomodoroPhase.FOCUS,
                accent = LuminaGold,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPhase(PomodoroPhase.FOCUS)
                }
            )
            EditorialPhaseTab(
                title = "Rehat",
                mins = "${settings.pomodoroShortBreakMinutes}m",
                selected = settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK,
                accent = LuminaMint,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPhase(PomodoroPhase.SHORT_BREAK)
                }
            )
            EditorialPhaseTab(
                title = "Panjang",
                mins = "${settings.pomodoroLongBreakMinutes}m",
                selected = settings.focusTimerPhase == PomodoroPhase.LONG_BREAK,
                accent = LuminaSky,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPhase(PomodoroPhase.LONG_BREAK)
                }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Symmetrical Luxury Circular Transport Deck (ZERO apps!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left micro-circle: -5m when idle, Reset when active
            if (isIdle) {
                CircularGhostButton(
                    label = "−5",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudgeMinutes(-5)
                    }
                )
            } else {
                CircularGhostButton(
                    label = "↺",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onResetTimer()
                    }
                )
            }

            // Hero Champagne Circular Play / Pause Button
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(if (ui.isRunning) Color.Transparent else dialAccent)
                    .border(
                        width = if (ui.isRunning) 1.6.dp else 0.dp,
                        color = if (ui.isRunning) dialAccent else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable(onClick = toggleStartPause),
                contentAlignment = Alignment.Center
            ) {
                PlayPauseVectorGlyph(
                    isPlaying = ui.isRunning,
                    tint = if (ui.isRunning) dialAccent else Color(0xFF100E0C),
                    modifier = Modifier.size(22.dp)
                )
            }

            // Right micro-circle: +5m when idle, quick Settings when active
            if (isIdle) {
                CircularGhostButton(
                    label = "+5",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudgeMinutes(5)
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(LuminaPorcelain.copy(alpha = 0.06f))
                        .border(0.8.dp, LuminaPorcelain.copy(alpha = 0.16f), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPomodoroSettings()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_cat_pomodoro),
                        contentDescription = "Pengaturan Pomodoro",
                        tint = LuminaPorcelain.copy(alpha = 0.80f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 8: BRAUN DESK POMODORO (LANDSCAPE — Rotated 90° Inside Portrait!)
 * Keeps MainActivity in Portrait so sliding horizontally on the TOP of the phone
 * ALWAYS switches templates identically without flipping scroll/swipe axes!
 *
 * Completely distinct visual identity from Portrait:
 * - Pure pitch-black AMOLED Swiss/Braun industrial two-column desk console
 * - Left 66%: Enormous unboxed pure-white Oswald numerals + 12-segment LED bar
 * - Right 34%: Razor-separated vertical studio control rail
 * - 100% distraction-free (ZERO apps, ZERO dots, ZERO widgets)
 * ========================================================================= */
@Composable
fun PomodoroLandscapeHome(
    clock: HomeClockData,
    batteryPercent: Int,
    isActivityResumed: Boolean,
    sessionsTodayCount: Int,
    settings: LauncherSettings,
    onSelectPhase: (PomodoroPhase) -> Unit,
    onNudgeMinutes: (Int) -> Unit,
    onStartTimer: (minutes: Int, isBreak: Boolean) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSessionCompleted: () -> Unit,
    onOpenPomodoroSettings: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val ui = rememberPomodoroUiState(
        settings = settings,
        isActivityResumed = isActivityResumed,
        onSessionCompleted = onSessionCompleted
    )
    val isIdle = !ui.isRunning && !ui.isPaused
    val dailyGoal = settings.pomodoroDailyGoal.coerceIn(1, 12)
    val focusLabel = settings.pomodoroFocusLabel.trim()
    val digitScale = (settings.clockScale / 1.22f).coerceIn(0.80f, 1.22f)

    val signalAccent = when {
        ui.isPaused -> BraunAmber
        settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK -> BraunIceCyan
        settings.focusTimerPhase == PomodoroPhase.LONG_BREAK -> BraunWhite
        else -> BraunSignalRed
    }

    val toggleStartPause = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when {
            ui.isRunning -> onPauseTimer()
            ui.isPaused -> onResumeTimer()
            else -> onStartTimer(
                settings.focusTimerTotalMinutes,
                settings.focusTimerPhase != PomodoroPhase.FOCUS
            )
        }
    }

    // Rotate the widescreen desk layout 90° clockwise INSIDE the Portrait canvas!
    // Result: Landscape reading with phone top on LEFT & USB-C on RIGHT, while top-of-phone template swipe stays 100% consistent!
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val deskWidth = maxHeight
        val deskHeight = maxWidth
        val compactDesk = deskHeight < 370.dp
        val giantDigitSp = ((if (compactDesk) 128f else 148f) * digitScale).coerceIn(104f, 168f).sp

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .requiredSize(width = deskWidth, height = deskHeight)
                .rotate(90f)
                .padding(horizontal = 28.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT 66%: Monumental Unboxed Braun Numerals + 12-Segment LED Progress Meter
                Column(
                    modifier = Modifier
                        .weight(0.66f)
                        .fillMaxHeight()
                        .padding(end = 24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Technical Signal Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(signalAccent)
                            )
                            Text(
                                text = ui.statusHeadline,
                                color = BraunWhite.copy(alpha = 0.90f),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.6.sp
                            )
                            if (focusLabel.isNotEmpty()) {
                                Text(
                                    text = "/ ${focusLabel.uppercase()}",
                                    color = BraunWhite.copy(alpha = 0.44f),
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.4.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = "%02d/%02d".format(sessionsTodayCount, dailyGoal),
                            color = BraunWhite.copy(alpha = 0.46f),
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    }

                    // Giant Unboxed Pure-White Swiss Numerals (tap to Start / Pause)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = toggleStartPause
                            ),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ui.minsText,
                                color = BraunWhite,
                                fontFamily = OswaldFontFamily,
                                fontSize = giantDigitSp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-2).sp,
                                maxLines = 1
                            )
                            Text(
                                text = ":",
                                color = if (ui.isRunning) signalAccent else BraunWhite.copy(alpha = 0.34f),
                                fontFamily = OswaldFontFamily,
                                fontSize = (giantDigitSp.value * 0.84f).sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Text(
                                text = ui.secsText,
                                color = if (ui.isRunning || ui.isPaused) BraunWhite.copy(alpha = 0.92f) else BraunWhite.copy(alpha = 0.42f),
                                fontFamily = OswaldFontFamily,
                                fontSize = giantDigitSp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-2).sp,
                                maxLines = 1
                            )
                        }
                    }

                    // 12-Segment Braun Precision LED Bar Meter
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        ) {
                            val segments = 12
                            val gap = 5.dp.toPx()
                            val segW = (size.width - gap * (segments - 1)) / segments
                            val litSegments = (ui.progressFraction * segments).toInt()
                                .coerceIn(if (ui.progressFraction > 0.005f) 1 else 0, segments)
                            for (i in 0 until segments) {
                                val x = i * (segW + gap)
                                val color = when {
                                    i == litSegments - 1 -> signalAccent
                                    i < litSegments -> BraunWhite.copy(alpha = 0.86f)
                                    else -> BraunWhite.copy(alpha = 0.13f)
                                }
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(x, 0f),
                                    size = Size(segW, size.height),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "BRAUN STUDIO CONSOLE",
                                color = BraunWhite.copy(alpha = 0.30f),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.0.sp
                            )
                            Text(
                                text = "${(ui.progressFraction * 100f).toInt()}%",
                                color = signalAccent.copy(alpha = 0.88f),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            )
                        }
                    }
                }

                // Vertical Studio Console Hairline Divider
                Box(
                    modifier = Modifier
                        .width(0.9.dp)
                        .fillMaxHeight()
                        .background(BraunWhite.copy(alpha = 0.14f))
                )

                // RIGHT 34%: Dedicated Vertical Tactile Instrument Rail (ZERO apps!)
                Column(
                    modifier = Modifier
                        .weight(0.34f)
                        .fillMaxHeight()
                        .padding(start = 20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top: Wall Clock + Battery + Settings Gear
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = clock.timeSubText,
                                color = BraunWhite.copy(alpha = 0.88f),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = "BATT $batteryPercent%",
                                color = BraunWhite.copy(alpha = 0.42f),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BraunWhite.copy(alpha = 0.08f))
                                .border(0.8.dp, BraunWhite.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenPomodoroSettings()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_cat_pomodoro),
                                contentDescription = "Pengaturan Pomodoro",
                                tint = BraunWhite.copy(alpha = 0.86f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Middle: Vertical Braun Phase Selector List
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BraunPhaseRow(
                            label = "FOKUS",
                            mins = "${settings.pomodoroFocusMinutes}m",
                            selected = settings.focusTimerPhase == PomodoroPhase.FOCUS,
                            accent = BraunSignalRed,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPhase(PomodoroPhase.FOCUS)
                            }
                        )
                        BraunPhaseRow(
                            label = "REHAT",
                            mins = "${settings.pomodoroShortBreakMinutes}m",
                            selected = settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK,
                            accent = BraunIceCyan,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPhase(PomodoroPhase.SHORT_BREAK)
                            }
                        )
                        BraunPhaseRow(
                            label = "PANJANG",
                            mins = "${settings.pomodoroLongBreakMinutes}m",
                            selected = settings.focusTimerPhase == PomodoroPhase.LONG_BREAK,
                            accent = BraunWhite,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPhase(PomodoroPhase.LONG_BREAK)
                            }
                        )
                    }

                    // Bottom: Primary High-Contrast Console Controls
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isIdle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BraunMiniButton(
                                    label = "−5m",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNudgeMinutes(-5)
                                    }
                                )
                                BraunMiniButton(
                                    label = "+5m",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNudgeMinutes(5)
                                    }
                                )
                            }
                        } else {
                            BraunMiniButton(
                                label = "RESET",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onResetTimer()
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (ui.isRunning) Color.Transparent else signalAccent)
                                .border(
                                    width = if (ui.isRunning) 1.2.dp else 0.dp,
                                    color = if (ui.isRunning) signalAccent else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(onClick = toggleStartPause),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    ui.isRunning -> "PAUSE"
                                    ui.isPaused -> "RESUME"
                                    else -> "START"
                                },
                                color = if (ui.isRunning) {
                                    signalAccent
                                } else if (signalAccent == BraunWhite) {
                                    Color(0xFF060709)
                                } else {
                                    BraunWhite
                                },
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.4.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialPhaseTab(
    title: String,
    mins: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "$title · $mins",
            color = if (selected) LuminaPorcelain else LuminaPorcelain.copy(alpha = 0.42f),
            fontFamily = JakartaFontFamily,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
        Box(
            modifier = Modifier
                .width(if (selected) 26.dp else 10.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) accent else Color.Transparent)
        )
    }
}

@Composable
private fun CircularGhostButton(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(LuminaPorcelain.copy(alpha = 0.06f))
            .border(0.8.dp, LuminaPorcelain.copy(alpha = 0.18f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = LuminaPorcelain.copy(alpha = 0.86f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PlayPauseVectorGlyph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (isPlaying) {
            val barW = w * 0.26f
            val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.16f, h * 0.10f),
                size = Size(barW, h * 0.80f),
                cornerRadius = corner
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.58f, h * 0.10f),
                size = Size(barW, h * 0.80f),
                cornerRadius = corner
            )
        } else {
            val path = Path().apply {
                moveTo(w * 0.22f, h * 0.10f)
                lineTo(w * 0.88f, h * 0.50f)
                lineTo(w * 0.22f, h * 0.90f)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}

@Composable
private fun BraunPhaseRow(
    label: String,
    mins: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) BraunWhite.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (selected) accent else BraunWhite.copy(alpha = 0.18f))
            )
            Text(
                text = label,
                color = if (selected) BraunWhite else BraunWhite.copy(alpha = 0.46f),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 1.4.sp
            )
        }
        Text(
            text = mins,
            color = if (selected) accent else BraunWhite.copy(alpha = 0.36f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BraunMiniButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(BraunWhite.copy(alpha = 0.07f))
            .border(0.8.dp, BraunWhite.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = BraunWhite.copy(alpha = 0.84f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp
        )
    }
}
