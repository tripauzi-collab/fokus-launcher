package com.fokus.launcher.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.graphics.graphicsLayer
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
 * Niagara-style right-edge alphabet scrubber.
 * - Completely hidden visually on the Home screen (showLetters = false), while keeping
 *   a sleek invisible lower-60% right-edge touch strip so sliding from the right edge
 *   immediately opens the vertical App Drawer and reveals the alphabet rail seamlessly.
 * - Visible in the lower ~60% of the screen inside the App Drawer for effortless one-hand reach.
 */
@Composable
fun NiagaraAlphabetRail(
    letters: List<Char>,
    showLetters: Boolean,
    onScrubLetter: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var railHeightPx by remember { mutableIntStateOf(1) }
    var isScrubbing by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var activeIndex by remember { mutableIntStateOf(-1) }
    val touchYPxState = remember { mutableFloatStateOf(0f) }

    val bubbleHalfPx = remember(density) { with(density) { 27.dp.toPx() } }
    val bubbleOffsetXPx = remember(density) { with(density) { (-62).dp.roundToPx() } }
    val maxWaveShiftPx = remember(density) { with(density) { (-20).dp.toPx() } }

    val railVisibilityAlpha by animateFloatAsState(
        targetValue = if (showLetters || isScrubbing) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "rail_visibility"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 26.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        // Lower 60% of screen height — narrower touch zone when invisible on Home so it doesn't interfere with dock icons
        Box(
            modifier = Modifier
                .fillMaxHeight(0.60f)
                .width(if (showLetters || isScrubbing) 44.dp else 24.dp)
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
                            touchYPxState.floatValue = clampedY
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
            // Floating Niagara letter bubble (deferred to layout phase -> 0 recompositions on drag)
            androidx.compose.animation.AnimatedVisibility(
                visible = isScrubbing && activeLetter != null,
                enter = fadeIn(tween(90)) + scaleIn(tween(110), initialScale = 0.8f),
                exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.8f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        val yOff = (touchYPxState.floatValue - bubbleHalfPx)
                            .coerceIn(0f, (railHeightPx - bubbleHalfPx * 2).coerceAtLeast(0f))
                            .roundToInt()
                        IntOffset(x = bubbleOffsetXPx, y = yOff)
                    }
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeLetter?.toString() ?: "",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontFamily = MontserratFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Alphabet column — 100% hidden on Home, smoothly fades in when entering App Drawer
            if (railVisibilityAlpha > 0.01f) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(end = 9.dp, top = 4.dp, bottom = 4.dp)
                        .graphicsLayer { alpha = railVisibilityAlpha },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    letters.forEachIndexed { index, letter ->
                        val targetWave = if (isScrubbing && activeIndex >= 0) {
                            val dist = abs(index - activeIndex).toFloat()
                            exp(-(dist * dist) / 4.8f)
                        } else {
                            0f
                        }
                        val wave by animateFloatAsState(
                            targetValue = targetWave,
                            animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
                            label = "wave_$index"
                        )
                        val isSelected = index == activeIndex && isScrubbing

                        Text(
                            text = letter.toString(),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            fontFamily = MontserratFontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.graphicsLayer {
                                translationX = maxWaveShiftPx * wave
                                val s = 1f + (0.5f * wave)
                                scaleX = s
                                scaleY = s
                                alpha = if (isScrubbing) (0.35f + 0.65f * wave) else 0.55f
                            }
                        )
                    }
                }
            }
        }
    }
}
