package com.fokus.launcher.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import com.fokus.launcher.data.FontPreset
import com.fokus.launcher.ui.theme.resolveFontFamily
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Dual-sided Niagara-style alphabet scrubber (supports BOTH right-hand and left-hand use!).
 * - Right side: hidden on Home, revealed cleanly in lower ~60% inside App Drawer.
 * - Left side (`isLeftSide = true`): stays completely invisible until touched/scrubbed,
 *   then reveals the sleek floating letter bubble & wave popping inward to the right!
 */
@Composable
fun NiagaraAlphabetRail(
    letters: List<Char>,
    fontPreset: FontPreset,
    showLetters: Boolean,
    isLeftSide: Boolean = false,
    hideStatusBar: Boolean = true,
    hideNavBar: Boolean = true,
    onScrubLetter: (Char) -> Unit,
    onScrubActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val railFont = remember(fontPreset) { resolveFontFamily(fontPreset) }

    var railHeightPx by remember { mutableIntStateOf(1) }
    var isScrubbing by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var activeIndex by remember { mutableIntStateOf(-1) }
    val touchYPxState = remember { mutableFloatStateOf(0f) }

    val bubbleHalfPx = remember(density) { with(density) { 28.dp.toPx() } }
    val bubbleOffsetXPx = remember(density, isLeftSide) {
        with(density) { (if (isLeftSide) 64 else -64).dp.roundToPx() }
    }
    val maxWaveShiftPx = remember(density, isLeftSide) {
        with(density) { (if (isLeftSide) 22 else -22).dp.toPx() }
    }

    // Left rail stays invisible until actively scrubbed so UI remains clean without duplicate A-Z columns
    val shouldDisplayLetters = if (isLeftSide) isScrubbing else (showLetters || isScrubbing)
    val railVisibilityAlpha by animateFloatAsState(
        targetValue = if (shouldDisplayLetters) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "rail_visibility"
    )

    val topSafeModifier = if (hideStatusBar) {
        Modifier.windowInsetsPadding(WindowInsets.displayCutout)
    } else {
        Modifier.statusBarsPadding()
    }
    val bottomSafeModifier = if (hideNavBar) {
        Modifier.padding(bottom = 26.dp)
    } else {
        Modifier.navigationBarsPadding().padding(bottom = 26.dp)
    }

    val outerAlignment = if (isLeftSide) Alignment.BottomStart else Alignment.BottomEnd
    val innerAlignment = if (isLeftSide) Alignment.CenterStart else Alignment.CenterEnd
    val bubbleAlignment = if (isLeftSide) Alignment.TopStart else Alignment.TopEnd

    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(topSafeModifier)
            .then(bottomSafeModifier),
        contentAlignment = outerAlignment
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight(0.60f)
                .width(if (shouldDisplayLetters) 46.dp else 26.dp)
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
                            if (!isScrubbing) {
                                isScrubbing = true
                                onScrubActiveChange(true)
                            }
                            if (idx != activeIndex) {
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
                        onScrubActiveChange(false)
                    }
                },
            contentAlignment = innerAlignment
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isScrubbing && activeLetter != null,
                enter = fadeIn(tween(110)) + scaleIn(
                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    initialScale = 0.78f
                ),
                exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.8f),
                modifier = Modifier
                    .align(bubbleAlignment)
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
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeLetter?.toString() ?: "",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontFamily = railFont,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (railVisibilityAlpha > 0.01f) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(
                            start = if (isLeftSide) 9.dp else 0.dp,
                            end = if (isLeftSide) 0.dp else 9.dp,
                            top = 4.dp,
                            bottom = 4.dp
                        )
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
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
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
                            fontFamily = railFont,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.graphicsLayer {
                                translationX = maxWaveShiftPx * wave
                                val s = 1f + (0.52f * wave)
                                scaleX = s
                                scaleY = s
                                alpha = if (isScrubbing) (0.35f + 0.65f * wave) else 0.58f
                            }
                        )
                    }
                }
            }
        }
    }
}
