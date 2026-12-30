package com.fokus.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.ui.theme.MontserratFontFamily
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Niagara-style persistent right-edge alphabet scrubber.
 * Stays mounted across HOME <-> DRAWER transitions so touching and dragging on the
 * right edge immediately opens the vertical app list and tracks your thumb continuously.
 */
@Composable
fun NiagaraAlphabetRail(
    letters: List<Char>,
    onScrubLetter: (Char) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var railHeightPx by remember { mutableIntStateOf(1) }
    var isScrubbing by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var activeIndex by remember { mutableIntStateOf(-1) }
    var touchYPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 24.dp, bottom = 14.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(42.dp),
            horizontalAlignment = Alignment.End
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .width(42.dp)
                    .onSizeChanged { size ->
                        if (size.height > 0) railHeightPx = size.height
                    }
                    .pointerInput(letters) {
                        if (letters.isEmpty()) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()

                            fun updateAtY(y: Float) {
                                val clampedY = y.coerceIn(0f, railHeightPx.toFloat())
                                touchYPx = clampedY
                                val fraction = (clampedY / railHeightPx.toFloat()).coerceIn(0f, 0.9999f)
                                val idx = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                val letter = letters[idx]
                                if (!isScrubbing || idx != activeIndex) {
                                    isScrubbing = true
                                    activeIndex = idx
                                    activeLetter = letter
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onScrubLetter(letter)
                                }
                            }

                            updateAtY(down.position.y)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                updateAtY(change.position.y)
                            }

                            isScrubbing = false
                            activeIndex = -1
                        }
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                // Floating Niagara-style letter indicator bubble to the left of the finger
                val bubbleHalfPx = with(density) { 28.dp.toPx() }
                val bubbleYOffset = (touchYPx - bubbleHalfPx)
                    .coerceIn(0f, (railHeightPx - bubbleHalfPx * 2).coerceAtLeast(0f))
                    .roundToInt()

                androidx.compose.animation.AnimatedVisibility(
                    visible = isScrubbing && activeLetter != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.75f),
                    exit = fadeOut() + scaleOut(targetScale = 0.75f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset {
                            IntOffset(
                                x = with(density) { (-62).dp.roundToPx() },
                                y = bubbleYOffset
                            )
                        }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = activeLetter?.toString() ?: "",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontFamily = MontserratFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Vertical alphabet list with subtle Niagara curved wave when scrubbing
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(end = 8.dp, top = 8.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    letters.forEachIndexed { index, letter ->
                        val distance = if (isScrubbing && activeIndex >= 0) {
                            abs(index - activeIndex).toFloat()
                        } else {
                            99f
                        }
                        // Smooth Gaussian wave curve around finger
                        val wave = if (isScrubbing) exp(-(distance * distance) / 5.5f) else 0f
                        val shiftLeftDp = (-20f * wave).dp
                        val letterScale = 1f + (0.55f * wave)
                        val alpha = if (isScrubbing) (0.35f + 0.65f * wave) else 0.42f

                        Text(
                            text = letter.toString(),
                            color = if (index == activeIndex && isScrubbing) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground.copy(alpha = alpha)
                            },
                            fontFamily = MontserratFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = if (index == activeIndex && isScrubbing) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Medium
                            },
                            modifier = Modifier
                                .offset(x = shiftLeftDp)
                                .scale(letterScale)
                        )
                    }
                }
            }

            // Discreet Settings trigger right below the alphabet rail
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .padding(end = 4.dp, top = 4.dp)
                    .size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreHoriz,
                    contentDescription = "Pengaturan",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
