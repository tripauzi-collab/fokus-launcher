package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
import android.view.ViewGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fokus.launcher.R
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.ui.theme.DisplayBoldFontFamily
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.OswaldFontFamily

@Immutable
data class HomeClockData(
    val greetingText: String,
    val dayHeadlineText: String,
    val fullDateSubText: String,
    val timeSubText: String,
    val shortDateText: String,
    val dayOfMonthText: String,
    val dayPaddedText: String,
    val ordinalText: String,
    val weekdayShortText: String,
    val weekdayFullText: String,
    val monthShortText: String,
    val monthFullText: String,
    val monthNumberText: String,
    val hourText: String,
    val minuteText: String
)

private val CrimsonRed = Color(0xFFE53935)
private val StudioAmber = Color(0xFFE0A96D)
private val NordicInkBlack = Color(0xFF0A0A0C)

@Composable
fun HomeScreen(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 40.dp.toPx() } }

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

    Box(
        modifier = modifier
            .fillMaxSize()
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
            .pointerInput(settings.doubleTapAction, onDoubleTap, onOpenSettings) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onOpenSettings() }
                )
            }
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
        when (settings.template) {
            LauncherTemplate.COASTLINE_NOIR -> CoastlineNoirHome(
                clock = clock,
                favoriteApps = favoriteApps,
                settings = settings,
                widgetView = widgetView,
                nestedScrollConnection = homeNestedScroll,
                onLaunchApp = onLaunchApp,
                onToggleFavorite = onToggleFavorite,
                onHideApp = onHideApp,
                onAppInfo = onAppInfo,
                onUninstall = onUninstall
            )

            LauncherTemplate.CRIMSON_CARBON -> CrimsonCarbonHome(
                clock = clock,
                batteryPercent = batteryPercent,
                favoriteApps = favoriteApps,
                settings = settings,
                widgetView = widgetView,
                onLaunchApp = onLaunchApp,
                onToggleFavorite = onToggleFavorite,
                onHideApp = onHideApp,
                onAppInfo = onAppInfo,
                onUninstall = onUninstall
            )

            LauncherTemplate.NORDIC_FOG -> NordicFogHome(
                clock = clock,
                batteryPercent = batteryPercent,
                favoriteApps = favoriteApps,
                settings = settings,
                widgetView = widgetView,
                onLaunchApp = onLaunchApp,
                onToggleFavorite = onToggleFavorite,
                onHideApp = onHideApp,
                onAppInfo = onAppInfo,
                onUninstall = onUninstall,
                onMediaPrev = onMediaPrev,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext
            )

            LauncherTemplate.OBSIDIAN_PEAK -> ObsidianPeakHome(
                clock = clock,
                batteryPercent = batteryPercent,
                favoriteApps = favoriteApps,
                settings = settings,
                widgetView = widgetView,
                nestedScrollConnection = homeNestedScroll,
                onLaunchApp = onLaunchApp,
                onToggleFavorite = onToggleFavorite,
                onHideApp = onHideApp,
                onAppInfo = onAppInfo,
                onUninstall = onUninstall
            )

            LauncherTemplate.STUDIO_POSTER -> StudioPosterHome(
                clock = clock,
                batteryPercent = batteryPercent,
                favoriteApps = favoriteApps,
                settings = settings,
                widgetView = widgetView,
                onLaunchApp = onLaunchApp,
                onToggleFavorite = onToggleFavorite,
                onHideApp = onHideApp,
                onAppInfo = onAppInfo,
                onUninstall = onUninstall
            )
        }
    }
}

/* =========================================================================
 * TEMPLATE 1: COASTLINE NOIR — Bold vertical IT'S <DAY> matching reference
 * ========================================================================= */
