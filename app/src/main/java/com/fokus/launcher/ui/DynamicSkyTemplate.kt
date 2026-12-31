package com.fokus.launcher.ui

import android.appwidget.AppWidgetHostView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.HomeFavoritesStyle
import com.fokus.launcher.data.LauncherSettings
import com.fokus.launcher.ui.theme.JakartaFontFamily
import com.fokus.launcher.ui.theme.OswaldFontFamily
import com.fokus.launcher.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.sin

@Immutable
data class SkyAtmosphere(
    val zenithColor: Color,
    val midSkyColor: Color,
    val horizonColor: Color,
    val ridgeBackColor: Color,
    val ridgeFrontColor: Color,
    val orbColor: Color,
    val orbGlowAlpha: Float,
    val accentColor: Color,
    val phaseLabel: String,
    val isLightSky: Boolean,
    val isDaytime: Boolean,
    val orbXFraction: Float,
    val orbYFraction: Float
)

private data class SkyKeyframe(
    val hourFloat: Float,
    val zenith: Color,
    val mid: Color,
    val horizon: Color,
    val ridgeBack: Color,
    val ridgeFront: Color,
    val orb: Color,
    val orbAlpha: Float,
    val accent: Color
)

private val SkyKeyframes = listOf(
    // 00:00 — Deep AMOLED Midnight
    SkyKeyframe(
        hourFloat = 0.0f,
        zenith = Color(0xFF010205),
        mid = Color(0xFF060A13),
        horizon = Color(0xFF101929),
        ridgeBack = Color(0xFF080D16),
        ridgeFront = Color(0xFF030509),
        orb = Color(0xFF93C5FD),
        orbAlpha = 0.14f,
        accent = Color(0xFF93C5FD)
    ),
    // 04:30 — Quiet Pre-Dawn Indigo
    SkyKeyframe(
        hourFloat = 4.5f,
        zenith = Color(0xFF070C1A),
        mid = Color(0xFF17223B),
        horizon = Color(0xFF3E3554),
        ridgeBack = Color(0xFF141322),
        ridgeFront = Color(0xFF090910),
        orb = Color(0xFFD8B4FE),
        orbAlpha = 0.18f,
        accent = Color(0xFFD8B4FE)
    ),
    // 05:50 — Subuh / First Dawn Copper-Rose
    SkyKeyframe(
        hourFloat = 5.83f,
        zenith = Color(0xFF1B2844),
        mid = Color(0xFF5D526F),
        horizon = Color(0xFFE09572),
        ridgeBack = Color(0xFF2B2230),
        ridgeFront = Color(0xFF141018),
        orb = Color(0xFFFDE68A),
        orbAlpha = 0.42f,
        accent = Color(0xFFFDBA74)
    ),
    // 07:45 — Crisp Morning Mist (Light Sky)
    SkyKeyframe(
        hourFloat = 7.75f,
        zenith = Color(0xFF7CA7C9),
        mid = Color(0xFFC2D8E8),
        horizon = Color(0xFFF2ECE2),
        ridgeBack = Color(0xFF9CB2C2),
        ridgeFront = Color(0xFF738B9E),
        orb = Color(0xFFFFF8E1),
        orbAlpha = 0.46f,
        accent = Color(0xFF2563EB)
    ),
    // 12:30 — Serene Bright Midday (Light Sky)
    SkyKeyframe(
        hourFloat = 12.5f,
        zenith = Color(0xFF5B93C2),
        mid = Color(0xFFA2C6E0),
        horizon = Color(0xFFEAF0F5),
        ridgeBack = Color(0xFF8EA8BD),
        ridgeFront = Color(0xFF637E94),
        orb = Color(0xFFFFFFFF),
        orbAlpha = 0.36f,
        accent = Color(0xFF1D4ED8)
    ),
    // 16:00 — Warm Late Afternoon
    SkyKeyframe(
        hourFloat = 16.0f,
        zenith = Color(0xFF3E6385),
        mid = Color(0xFF9A8B84),
        horizon = Color(0xFFEAB98A),
        ridgeBack = Color(0xFF534B4E),
        ridgeFront = Color(0xFF29262B),
        orb = Color(0xFFFED7AA),
        orbAlpha = 0.42f,
        accent = Color(0xFFFDBA74)
    ),
    // 17:50 — Golden Hour / Senja
    SkyKeyframe(
        hourFloat = 17.83f,
        zenith = Color(0xFF191930),
        mid = Color(0xFF6D394A),
        horizon = Color(0xFFDF6C3D),
        ridgeBack = Color(0xFF2D1924),
        ridgeFront = Color(0xFF140C12),
        orb = Color(0xFFFB923C),
        orbAlpha = 0.50f,
        accent = Color(0xFFFB923C)
    ),
    // 19:05 — Maghrib / Velvet Twilight
    SkyKeyframe(
        hourFloat = 19.08f,
        zenith = Color(0xFF0A0F21),
        mid = Color(0xFF222244),
        horizon = Color(0xFF5A375B),
        ridgeBack = Color(0xFF151224),
        ridgeFront = Color(0xFF080710),
        orb = Color(0xFFA78BFA),
        orbAlpha = 0.22f,
        accent = Color(0xFFA78BFA)
    ),
    // 20:45 — Pure Pitch-Black AMOLED Night
    SkyKeyframe(
        hourFloat = 20.75f,
        zenith = Color(0xFF010205),
        mid = Color(0xFF060A13),
        horizon = Color(0xFF101929),
        ridgeBack = Color(0xFF080D16),
        ridgeFront = Color(0xFF030509),
        orb = Color(0xFF93C5FD),
        orbAlpha = 0.14f,
        accent = Color(0xFF93C5FD)
    ),
    // 24:00 — Seamless wrap to Midnight
    SkyKeyframe(
        hourFloat = 24.0f,
        zenith = Color(0xFF010205),
        mid = Color(0xFF060A13),
        horizon = Color(0xFF101929),
        ridgeBack = Color(0xFF080D16),
        ridgeFront = Color(0xFF030509),
        orb = Color(0xFF93C5FD),
        orbAlpha = 0.14f,
        accent = Color(0xFF93C5FD)
    )
)

