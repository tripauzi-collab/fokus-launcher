package com.fokus.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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

private val PureIconWhite = Color(0xFFF6F4F0)
private val CapsuleFillDark = Color(0xFF13151B)
private val MonoBadgeFill = Color(0xFF121318)
private val EclipseShadowDark = Color(0xFF0A0B0F)

/**
 * Ultra-lightweight GPU-cached icon renderer (0 per-frame shader allocations, 0 idle CPU).
 * Supports 5 crisp styles:
 * - ORBIT_DOTS: 8 celestial/geometric orb designs animated ONLY by scroll/touch physics
 * - LINE_VECTOR: Razor-sharp 24x24 pure vector strokes + matching geometric initial badge
 * - GLASS_CAPSULE: Uniform luxury dark-glass squircle with subtle brand aura
 * - MONO_BADGE: Official Material You monochrome or crisp vector inside a clean frosted circle
 * - ORIGINAL: Uniform squircle with subtle glass edge
 */
@Composable
fun FokusAppIcon(
    app: AppInfo,
    style: IconStyle,
    size: Dp,
    fontFamily: FontFamily = SoraFontFamily,
    orbitAngleProvider: (() -> Float)? = null,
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
                orbitAngleProvider = orbitAngleProvider,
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
 * STYLE 1: ORBIT BULAT — GPU-Cached Shaders + Pure Scroll/Touch Rotation
 * ZERO Brush/Shader allocations during animation or scroll!
 * ========================================================================= */
@Composable
private fun OrbitGeometricIcon(
    variant: Int,
    seedHash: Int,
    primaryColor: Color,
    secondaryColor: Color,
    size: Dp,
    orbitAngleProvider: (() -> Float)?,
    emphasis: Float,
    modifier: Modifier = Modifier
) {
    val seedAngleOffset = remember(seedHash) { ((seedHash and 0xFF) / 255f) * 360f }
    val v = variant % 8

    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val r = this.size.minDimension / 2f
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val center = Offset(cx, cy)

                // Allocate ALL GPU Brushes ONCE per size/color change — NEVER per frame!
                val ambientBrush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent),
                    center = center,
                    radius = r * 1.06f
                )
                val coreOrbR = when (v) {
                    0 -> r * 0.46f
                    1 -> r * 0.48f
                    2 -> r * 0.42f
                    3 -> r * 0.50f
                    4 -> r * 0.34f
                    5 -> r * 0.78f
                    6 -> r * 0.82f
                    else -> r * 0.76f
                }
                val coreBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.90f),
                        0.30f to primaryColor,
                        0.88f to secondaryColor,
                        1.0f to secondaryColor.copy(alpha = 0.74f)
                    ),
                    center = Offset(cx - coreOrbR * 0.30f, cy - coreOrbR * 0.30f),
                    radius = coreOrbR * 1.50f
                )
                val secondaryOrbBrush = Brush.radialGradient(
                    colors = listOf(secondaryColor.copy(alpha = 0.92f), secondaryColor.copy(alpha = 0.36f)),
                    center = Offset(cx - r * 0.22f, cy),
                    radius = r * 0.62f
                )
                val saturnRingBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        primaryColor.copy(alpha = 0.56f),
                        Color.White.copy(alpha = 0.24f)
                    ),
                    start = Offset(cx - r * 0.90f, cy),
                    end = Offset(cx + r * 0.90f, cy)
                )
                val sweepRingBrush = Brush.sweepGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.88f),
                        secondaryColor.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.72f),
                        primaryColor.copy(alpha = 0.88f)
                    ),
                    center = center
                )
                val glassRimBrush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.68f), Color.Transparent),
                    start = Offset(cx - coreOrbR, cy - coreOrbR),
                    end = Offset(cx + coreOrbR, cy + coreOrbR)
                )

                val thinStroke = Stroke(width = (r * 0.065f).coerceAtLeast(1.5f))
                val saturnStroke = Stroke(width = (r * 0.085f).coerceAtLeast(1.9f), cap = StrokeCap.Round)
                val matrixStroke = Stroke(width = (r * 0.072f).coerceAtLeast(1.6f))

                onDrawBehind {
                    val dynamicAngle = (orbitAngleProvider?.invoke() ?: 0f) + seedAngleOffset + emphasis * 50f

                    // Soft cached halo
                    drawCircle(brush = ambientBrush, radius = r * 1.04f, center = center)

                    when (v) {
                        0 -> {
                            // Solar Orbit: cached glossy planet + rotating orbital satellite
                            val orbitR = r * 0.80f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.30f + 0.22f * emphasis),
                                radius = orbitR,
                                center = center,
                                style = thinStroke
                            )
                            drawCircle(brush = coreBrush, radius = coreOrbR, center = center)
                            rotate(degrees = dynamicAngle, pivot = center) {
                                val sat = Offset(cx + orbitR, cy)
                                drawCircle(primaryColor.copy(alpha = 0.42f), radius = r * 0.21f, center = sat)
                                drawCircle(Color.White.copy(alpha = 0.96f), radius = r * 0.125f, center = sat)
                            }
                        }

                        1 -> {
                            // Twin Eclipse: dual intersecting spheres rotating cleanly as a rigid pair
                            drawCircle(
                                color = Color.White.copy(alpha = 0.26f + 0.20f * emphasis),
                                radius = r * 0.84f,
                                center = center,
                                style = thinStroke
                            )
                            rotate(degrees = dynamicAngle, pivot = center) {
                                drawCircle(
                                    brush = secondaryOrbBrush,
                                    radius = r * 0.50f,
                                    center = Offset(cx - r * 0.22f, cy)
                                )
                                drawCircle(
                                    brush = coreBrush,
                                    radius = r * 0.48f,
                                    center = Offset(cx + r * 0.20f, cy)
                                )
                            }
                        }

                        2 -> {
                            // Concentric Ripple: crisp core + twin harmonic sonar rings
                            drawCircle(
                                color = primaryColor.copy(alpha = 0.48f + 0.22f * emphasis),
                                radius = r * 0.64f,
                                center = center,
                                style = thinStroke
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.26f + 0.20f * emphasis),
                                radius = r * 0.86f,
                                center = center,
                                style = thinStroke
                            )
                            drawCircle(brush = coreBrush, radius = coreOrbR, center = center)
                            rotate(degrees = dynamicAngle, pivot = center) {
                                drawCircle(Color.White.copy(alpha = 0.90f), radius = r * 0.095f, center = Offset(cx + r * 0.64f, cy))
                            }
                        }

                        3 -> {
                            // Saturn Halo: glossy orb + gently tilting equatorial ring
                            drawCircle(brush = coreBrush, radius = coreOrbR, center = center)
                            rotate(degrees = -24f + (dynamicAngle * 0.25f), pivot = center) {
                                drawOval(
                                    brush = saturnRingBrush,
                                    topLeft = Offset(cx - r * 0.90f, cy - r * 0.30f),
                                    size = Size(r * 1.80f, r * 0.60f),
                                    style = saturnStroke
                                )
                            }
                        }

                        4 -> {
                            // Constellation Trio: 3 luminous pearls revolving cleanly on guide ring
                            val guideR = r * 0.56f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.20f + 0.18f * emphasis),
                                radius = guideR,
                                center = center,
                                style = thinStroke
                            )
                            rotate(degrees = dynamicAngle, pivot = center) {
                                drawCircle(primaryColor, radius = r * 0.30f, center = Offset(cx + guideR, cy))
                                drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.11f, center = Offset(cx + guideR - r * 0.08f, cy - r * 0.08f))
                                drawCircle(secondaryColor, radius = r * 0.23f, center = Offset(cx - guideR * 0.50f, cy + guideR * 0.82f))
                                drawCircle(Color.White.copy(alpha = 0.92f), radius = r * 0.15f, center = Offset(cx - guideR * 0.48f, cy - guideR * 0.78f))
                            }
                        }

                        5 -> {
                            // Lunar Crescent: radiant full sphere eclipsed cleanly by shadow disc
                            drawCircle(brush = coreBrush, radius = coreOrbR, center = center)
                            rotate(degrees = dynamicAngle * 0.5f, pivot = center) {
                                drawCircle(
                                    color = EclipseShadowDark.copy(alpha = 0.84f),
                                    radius = coreOrbR * 0.72f,
                                    center = Offset(cx + r * 0.28f, cy)
                                )
                            }
                            drawCircle(
                                color = Color.White.copy(alpha = 0.34f + 0.20f * emphasis),
                                radius = coreOrbR,
                                center = center,
                                style = thinStroke
                            )
                        }

                        6 -> {
                            // Dot Matrix Orb (Nothing-OS aesthetic): cached sweep rim + 4 rotating beads
                            drawCircle(color = MonoBadgeFill.copy(alpha = 0.78f), radius = coreOrbR, center = center)
                            drawCircle(brush = sweepRingBrush, radius = coreOrbR, center = center, style = matrixStroke)
                            val dotDist = r * 0.36f
                            val dotR = r * 0.14f
                            rotate(degrees = dynamicAngle * 0.7f, pivot = center) {
                                drawCircle(primaryColor, radius = dotR, center = Offset(cx, cy - dotDist))
                                drawCircle(Color.White.copy(alpha = 0.92f), radius = dotR * 0.85f, center = Offset(cx + dotDist, cy))
                                drawCircle(secondaryColor, radius = dotR, center = Offset(cx, cy + dotDist))
                                drawCircle(Color.White.copy(alpha = 0.92f), radius = dotR * 0.85f, center = Offset(cx - dotDist, cy))
                            }
                            drawCircle(Color.White.copy(alpha = 0.95f), radius = r * 0.11f, center = center)
                        }

                        else -> {
                            // Prism Glass Bead: glossy sphere + cached glass specular rim + orbiting spark
                            drawCircle(brush = coreBrush, radius = coreOrbR, center = center)
                            drawCircle(brush = glassRimBrush, radius = coreOrbR, center = center, style = matrixStroke)
                            rotate(degrees = dynamicAngle, pivot = center) {
                                drawCircle(Color.White, radius = r * 0.115f, center = Offset(cx + coreOrbR, cy))
                            }
                        }
                    }
                }
            }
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
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.30f), Color.Transparent)
                        )
                        onDrawBehind {
                            if (emphasis > 0.02f) {
                                drawCircle(
                                    brush = glowBrush,
                                    alpha = emphasis,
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
                    }
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = (this.size.minDimension * 0.064f).coerceAtLeast(2.0f)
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
    val borderBrush = remember(accentColor) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                accentColor.copy(alpha = 0.32f),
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
            .border(
                width = size * (0.026f + 0.01f * emphasis),
                brush = borderBrush,
                shape = capsuleShape
            ),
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
    val borderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.10f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MonoBadgeFill.copy(alpha = 0.78f))
            .border(width = size * (0.024f + 0.01f * emphasis), brush = borderBrush, shape = CircleShape),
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
