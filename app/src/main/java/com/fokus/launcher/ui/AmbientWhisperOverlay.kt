package com.fokus.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.R
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

@Immutable
data class AmbientDeviceState(
    val isMusicActive: Boolean = false,
    val isCharging: Boolean = false,
    val isBatteryFull: Boolean = false,
    val batteryPercent: Int = 100,
    val chargeSpeedLabel: String = "",
    val chargeMinutesRemaining: Int? = null,
    val isDndActive: Boolean = false,
    val isSilentRinger: Boolean = false,
    val isHotspotOn: Boolean = false,
    val isAirplaneMode: Boolean = false
)

/**
 * Top Contextual Whispers — 100% INVISIBLE during normal idle state!
 * Only surfaces ultra-refined micro-pills when:
 * - Silent Status Whisper detects hidden active alerts (DND, Silent, Hotspot, Airplane, Low Battery <=15%)
 * - Smart Charging Whisper detects active charger connection (Fast/Turbo Charge + % + est. minutes)
 */
@Composable
fun AmbientTopWhispers(
    ambient: AmbientDeviceState,
    settings: LauncherSettings,
    onOpenDndSettings: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    onOpenAirplaneSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep Pomodoro templates 100% pure and distraction-free
    if (settings.template.isPomodoro) return

    val showStatusBar = settings.silentStatusWhisperEnabled
    val showLowBattery = showStatusBar && !ambient.isCharging && ambient.batteryPercent in 1..15
    val showDnd = showStatusBar && ambient.isDndActive
    val showSilent = showStatusBar && !ambient.isDndActive && ambient.isSilentRinger
    val showHotspot = showStatusBar && ambient.isHotspotOn
    val showAirplane = showStatusBar && ambient.isAirplaneMode
    val hasAnySilentAlert = showDnd || showSilent || showHotspot || showAirplane || showLowBattery
    val showCharging = settings.chargingCapsuleEnabled && ambient.isCharging

    if (!hasAnySilentAlert && !showCharging) return

    Column(
        modifier = modifier
            .padding(top = 10.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Silent Status Whisper Badges (only active hidden flags!)
        AnimatedVisibility(
            visible = hasAnySilentAlert,
            enter = fadeIn(tween(180)) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { -it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(160)) { -it / 2 }
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showDnd) {
                    SilentMicroChip(
                        label = "DND",
                        dotColor = Color(0xFFC084FC),
                        onClick = onOpenDndSettings
                    )
                }
                if (showSilent) {
                    SilentMicroChip(
                        label = "SENYAP",
                        dotColor = Color(0xFF94A3B8),
                        onClick = onOpenDndSettings
                    )
                }
                if (showHotspot) {
                    SilentMicroChip(
                        label = "HOTSPOT",
                        dotColor = Color(0xFFFBBF24),
                        onClick = onOpenHotspotSettings
                    )
                }
                if (showAirplane) {
                    SilentMicroChip(
                        label = "PESAWAT",
                        dotColor = Color(0xFF38BDF8),
                        onClick = onOpenAirplaneSettings
                    )
                }
                if (showLowBattery) {
                    SilentMicroChip(
                        label = "LOW ${ambient.batteryPercent}%",
                        dotColor = Color(0xFFEF4444),
                        onClick = onOpenBatterySettings
                    )
                }
            }
        }

        // 2. Smart Charging Whisper Capsule (only while plugged in!)
        AnimatedVisibility(
            visible = showCharging,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { -it / 2 }
        ) {
            SmartChargingPill(
                batteryPercent = ambient.batteryPercent,
                isFull = ambient.isBatteryFull,
                speedLabel = ambient.chargeSpeedLabel,
                minutesRemaining = ambient.chargeMinutesRemaining,
                onClick = onOpenBatterySettings
            )
        }
    }
}

