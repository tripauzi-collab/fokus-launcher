package com.fokus.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.FocusTask
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.SpotlightCommandId
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.OswaldFontFamily
import kotlinx.coroutines.delay

/**
 * Full-screen AMOLED Mindful Breathing Pause ("Jeda Sadar") before opening a distracting app.
 * Uses a one-shot Animatable (NO rememberInfiniteTransition) so GPU drops to 0 FPS once unlocked.
 */
@Composable
fun MindfulPauseOverlay(
    app: AppInfo,
    pauseSeconds: Int,
    savedTodayCount: Int,
    onCancelStayFocused: () -> Unit,
    onProceedOpen: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val totalSec = pauseSeconds.coerceIn(3, 8)
    var remainingSec by remember(app.id) { mutableIntStateOf(totalSec) }
    val breathScale = remember(app.id) { Animatable(0.46f) }

    // One-shot breathing expand -> gentle exhale over totalSec, then settles cleanly at 0 FPS
    LaunchedEffect(app.id, totalSec) {
        val halfMs = (totalSec * 520).coerceAtLeast(1200)
        val restMs = (totalSec * 480).coerceAtLeast(1000)
        breathScale.animateTo(1.0f, animationSpec = tween(halfMs, easing = EaseInOutSine))
        breathScale.animateTo(0.72f, animationSpec = tween(restMs, easing = EaseInOutSine))
    }

    LaunchedEffect(app.id, totalSec) {
        var sec = totalSec
        while (sec > 0) {
            remainingSec = sec
            delay(1000L)
            sec -= 1
        }
        remainingSec = 0
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val unlocked = remainingSec <= 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040406).copy(alpha = 0.97f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "JEDA SADAR",
                color = Color.White.copy(alpha = 0.48f),
                fontFamily = JakartaFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.2.sp
            )

            Spacer(modifier = Modifier.height(34.dp))

            // Serene monochrome breathing ring (one-shot Animatable)
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    val r = maxR * breathScale.value
                    drawCircle(
                        color = Color.White.copy(alpha = 0.07f),
                        radius = r
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = r * 0.74f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.32f),
                        radius = r,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                Text(
                    text = if (unlocked) "SIAP" else "$remainingSec",
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = OswaldFontFamily,
                    fontSize = if (unlocked) 24.sp else 54.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = if (unlocked) 3.sp else 0.sp
                )
            }

            Spacer(modifier = Modifier.height(34.dp))

            Text(
                text = if (unlocked) "Pilihan ada di tanganmu." else "Tarik napas pelan...",
                color = Color.White,
                fontFamily = JakartaFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Yakin kamu perlu membuka ${app.label} sekarang?",
                color = Color.White.copy(alpha = 0.64f),
                fontFamily = JakartaFontFamily,
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )

            if (savedTodayCount > 0) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Hari ini kamu sudah menahan ${savedTodayCount}× distraksi",
                    color = Color.White.copy(alpha = 0.56f),
                    fontFamily = JakartaFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(44.dp))

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCancelStayFocused()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0A0A0C)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = "Batal — Tetap Fokus",
                    fontFamily = JakartaFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onProceedOpen,
                enabled = unlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (unlocked) {
                        "Tetap Buka ${app.label}"
                    } else {
                        "Tunggu ${remainingSec} detik..."
                    },
                    color = if (unlocked) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.30f),
                    fontFamily = JakartaFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Fokus Hub: Pomodoro Focus Timer (timestamp-based, 0% background CPU) + Daily Focus Checklist
 * + Mindful Pause stats + 1-Tap Quick System Controls.
 */
