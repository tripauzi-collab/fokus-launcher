package com.fokus.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.fokus.launcher.data.AppInfo
import com.fokus.launcher.data.IconStyle
import com.fokus.launcher.ui.theme.SoraFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PureIconWhite = Color(0xFFF6F4F0)
private val CapsuleFillDark = Color(0xFF13151B)
private val MonoBadgeFill = Color(0xFF121318)

/**
 * Unified flagship icon renderer supporting 5 crisp, zero-artifact styles:
 * - ORBIT_DOTS: Kinetic geometric orbs & rings with brand-harmonized gradients (draw-phase animation = 0 recompositions)
 * - LINE_VECTOR: Razor-sharp 24x24 pure vector strokes + cohesive geometric monogram fallback
 * - GLASS_CAPSULE: Uniform luxury dark-glass squircle packaging with subtle brand aura
 * - MONO_BADGE: Official Material You monochrome or crisp vector inside a clean frosted circle
 * - ORIGINAL: Uniformly normalized squircle with subtle glass rim
 */
@Composable
fun FokusAppIcon(
    app: AppInfo,
    style: IconStyle,
    size: Dp,
    fontFamily: FontFamily = SoraFontFamily,
    orbitPhaseProvider: (() -> Float)? = null,
    emphasis: Float = 0f,
    modifier: Modifier = Modifier
) {
    val primaryColor = remember(app.accentColorArgb) { Color(app.accentColorArgb) }
    val secondaryColor = remember(app.secondaryColorArgb) { Color(app.secondaryColorArgb) }

    when (style) {
        IconStyle.ORBIT_DOTS -> {
            OrbitGeometricIcon(
                variant = app.orbVariant,
                seedHash = app.packageName.hashCode(),
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                size = size,
                orbitPhaseProvider = orbitPhaseProvider,
                emphasis = emphasis,
                modifier = modifier
            )
        }

        IconStyle.LINE_VECTOR -> {
            LineVectorIcon(
                glyphKey = app.glyphKey,
                initial = app.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "•",
                accentColor = primaryColor,
                size = size,
                fontFamily = fontFamily,
                emphasis = emphasis,
                modifier = modifier
            )
        }

        IconStyle.GLASS_CAPSULE -> {
            DarkGlassCapsuleIcon(
                app = app,
                accentColor = primaryColor,
                size = size,
                fontFamily = fontFamily,
                emphasis = emphasis,
                modifier = modifier
            )
        }

        IconStyle.MONO_BADGE -> {
            MonoBadgeIcon(
                app = app,
                size = size,
                fontFamily = fontFamily,
                emphasis = emphasis,
                modifier = modifier
            )
        }

        IconStyle.ORIGINAL -> {
            NormalizedOriginalIcon(
                app = app,
                size = size,
                fontFamily = fontFamily,
                modifier = modifier
            )
        }
    }
}

/* =========================================================================
 * STYLE 1: ORBIT BULAT (ANIMASI) — 8 Kinetic Luxury Celestial/Orb Designs
 * ========================================================================= */
@Composable
private fun OrbitGeometricIcon(
    variant: Int,
    seedHash: Int,
    primaryColor: Color,
    secondaryColor: Color,
    size: Dp,
    orbitPhaseProvider: (() -> Float)?,
    emphasis: Float,
    modifier: Modifier = Modifier
) {
    val seedAngleOffset = remember(seedHash) { ((seedHash and 0xFF) / 255f) * 360f }

    Canvas(modifier = modifier.size(size)) {
        val rawPhase = orbitPhaseProvider?.invoke() ?: 0f
        val r = this.size.minDimension / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val center = Offset(cx, cy)

        // Subtle ambient outer glow when highlighted/pressed
        val glowAlpha = 0.16f + (0.24f * emphasis)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = glowAlpha), Color.Transparent),
                center = center,
                radius = r * (1.02f + 0.14f * emphasis)
            ),
            radius = r * (1.02f + 0.14f * emphasis),
            center = center
        )

        val baseDeg = rawPhase * 360f + seedAngleOffset + emphasis * 55f
        val pulse = if (orbitPhaseProvider != null) {
            0.5f + 0.5f * sin((rawPhase * 2.0 * PI + seedAngleOffset * PI / 180.0)).toFloat()
        } else {
            0.45f
        }

        when (variant % 8) {
            0 -> drawSolarOrbit(center, r, primaryColor, secondaryColor, baseDeg, emphasis)
            1 -> drawTwinEclipse(center, r, primaryColor, secondaryColor, baseDeg, pulse)
            2 -> drawPulseRipple(center, r, primaryColor, secondaryColor, rawPhase, seedAngleOffset, emphasis)
            3 -> drawSaturnHalo(center, r, primaryColor, secondaryColor, baseDeg, pulse)
            4 -> drawConstellationTrio(center, r, primaryColor, secondaryColor, baseDeg)
            5 -> drawLunarCrescent(center, r, primaryColor, secondaryColor, baseDeg)
            6 -> drawDotMatrixOrb(center, r, primaryColor, secondaryColor, baseDeg, pulse)
            else -> drawPrismGlassBead(center, r, primaryColor, secondaryColor, baseDeg, emphasis)
        }
    }
}