fun isDynamicSkyLight(hour24: Int, minuteOfHour: Int): Boolean {
    val h = (hour24.coerceIn(0, 23) + minuteOfHour.coerceIn(0, 59) / 60f)
    return h in 7.1f..15.1f
}

fun resolveSkyAtmosphere(hour24: Int, minuteOfHour: Int): SkyAtmosphere {
    val h = (hour24.coerceIn(0, 23) + minuteOfHour.coerceIn(0, 59) / 60f).coerceIn(0f, 23.999f)

    var prev = SkyKeyframes.first()
    var next = SkyKeyframes.last()
    for (i in 0 until SkyKeyframes.lastIndex) {
        if (h >= SkyKeyframes[i].hourFloat && h <= SkyKeyframes[i + 1].hourFloat) {
            prev = SkyKeyframes[i]
            next = SkyKeyframes[i + 1]
            break
        }
    }
    val span = (next.hourFloat - prev.hourFloat).coerceAtLeast(0.01f)
    val t = ((h - prev.hourFloat) / span).coerceIn(0f, 1f)
    // Smoothstep easing for ultra-organic sky transitions
    val smoothT = t * t * (3f - 2f * t)

    val phaseLabel = when {
        h < 4.5f -> "MALAM TENANG"
        h < 5.5f -> "FAJAR"
        h < 6.75f -> "SUBUH"
        h < 10.75f -> "PAGI CERAH"
        h < 15.0f -> "SIANG"
        h < 17.0f -> "SORE HANGAT"
        h < 18.5f -> "SENJA"
        h < 19.75f -> "PETANG"
        else -> "MALAM"
    }

    val isDaytime = h in 5.75f..18.25f
    val isLightSky = h in 7.1f..15.1f

    // Smooth celestial arc: Sun moves East->Zenith->West (06:00..18:00), Moon glides quietly at night
    val (orbX, orbY) = if (isDaytime) {
        val dayT = ((h - 5.75f) / 12.5f).coerceIn(0f, 1f)
        val x = 0.14f + dayT * 0.72f
        val elevation = sin(dayT * PI).toFloat()
        val y = 0.74f - elevation * 0.44f
        x to y
    } else {
        val nightH = if (h >= 18.25f) h - 18.25f else h + (24f - 18.25f)
        val nightT = (nightH / 11.5f).coerceIn(0f, 1f)
        val x = 0.20f + nightT * 0.60f
        val elevation = sin(nightT * PI).toFloat()
        val y = 0.70f - elevation * 0.28f
        x to y
    }

    return SkyAtmosphere(
        zenithColor = lerp(prev.zenith, next.zenith, smoothT),
        midSkyColor = lerp(prev.mid, next.mid, smoothT),
        horizonColor = lerp(prev.horizon, next.horizon, smoothT),
        ridgeBackColor = lerp(prev.ridgeBack, next.ridgeBack, smoothT),
        ridgeFrontColor = lerp(prev.ridgeFront, next.ridgeFront, smoothT),
        orbColor = lerp(prev.orb, next.orb, smoothT),
        orbGlowAlpha = prev.orbAlpha + (next.orbAlpha - prev.orbAlpha) * smoothT,
        accentColor = lerp(prev.accent, next.accent, smoothT),
        phaseLabel = phaseLabel,
        isLightSky = isLightSky,
        isDaytime = isDaytime,
        orbXFraction = orbX,
        orbYFraction = orbY
    )
}

