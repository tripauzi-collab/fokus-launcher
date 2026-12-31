package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private val StudioIvory = Color(0xFFF5F2EB)
private val StudioSage = Color(0xFF6EE7B7)
private val StudioBreakAmber = Color(0xFFF5B971)

/**
 * TEMPLATE 7: FOCUS STUDIO — Dedicated Interactive Pomodoro Focus Home Template.
 * Designed around matte dark obsidian stone + subtle sage/ivory horological timer ring.
 * Thermal guarantee: 0% CPU when idle or paused; ticks 1x/sec ONLY while actively running on screen.
 */
@Composable
fun FocusStudioHome(
    clock: HomeClockData,
    isActivityResumed: Boolean,
    sessionsTodayCount: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onSelectDuration: (minutes: Int, isBreak: Boolean) -> Unit,
    onStartTimer: (minutes: Int, isBreak: Boolean) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSessionCompleted: () -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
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
    val haptic = LocalHapticFeedback.current
    val s = settings.heroScale.coerceIn(0.86f, 1.20f)
    var tickNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var justCompleted by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var taskDraft by remember { mutableStateOf("") }

    val endMillis = settings.focusTimerEndMillis
    val pausedRemaining = settings.focusTimerPausedRemainingMs
    val totalMs = (settings.focusTimerTotalMinutes.coerceIn(1, 120) * 60_000L)

    // Strict thermal guard: ONLY tick 1x/sec while Activity is actively RESUMED on screen AND timer is running!
    // Cancels immediately on screen-off or switching to another app -> 0.0% background CPU!
    LaunchedEffect(endMillis, isActivityResumed) {
        if (isActivityResumed && endMillis > 0L) {
            justCompleted = false
            tickNow = System.currentTimeMillis()
            while (true) {
                val rem = endMillis - System.currentTimeMillis()
                tickNow = System.currentTimeMillis()
                if (rem <= 0L) {
                    justCompleted = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (!settings.focusTimerIsBreak) {
                        onSessionCompleted()
                    } else {
                        onResetTimer()
                    }
                    break
                }
                delay(1000L)
            }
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
    val formattedCountdown = "%02d:%02d".format(minsPart, secsPart)
    val progressFraction = (displayRemainingMs.toFloat() / totalMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val ringAccent = when {
        settings.focusTimerIsBreak -> StudioBreakAmber
        isPaused -> StudioBreakAmber
        isRunning -> StudioSage
        justCompleted -> StudioSage
        else -> StudioIvory
    }

    val statusHeader = when {
        isRunning && settings.focusTimerIsBreak -> "ISTIRAHAT"
        isRunning -> "DEEP FOCUS"
        isPaused -> "TERJEDA"
        justCompleted -> "SESI SELESAI"
        settings.focusTimerIsBreak -> "MODE ISTIRAHAT"
        else -> "FOCUS STUDIO"
    }

    fun handlePrimaryAction() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        justCompleted = false
        when {
            isRunning -> onPauseTimer()
            isPaused -> onResumeTimer()
            else -> onStartTimer(settings.focusTimerTotalMinutes, settings.focusTimerIsBreak)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal Top Masthead: Live Session Status + Real-Time Clock & Daily Sessions Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ringAccent)
                )
                Text(
                    text = statusHeader,
                    color = StudioIvory.copy(alpha = 0.90f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sessionsTodayCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(StudioSage.copy(alpha = 0.16f))
                            .border(0.7.dp, StudioSage.copy(alpha = 0.36f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${sessionsTodayCount}× HARI INI",
                            color = StudioSage,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                    }
                }
                Text(
                    text = clock.timeSubText,
                    color = StudioIvory.copy(alpha = 0.60f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.55f))

        // Monumental Sculptural Pomodoro Ring (1-tap ring to Start / Pause / Resume!)
        val ringSize = (248f * s).coerceIn(220f, 276f).dp
        Box(
            modifier = Modifier
                .size(ringSize)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { handlePrimaryAction() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.minDimension / 2f - 8.dp.toPx()

                // Quiet outer track circle
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )

                // 60 fine horological ticks inside the ring
                for (i in 0 until 60) {
                    val rad = Math.toRadians(i * 6.0 - 90.0)
                    val c = cos(rad).toFloat()
                    val sn = sin(rad).toFloat()
                    val major = i % 5 == 0
                    val rIn = if (major) radius * 0.875f else radius * 0.905f
                    val rOut = radius * 0.935f
                    drawLine(
                        color = if (major) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.12f),
                        start = Offset(cx + c * rIn, cy + sn * rIn),
                        end = Offset(cx + c * rOut, cy + sn * rOut),
                        strokeWidth = if (major) 1.5.dp.toPx() else 0.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Active progress arc
                val sweep = progressFraction * 360f
                drawArc(
                    color = if (isRunning || isPaused) ringAccent else StudioIvory.copy(alpha = 0.38f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - radius, cy - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Leading luminous indicator bead
                val tipRad = Math.toRadians(-90.0 + sweep)
                val tipX = cx + (radius * cos(tipRad)).toFloat()
                val tipY = cy + (radius * sin(tipRad)).toFloat()
                if (isRunning || isPaused) {
                    drawCircle(
                        color = ringAccent.copy(alpha = 0.24f),
                        radius = 10.dp.toPx(),
                        center = Offset(tipX, tipY)
                    )
                }
                drawCircle(
                    color = if (isRunning || isPaused) ringAccent else StudioIvory,
                    radius = 4.6.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        justCompleted -> "SELESAI ✓"
                        settings.focusTimerIsBreak -> "ISTIRAHAT"
                        isPaused -> "TERJEDA"
                        isRunning -> "BERJALAN"
                        else -> "POMODORO"
                    },
                    color = if (isRunning || isPaused || justCompleted) ringAccent else StudioIvory.copy(alpha = 0.52f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.0.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedCountdown,
                    color = StudioIvory,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = (58f * s).coerceIn(48f, 68f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.5).sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when {
                        isRunning -> "ketuk cincin untuk jeda"
                        isPaused -> "ketuk cincin untuk lanjut"
                        else -> "ketuk cincin untuk mulai"
                    },
                    color = StudioIvory.copy(alpha = 0.42f),
                    fontFamily = JakartaFontFamily,
                    fontSize = 10.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Clean Duration Preset Row (5m Break, 15m, 25m, 45m)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val presets = listOf(
                Triple(5, true, "5m Break"),
                Triple(15, false, "15m"),
                Triple(25, false, "25m"),
                Triple(45, false, "45m")
            )
            presets.forEach { (mins, isBrk, label) ->
                val selected = settings.focusTimerTotalMinutes == mins && settings.focusTimerIsBreak == isBrk
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selected) StudioIvory.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f)
                        )
                        .border(
                            width = if (selected) 1.dp else 0.7.dp,
                            color = if (selected) ringAccent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            justCompleted = false
                            onSelectDuration(mins, isBrk)
                        }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = if (selected) StudioIvory else StudioIvory.copy(alpha = 0.56f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tactile Primary Start/Pause + Reset Controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isRunning) Color.White.copy(alpha = 0.14f) else StudioIvory)
                    .border(
                        width = if (isRunning) 1.dp else 0.dp,
                        color = if (isRunning) StudioIvory.copy(alpha = 0.35f) else Color.Transparent,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable { handlePrimaryAction() }
                    .padding(horizontal = 30.dp, vertical = 12.dp)
            ) {
                Text(
                    text = when {
                        isRunning -> "JEDA"
                        isPaused -> "LANJUTKAN"
                        settings.focusTimerIsBreak -> "MULAI ISTIRAHAT"
                        else -> "MULAI FOKUS"
                    },
                    color = if (isRunning) StudioIvory else Color(0xFF0A0A0C),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }

            if (isRunning || isPaused) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(999.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            justCompleted = false
                            onResetTimer()
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "RESET",
                        color = StudioIvory.copy(alpha = 0.80f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Ultra-Clean Inline Focus Target Card (1-tap check or add session intention)
        val activeTask = settings.focusTasks.firstOrNull { !it.done } ?: settings.focusTasks.lastOrNull()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0D0F11).copy(alpha = 0.72f))
                .border(0.8.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(18.dp))
                .clickable {
                    if (activeTask != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleTask(activeTask.id)
                    } else {
                        taskDraft = ""
                        showTaskDialog = true
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeTask != null) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (activeTask.done) StudioSage else Color.Transparent)
                        .border(
                            width = 1.4.dp,
                            color = if (activeTask.done) StudioSage else StudioIvory.copy(alpha = 0.45f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeTask.done) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color(0xFF0A0A0C),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TARGET SESI",
                        color = StudioIvory.copy(alpha = 0.42f),
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = activeTask.text,
                        color = if (activeTask.done) StudioIvory.copy(alpha = 0.46f) else StudioIvory.copy(alpha = 0.92f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (activeTask.done) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "+",
                    color = StudioIvory.copy(alpha = 0.72f),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            taskDraft = ""
                            showTaskDialog = true
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onDeleteTask(activeTask.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Hapus Target",
                        tint = StudioIvory.copy(alpha = 0.40f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .border(1.3.dp, StudioIvory.copy(alpha = 0.36f), CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Tambah 1 target fokus sesi ini...",
                    color = StudioIvory.copy(alpha = 0.50f),
                    fontFamily = JakartaFontFamily,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "+",
                    color = StudioSage,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.75f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        // Subtle Bottom Minimalist Favorite Dock (supports full long-press reorder!)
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

    if (showTaskDialog) {
        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = { Text("Target Fokus Sesi Ini") },
            text = {
                OutlinedTextField(
                    value = taskDraft,
                    onValueChange = { taskDraft = it.take(80) },
                    label = { Text("Contoh: Selesaikan revisi laporan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = taskDraft.trim()
                        if (cleaned.isNotEmpty()) {
                            onAddTask(cleaned)
                        }
                        showTaskDialog = false
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTaskDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