@Composable
fun FocusHubSheet(
    settings: LauncherSettings,
    isActivityResumed: Boolean,
    savedTodayCount: Int,
    isFlashlightOn: Boolean,
    onAddTask: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onClearCompletedTasks: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onStopTimer: () -> Unit,
    onRunCommand: (SpotlightCommandId) -> Unit,
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var taskDraft by remember { mutableStateOf("") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val timerActive = settings.focusTimerEndMillis > nowMs
    val remainingMs = (settings.focusTimerEndMillis - nowMs).coerceAtLeast(0L)

    // Strict thermal guard: ONLY ticks 1x/sec while Activity is resumed AND this sheet is open AND timer active!
    LaunchedEffect(settings.focusTimerEndMillis, isActivityResumed) {
        if (isActivityResumed && settings.focusTimerEndMillis > System.currentTimeMillis()) {
            while (true) {
                val cur = System.currentTimeMillis()
                nowMs = cur
                if (cur >= settings.focusTimerEndMillis) {
                    onStopTimer()
                    break
                }
                delay(1000L)
            }
        } else {
            nowMs = System.currentTimeMillis()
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060608).copy(alpha = 0.98f))
            .then(topSafeModifier)
            .then(bottomSafeModifier)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "FOKUS HUB",
                    color = Color.White,
                    fontFamily = JakartaFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "Timer Fokus • Target Hari Ini • Kontrol Cepat",
                    color = Color.White.copy(alpha = 0.50f),
                    fontFamily = JakartaFontFamily,
                    fontSize = 11.5.sp
                )
            }

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Tutup",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // CARD 1: Pomodoro Focus Timer
            item(key = "hub_timer") {
                val totalMs = (settings.focusTimerTotalMinutes.coerceAtLeast(1) * 60_000L).toFloat()
                val fraction = if (timerActive) (remainingMs / totalMs).coerceIn(0f, 1f) else 0f
                val remSec = (remainingMs / 1000L).toInt()
                val mm = (remSec / 60).toString().padStart(2, '0')
                val ss = (remSec % 60).toString().padStart(2, '0')

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF111216))
                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TIMER FOKUS",
                            color = Color.White.copy(alpha = 0.54f),
                            fontFamily = JakartaFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.8.sp
                        )
                        if (timerActive) {
                            Text(
                                text = "SEDANG BERJALAN",
                                color = Color.White.copy(alpha = 0.88f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier.size(134.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sw = 5.dp.toPx()
                            val inset = sw / 2f
                            val arcSize = Size(size.width - sw, size.height - sw)
                            drawArc(
                                color = Color.White.copy(alpha = 0.10f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                            if (timerActive) {
                                drawArc(
                                    color = Color.White,
                                    startAngle = -90f,
                                    sweepAngle = 360f * fraction,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (timerActive) "$mm:$ss" else "${settings.focusTimerTotalMinutes}:00",
                                color = Color.White,
                                fontFamily = OswaldFontFamily,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (timerActive) "tetap fokus" else "pilih durasi",
                                color = Color.White.copy(alpha = 0.46f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (timerActive) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStopTimer()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Hentikan Timer",
                                color = Color.White,
                                fontFamily = JakartaFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15, 25, 45).forEach { mins ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStartTimer(mins)
                                        }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$mins mnt",
                                        color = Color.White,
                                        fontFamily = JakartaFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CARD 2: Daily Focus Checklist
            item(key = "hub_tasks") {
                val hasCompleted = settings.focusTasks.any { it.done }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF111216))
                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "FOKUS HARI INI (${settings.focusTasks.size}/6)",
                            color = Color.White.copy(alpha = 0.54f),
                            fontFamily = JakartaFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.6.sp
                        )
                        if (hasCompleted) {
                            Text(
                                text = "Hapus selesai",
                                color = Color.White.copy(alpha = 0.72f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { onClearCompletedTasks() }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (settings.focusTasks.size < 6) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = taskDraft,
                                onValueChange = { taskDraft = it.take(80) },
                                placeholder = {
                                    Text(
                                        text = "Tulis 1 target penting hari ini...",
                                        fontFamily = JakartaFontFamily,
                                        fontSize = 13.5.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (taskDraft.isNotBlank()) {
                                            onAddTask(taskDraft)
                                            taskDraft = ""
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.White.copy(alpha = 0.6f),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (taskDraft.isNotBlank()) Color.White else Color.White.copy(alpha = 0.10f)
                                    )
                                    .clickable(enabled = taskDraft.isNotBlank()) {
                                        onAddTask(taskDraft)
                                        taskDraft = ""
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Tambah",
                                    tint = if (taskDraft.isNotBlank()) Color(0xFF0A0A0C) else Color.White.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    if (settings.focusTasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        settings.focusTasks.forEach { task ->
                            FocusTaskRow(
                                task = task,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTask(task.id)
                                },
                                onDelete = { onDeleteTask(task.id) }
                            )
                        }
                    }
                }
            }

            // CARD 3: Mindful Pause Daily Stats + 1-Tap Quick Controls
            item(key = "hub_quick") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF111216))
                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "JEDA SADAR (ANTI-DOOMSCROLL)",
                                color = Color.White.copy(alpha = 0.54f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${settings.mindfulPackages.size} aplikasi dijaga  •  ${savedTodayCount}× distraksi tertahan hari ini",
                                color = Color.White.copy(alpha = 0.86f),
                                fontFamily = JakartaFontFamily,
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HubQuickPill(
                            label = if (isFlashlightOn) "Senter • ON" else "Senter",
                            highlighted = isFlashlightOn,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRunCommand(SpotlightCommandId.TOGGLE_FLASHLIGHT)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        HubQuickPill(
                            label = "Kamera",
                            highlighted = false,
                            onClick = {
                                onRunCommand(SpotlightCommandId.OPEN_CAMERA)
                                onClose()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HubQuickPill(
                            label = "Wi-Fi",
                            highlighted = false,
                            onClick = {
                                onRunCommand(SpotlightCommandId.OPEN_WIFI)
                                onClose()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        HubQuickPill(
                            label = "Bluetooth",
                            highlighted = false,
                            onClick = {
                                onRunCommand(SpotlightCommandId.OPEN_BLUETOOTH)
                                onClose()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "hub_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FocusTaskRow(
    task: FocusTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (task.done) Color.White else Color.Transparent)
                .border(
                    width = 1.4.dp,
                    color = if (task.done) Color.White else Color.White.copy(alpha = 0.42f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (task.done) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color(0xFF0A0A0C),
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = task.text,
            color = if (task.done) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.92f),
            fontFamily = JakartaFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Hapus",
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun HubQuickPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlighted) Color.White else Color.White.copy(alpha = 0.08f))
            .border(
                width = 0.8.dp,
                color = if (highlighted) Color.White else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (highlighted) Color(0xFF0A0A0C) else Color.White.copy(alpha = 0.90f),
            fontFamily = JakartaFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