private fun DrawScope.drawSolarOrbit(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    angleDeg: Float,
    emphasis: Float
) {
    val coreR = r * (0.46f + 0.05f * emphasis)
    val orbitR = r * 0.80f

    // Delicate orbital ring
    drawCircle(
        color = Color.White.copy(alpha = 0.28f + 0.22f * emphasis),
        radius = orbitR,
        center = center,
        style = Stroke(width = (r * 0.065f).coerceAtLeast(1.6f))
    )

    // Luminous 3D-shaded core orb
    drawGlossyOrb(center, coreR, primary, secondary)

    // Orbiting bright pearl satellite
    val rad = angleDeg * PI / 180.0
    val satCenter = Offset(
        x = center.x + (orbitR * cos(rad)).toFloat(),
        y = center.y + (orbitR * sin(rad)).toFloat()
    )
    drawCircle(
        color = primary.copy(alpha = 0.45f),
        radius = r * 0.22f,
        center = satCenter
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.96f),
        radius = r * 0.125f,
        center = satCenter
    )
}

private fun DrawScope.drawTwinEclipse(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    angleDeg: Float,
    pulse: Float
) {
    val rad = angleDeg * PI / 180.0
    val sep = r * (0.24f + 0.04f * pulse)
    val c1 = Offset(center.x + (sep * cos(rad)).toFloat(), center.y + (sep * sin(rad)).toFloat())
    val c2 = Offset(center.x - (sep * cos(rad)).toFloat(), center.y - (sep * sin(rad)).toFloat())

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = 0.92f), secondary.copy(alpha = 0.35f)),
            center = c2,
            radius = r * 0.56f
        ),
        radius = r * 0.54f,
        center = c2
    )
    drawGlossyOrb(c1, r * 0.50f, primary, secondary)
    drawCircle(
        color = Color.White.copy(alpha = 0.26f),
        radius = r * 0.84f,
        center = center,
        style = Stroke(width = (r * 0.055f).coerceAtLeast(1.4f))
    )
}

private fun DrawScope.drawPulseRipple(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    rawPhase: Float,
    seedDeg: Float,
    emphasis: Float
) {
    val p1 = (rawPhase + seedDeg / 360f) % 1f
    val p2 = (p1 + 0.5f) % 1f

    val ring1R = r * (0.36f + p1 * 0.56f)
    val ring1A = ((1f - p1) * 0.62f).coerceIn(0f, 0.7f)
    drawCircle(
        color = primary.copy(alpha = ring1A),
        radius = ring1R,
        center = center,
        style = Stroke(width = (r * 0.075f).coerceAtLeast(1.8f))
    )

    val ring2R = r * (0.36f + p2 * 0.56f)
    val ring2A = ((1f - p2) * 0.52f).coerceIn(0f, 0.65f)
    drawCircle(
        color = Color.White.copy(alpha = ring2A),
        radius = ring2R,
        center = center,
        style = Stroke(width = (r * 0.06f).coerceAtLeast(1.5f))
    )

    drawGlossyOrb(center, r * (0.40f + 0.06f * emphasis), primary, secondary)
}