/**
 * Zero-Battery Real-Time Atmospheric Sky Canvas:
 * - Zero animations, zero bitmap memory, zero standby CPU/GPU.
 * - Recalculates cleanly once per minute on ACTION_TIME_TICK when Home is visible.
 */
@Composable
fun DynamicSkyBackdrop(
    hour24: Int,
    minuteOfHour: Int,
    modifier: Modifier = Modifier
) {
    val sky = remember(hour24, minuteOfHour) {
        resolveSkyAtmosphere(hour24, minuteOfHour)
    }
    val backRidgePath = remember { Path() }
    val frontRidgePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Silky 3-Stop Living Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to sky.zenithColor,
                0.56f to sky.midSkyColor,
                0.92f to sky.horizonColor,
                1.00f to sky.ridgeFrontColor
            ),
            size = size
        )

        // 2. Soft Celestial Halo (Sun or Moon position along real-time arc)
        val orbCenter = Offset(w * sky.orbXFraction, h * sky.orbYFraction)
        val haloRadius = w * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to sky.orbColor.copy(alpha = sky.orbGlowAlpha),
                0.35f to sky.orbColor.copy(alpha = sky.orbGlowAlpha * 0.42f),
                0.75f to sky.orbColor.copy(alpha = sky.orbGlowAlpha * 0.10f),
                1.00f to Color.Transparent,
                center = orbCenter,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = orbCenter
        )

        // Subtle crisp celestial disc (soft sunlit core or tranquil crescent-toned moon disc)
        drawCircle(
            color = sky.orbColor.copy(alpha = if (sky.isDaytime) 0.24f else 0.28f),
            radius = if (sky.isDaytime) 26.dp.toPx() else 14.dp.toPx(),
            center = orbCenter
        )

        // 3. Whisper-Quiet Star Pinpoints strictly during deep Night / Pre-Dawn
        if (!sky.isDaytime && !sky.isLightSky && sky.orbGlowAlpha <= 0.22f) {
            val starAlpha = ((0.24f - sky.orbGlowAlpha) / 0.12f).coerceIn(0f, 1f) * 0.42f
            val stars = listOf(
                0.12f to 0.10f, 0.26f to 0.16f, 0.41f to 0.08f,
                0.63f to 0.13f, 0.79f to 0.09f, 0.88f to 0.21f,
                0.18f to 0.28f, 0.54f to 0.23f, 0.73f to 0.30f,
                0.33f to 0.35f, 0.86f to 0.38f, 0.09f to 0.42f
            )
            stars.forEachIndexed { idx, (sx, sy) ->
                val r = if (idx % 3 == 0) 1.5.dp.toPx() else 1.0.dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = starAlpha * (0.65f + (idx % 3) * 0.17f)),
                    radius = r,
                    center = Offset(w * sx, h * sy)
                )
            }
        }

        // 4. Minimalist Distant Horizon Ridge Layers (gives peaceful depth without clutter)
        backRidgePath.reset()
        backRidgePath.moveTo(0f, h * 0.84f)
        backRidgePath.cubicTo(
            w * 0.26f, h * 0.795f,
            w * 0.52f, h * 0.855f,
            w * 0.78f, h * 0.815f
        )
        backRidgePath.quadraticTo(w * 0.90f, h * 0.798f, w, h * 0.822f)
        backRidgePath.lineTo(w, h)
        backRidgePath.lineTo(0f, h)
        backRidgePath.close()
        drawPath(path = backRidgePath, color = sky.ridgeBackColor.copy(alpha = 0.72f))

        frontRidgePath.reset()
        frontRidgePath.moveTo(0f, h * 0.885f)
        frontRidgePath.cubicTo(
            w * 0.30f, h * 0.925f,
            w * 0.64f, h * 0.850f,
            w, h * 0.892f
        )
        frontRidgePath.lineTo(w, h)
        frontRidgePath.lineTo(0f, h)
        frontRidgePath.close()
        drawPath(path = frontRidgePath, color = sky.ridgeFrontColor.copy(alpha = 0.94f))
    }
}

/**
 * Compact live sky preview tile for Settings TemplateCard & Hub Summary (zero JPG needed!)
 */
@Composable
fun DynamicSkyMiniPreview(
    hour24: Int,
    minuteOfHour: Int,
    modifier: Modifier = Modifier
) {
    val sky = remember(hour24, minuteOfHour) {
        resolveSkyAtmosphere(hour24, minuteOfHour)
    }
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to sky.zenithColor,
                0.55f to sky.midSkyColor,
                0.88f to sky.horizonColor,
                1.0f to sky.ridgeFrontColor
            )
        )
        val cx = size.width * 0.55f
        val cy = size.height * 0.45f
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to sky.orbColor.copy(alpha = (sky.orbGlowAlpha + 0.18f).coerceAtMost(0.7f)),
                1.0f to Color.Transparent,
                center = Offset(cx, cy),
                radius = size.width * 0.62f
            ),
            radius = size.width * 0.62f,
            center = Offset(cx, cy)
        )
    }
}

