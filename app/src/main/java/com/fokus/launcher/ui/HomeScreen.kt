package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.ui.theme.MontserratFontFamily

@Composable
fun HomeScreen(
    greetingText: String,
    dayNameText: String,
    dayHeadlineText: String,
    fullDateSubText: String,
    timeSubText: String,
    shortDateText: String,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit
) {
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 42.dp.toPx() }

    // Nested scroll tracker so vertical swipes starting on top of the favorites list
    // ALSO reliably trigger Swipe Up / Swipe Down when the list isn't scrolling.
    var nestedAccumY by remember { mutableFloatStateOf(0f) }
    var nestedGestureFired by remember { mutableStateOf(false) }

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

    val isTerminal = settings.template == LauncherTemplate.MONO_TERMINAL

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Reset nested scroll accumulator on every new finger press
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
            // Double tap (Lock Screen by default) & Long press (Settings) anywhere on empty space
            .pointerInput(settings.doubleTapAction, onDoubleTap, onOpenSettings) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onOpenSettings() }
                )
            }
            // Direct vertical swipe anywhere outside LazyColumn (fires immediately on threshold)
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
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Leave clean space on right edge for the persistent NiagaraAlphabetRail
                .padding(start = 26.dp, end = 48.dp, top = 28.dp, bottom = 18.dp)
        ) {
            // Template-specific Hero Widget Header
            when (settings.template) {
                LauncherTemplate.COASTLINE_NOIR -> {
                    VerticalHeroWidget(
                        greetingText = greetingText,
                        dayHeadlineText = dayHeadlineText,
                        fullDateSubText = fullDateSubText,
                        timeSubText = timeSubText,
                        textScale = settings.textSizePreset.scale,
                        modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                    )
                }

                LauncherTemplate.DUNE_EDITORIAL -> {
                    DuneEditorialHeroWidget(
                        greetingText = greetingText,
                        dayNameText = dayNameText,
                        fullDateSubText = fullDateSubText,
                        timeSubText = timeSubText,
                        textScale = settings.textSizePreset.scale,
                        modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
                    )
                }

                LauncherTemplate.ZEN_MIST -> {
                    ZenMistHeroWidget(
                        greetingText = greetingText,
                        dayNameText = dayNameText,
                        shortDateText = shortDateText,
                        timeSubText = timeSubText,
                        textScale = settings.textSizePreset.scale,
                        modifier = Modifier.padding(top = 20.dp, bottom = 28.dp)
                    )
                }

                LauncherTemplate.MONO_TERMINAL -> {
                    MonoTerminalHeroWidget(
                        userName = settings.userName,
                        dayNameText = dayNameText,
                        shortDateText = shortDateText,
                        timeSubText = timeSubText,
                        textScale = settings.textSizePreset.scale,
                        modifier = Modifier.padding(top = 14.dp, bottom = 24.dp)
                    )
                }
            }

            // Optional System Android AppWidget Slot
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

            // Short Date Header right above favorites (for Coastline Noir)
            if (settings.template == LauncherTemplate.COASTLINE_NOIR) {
                Text(
                    text = shortDateText,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                    fontFamily = MontserratFontFamily,
                    fontSize = (12.5f * settings.textSizePreset.scale).sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.4.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                )
            }

            // Favorite Apps Vertical List with NestedScrollConnection for reliable gestures
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(homeNestedScroll),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (favoriteApps.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isTerminal) "> no pinned apps" else "Geser tepi kanan A–Z atau geser ke atas",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                                fontFamily = if (isTerminal) FontFamily.Monospace else MontserratFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Tekan lama aplikasi di App Drawer untuk menyematkan favorit ke sini. Ketuk dua kali layar kosong untuk mengunci layar.",
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                                fontFamily = if (isTerminal) FontFamily.Monospace else MontserratFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                } else {
                    items(favoriteApps, key = { "${it.packageName}/${it.activityName}" }) { app ->
                        AppRow(
                            app = app,
                            isFavorite = true,
                            showIcon = settings.showAppIcons,
                            monochromeIcon = settings.monochromeIcons,
                            textScale = settings.textSizePreset.scale,
                            terminalStyle = isTerminal,
                            onClick = { onLaunchApp(app) },
                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                            onHideApp = { onHideApp(app.packageName) },
                            onAppInfo = { onAppInfo(app.packageName) },
                            onUninstall = { onUninstall(app.packageName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalHeroWidget(
    greetingText: String,
    dayHeadlineText: String,
    fullDateSubText: String,
    timeSubText: String,
    textScale: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .verticalLayout()
            .rotate(-90f)
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = greetingText.uppercase(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                fontFamily = MontserratFontFamily,
                fontSize = (9.5f * textScale).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.8.sp
            )
            Text(
                text = dayHeadlineText.uppercase(),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = MontserratFontFamily,
                fontSize = (31f * textScale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.2.sp,
                lineHeight = (33f * textScale).sp
            )
            Text(
                text = "$fullDateSubText  •  $timeSubText".uppercase(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                fontFamily = MontserratFontFamily,
                fontSize = (8.5f * textScale).sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 1.4.sp
            )
        }
    }
}

@Composable
private fun DuneEditorialHeroWidget(
    greetingText: String,
    dayNameText: String,
    fullDateSubText: String,
    timeSubText: String,
    textScale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = greetingText.uppercase(),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
            fontFamily = MontserratFontFamily,
            fontSize = (10f * textScale).sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 2.4.sp
        )
        Text(
            text = timeSubText,
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = MontserratFontFamily,
            fontSize = (54f * textScale).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1.5).sp,
            lineHeight = (56f * textScale).sp
        )
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(2.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = "${dayNameText.uppercase()}  /  ${fullDateSubText.uppercase()}",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
            fontFamily = MontserratFontFamily,
            fontSize = (11f * textScale).sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.6.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun ZenMistHeroWidget(
    greetingText: String,
    dayNameText: String,
    shortDateText: String,
    timeSubText: String,
    textScale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = timeSubText,
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = MontserratFontFamily,
            fontSize = (52f * textScale).sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1.0).sp
        )
        Text(
            text = "$dayNameText, $shortDateText",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
            fontFamily = MontserratFontFamily,
            fontSize = (14f * textScale).sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.5.sp
        )
        Text(
            text = greetingText.lowercase().replaceFirstChar { it.uppercase() },
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.48f),
            fontFamily = MontserratFontFamily,
            fontSize = (12f * textScale).sp,
            fontWeight = FontWeight.Light
        )
    }
}

@Composable
private fun MonoTerminalHeroWidget(
    userName: String,
    dayNameText: String,
    shortDateText: String,
    timeSubText: String,
    textScale: Float,
    modifier: Modifier = Modifier
) {
    val handle = userName.trim().ifBlank { "USER" }.uppercase()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "> FOKUS_OS // $handle",
            color = MaterialTheme.colorScheme.primary,
            fontFamily = FontFamily.Monospace,
            fontSize = (11f * textScale).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Text(
            text = timeSubText,
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = FontFamily.Monospace,
            fontSize = (44f * textScale).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "[ ${dayNameText.take(3).uppercase()} • ${shortDateText.uppercase()} ]",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                fontFamily = FontFamily.Monospace,
                fontSize = (11.5f * textScale).sp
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
