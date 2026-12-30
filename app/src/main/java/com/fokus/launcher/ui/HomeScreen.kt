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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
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
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.data.LauncherTemplate
import com.fokus.launcher.ui.theme.MontserratFontFamily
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
    val monthNumberText: String,
    val hourText: String,
    val minuteText: String
)

private val CrimsonRed = Color(0xFFE53935)
private val NordicInkBlack = Color(0xFF0A0A0C)

private val DockMonochromeFilter: ColorFilter = run {
    val grayscale = ColorMatrix().apply { setToSaturation(0f) }
    val brightWhite = ColorMatrix(
        floatArrayOf(
            1.45f, 0f, 0f, 0f, 70f,
            0f, 1.45f, 0f, 0f, 68f,
            0f, 0f, 1.45f, 0f, 65f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    grayscale.timesAssign(brightWhite)
    ColorFilter.colorMatrix(grayscale)
}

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
            LauncherTemplate.COASTLINE_NOIR -> {
                CoastlineNoirHome(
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
            }

            LauncherTemplate.CRIMSON_CARBON -> {
                CrimsonCarbonHome(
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

            LauncherTemplate.NORDIC_FOG -> {
                NordicFogHome(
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
            }
        }
    }
}

/* =========================================================================
 * TEMPLATE 1: COASTLINE NOIR (Original user favorite)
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 26.dp, end = 26.dp, top = 28.dp, bottom = 18.dp)
    ) {
        VerticalHeroWidget(
            greetingText = clock.greetingText,
            dayHeadlineText = clock.dayHeadlineText,
            fullDateSubText = clock.fullDateSubText,
            timeSubText = clock.timeSubText,
            textScale = settings.textSizePreset.scale,
            modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
        )

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        Text(
            text = clock.shortDateText,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
            fontFamily = MontserratFontFamily,
            fontSize = (12.5f * settings.textSizePreset.scale).sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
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
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                            fontFamily = MontserratFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Tekan lama aplikasi di App Drawer untuk menyematkan favorit. Tekan lama layar kosong untuk Pengaturan, ketuk 2x untuk Kunci Layar.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                            fontFamily = MontserratFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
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
}

/* =========================================================================
 * TEMPLATE 2: CRIMSON CARBON (Dark 3D carbon wave + Red vertical day + Hollow month)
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
    val scale = settings.textSizePreset.scale
    val locationLabel = settings.locationTag.trim().ifBlank { "FOKUS" }.uppercase()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Condensed Day Number + Ordinal + Greeting + Red-dot Location Tag
            Column(modifier = Modifier.weight(1f).padding(top = 6.dp, end = 16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = clock.dayOfMonthText,
                        color = Color.White,
                        fontFamily = OswaldFontFamily,
                        fontSize = (58f * scale).sp,
                        fontWeight = FontWeight.Light,
                        lineHeight = (58f * scale).sp
                    )
                    Text(
                        text = clock.ordinalText,
                        color = Color.White.copy(alpha = 0.85f),
                        fontFamily = OswaldFontFamily,
                        fontSize = (16f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, start = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = clock.greetingText.lowercase().replaceFirstChar { it.uppercase() },
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = MontserratFontFamily,
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.3.sp
                )
                Text(
                    text = "${clock.fullDateSubText.lowercase().replaceFirstChar { it.uppercase() }} • Battery $batteryPercent%",
                    color = Color.White.copy(alpha = 0.56f),
                    fontFamily = MontserratFontFamily,
                    fontSize = (9.5f * scale).sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(CrimsonRed)
                    )
                    Text(
                        text = locationLabel,
                        color = Color.White.copy(alpha = 0.92f),
                        fontFamily = OswaldFontFamily,
                        fontSize = (12.5f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.45f))
                )
            }

            // Right: Vertical Red 3-Letter Day + Crimson Dash + Hollow White 3-Letter Month + Time & Battery Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                clock.weekdayShortText.uppercase().forEach { ch ->
                    Text(
                        text = ch.toString(),
                        color = CrimsonRed,
                        fontFamily = MontserratFontFamily,
                        fontSize = (28f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (29f * scale).sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(3.5.dp)
                        .background(CrimsonRed)
                )
                Spacer(modifier = Modifier.height(8.dp))

                val strokeStyle = remember(scale) {
                    TextStyle(
                        color = Color.White.copy(alpha = 0.92f),
                        fontFamily = MontserratFontFamily,
                        fontSize = (28f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (29f * scale).sp,
                        drawStyle = Stroke(width = 3.2f, join = StrokeJoin.Round)
                    )
                }
                clock.monthShortText.uppercase().forEach { ch ->
                    Text(
                        text = ch.toString(),
                        style = strokeStyle
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = clock.timeSubText,
                    color = Color.White.copy(alpha = 0.88f),
                    fontFamily = OswaldFontFamily,
                    fontSize = (13f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Sleek vertical battery indicator line with crimson fill dot
                Canvas(
                    modifier = Modifier
                        .width(10.dp)
                        .height(48.dp)
                ) {
                    val cx = size.width / 2f
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 2.5f,
                        cap = StrokeCap.Round
                    )
                    val filledH = size.height * (batteryPercent.coerceIn(0, 100) / 100f)
                    val topY = size.height - filledH
                    drawLine(
                        color = Color.White.copy(alpha = 0.7f),
                        start = Offset(cx, topY),
                        end = Offset(cx, size.height),
                        strokeWidth = 2.5f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = CrimsonRed,
                        radius = 4.2f,
                        center = Offset(cx, topY)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "$batteryPercent%",
                    color = Color.White.copy(alpha = 0.7f),
                    fontFamily = MontserratFontFamily,
                    fontSize = (10f * scale).sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        // Sleek bottom circular dock with subtle crimson ring glow
        if (favoriteApps.isEmpty()) {
            Text(
                text = "Geser ke atas untuk aplikasi • Sematkan favorit untuk dock bawah",
                color = Color.White.copy(alpha = 0.45f),
                fontFamily = MontserratFontFamily,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 12.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                favoriteApps.take(5).forEach { app ->
                    DockIconButton(
                        app = app,
                        monochromeIcon = settings.monochromeIcons,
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
 * TEMPLATE 3: NORDIC FOG (Misty forest + Oversized black stacked clock + Media & Battery Dock)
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
    val scale = settings.textSizePreset.scale
    val locationLabel = settings.locationTag.trim().ifBlank { "Indonesia" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        // Top Editorial Block in bold Jet Black on the pale silver misty sky
        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = clock.dayPaddedText,
                    color = NordicInkBlack,
                    fontFamily = MontserratFontFamily,
                    fontSize = (46f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.5).sp
                )
                Column {
                    Text(
                        text = locationLabel,
                        color = NordicInkBlack.copy(alpha = 0.85f),
                        fontFamily = MontserratFontFamily,
                        fontSize = (12.5f * scale).sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = clock.greetingText.lowercase().replaceFirstChar { it.uppercase() },
                        color = NordicInkBlack.copy(alpha = 0.6f),
                        fontFamily = MontserratFontFamily,
                        fontSize = (10.5f * scale).sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dashed hairline + Month Number (matching "---------- 02")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(126.dp)
                        .height(2.dp)
                ) {
                    drawLine(
                        color = NordicInkBlack.copy(alpha = 0.7f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                    )
                }
                Text(
                    text = clock.monthNumberText,
                    color = NordicInkBlack,
                    fontFamily = MontserratFontFamily,
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Spaced uppercase weekday & month (e.g. "W E D N E S D A Y" / "D E C")
            Text(
                text = clock.weekdayFullText.uppercase(),
                color = NordicInkBlack,
                fontFamily = MontserratFontFamily,
                fontSize = (13.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.8.sp
            )
            Text(
                text = clock.monthShortText.uppercase(),
                color = NordicInkBlack,
                fontFamily = MontserratFontFamily,
                fontSize = (13.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.8.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Oversized Stacked 2-line Bold Black Clock ("18" / "54")
            Text(
                text = clock.hourText,
                color = NordicInkBlack,
                fontFamily = OswaldFontFamily,
                fontSize = (94f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (88f * scale).sp
            )
            Text(
                text = clock.minuteText,
                color = NordicInkBlack,
                fontFamily = OswaldFontFamily,
                fontSize = (94f * scale).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (88f * scale).sp
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        // Bottom Dark Forest Floor Section: Working Media Strip + Icon Dock with Circular Battery
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            Surface(
                color = Color(0xFF0A0A0C).copy(alpha = 0.72f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Media Control",
                            color = Color.White.copy(alpha = 0.92f),
                            fontFamily = MontserratFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${clock.shortDateText} • Fokus Audio",
                            color = Color.White.copy(alpha = 0.52f),
                            fontFamily = MontserratFontFamily,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = onMediaPrev, modifier = Modifier.size(34.dp)) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_skip_prev),
                                contentDescription = "Sebelumnya",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onMediaPlayPause,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = "Putar / Jeda",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onMediaNext, modifier = Modifier.size(34.dp)) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_skip_next),
                                contentDescription = "Berikutnya",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(12.dp))

            // Dock with favorite icons split around live circular battery indicator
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
                        monochromeIcon = settings.monochromeIcons,
                        crimsonRing = false,
                        onClick = { onLaunchApp(app) },
                        onToggleFavorite = { onToggleFavorite(app.packageName) },
                        onHideApp = { onHideApp(app.packageName) },
                        onAppInfo = { onAppInfo(app.packageName) },
                        onUninstall = { onUninstall(app.packageName) }
                    )
                }

                // Live Circular Battery Gauge (matching "25%" ring in Nordic Fog reference)
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 3.2f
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
                        fontFamily = MontserratFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                rightApps.forEach { app ->
                    DockIconButton(
                        app = app,
                        monochromeIcon = settings.monochromeIcons,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIconButton(
    app: AppInfo,
    monochromeIcon: Boolean,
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
                .size(if (crimsonRing) 46.dp else 40.dp)
                .clip(CircleShape)
                .then(
                    if (crimsonRing) {
                        Modifier
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, CrimsonRed.copy(alpha = 0.45f), CircleShape)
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
                    colorFilter = if (monochromeIcon) DockMonochromeFilter else null,
                    modifier = Modifier
                        .size(if (crimsonRing) 23.dp else 24.dp)
                        .clip(RoundedCornerShape(6.dp))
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
                            modifier = Modifier.size(20.dp)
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
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onHideApp()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Info Aplikasi") },
                    leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onAppInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Uninstall") },
                    leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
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