@Composable
private fun SilentMicroChip(
    label: String,
    dotColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF0A0B0F).copy(alpha = 0.80f))
            .border(0.7.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.5.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.90f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
private fun SmartChargingPill(
    batteryPercent: Int,
    isFull: Boolean,
    speedLabel: String,
    minutesRemaining: Int?,
    onClick: () -> Unit
) {
    val accent = when {
        isFull -> Color(0xFF4ADE80)
        speedLabel.contains("Turbo", ignoreCase = true) -> Color(0xFF38BDF8)
        else -> Color(0xFF34D399)
    }
    val statusDetail = buildString {
        if (isFull) {
            append("Penuh")
        } else {
            append(speedLabel.ifBlank { "Mengisi" })
            if (minutesRemaining != null && minutesRemaining in 1..600) {
                append(" · ~${minutesRemaining}m")
            }
        }
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF090B0E).copy(alpha = 0.84f))
            .border(0.75.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Crisp vector lightning bolt (zero drawable overhead)
            Canvas(modifier = Modifier.size(width = 9.dp, height = 13.dp)) {
                val w = size.width
                val h = size.height
                val bolt = Path().apply {
                    moveTo(w * 0.62f, 0f)
                    lineTo(0f, h * 0.56f)
                    lineTo(w * 0.45f, h * 0.56f)
                    lineTo(w * 0.36f, h)
                    lineTo(w, h * 0.42f)
                    lineTo(w * 0.54f, h * 0.42f)
                    close()
                }
                drawPath(path = bolt, color = accent)
            }
            Text(
                text = "$batteryPercent%",
                color = Color.White,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
            Text(
                text = "·  $statusDetail",
                color = Color.White.copy(alpha = 0.70f),
                fontFamily = JakartaFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Razor-thin luminous battery fill line tucked cleanly at bottom of pill
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.72f)
                .height(1.8.dp)
        ) {
            val fillW = size.width * (batteryPercent.coerceIn(0, 100) / 100f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                size = size,
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.88f),
                size = Size(fillW, size.height),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

/**
 * Dynamic Auto-Hide Music Capsule ("Kapsul Musik Dinamis"):
 * - 100% invisible when silent!
 * - Slides up smoothly the millisecond music starts playing (Spotify, YT Music, etc.).
 * - Keeps a calm 5-second grace window after pausing so you can hit Play again, then vanishes cleanly.
 * - Supports horizontal swipe directly on the pill to skip tracks.
 * - Never shown on Pomodoro (distraction-free) or Nordic Fog (already has dedicated Media strip).
 */
@Composable
fun AmbientMusicCapsule(
    isMusicActive: Boolean,
    settings: LauncherSettings,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onOpenMusicApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allowedOnTemplate = settings.musicCapsuleEnabled &&
        !settings.template.isPomodoro &&
        settings.template != LauncherTemplate.NORDIC_FOG

    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(isMusicActive, allowedOnTemplate) {
        if (!allowedOnTemplate) {
            visible = false
        } else if (isMusicActive) {
            visible = true
        } else if (visible) {
            // Brief 5s grace window after pausing, then disappear completely (0% idle!)
            delay(5000L)
            visible = false
        }
    }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipePx = remember(density) { with(density) { 42.dp.toPx() } }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 },
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF0A0B0F).copy(alpha = 0.88f))
                .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                .pointerInput(swipePx, onMediaNext, onMediaPrev) {
                    var totalX = 0f
                    var fired = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            totalX = 0f
                            fired = false
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            if (!fired) {
                                totalX += dragAmount
                                if (totalX < -swipePx) {
                                    fired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMediaNext()
                                } else if (totalX > swipePx) {
                                    fired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMediaPrev()
                                }
                            }
                        }
                    )
                }
                .padding(start = 15.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Minimalist Audio Emblem + Tappable Status -> Opens Music Player
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenMusicApp()
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val barTint = if (isMusicActive) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.42f)
                Canvas(modifier = Modifier.size(width = 14.dp, height = 14.dp)) {
                    val barW = size.width * 0.22f
                    val r = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    val heights = if (isMusicActive) listOf(0.55f, 1.0f, 0.72f) else listOf(0.32f, 0.32f, 0.32f)
                    heights.forEachIndexed { idx, frac ->
                        val bh = size.height * frac
                        val x = idx * (barW + size.width * 0.16f)
                        drawRoundRect(
                            color = barTint,
                            topLeft = Offset(x, size.height - bh),
                            size = Size(barW, bh),
                            cornerRadius = r
                        )
                    }
                }

                Column {
                    Text(
                        text = if (isMusicActive) "Sedang Memutar" else "Musik Dijeda",
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Ketuk buka  ·  geser ganti lagu",
                        color = Color.White.copy(alpha = 0.46f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: Clean Tactile Transport Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMediaPrev()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_skip_prev),
                        contentDescription = "Lagu sebelumnya",
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.size(17.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMediaPlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val w = size.width
                        val h = size.height
                        if (isMusicActive) {
                            val bw = w * 0.27f
                            val corner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(w * 0.16f, h * 0.10f),
                                size = Size(bw, h * 0.80f),
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(w * 0.57f, h * 0.10f),
                                size = Size(bw, h * 0.80f),
                                cornerRadius = corner
                            )
                        } else {
                            val tri = Path().apply {
                                moveTo(w * 0.22f, h * 0.10f)
                                lineTo(w * 0.88f, h * 0.50f)
                                lineTo(w * 0.22f, h * 0.90f)
                                close()
                            }
                            drawPath(path = tri, color = Color.White)
                        }
                    }
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onMediaNext()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_skip_next),
                        contentDescription = "Lagu berikutnya",
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

/**
 * Brief 1.1s confirmation whisper whenever an Invisible Corner Shortcut fires.
 */
@Composable
fun CornerActionWhisperToast(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(240)),
        modifier = modifier.padding(bottom = 20.dp)
    ) {
        if (message != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF0A0B0F).copy(alpha = 0.86f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0C086))
                )
                Text(
                    text = message,
                    color = Color.White.copy(alpha = 0.94f),
                    fontFamily = JakartaFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