/* =========================================================================
 * TEMPLATE 7: HORIZON SKY — Real-Time Living Atmospheric Minimalist Home
 * ========================================================================= */
@Composable
fun DynamicSkyHome(
    clock: HomeClockData,
    batteryPercent: Int,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    widgetView: AppWidgetHostView?,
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
    val sky = remember(clock.hour24, clock.minuteOfHour) {
        resolveSkyAtmosphere(clock.hour24, clock.minuteOfHour)
    }
    val clockScale = settings.clockScale
    val dateScale = settings.dateScale
    val heroScale = settings.heroScale
    val locationLabel = settings.locationTag.trim().ifBlank { "INDONESIA" }.uppercase()

    val primaryInk = if (sky.isLightSky) Color(0xFF0E1726) else Color(0xFFFAF7F2)
    val secondaryInk = if (sky.isLightSky) Color(0xFF1E293B).copy(alpha = 0.68f) else Color.White.copy(alpha = 0.66f)
    val subtleInk = if (sky.isLightSky) Color(0xFF1E293B).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.42f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimalist Atmospheric Phase Ribbon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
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
                        .background(sky.accentColor)
                )
                Text(
                    text = "${sky.phaseLabel}  ·  $locationLabel",
                    color = secondaryInk,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = (11f * heroScale).coerceIn(9.5f, 16f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.0.sp
                )
            }

            Text(
                text = "$batteryPercent%",
                color = subtleInk,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
        }

        Spacer(modifier = Modifier.weight(0.55f))

        // Centered Sculpted Horizon Clock + Celestial Day Progress Line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            val clockFontSp = (114f * clockScale).coerceIn(72f, 186f)
            Text(
                text = "${clock.hourText}:${clock.minuteText}",
                color = primaryInk,
                style = TextStyle(
                    fontFamily = OswaldFontFamily,
                    fontSize = clockFontSp.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.5).sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${clock.weekdayFullText}  ·  ${clock.dayOfMonthText} ${clock.monthFullText}".uppercase(),
                color = secondaryInk,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = (12.5f * dateScale).coerceIn(10f, 22f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.6.sp
            )

            Text(
                text = clock.greetingText.lowercase().replaceFirstChar { it.uppercase() },
                color = subtleInk,
                fontFamily = JakartaFontFamily,
                fontSize = (12.5f * heroScale).coerceIn(10f, 19f).sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 5.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Razor-thin Celestial Day Progress Hairline (00:00 -> 24:00)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.width(214.dp)
            ) {
                Text(
                    text = "06",
                    color = subtleInk,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                ) {
                    val cy = size.height / 2f
                    val frac = clock.dayProgressFraction.coerceIn(0f, 1f)
                    val dotX = size.width * frac

                    drawLine(
                        color = primaryInk.copy(alpha = 0.16f),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = sky.accentColor.copy(alpha = 0.85f),
                        start = Offset(0f, cy),
                        end = Offset(dotX, cy),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = sky.accentColor.copy(alpha = 0.28f),
                        radius = 5.5.dp.toPx(),
                        center = Offset(dotX, cy)
                    )
                    drawCircle(
                        color = primaryInk,
                        radius = 2.6.dp.toPx(),
                        center = Offset(dotX, cy)
                    )
                }
                Text(
                    text = "18",
                    color = subtleInk,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1.0f))

        PinnedAndroidWidgetSlot(widgetView = widgetView)

        when (settings.homeFavoritesStyle) {
            HomeFavoritesStyle.DOTS -> {
                MinimalDotShortcutBar(
                    favoriteApps = favoriteApps,
                    settings = settings,
                    dotColor = Color(0xFFF5F3EE),
                    ringColor = Color.White.copy(alpha = 0.24f),
                    accentColor = sky.accentColor,
                    onLaunchApp = onLaunchApp,
                    onToggleFavorite = onToggleFavorite,
                    onMoveFavoriteByDelta = onMoveFavoriteByDelta,
                    onOpenReorderFavorites = onOpenReorderFavorites,
                    onToggleMindful = onToggleMindful,
                    onRenameApp = onRenameApp,
                    onHideApp = onHideApp,
                    onAppInfo = onAppInfo,
                    onUninstall = onUninstall
                )
            }
            HomeFavoritesStyle.CLASSIC -> {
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
            HomeFavoritesStyle.HIDDEN -> Unit
        }
    }
}