@Composable
private fun CoastlineNoirHome(
    clock: HomeClockData,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 26.dp, end = 24.dp, top = 26.dp, bottom = 18.dp)
    ) {
        VerticalHeroWidget(
            greetingText = clock.greetingText,
            dayHeadlineText = clock.dayHeadlineText,
            fullDateSubText = clock.fullDateSubText,
            timeSubText = clock.timeSubText,
            textScale = scale,
            modifier = Modifier.padding(top = 4.dp, bottom = 22.dp)
        )

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        Text(
            text = clock.shortDateText,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
            fontFamily = JakartaFontFamily,
            fontSize = (14f * scale).sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.3.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
        )

        FavoritesVerticalList(
            favoriteApps = favoriteApps,
            settings = settings,
            nestedScrollConnection = nestedScrollConnection,
            onLaunchApp = onLaunchApp,
            onToggleFavorite = onToggleFavorite,
            onHideApp = onHideApp,
            onAppInfo = onAppInfo,
            onUninstall = onUninstall,
            modifier = Modifier.weight(1f)
        )
    }
}

/* =========================================================================
 * TEMPLATE 2: CRIMSON CARBON — Oversized 30TH + Massive Red WED / Hollow DEC
 * ========================================================================= */
@Composable
private fun CrimsonCarbonHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    val locationLabel = settings.locationTag.trim().ifBlank { "INDONESIA" }.uppercase()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Oversized 30TH + Greeting + Crimson-dot Location Tag
            Column(modifier = Modifier.weight(1f).padding(top = 6.dp, end = 16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = clock.dayOfMonthText,
                        color = Color.White,
                        fontFamily = OswaldFontFamily,
                        fontSize = (78f * scale).sp,
                        fontWeight = FontWeight.Light,
                        lineHeight = (76f * scale).sp
                    )
                    Text(
                        text = clock.ordinalText,
                        color = Color.White.copy(alpha = 0.88f),
                        fontFamily = OswaldFontFamily,
                        fontSize = (24f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 10.dp, start = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = clock.greetingText.lowercase().replaceFirstChar { it.uppercase() },
                    color = Color.White.copy(alpha = 0.78f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (12.5f * scale).sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.2.sp
                )
                Text(
                    text = "${clock.fullDateSubText.lowercase().replaceFirstChar { it.uppercase() }} • Battery $batteryPercent%",
                    color = Color.White.copy(alpha = 0.58f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (11f * scale).sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(top = 3.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.5.dp)
                            .clip(CircleShape)
                            .background(CrimsonRed)
                    )
                    Text(
                        text = locationLabel,
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = OswaldFontFamily,
                        fontSize = (15f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .width(58.dp)
                        .height(1.2.dp)
                        .background(Color.White.copy(alpha = 0.48f))
                )
            }

            // Right: Massive Vertical Red 3-Letter Day + Hollow White 3-Letter Month + Time & Battery Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                clock.weekdayShortText.uppercase().forEach { ch ->
                    Text(
                        text = ch.toString(),
                        color = CrimsonRed,
                        fontFamily = DisplayBoldFontFamily,
                        fontSize = (42f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (43f * scale).sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(4.5.dp)
                        .background(CrimsonRed)
                )
                Spacer(modifier = Modifier.height(10.dp))

                val strokeStyle = remember(scale) {
                    TextStyle(
                        color = Color.White.copy(alpha = 0.94f),
                        fontFamily = DisplayBoldFontFamily,
                        fontSize = (42f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (43f * scale).sp,
                        drawStyle = Stroke(width = 4.2f, join = StrokeJoin.Round)
                    )
                }
                clock.monthShortText.uppercase().forEach { ch ->
                    Text(
                        text = ch.toString(),
                        style = strokeStyle
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = clock.timeSubText,
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = OswaldFontFamily,
                    fontSize = (16f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .width(12.dp)
                        .height(68.dp)
                ) {
                    val cx = size.width / 2f
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    val filledH = size.height * (batteryPercent.coerceIn(0, 100) / 100f)
                    val topY = size.height - filledH
                    drawLine(
                        color = Color.White.copy(alpha = 0.78f),
                        start = Offset(cx, topY),
                        end = Offset(cx, size.height),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = CrimsonRed,
                        radius = 5.2f,
                        center = Offset(cx, topY)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "$batteryPercent%",
                    color = Color.White.copy(alpha = 0.78f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (12f * scale).sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        if (favoriteApps.isEmpty()) {
            Text(
                text = "Geser ke atas untuk aplikasi • Sematkan favorit untuk dock bawah",
                color = Color.White.copy(alpha = 0.48f),
                fontFamily = JakartaFontFamily,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 14.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                favoriteApps.take(5).forEach { app ->
                    DockIconButton(
                        app = app,
                        iconStyle = settings.iconStyle,
                        crimsonRing = true,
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

/* =========================================================================
 * TEMPLATE 3: NORDIC FOG — Massive 126sp Black Stacked Clock + Media & Battery Dock
 * ========================================================================= */
@Composable
private fun NordicFogHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit
) {
    val scale = settings.heroScale
    val locationLabel = settings.locationTag.trim().ifBlank { "Indonesia" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = clock.dayPaddedText,
                    color = NordicInkBlack,
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (58f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-2.0).sp
                )
                Column {
                    Text(
                        text = locationLabel,
                        color = NordicInkBlack.copy(alpha = 0.88f),
                        fontFamily = JakartaFontFamily,
                        fontSize = (14.5f * scale).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = clock.greetingText.lowercase().replaceFirstChar { it.uppercase() },
                        color = NordicInkBlack.copy(alpha = 0.62f),
                        fontFamily = JakartaFontFamily,
                        fontSize = (12f * scale).sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(152.dp)
                        .height(2.5.dp)
                ) {
                    drawLine(
                        color = NordicInkBlack.copy(alpha = 0.72f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2.8f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                }
                Text(
                    text = clock.monthNumberText,
                    color = NordicInkBlack,
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (18f * scale).sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = clock.weekdayFullText.uppercase(),
                color = NordicInkBlack,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (17f * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.6.sp
            )
            Text(
                text = clock.monthShortText.uppercase(),
                color = NordicInkBlack,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (17f * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.6.sp,
                modifier = Modifier.padding(top = 3.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Massive Stacked 2-line Bold Black Clock matching reference proportions
            Text(
                text = clock.hourText,
                color = NordicInkBlack,
                fontFamily = OswaldFontFamily,
                fontSize = (126f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (114f * scale).sp
            )
            Text(
                text = clock.minuteText,
                color = NordicInkBlack,
                fontFamily = OswaldFontFamily,
                fontSize = (126f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (114f * scale).sp
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            Surface(
                color = Color(0xFF0A0A0C).copy(alpha = 0.76f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Media Control",
                            color = Color.White.copy(alpha = 0.94f),
                            fontFamily = JakartaFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${clock.shortDateText} • Fokus Audio",
                            color = Color.White.copy(alpha = 0.56f),
                            fontFamily = JakartaFontFamily,
                            fontSize = 11.5.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = onMediaPrev, modifier = Modifier.size(36.dp)) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_skip_prev),
                                contentDescription = "Sebelumnya",
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onMediaPlayPause,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = "Putar / Jeda",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = onMediaNext, modifier = Modifier.size(36.dp)) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_skip_next),
                                contentDescription = "Berikutnya",
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(12.dp))

            val dockApps = favoriteApps.take(6)
            val leftApps = dockApps.take(3)
            val rightApps = dockApps.drop(3).take(3)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                leftApps.forEach { app ->
                    DockIconButton(
                        app = app,
                        iconStyle = settings.iconStyle,
                        crimsonRing = false,
                        onClick = { onLaunchApp(app) },
                        onToggleFavorite = { onToggleFavorite(app.packageName) },
                        onHideApp = { onHideApp(app.packageName) },
                        onAppInfo = { onAppInfo(app.packageName) },
                        onUninstall = { onUninstall(app.packageName) }
                    )
                }

                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 3.8f
                        val inset = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = Color.White.copy(alpha = 0.18f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * (batteryPercent.coerceIn(0, 100) / 100f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$batteryPercent%",
                        color = Color.White,
                        fontFamily = JakartaFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                rightApps.forEach { app ->
                    DockIconButton(
                        app = app,
                        iconStyle = settings.iconStyle,
                        crimsonRing = false,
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

/* =========================================================================
 * TEMPLATE 4: OBSIDIAN PEAK — Swiss Bold-Thin Split Clock + Clean Focus List
 * ========================================================================= */
@Composable
private fun ObsidianPeakHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 26.dp, end = 24.dp, top = 30.dp, bottom = 18.dp)
    ) {
        Text(
            text = clock.greetingText.uppercase(),
            color = Color.White.copy(alpha = 0.56f),
            fontFamily = JakartaFontFamily,
            fontSize = (11.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.6.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Bold Hours + Thin Minutes high-contrast Swiss typography
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = clock.hourText,
                color = Color.White,
                fontFamily = OswaldFontFamily,
                fontSize = (88f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (86f * scale).sp
            )
            Text(
                text = ":",
                color = Color.White.copy(alpha = 0.42f),
                fontFamily = OswaldFontFamily,
                fontSize = (76f * scale).sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
            )
            Text(
                text = clock.minuteText,
                color = Color.White.copy(alpha = 0.84f),
                fontFamily = OswaldFontFamily,
                fontSize = (88f * scale).sp,
                fontWeight = FontWeight.Light,
                lineHeight = (86f * scale).sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "${clock.weekdayFullText.uppercase()}  •  ${clock.dayPaddedText} ${clock.monthShortText.uppercase()}  •  $batteryPercent%",
            color = Color.White.copy(alpha = 0.72f),
            fontFamily = JakartaFontFamily,
            fontSize = (12.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .width(64.dp)
                .height(1.5.dp)
                .background(Color.White.copy(alpha = 0.35f))
        )

        Spacer(modifier = Modifier.height(22.dp))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        FavoritesVerticalList(
            favoriteApps = favoriteApps,
            settings = settings,
            nestedScrollConnection = nestedScrollConnection,
            onLaunchApp = onLaunchApp,
            onToggleFavorite = onToggleFavorite,
            onHideApp = onHideApp,
            onAppInfo = onAppInfo,
            onUninstall = onUninstall,
            modifier = Modifier.weight(1f)
        )
    }
}

/* =========================================================================
 * TEMPLATE 5: STUDIO POSTER — Concrete Light Beam + Layered Hollow Day + Pill Dock
 * ========================================================================= */
@Composable
private fun StudioPosterHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit
) {
    val scale = settings.heroScale
    val locationLabel = settings.locationTag.trim().ifBlank { "INDONESIA" }.uppercase()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 22.dp)
    ) {
        // Layered Editorial Poster Block: Giant Hollow Day Number behind Crisp Bold Clock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            val hollowDayStyle = remember(scale) {
                TextStyle(
                    color = Color.White.copy(alpha = 0.22f),
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (140f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    drawStyle = Stroke(width = 3.5f, join = StrokeJoin.Round)
                )
            }
            Text(
                text = clock.dayPaddedText,
                style = hollowDayStyle,
                modifier = Modifier.align(Alignment.TopEnd)
            )

            Column(modifier = Modifier.padding(top = 18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(StudioAmber)
                    )
                    Text(
                        text = "${clock.greetingText.uppercase()}  /  $locationLabel",
                        color = StudioAmber,
                        fontFamily = JakartaFontFamily,
                        fontSize = (11.5f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = clock.timeSubText,
                    color = Color.White,
                    fontFamily = DisplayBoldFontFamily,
                    fontSize = (68f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-2.0).sp,
                    lineHeight = (68f * scale).sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "${clock.weekdayFullText.uppercase()}, ${clock.dayOfMonthText} ${clock.monthFullText.uppercase()}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = JakartaFontFamily,
                    fontSize = (13.5f * scale).sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.0.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(104.dp)
                            .height(4.dp)
                    ) {
                        val cy = size.height / 2f
                        drawLine(
                            color = Color.White.copy(alpha = 0.2f),
                            start = Offset(0f, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = StudioAmber,
                            start = Offset(0f, cy),
                            end = Offset(size.width * (batteryPercent.coerceIn(0, 100) / 100f), cy),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )
                    }
                    Text(
                        text = "$batteryPercent%",
                        color = Color.White.copy(alpha = 0.72f),
                        fontFamily = JakartaFontFamily,
                        fontSize = (11.5f * scale).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        // Sleek frosted dark pill dock at bottom
        if (favoriteApps.isEmpty()) {
            Text(
                text = "Geser ke atas untuk aplikasi • Sematkan favorit untuk dock bawah",
                color = Color.White.copy(alpha = 0.52f),
                fontFamily = JakartaFontFamily,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 14.dp)
            )
        } else {
            Surface(
                color = Color(0xFF0A0A0C).copy(alpha = 0.68f),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(32.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    favoriteApps.take(5).forEach { app ->
                        DockIconButton(
                            app = app,
                            iconStyle = settings.iconStyle,
                            crimsonRing = false,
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
private fun FavoritesVerticalList(
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    nestedScrollConnection: NestedScrollConnection,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(nestedScrollConnection),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (favoriteApps.isEmpty()) {
            item(key = "empty_hint", contentType = "hint") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Geser ke atas untuk membuka semua aplikasi",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Tekan lama aplikasi di App Drawer untuk menyematkan favorit. Tekan lama layar kosong untuk Pengaturan, ketuk 2x untuk Kunci Layar.",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
                        fontFamily = JakartaFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        } else {
            items(
                items = favoriteApps,
                key = { it.id },
                contentType = { "app" }
            ) { app ->
                AppRow(
                    app = app,
                    isFavorite = true,
                    showIcon = settings.showAppIcons,
                    iconStyle = settings.iconStyle,
                    iconSizeDp = settings.iconSizeDp,
                    fontPreset = settings.fontPreset,
                    fontWeightPreset = settings.fontWeightPreset,
                    fontSizeSp = settings.menuFontSizeSp,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIconButton(
    app: AppInfo,
    iconStyle: IconStyle,
    crimsonRing: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(if (crimsonRing) 56.dp else 48.dp)
                .clip(CircleShape)
                .then(
                    if (crimsonRing) {
                        Modifier
                            .background(Color.Black.copy(alpha = 0.58f))
                            .border(1.1.dp, CrimsonRed.copy(alpha = 0.48f), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                ),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = app.iconBitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(if (crimsonRing) 32.dp else 34.dp)
                        .then(
                            if (iconStyle == IconStyle.ORIGINAL) Modifier.clip(RoundedCornerShape(8.dp))
                            else Modifier
                        )
                )
            }
        }

        if (menuExpanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Hapus dari Favorit") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_pin),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Sembunyikan Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_hide),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onHideApp()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Info Aplikasi") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_info_clean),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAppInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Uninstall") },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_trash_clean),
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onUninstall()
                    }
                )
            }
        }
    }
}

@Composable
private fun PinnedAndroidWidgetSlot(widgetView: AppWidgetHostView?) {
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
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = greetingText.uppercase(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                fontFamily = JakartaFontFamily,
                fontSize = (11.5f * textScale).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.2.sp
            )
            Text(
                text = dayHeadlineText.uppercase(),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = DisplayBoldFontFamily,
                fontSize = (46f * textScale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.8.sp,
                lineHeight = (48f * textScale).sp
            )
            Text(
                text = "$fullDateSubText  •  $timeSubText".uppercase(),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.64f),
                fontFamily = JakartaFontFamily,
                fontSize = (10.5f * textScale).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp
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
