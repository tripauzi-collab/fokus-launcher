package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
import android.view.ViewGroup
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.MontserratFontFamily

@Composable
fun HomeScreen(
    greetingText: String,
    dayHeadlineText: String,
    fullDateSubText: String,
    timeSubText: String,
    shortDateText: String,
    favoriteApps: List<AppInfo>,
    availableLetters: List<Char>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenDrawer: (initialLetter: Char?, autoFocusSearch: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit
) {
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(settings.doubleTapAction) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onOpenSettings() }
                )
            }
            .pointerInput(settings.swipeUpAction, settings.swipeDownAction) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragTotal = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        verticalDragTotal += dragAmount
                    },
                    onDragEnd = {
                        if (verticalDragTotal < -90f) {
                            onSwipeUp()
                        } else if (verticalDragTotal > 90f) {
                            onSwipeDown()
                        }
                        verticalDragTotal = 0f
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 26.dp, end = 6.dp, top = 28.dp, bottom = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Vertical-rotated Hero Typography Widget (exact reference style)
                VerticalHeroWidget(
                    greetingText = greetingText,
                    dayHeadlineText = dayHeadlineText,
                    fullDateSubText = fullDateSubText,
                    timeSubText = timeSubText,
                    textScale = settings.textSizePreset.scale,
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                )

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

                // Short Date Header right above favorites (e.g. "Wed, Dec 30")
                Text(
                    text = shortDateText,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                    fontFamily = MontserratFontFamily,
                    fontSize = (12.5f * settings.textSizePreset.scale).sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.4.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                )

                // Favorite Apps Vertical List
                LazyColumn(
                    modifier = Modifier.weight(1f),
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
                                    text = "Geser ke atas untuk semua aplikasi",
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                                    fontFamily = MontserratFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Tekan lama aplikasi di App Drawer untuk menyematkan ke sini, atau tekan lama layar kosong untuk Pengaturan.",
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                                    fontFamily = MontserratFontFamily,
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

            // Ultra-subtle right-side A-Z bar + minimal settings button at bottom
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    availableLetters.forEach { letter ->
                        Text(
                            text = letter.toString(),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                            fontFamily = MontserratFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onOpenDrawer(letter, false) }
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreHoriz,
                        contentDescription = "Pengaturan",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp)
                    )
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
