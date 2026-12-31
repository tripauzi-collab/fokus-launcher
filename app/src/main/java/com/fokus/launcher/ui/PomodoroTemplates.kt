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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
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

private val PomoIvory = Color(0xFFF6F3EC)
private val PomoSage = Color(0xFF6EE7B7)
private val PomoAmber = Color(0xFFF2B366)
private val PomoCoral = Color(0xFFE95C4B)

@Immutable
private data class PomodoroUiState(
    val minsText: String,
    val secsText: String,
    val progressFraction: Float,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val justCompleted: Boolean,
    val accentColor: Color,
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
    val progressFraction = (displayRemainingMs.toFloat() / totalMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val accentColor = when {
        isPaused -> PomoAmber
        settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK -> PomoSage
        settings.focusTimerPhase == PomodoroPhase.LONG_BREAK -> Color(0xFF7DD3FC)
        isRunning -> PomoCoral
        justCompleted -> PomoSage
        else -> PomoIvory
    }

    val statusHeadline = when {
        isRunning && settings.focusTimerPhase == PomodoroPhase.FOCUS -> "DEEP FOCUS"
        isRunning && settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK -> "ISTIRAHAT"
        isRunning && settings.focusTimerPhase == PomodoroPhase.LONG_BREAK -> "REHAT PANJANG"
        isPaused -> "TERJEDA"
        justCompleted -> "SESI SELESAI"
        else -> settings.focusTimerPhase.label
    }

    return PomodoroUiState(
        minsText = "%02d".format(minsPart),
        secsText = "%02d".format(secsPart),
        progressFraction = progressFraction,
        isRunning = isRunning,
        isPaused = isPaused,
        justCompleted = justCompleted,
        accentColor = accentColor,
        statusHeadline = statusHeadline
    )
}

/* =========================================================================
 * TEMPLATE 7: ZENITH POMODORO (PORTRAIT) — Swiss Architectural Stacked Monolith
 * 100% distraction-free (ZERO apps, ZERO dots, ZERO widgets)
 * Monumental solid MM + precision hairline progress bar + outlined/solid SS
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
    val density = LocalDensity.current
    val scale = settings.heroScale.coerceIn(0.84f, 1.18f)
    val strokePx = remember(density) { with(density) { 2.2.dp.toPx() } }

    val ui = rememberPomodoroUiState(
        settings = settings,
        isActivityResumed = isActivityResumed,
        onSessionCompleted = onSessionCompleted
    )

    val isIdle = !ui.isRunning && !ui.isPaused
    val dailyGoal = settings.pomodoroDailyGoal.coerceIn(1, 12)
    val focusLabel = settings.pomodoroFocusLabel.trim()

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

    val hollowSecondsStyle = remember(scale, strokePx) {
        TextStyle(
            color = PomoIvory.copy(alpha = 0.88f),
            fontFamily = OswaldFontFamily,
            fontSize = (144f * scale).coerceIn(112f, 168f).sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (128f * scale).coerceIn(100f, 148f).sp,
            letterSpacing = (-3).sp,
            drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Swiss Architectural Masthead: Phase + Cycle Dots | Clock + Pomodoro Settings Gear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.5.dp)
                            .clip(CircleShape)
                            .background(ui.accentColor)
                    )
                    Text(
                        text = ui.statusHeadline,
                        color = PomoIvory.copy(alpha = 0.92f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.6.sp
                    )
                }

                // Daily Session Cycle Dots (up to 8 visible dots + count label)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val visibleDots = dailyGoal.coerceAtMost(8)
                    val filledDots = sessionsTodayCount.coerceAtMost(visibleDots)
                    for (i in 0 until visibleDots) {
                        Box(
                            modifier = Modifier
                                .size(if (i < filledDots) 6.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i < filledDots) ui.accentColor else PomoIvory.copy(alpha = 0.22f)
                                )
                        )
                    }
                    Text(
                        text = "$sessionsTodayCount/$dailyGoal",
                        color = PomoIvory.copy(alpha = 0.46f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = clock.timeSubText,
                    color = PomoIvory.copy(alpha = 0.56f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenPomodoroSettings()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_cat_pomodoro),
                        contentDescription = "Pengaturan Pomodoro",
                        tint = PomoIvory.copy(alpha = 0.86f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Optional Whisper-Quiet Session Intention Label (only visible when configured in Pomodoro Settings)
        if (focusLabel.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = focusLabel.uppercase(),
                    color = PomoIvory.copy(alpha = 0.72f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // CENTERPIECE: Monumental Vertical Stacked Editorial Monolith (tap anywhere to Start/Pause)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = toggleStartPause
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = ui.minsText,
                color = PomoIvory,
                fontFamily = OswaldFontFamily,
                fontSize = (144f * scale).coerceIn(112f, 168f).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (128f * scale).coerceIn(100f, 148f).sp,
                letterSpacing = (-3).sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Razor-thin Horizontal Progress Track with live indicator tip (or -5/+5 quick nudges when idle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isIdle) {
                    NudgePillButton(
                        label = "-5",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNudgeMinutes(-5)
                        }
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                ) {
                    val cy = size.height / 2f
                    val trackH = 2.4.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.14f),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(size.width, trackH),
                        cornerRadius = CornerRadius(trackH, trackH)
                    )
                    val filledW = (size.width * ui.progressFraction).coerceIn(0f, size.width)
                    if (filledW > 0.5f) {
                        drawRoundRect(
                            color = ui.accentColor,
                            topLeft = Offset(0f, cy - trackH / 2f),
                            size = Size(filledW, trackH),
                            cornerRadius = CornerRadius(trackH, trackH)
                        )
                        drawCircle(
                            color = ui.accentColor,
                            radius = 4.dp.toPx(),
                            center = Offset(filledW.coerceIn(4.dp.toPx(), size.width - 4.dp.toPx()), cy)
                        )
                    }
                }

                if (isIdle) {
                    NudgePillButton(
                        label = "+5",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNudgeMinutes(5)
                        }
                    )
                } else {
                    Text(
                        text = "${(ui.progressFraction * 100f).toInt()}%",
                        color = ui.accentColor.copy(alpha = 0.88f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (ui.isRunning || ui.isPaused) {
                Text(
                    text = ui.secsText,
                    color = ui.accentColor.copy(alpha = 0.94f),
                    fontFamily = OswaldFontFamily,
                    fontSize = (144f * scale).coerceIn(112f, 168f).sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = (128f * scale).coerceIn(100f, 148f).sp,
                    letterSpacing = (-3).sp
                )
            } else {
                Text(
                    text = ui.secsText,
                    style = hollowSecondsStyle
                )
            }
        }

        Spacer(modifier = Modifier.weight(1.15f))

        // Phase Selector Pills (reflects custom Pomodoro Settings durations!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0B0C10).copy(alpha = 0.72f))
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PhaseChip(
                label = "Fokus ${settings.pomodoroFocusMinutes}m",
                selected = settings.focusTimerPhase == PomodoroPhase.FOCUS,
                accentColor = PomoCoral,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPhase(PomodoroPhase.FOCUS)
                }
            )
            PhaseChip(
                label = "Rehat ${settings.pomodoroShortBreakMinutes}m",
                selected = settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK,
                accentColor = PomoSage,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPhase(PomodoroPhase.SHORT_BREAK)
                }
            )
            PhaseChip(
                label = "Panjang ${settings.pomodoroLongBreakMinutes}m",
                selected = settings.focusTimerPhase == PomodoroPhase.LONG_BREAK,
                accentColor = Color(0xFF7DD3FC),
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectPhase(PomodoroPhase.LONG_BREAK)
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Primary Tactile Action Row (ZERO apps!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (ui.isRunning) Color.White.copy(alpha = 0.12f) else PomoIvory)
                    .border(
                        width = 0.9.dp,
                        color = if (ui.isRunning) ui.accentColor.copy(alpha = 0.55f) else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(onClick = toggleStartPause),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        ui.isRunning -> "JEDA"
                        ui.isPaused -> "LANJUTKAN"
                        else -> "MULAI"
                    },
                    color = if (ui.isRunning) PomoIvory else Color(0xFF0A0B0E),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp
                )
            }

            if (ui.isRunning || ui.isPaused) {
                Box(
                    modifier = Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onResetTimer()
                        }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RESET",
                        color = PomoIvory.copy(alpha = 0.82f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 8: STANDBY POMODORO (LANDSCAPE) — True Horizontal Desk Clock
 * Automatically enters Sensor Landscape mode when selected!
 * 100% distraction-free (ZERO apps, ZERO dots, ZERO widgets)
 * Twin matte-obsidian split-flap slabs (MM : SS) + desk progress track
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
    onOpenPomodoroSettings: () -> Unit,
    onSwitchTemplateNext: () -> Unit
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 14.dp)
    ) {
        val compactHeight = maxHeight < 360.dp
        val digitSp = if (compactHeight) 114.sp else 138.sp
        val cardHeight = if (compactHeight) 168.dp else 202.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Slim Desk Top Rail: Status + Cycle Dots | Clock + Battery + Settings + Exit-to-Next-Template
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
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ui.accentColor)
                    )
                    Text(
                        text = ui.statusHeadline,
                        color = PomoIvory.copy(alpha = 0.90f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val visibleDots = dailyGoal.coerceAtMost(8)
                        val filled = sessionsTodayCount.coerceAtMost(visibleDots)
                        for (i in 0 until visibleDots) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (i < filled) ui.accentColor else PomoIvory.copy(alpha = 0.22f))
                            )
                        }
                    }
                    if (focusLabel.isNotEmpty()) {
                        Text(
                            text = "•  ${focusLabel.uppercase()}",
                            color = PomoIvory.copy(alpha = 0.54f),
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.4.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${clock.timeSubText}  •  $batteryPercent%",
                        color = PomoIvory.copy(alpha = 0.52f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenPomodoroSettings()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cat_pomodoro),
                            contentDescription = "Pengaturan Pomodoro",
                            tint = PomoIvory.copy(alpha = 0.86f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    // Discreet 1-tap switch back to next Portrait template (in addition to horizontal swipe)
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(0.7.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwitchTemplateNext()
                            }
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "TEMA ↻",
                            color = PomoIvory.copy(alpha = 0.72f),
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                    }
                }
            }

            // CENTERPIECE: Twin Studio Split-Flap Desk Slabs (MM : SS) — tap to Start / Pause
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = toggleStartPause
                    ),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlipClockSlab(
                    digits = ui.minsText,
                    digitSp = digitSp,
                    textColor = PomoIvory,
                    borderColor = if (ui.isRunning) ui.accentColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.13f),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                // Precision Center Colon
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (ui.isRunning) ui.accentColor else PomoIvory.copy(alpha = 0.36f))
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (ui.isRunning) ui.accentColor else PomoIvory.copy(alpha = 0.36f))
                    )
                }

                FlipClockSlab(
                    digits = ui.secsText,
                    digitSp = digitSp,
                    textColor = if (ui.isRunning || ui.isPaused) ui.accentColor else PomoIvory.copy(alpha = 0.86f),
                    borderColor = if (ui.isRunning) ui.accentColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.13f),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Full-Width Desk Progress Hairline + Compact Controls Row
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                ) {
                    val h = size.height
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.12f),
                        size = Size(size.width, h),
                        cornerRadius = CornerRadius(h, h)
                    )
                    val filledW = (size.width * ui.progressFraction).coerceIn(0f, size.width)
                    if (filledW > 0.5f) {
                        drawRoundRect(
                            color = ui.accentColor,
                            size = Size(filledW, h),
                            cornerRadius = CornerRadius(h, h)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Phase switcher pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LandscapePhasePill(
                            label = "Fokus ${settings.pomodoroFocusMinutes}m",
                            selected = settings.focusTimerPhase == PomodoroPhase.FOCUS,
                            accent = PomoCoral,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPhase(PomodoroPhase.FOCUS)
                            }
                        )
                        LandscapePhasePill(
                            label = "Rehat ${settings.pomodoroShortBreakMinutes}m",
                            selected = settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK,
                            accent = PomoSage,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPhase(PomodoroPhase.SHORT_BREAK)
                            }
                        )
                        LandscapePhasePill(
                            label = "Panjang ${settings.pomodoroLongBreakMinutes}m",
                            selected = settings.focusTimerPhase == PomodoroPhase.LONG_BREAK,
                            accent = Color(0xFF7DD3FC),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPhase(PomodoroPhase.LONG_BREAK)
                            }
                        )
                    }

                    // Right: Quick -5/+5 when idle + Primary Start/Pause + Reset
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isIdle) {
                            NudgePillButton(
                                label = "-5",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNudgeMinutes(-5)
                                }
                            )
                            NudgePillButton(
                                label = "+5",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNudgeMinutes(5)
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onResetTimer()
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "RESET",
                                    color = PomoIvory.copy(alpha = 0.82f),
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (ui.isRunning) Color.White.copy(alpha = 0.14f) else PomoIvory)
                                .border(
                                    width = 0.9.dp,
                                    color = if (ui.isRunning) ui.accentColor.copy(alpha = 0.55f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(onClick = toggleStartPause)
                                .padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    ui.isRunning -> "JEDA"
                                    ui.isPaused -> "LANJUT"
                                    else -> "MULAI"
                                },
                                color = if (ui.isRunning) PomoIvory else Color(0xFF0A0B0E),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipClockSlab(
    digits: String,
    digitSp: androidx.compose.ui.unit.TextUnit,
    textColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0A0B0E).copy(alpha = 0.88f))
            .border(1.dp, borderColor, RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digits,
            color = textColor,
            fontFamily = OswaldFontFamily,
            fontSize = digitSp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            maxLines = 1
        )
        // Subtle mechanical split-flap center hinge hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.8.dp)
                .background(Color(0xFF030406).copy(alpha = 0.92f))
        )
    }
}

@Composable
private fun NudgePillButton(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = PomoIvory.copy(alpha = 0.84f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun PhaseChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = if (selected) 0.9.dp else 0.dp,
                color = if (selected) accentColor.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) PomoIvory else PomoIvory.copy(alpha = 0.52f),
            fontFamily = JakartaFontFamily,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LandscapePhasePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = 0.8.dp,
                color = if (selected) accent.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) PomoIvory else PomoIvory.copy(alpha = 0.58f),
            fontFamily = JakartaFontFamily,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
