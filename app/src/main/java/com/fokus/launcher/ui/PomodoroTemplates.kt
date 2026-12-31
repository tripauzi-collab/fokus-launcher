package com.fokus.launcher.ui

import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.PomodoroPhase
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

// Palette A — Lumina Pomodoro (Portrait): Warm Champagne-Gold & Porcelain on Warm Espresso-Obsidian
private val LuminaPorcelain = Color(0xFFFAF5EC)
private val LuminaGold = Color(0xFFE6C282)
private val LuminaMint = Color(0xFF75DFB5)
private val LuminaSky = Color(0xFF8CC8F8)

// Palette B — Analog Klasik Pomodoro (Landscape): Antique Brass, Warm Ivory & Vintage Oxblood Crimson
private val ClassicIvory = Color(0xFFF5EDE0)
private val ClassicChampagne = Color(0xFFE0C086)
private val ClassicBrassDark = Color(0xFF8F703B)
private val ClassicCrimson = Color(0xFFD6453A)
private val ClassicSage = Color(0xFF7AC9A0)
private val ClassicMoonstone = Color(0xFF8CB4DC)
private val ClassicAmber = Color(0xFFE5A44E)

@Immutable
private data class PomodoroUiState(
    val minsText: String,
    val secsText: String,
    val formattedText: String,
    val remainingSeconds: Int,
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
        remainingSeconds = totalSec,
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
 * TEMPLATE 8: ANALOG KLASIK POMODORO (LANDSCAPE — Rotated 90° Inside Portrait!)
 * Keeps MainActivity in Portrait so sliding horizontally on the TOP of the phone
 * ALWAYS switches templates identically without flipping scroll/swipe axes!
 *
 * Completely distinct visual identity from Portrait (Lumina):
 * - Authentic classic luxury mechanical analog watch face resting on warm walnut & slate desk
 * - Brushed antique gold bezel, railroad minute track, full 1..12 vintage Serif numerals,
 *   subtle countdown sector, 3D-faceted Dauphine minute hand, crimson lollipop sweep second hand,
 *   and a recessed vintage 6-o'clock time aperture
 * - Calm watchmaker desk plaque on the right with Serif wall clock & vintage crown controls
 * - 100% distraction-free (ZERO apps, ZERO dots, ZERO widgets, 0% standby CPU)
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

    val phaseAccent = when {
        ui.isPaused -> ClassicAmber
        settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK -> ClassicSage
        settings.focusTimerPhase == PomodoroPhase.LONG_BREAK -> ClassicMoonstone
        else -> ClassicChampagne
    }
    val secondHandColor = when {
        ui.isPaused -> ClassicAmber
        settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK -> ClassicSage
        settings.focusTimerPhase == PomodoroPhase.LONG_BREAK -> ClassicMoonstone
        else -> ClassicCrimson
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

    // Rotate the landscape desk layout 90° clockwise INSIDE the Portrait canvas!
    // Top of physical phone stays on LEFT -> horizontal top-zone template swipe remains 100% consistent!
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val deskWidth = maxHeight
        val deskHeight = maxWidth
        val dialSize = (deskHeight * 0.90f).coerceIn(256.dp, 344.dp)

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .requiredSize(width = deskWidth, height = deskHeight)
                .rotate(90f)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT 53%: Hero Classic Luxury Mechanical Analog Watch Face (tap dial to Start/Pause)
                Box(
                    modifier = Modifier
                        .weight(0.53f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    ClassicAnalogWatchFace(
                        remainingSeconds = ui.remainingSeconds,
                        formattedTime = ui.formattedText,
                        sectorAccent = phaseAccent,
                        secondHandColor = secondHandColor,
                        isRunning = ui.isRunning,
                        modifier = Modifier
                            .size(dialSize)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = toggleStartPause
                            )
                    )
                }

                // Subtle Antique Gold Vertical Hairline Separator
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .fillMaxHeight(0.76f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ClassicChampagne.copy(alpha = 0.24f),
                                    ClassicChampagne.copy(alpha = 0.24f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // RIGHT 47%: Calm Watchmaker Desk Plaque & Vintage Crown Controls (ZERO apps!)
                Column(
                    modifier = Modifier
                        .weight(0.47f)
                        .fillMaxHeight()
                        .padding(start = 24.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top: Classic Serif Wall Clock + Date/Battery + Pomodoro Settings Crown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = clock.timeSubText,
                                color = ClassicIvory.copy(alpha = 0.94f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = "${clock.shortDateText}  ·  $batteryPercent%",
                                color = ClassicIvory.copy(alpha = 0.48f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.4.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ClassicChampagne.copy(alpha = 0.08f))
                                .border(0.8.dp, ClassicChampagne.copy(alpha = 0.34f), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenPomodoroSettings()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_cat_pomodoro),
                                contentDescription = "Pengaturan Pomodoro",
                                tint = ClassicIvory.copy(alpha = 0.90f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Middle: Editorial Status, Session Pips & Minimalist Underlined Phase Tabs
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (ui.isRunning) secondHandColor else phaseAccent)
                                )
                                Text(
                                    text = ui.statusHeadline,
                                    color = ClassicIvory.copy(alpha = 0.92f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.6.sp
                                )
                            }

                            if (focusLabel.isNotEmpty()) {
                                Text(
                                    text = focusLabel,
                                    color = ClassicChampagne.copy(alpha = 0.80f),
                                    fontFamily = JakartaFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SESI %02d / %02d".format(sessionsTodayCount, dailyGoal),
                                    color = ClassicChampagne.copy(alpha = 0.78f),
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.6.sp
                                )
                                val shownDots = dailyGoal.coerceAtMost(6)
                                val litDots = sessionsTodayCount.coerceAtMost(shownDots)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (i in 0 until shownDots) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (i < litDots) ClassicChampagne else ClassicIvory.copy(alpha = 0.18f)
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(0.6.dp)
                                .background(ClassicChampagne.copy(alpha = 0.20f))
                        )

                        // Calm Classic Underlined Phase Tabs (zero boxy rectangles!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClassicPhaseTab(
                                title = "Fokus",
                                mins = "${settings.pomodoroFocusMinutes}m",
                                selected = settings.focusTimerPhase == PomodoroPhase.FOCUS,
                                accent = ClassicChampagne,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPhase(PomodoroPhase.FOCUS)
                                }
                            )
                            ClassicPhaseTab(
                                title = "Rehat",
                                mins = "${settings.pomodoroShortBreakMinutes}m",
                                selected = settings.focusTimerPhase == PomodoroPhase.SHORT_BREAK,
                                accent = ClassicSage,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPhase(PomodoroPhase.SHORT_BREAK)
                                }
                            )
                            ClassicPhaseTab(
                                title = "Panjang",
                                mins = "${settings.pomodoroLongBreakMinutes}m",
                                selected = settings.focusTimerPhase == PomodoroPhase.LONG_BREAK,
                                accent = ClassicMoonstone,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPhase(PomodoroPhase.LONG_BREAK)
                                }
                            )
                        }
                    }

                    // Bottom: Tactile Vintage Watch-Crown Circular Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isIdle) {
                            ClassicCrownGhostButton(
                                label = "−5",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNudgeMinutes(-5)
                                }
                            )
                        } else {
                            ClassicCrownGhostButton(
                                label = "↺",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onResetTimer()
                                }
                            )
                        }

                        // Hero Antique Champagne Circular Play / Pause Crown Button
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(if (ui.isRunning) Color.Transparent else phaseAccent)
                                .border(
                                    width = if (ui.isRunning) 1.5.dp else 0.dp,
                                    color = if (ui.isRunning) phaseAccent else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable(onClick = toggleStartPause),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayPauseVectorGlyph(
                                isPlaying = ui.isRunning,
                                tint = if (ui.isRunning) phaseAccent else Color(0xFF14110E),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (isIdle) {
                            ClassicCrownGhostButton(
                                label = "+5",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNudgeMinutes(5)
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ClassicIvory.copy(alpha = 0.05f))
                                    .border(0.8.dp, ClassicChampagne.copy(alpha = 0.24f), CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenPomodoroSettings()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_cat_pomodoro),
                                    contentDescription = "Pengaturan Pomodoro",
                                    tint = ClassicIvory.copy(alpha = 0.84f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure vector luxury mechanical analog Pomodoro dial:
 * - Brushed antique gold metallic bezel + warm ebony enamel face
 * - Classic "Chemin de Fer" railroad minute track + full upright 1..12 Serif numerals
 * - Subtle countdown wedge swept back smoothly to 12 o'clock as minutes tick down
 * - 3D-faceted ivory/gold Dauphine minute hand + vintage crimson lollipop sweep second hand
 * - Recessed chamfered vintage 6-o'clock time aperture window
 * - Zero per-frame Paint/Path allocations (all memoized) -> 0% standby CPU
 */
@Composable
private fun ClassicAnalogWatchFace(
    remainingSeconds: Int,
    formattedTime: String,
    sectorAccent: Color,
    secondHandColor: Color,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val cardinalNumPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
            color = ClassicIvory.toArgb()
        }
    }
    val minorNumPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = AndroidPaint.Align.CENTER
            color = ClassicIvory.copy(alpha = 0.84f).toArgb()
        }
    }
    val brandPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
            letterSpacing = 0.28f
            color = ClassicChampagne.copy(alpha = 0.90f).toArgb()
        }
    }
    val subBrandPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = AndroidPaint.Align.CENTER
            letterSpacing = 0.22f
            color = ClassicIvory.copy(alpha = 0.42f).toArgb()
        }
    }
    val apertureTextPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
            letterSpacing = 0.10f
            color = ClassicIvory.copy(alpha = 0.94f).toArgb()
        }
    }
    val shadowPath = remember { Path() }
    val leftFacetPath = remember { Path() }
    val rightFacetPath = remember { Path() }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension / 2f
        val caseR = outerR * 0.955f
        val bezelInnerR = caseR * 0.932f
        val dialR = bezelInnerR * 0.985f

        // 1. Soft Ambient Watch Case Shadow on Walnut Desk
        drawCircle(
            brush = Brush.radialGradient(
                0.78f to Color.Black.copy(alpha = 0.62f),
                0.93f to Color.Black.copy(alpha = 0.24f),
                1.00f to Color.Transparent,
                center = Offset(cx, cy + 3.dp.toPx()),
                radius = outerR
            ),
            radius = outerR,
            center = Offset(cx, cy + 3.dp.toPx())
        )

        // 2. Brushed Antique Champagne-Gold Metallic Case Bezel
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFFD8B77C),
                    Color(0xFF8B6D3A),
                    Color(0xFFF3DDA8),
                    Color(0xFF6E5429),
                    Color(0xFFCDA769),
                    Color(0xFF937440),
                    Color(0xFFE9CE97),
                    Color(0xFF695027),
                    Color(0xFFD8B77C)
                ),
                center = Offset(cx, cy)
            ),
            radius = caseR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFFFBECC8).copy(alpha = 0.45f),
            radius = caseR - 0.5.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 0.9.dp.toPx())
        )
        // Stepped recessed inner bezel lip
        drawCircle(
            color = Color(0xFF14110E),
            radius = bezelInnerR + 1.2.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 2.6.dp.toPx())
        )
        drawCircle(
            color = ClassicChampagne.copy(alpha = 0.48f),
            radius = bezelInnerR,
            center = Offset(cx, cy),
            style = Stroke(width = 0.75.dp.toPx())
        )

        // 3. Deep Warm Ebony-Charcoal Enamel Dial Face + Subtle Guilloché Center Ring
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Color(0xFF231F1B),
                0.56f to Color(0xFF151210),
                1.00f to Color(0xFF0A0908),
                center = Offset(cx, cy),
                radius = dialR
            ),
            radius = dialR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = ClassicChampagne.copy(alpha = 0.09f),
            radius = dialR * 0.57f,
            center = Offset(cx, cy),
            style = Stroke(width = 0.75.dp.toPx())
        )

        // 4. Mechanical Countdown Wedge Sector (sweeps clockwise from 12 o'clock to remaining minutes)
        val clampedSec = remainingSeconds.coerceAtMost(3600)
        val sweepDeg = (clampedSec / 3600f) * 360f
        if (sweepDeg > 0.25f) {
            val sectorR = dialR * 0.872f
            drawArc(
                brush = Brush.radialGradient(
                    0.00f to sectorAccent.copy(alpha = if (isRunning) 0.10f else 0.06f),
                    0.72f to sectorAccent.copy(alpha = if (isRunning) 0.22f else 0.15f),
                    1.00f to sectorAccent.copy(alpha = if (isRunning) 0.28f else 0.19f),
                    center = Offset(cx, cy),
                    radius = sectorR
                ),
                startAngle = -90f,
                sweepAngle = sweepDeg,
                useCenter = true,
                topLeft = Offset(cx - sectorR, cy - sectorR),
                size = Size(sectorR * 2f, sectorR * 2f)
            )
            // Crisp glowing progress arc nestled inside the railroad track
            val trackMidR = dialR * 0.905f
            drawArc(
                color = sectorAccent.copy(alpha = if (isRunning) 0.88f else 0.62f),
                startAngle = -90f,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(cx - trackMidR, cy - trackMidR),
                size = Size(trackMidR * 2f, trackMidR * 2f),
                style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Butt)
            )
        }

        // 5. Classic "Chemin de Fer" (Railroad) Outer Minute Track
        val railOuterR = dialR * 0.935f
        val railInnerR = dialR * 0.875f
        drawCircle(
            color = ClassicIvory.copy(alpha = 0.24f),
            radius = railOuterR,
            center = Offset(cx, cy),
            style = Stroke(width = 0.7.dp.toPx())
        )
        drawCircle(
            color = ClassicIvory.copy(alpha = 0.20f),
            radius = railInnerR,
            center = Offset(cx, cy),
            style = Stroke(width = 0.7.dp.toPx())
        )

        for (i in 0 until 60) {
            val rad = Math.toRadians(i * 6.0 - 90.0)
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val isCardinal = i % 15 == 0
            val isFiveMin = i % 5 == 0

            val tickColor = when {
                isCardinal -> ClassicChampagne
                isFiveMin -> ClassicIvory.copy(alpha = 0.84f)
                else -> ClassicIvory.copy(alpha = 0.34f)
            }
            val strokeW = when {
                isCardinal -> 2.1.dp.toPx()
                isFiveMin -> 1.4.dp.toPx()
                else -> 0.75.dp.toPx()
            }
            drawLine(
                color = tickColor,
                start = Offset(cx + cosA * railInnerR, cy + sinA * railInnerR),
                end = Offset(cx + cosA * railOuterR, cy + sinA * railOuterR),
                strokeWidth = strokeW,
                cap = StrokeCap.Butt
            )
            // Classic lume/gold pip just inside every 5-minute mark
            if (isFiveMin) {
                val pipR = dialR * 0.842f
                drawCircle(
                    color = if (isCardinal) ClassicChampagne else ClassicIvory.copy(alpha = 0.56f),
                    radius = if (isCardinal) 2.2.dp.toPx() else 1.3.dp.toPx(),
                    center = Offset(cx + cosA * pipR, cy + sinA * pipR)
                )
            }
        }

        // 6. Full Upright Classic Serif Numerals (12, 1..11) + Watchmaker Signatures + 6-o'clock Aperture
        val apertureW = dialR * 0.52f
        val apertureH = dialR * 0.195f
        val apertureLeft = cx - apertureW / 2f
        val apertureTop = cy + dialR * 0.255f
        val apertureCorner = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())

        // Recessed chamfered vintage 6-o'clock time window (drawn underneath hands like a real timepiece!)
        drawRoundRect(
            color = Color(0xFF080706),
            topLeft = Offset(apertureLeft, apertureTop),
            size = Size(apertureW, apertureH),
            cornerRadius = apertureCorner
        )
        drawRoundRect(
            color = ClassicChampagne.copy(alpha = 0.50f),
            topLeft = Offset(apertureLeft, apertureTop),
            size = Size(apertureW, apertureH),
            cornerRadius = apertureCorner,
            style = Stroke(width = 0.85.dp.toPx())
        )

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            cardinalNumPaint.textSize = dialR * 0.152f
            minorNumPaint.textSize = dialR * 0.120f
            val cardFm = cardinalNumPaint.fontMetrics
            val minorFm = minorNumPaint.fontMetrics
            val numR = dialR * 0.720f

            for (h in 1..12) {
                val rad = Math.toRadians(h * 30.0 - 90.0)
                val isCardinal = h % 3 == 0
                val paint = if (isCardinal) cardinalNumPaint else minorNumPaint
                val fm = if (isCardinal) cardFm else minorFm
                val nx = cx + cos(rad).toFloat() * numR
                val ny = cy + sin(rad).toFloat() * numR - (fm.ascent + fm.descent) / 2f
                native.drawText(h.toString(), nx, ny, paint)
            }

            // 12 o'clock Horological Signature
            brandPaint.textSize = dialR * 0.088f
            val bFm = brandPaint.fontMetrics
            native.drawText(
                "FOKUS",
                cx,
                cy - dialR * 0.34f - (bFm.ascent + bFm.descent) / 2f,
                brandPaint
            )
            subBrandPaint.textSize = dialR * 0.052f
            val sbFm = subBrandPaint.fontMetrics
            native.drawText(
                "ANALOG KLASIK",
                cx,
                cy - dialR * 0.235f - (sbFm.ascent + sbFm.descent) / 2f,
                subBrandPaint
            )

            // Exact Countdown inside 6-o'clock Recessed Window
            apertureTextPaint.textSize = dialR * 0.118f
            val apFm = apertureTextPaint.fontMetrics
            native.drawText(
                formattedTime,
                cx,
                apertureTop + apertureH / 2f - (apFm.ascent + apFm.descent) / 2f,
                apertureTextPaint
            )
        }

        // 7. 3D-Faceted Classic Dauphine Minute Hand (points to exact remaining minutes!)
        val remMins = if (remainingSeconds >= 3600 && remainingSeconds % 3600 == 0) {
            60f
        } else {
            (remainingSeconds % 3600) / 60f
        }
        val minRad = Math.toRadians((remMins / 60.0) * 360.0 - 90.0)
        val ux = cos(minRad).toFloat()
        val uy = sin(minRad).toFloat()
        val px = -uy
        val py = ux

        val tipLen = dialR * 0.775f
        val tailLen = dialR * 0.165f
        val halfW = dialR * 0.045f

        val tipX = cx + ux * tipLen
        val tipY = cy + uy * tipLen
        val tailX = cx - ux * tailLen
        val tailY = cy - uy * tailLen
        val leftX = cx + px * halfW
        val leftY = cy + py * halfW
        val rightX = cx - px * halfW
        val rightY = cy - py * halfW

        // Soft drop shadow beneath Dauphine minute hand
        val shX = 1.8.dp.toPx()
        val shY = 2.6.dp.toPx()
        shadowPath.reset()
        shadowPath.moveTo(tipX + shX, tipY + shY)
        shadowPath.lineTo(leftX + shX, leftY + shY)
        shadowPath.lineTo(tailX + shX, tailY + shY)
        shadowPath.lineTo(rightX + shX, rightY + shY)
        shadowPath.close()
        drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.45f))

        // Bright lit ivory-champagne facet
        leftFacetPath.reset()
        leftFacetPath.moveTo(tipX, tipY)
        leftFacetPath.lineTo(leftX, leftY)
        leftFacetPath.lineTo(tailX, tailY)
        leftFacetPath.close()
        drawPath(path = leftFacetPath, color = Color(0xFFFAF3E4))

        // Shaded antique gold facet (creates unmistakable 3D watchmaking depth!)
        rightFacetPath.reset()
        rightFacetPath.moveTo(tipX, tipY)
        rightFacetPath.lineTo(rightX, rightY)
        rightFacetPath.lineTo(tailX, tailY)
        rightFacetPath.close()
        drawPath(path = rightFacetPath, color = Color(0xFFC4A060))

        // 8. Classic Vintage Slender Sweep Second Hand with Open Circular Lollipop Counterbalance
        val remSecs = remainingSeconds % 60
        val secRad = Math.toRadians((remSecs / 60.0) * 360.0 - 90.0)
        val sx = cos(secRad).toFloat()
        val sy = sin(secRad).toFloat()
        val secTipX = cx + sx * dialR * 0.865f
        val secTipY = cy + sy * dialR * 0.865f
        val secTailX = cx - sx * dialR * 0.225f
        val secTailY = cy - sy * dialR * 0.225f
        val ringCenterX = cx - sx * dialR * 0.145f
        val ringCenterY = cy - sy * dialR * 0.145f

        val secShX = 1.4.dp.toPx()
        val secShY = 2.0.dp.toPx()
        drawLine(
            color = Color.Black.copy(alpha = 0.42f),
            start = Offset(secTailX + secShX, secTailY + secShY),
            end = Offset(secTipX + secShX, secTipY + secShY),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = secondHandColor,
            start = Offset(secTailX, secTailY),
            end = Offset(secTipX, secTipY),
            strokeWidth = 1.55.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF141210),
            radius = 3.8.dp.toPx(),
            center = Offset(ringCenterX, ringCenterY)
        )
        drawCircle(
            color = secondHandColor,
            radius = 3.8.dp.toPx(),
            center = Offset(ringCenterX, ringCenterY),
            style = Stroke(width = 1.55.dp.toPx())
        )

        // 9. Polished Multi-Layer Antique Gold Center Pinion Cap
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = 6.4.dp.toPx(),
            center = Offset(cx + 0.8.dp.toPx(), cy + 1.2.dp.toPx())
        )
        drawCircle(
            color = ClassicBrassDark,
            radius = 6.0.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = ClassicChampagne,
            radius = 4.3.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFF1A1612),
            radius = 1.7.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun ClassicPhaseTab(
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
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            color = if (selected) ClassicIvory else ClassicIvory.copy(alpha = 0.44f),
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = mins,
            color = if (selected) accent else ClassicIvory.copy(alpha = 0.34f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp
        )
        Box(
            modifier = Modifier
                .width(if (selected) 24.dp else 8.dp)
                .height(1.8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) accent else Color.Transparent)
        )
    }
}

@Composable
private fun ClassicCrownGhostButton(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(ClassicIvory.copy(alpha = 0.05f))
            .border(0.8.dp, ClassicChampagne.copy(alpha = 0.28f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = ClassicIvory.copy(alpha = 0.88f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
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