private fun DrawScope.drawSaturnHalo(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    angleDeg: Float,
    pulse: Float
) {
    val wobble = -24f + sin(angleDeg * PI / 180.0).toFloat() * 14f
    val planetR = r * (0.50f + 0.03f * pulse)

    drawGlossyOrb(center, planetR, primary, secondary)

    rotate(degrees = wobble, pivot = center) {
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    primary.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.25f)
                )
            ),
            topLeft = Offset(center.x - r * 0.90f, center.y - r * 0.30f),
            size = Size(r * 1.80f, r * 0.60f),
            style = Stroke(width = (r * 0.085f).coerceAtLeast(2.0f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawConstellationTrio(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    angleDeg: Float
) {
    val guideR = r * 0.56f
    drawCircle(
        color = Color.White.copy(alpha = 0.18f),
        radius = guideR,
        center = center,
        style = Stroke(width = (r * 0.05f).coerceAtLeast(1.2f))
    )

    val a1 = angleDeg * PI / 180.0
    val a2 = (angleDeg + 125f) * PI / 180.0
    val a3 = (angleDeg + 245f) * PI / 180.0

    val p1 = Offset(center.x + (guideR * cos(a1)).toFloat(), center.y + (guideR * sin(a1)).toFloat())
    val p2 = Offset(center.x + (guideR * 0.88f * cos(a2)).toFloat(), center.y + (guideR * 0.88f * sin(a2)).toFloat())
    val p3 = Offset(center.x + (guideR * 0.78f * cos(a3)).toFloat(), center.y + (guideR * 0.78f * sin(a3)).toFloat())

    drawGlossyOrb(p1, r * 0.34f, primary, secondary)
    drawGlossyOrb(p2, r * 0.25f, secondary, primary)
    drawCircle(Color.White.copy(alpha = 0.92f), radius = r * 0.16f, center = p3)
}

private fun DrawScope.drawLunarCrescent(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    angleDeg: Float
) {
    val outerR = r * 0.78f
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(primary.copy(alpha = 0.95f), secondary.copy(alpha = 0.80f))
        ),
        radius = outerR,
        center = center
    )

    val rad = (angleDeg * 0.5f) * PI / 180.0
    val shadowOffset = Offset(
        x = center.x + (r * 0.28f * cos(rad)).toFloat(),
        y = center.y + (r * 0.28f * sin(rad)).toFloat()
    )
    drawCircle(
        color = Color(0xFF0A0B0F).copy(alpha = 0.84f),
        radius = outerR * 0.72f,
        center = shadowOffset
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.34f),
        radius = outerR,
        center = center,
        style = Stroke(width = (r * 0.06f).coerceAtLeast(1.5f))
    )
}

private fun DrawScope.drawDotMatrixOrb(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    angleDeg: Float,
    pulse: Float
) {
    drawCircle(
        color = Color(0xFF12141B).copy(alpha = 0.72f),
        radius = r * 0.82f,
        center = center
    )
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                primary.copy(alpha = 0.88f),
                secondary.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.70f),
                primary.copy(alpha = 0.88f)
            ),
            center = center
        ),
        radius = r * 0.82f,
        center = center,
        style = Stroke(width = (r * 0.07f).coerceAtLeast(1.6f))
    )

    val dotDist = r * (0.34f + 0.04f * pulse)
    val dotR = r * 0.145f
    rotate(degrees = angleDeg * 0.65f, pivot = center) {
        drawCircle(primary, radius = dotR, center = Offset(center.x, center.y - dotDist))
        drawCircle(Color.White.copy(alpha = 0.92f), radius = dotR * 0.85f, center = Offset(center.x + dotDist, center.y))
        drawCircle(secondary, radius = dotR, center = Offset(center.x, center.y + dotDist))
        drawCircle(Color.White.copy(alpha = 0.92f), radius = dotR * 0.85f, center = Offset(center.x - dotDist, center.y))
    }
    drawCircle(Color.White.copy(alpha = 0.95f), radius = r * 0.11f, center = center)
}

private fun DrawScope.drawPrismGlassBead(
    center: Offset,
    r: Float,
    primary: Color,
    secondary: Color,
    angleDeg: Float,
    emphasis: Float
) {
    val beadR = r * (0.76f + 0.04f * emphasis)
    drawGlossyOrb(center, beadR, primary, secondary)

    // Delicate inner glass specular ring
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.68f), Color.Transparent),
            start = Offset(center.x - beadR, center.y - beadR),
            end = Offset(center.x + beadR, center.y + beadR)
        ),
        radius = beadR,
        center = center,
        style = Stroke(width = (r * 0.07f).coerceAtLeast(1.7f))
    )

    // Orbiting luminous micro-spark on the glass rim
    val rad = angleDeg * PI / 180.0
    val spark = Offset(
        x = center.x + (beadR * cos(rad)).toFloat(),
        y = center.y + (beadR * sin(rad)).toFloat()
    )
    drawCircle(Color.White, radius = r * 0.11f, center = spark)
}

private fun DrawScope.drawGlossyOrb(
    center: Offset,
    radius: Float,
    primary: Color,
    secondary: Color
) {
    val highlightOffset = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.92f),
                0.28f to primary,
                0.86f to secondary,
                1.0f to secondary.copy(alpha = 0.72f)
            ),
            center = highlightOffset,
            radius = radius * 1.48f
        ),
        radius = radius,
        center = center
    )
}

