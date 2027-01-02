package com.example.parkwiseai.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Reusable single-ignition LED headlight overlay strictly aligned to the real
 * rendered coordinates of `splash_electric_sports_coupe.png` (1123 × 494).
 *
 * Normalized coordinates measured from pixel LED centroids:
 * - Outer left headlight:  (0.052f, 0.499f)
 * - Main front headlight:  (0.375f, 0.517f)
 *
 * Renders separate DRL blade, pure white LED core, restrained cool-blue bloom,
 * and subtle projected ground floor illumination with no flashing or strobe.
 */
@Composable
fun HeadlightAnimation(
    drlProgress: Float,
    beamProgress: Float,
    modifier: Modifier = Modifier,
    leftHeadlightNorm: Offset = Offset(0.0516f, 0.4992f),
    rightHeadlightNorm: Offset = Offset(0.3748f, 0.5167f)
) {
    val safeDrl = drlProgress.coerceIn(0f, 1f)
    val safeBeam = beamProgress.coerceIn(0f, 1f)
    if (safeDrl <= 0.005f && safeBeam <= 0.005f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        val leftCenter = Offset(w * leftHeadlightNorm.x, h * leftHeadlightNorm.y)
        val rightCenter = Offset(w * rightHeadlightNorm.x, h * rightHeadlightNorm.y)

        // 1. Subtle ground light reflection cone cast forward-left beneath the front bumper
        if (safeBeam > 0.01f) {
            val floorGlowLeft = Path().apply {
                moveTo(w * 0.04f, h * 0.54f)
                lineTo(w * 0.36f, h * 0.56f)
                lineTo(w * 0.24f, h * 1.16f)
                lineTo(-w * 0.24f, h * 1.08f)
                close()
            }
            drawPath(
                path = floorGlowLeft,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFBAE6FD).copy(alpha = 0.08f * safeBeam),
                        Color(0xFF60A5FA).copy(alpha = 0.05f * safeBeam),
                        Color.Transparent
                    ),
                    startY = h * 0.54f,
                    endY = h * 1.14f
                ),
                blendMode = BlendMode.Plus
            )
            // Restrained floor pool ellipse just ahead of the front tyres
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFDBEAFE).copy(alpha = 0.14f * safeBeam),
                        Color(0xFF5064FF).copy(alpha = 0.06f * safeBeam),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.16f, h * 0.96f),
                    radius = w * 0.28f
                ),
                topLeft = Offset(-w * 0.12f, h * 0.84f),
                size = Size(w * 0.56f, h * 0.24f),
                blendMode = BlendMode.Plus
            )
        }

        // 2. Outer left LED DRL curve (far lamp facing left)
        if (safeDrl > 0.01f) {
            val leftDrl = Path().apply {
                moveTo(w * 0.058f, h * 0.448f)
                quadraticTo(w * 0.036f, h * 0.492f, w * 0.055f, h * 0.530f)
            }
            drawPath(
                path = leftDrl,
                color = Color(0xFF93C5FD).copy(alpha = 0.48f * safeDrl),
                style = Stroke(width = w * 0.014f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = BlendMode.Plus
            )
            drawPath(
                path = leftDrl,
                color = Color(0xFFF8FAFC).copy(alpha = 0.92f * safeDrl),
                style = Stroke(width = w * 0.0055f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = BlendMode.Plus
            )
        }

        // 3. Main front swept LED DRL blade (near lamp)
        if (safeDrl > 0.01f) {
            val rightDrl = Path().apply {
                moveTo(w * 0.278f, h * 0.546f)
                cubicTo(
                    w * 0.345f, h * 0.548f,
                    w * 0.405f, h * 0.534f,
                    w * 0.444f, h * 0.474f
                )
            }
            drawPath(
                path = rightDrl,
                color = Color(0xFF93C5FD).copy(alpha = 0.52f * safeDrl),
                style = Stroke(width = w * 0.016f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = BlendMode.Plus
            )
            drawPath(
                path = rightDrl,
                color = Color.White.copy(alpha = 0.96f * safeDrl),
                style = Stroke(width = w * 0.006f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                blendMode = BlendMode.Plus
            )
        }

        // 4. Main white-blue LED projector core & restrained optical bloom
        if (safeBeam > 0.01f) {
            // Left outer lamp bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.72f * safeBeam),
                        Color(0xFF93C5FD).copy(alpha = 0.32f * safeBeam),
                        Color(0xFF5064FF).copy(alpha = 0.12f * safeBeam),
                        Color.Transparent
                    ),
                    center = leftCenter,
                    radius = w * 0.068f
                ),
                radius = w * 0.068f,
                center = leftCenter,
                blendMode = BlendMode.Plus
            )

            // Right main lamp projector core + dual-element flare
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f * safeBeam),
                        Color(0xFFBAE6FD).copy(alpha = 0.42f * safeBeam),
                        Color(0xFF5064FF).copy(alpha = 0.16f * safeBeam),
                        Color.Transparent
                    ),
                    center = rightCenter,
                    radius = w * 0.11f
                ),
                topLeft = Offset(rightCenter.x - w * 0.11f, rightCenter.y - h * 0.14f),
                size = Size(w * 0.22f, h * 0.28f),
                blendMode = BlendMode.Plus
            )
            // Crisp horizontal lens flare line across the main LED lamp
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFBAE6FD).copy(alpha = 0.38f * safeBeam),
                        Color.White.copy(alpha = 0.78f * safeBeam),
                        Color(0xFFBAE6FD).copy(alpha = 0.32f * safeBeam),
                        Color.Transparent
                    ),
                    startX = rightCenter.x - w * 0.14f,
                    endX = rightCenter.x + w * 0.12f
                ),
                start = Offset(rightCenter.x - w * 0.14f, rightCenter.y),
                end = Offset(rightCenter.x + w * 0.12f, rightCenter.y),
                strokeWidth = h * 0.011f,
                cap = StrokeCap.Round,
                blendMode = BlendMode.Plus
            )
            // Secondary subtle core dot at outer lamp
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * safeBeam),
                radius = w * 0.008f,
                center = leftCenter,
                blendMode = BlendMode.Plus
            )
        }
    }
}