/* =========================================================================
 * STYLE 2: GARIS MINIMALIS (VECTOR) — Pure Crisp 24x24 Rounded-Stroke Art
 * ========================================================================= */
@Composable
private fun LineVectorIcon(
    glyphKey: String,
    initial: String,
    accentColor: Color,
    size: Dp,
    fontFamily: FontFamily,
    emphasis: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (glyphKey.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (emphasis > 0.02f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.28f * emphasis), Color.Transparent)
                        ),
                        radius = this.size.minDimension * 0.56f
                    )
                }
                MinimalVectorIcons.drawGlyph(
                    scope = this,
                    key = glyphKey,
                    color = PureIconWhite,
                    strokeWidthFraction = 0.072f
                )
            }
        } else {
            // 100% cohesive thin-stroke geometric initial badge matching vector stroke weight
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = (this.size.minDimension * 0.064f).coerceAtLeast(2.0f)
                if (emphasis > 0.02f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.24f * emphasis), Color.Transparent)
                        ),
                        radius = this.size.minDimension * 0.52f
                    )
                }
                drawCircle(
                    color = PureIconWhite.copy(alpha = 0.80f),
                    radius = this.size.minDimension * 0.39f,
                    style = Stroke(width = strokePx)
                )
            }
            Text(
                text = initial,
                color = PureIconWhite,
                fontFamily = fontFamily,
                fontSize = (size.value * 0.38f).coerceIn(10f, 22f).sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/* =========================================================================
 * STYLE 3: KAPSUL KACA (DARK GLASS) — Flagship Uniform Dark-Glass Packaging
 * ========================================================================= */
@Composable
private fun DarkGlassCapsuleIcon(
    app: AppInfo,
    accentColor: Color,
    size: Dp,
    fontFamily: FontFamily,
    emphasis: Float,
    modifier: Modifier = Modifier
) {
    val capsuleShape = RoundedCornerShape(percent = 30)
    val innerIconShape = RoundedCornerShape(percent = 22)
    val borderBrush = remember(accentColor, emphasis) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f + 0.18f * emphasis),
                accentColor.copy(alpha = 0.28f + 0.24f * emphasis),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }
    val glassBgBrush = remember(accentColor) {
        Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.28f),
                CapsuleFillDark.copy(alpha = 0.92f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(capsuleShape)
            .background(CapsuleFillDark.copy(alpha = 0.90f))
            .background(glassBgBrush)
            .border(width = size * 0.026f, brush = borderBrush, shape = capsuleShape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = app.iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size * 0.68f)
                    .clip(innerIconShape)
            )
        } else {
            Text(
                text = app.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "•",
                color = PureIconWhite,
                fontFamily = fontFamily,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/* =========================================================================
 * STYLE 4: MONOKROM BERSIH — Clean Frosted Circle + Material You / Vector
 * ========================================================================= */
@Composable
private fun MonoBadgeIcon(
    app: AppInfo,
    size: Dp,
    fontFamily: FontFamily,
    emphasis: Float,
    modifier: Modifier = Modifier
) {
    val borderBrush = remember(emphasis) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f + 0.24f * emphasis),
                Color.White.copy(alpha = 0.10f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MonoBadgeFill.copy(alpha = 0.78f))
            .border(width = size * 0.024f, brush = borderBrush, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val monoBmp = app.monochromeBitmap
        when {
            monoBmp != null -> {
                Image(
                    bitmap = monoBmp,
                    contentDescription = app.label,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
            app.glyphKey.isNotEmpty() -> {
                Canvas(modifier = Modifier.size(size * 0.62f)) {
                    MinimalVectorIcons.drawGlyph(
                        scope = this,
                        key = app.glyphKey,
                        color = PureIconWhite,
                        strokeWidthFraction = 0.082f
                    )
                }
            }
            else -> {
                Text(
                    text = app.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "•",
                    color = PureIconWhite,
                    fontFamily = fontFamily,
                    fontSize = (size.value * 0.40f).coerceIn(11f, 22f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/* =========================================================================
 * STYLE 5: ASLI RAPI — Normalized Uniform Squircle Original Icon
 * ========================================================================= */
@Composable
private fun NormalizedOriginalIcon(
    app: AppInfo,
    size: Dp,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    val squircle = RoundedCornerShape(percent = 28)
    Box(
        modifier = modifier
            .size(size)
            .clip(squircle)
            .border(width = size * 0.018f, color = Color.White.copy(alpha = 0.14f), shape = squircle),
        contentAlignment = Alignment.Center
    ) {
        val bmp = app.iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CapsuleFillDark),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "•",
                    color = PureIconWhite,
                    fontFamily = fontFamily,
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
