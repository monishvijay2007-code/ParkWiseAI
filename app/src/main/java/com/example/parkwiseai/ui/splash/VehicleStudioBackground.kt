package com.example.parkwiseai.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

object SplashStudioColors {
    val TopBackground = Color(0xFF070D18)
    val CenterBackground = Color(0xFF0E1729)
    val BottomBackground = Color(0xFF050A12)
    val AccentLime = Color(0xFFC1FF57)
    val ElectricBlue = Color(0xFF5064FF)
    val PrimaryText = Color(0xFFF8FAFC)
    val SecondaryText = Color(0xFFA8B3C7)
    val TrackDark = Color(0xFF1E293B)
}

/**
 * Clean midnight navy automotive studio backdrop with subtle horizon line,
 * delicate perspective parking-bay floor rails behind the vehicle, and gentle edge vignette.
 */
@Composable
fun VehicleStudioBackground(
    ambientAlpha: Float,
    floorSweepProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val safeAmbient = ambientAlpha.coerceIn(0f, 1f)
    // Parameter retained for caller compatibility; glowing floor sweep blob removed.
    @Suppress("UNUSED_VARIABLE")
    val ignoredSweep = floorSweepProgress

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to SplashStudioColors.TopBackground,
                        0.50f to SplashStudioColors.CenterBackground,
                        0.84f to Color(0xFF081120),
                        1.0f to SplashStudioColors.BottomBackground
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val floorHorizonY = h * 0.59f

            if (safeAmbient > 0.01f) {
                // Subtle studio floor horizon fade line
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF2D3B50).copy(alpha = 0.45f * safeAmbient),
                            Color(0xFF475569).copy(alpha = 0.55f * safeAmbient),
                            Color(0xFF2D3B50).copy(alpha = 0.45f * safeAmbient),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.04f, floorHorizonY),
                    end = Offset(w * 0.96f, floorHorizonY),
                    strokeWidth = 1.dp.toPx()
                )

                // Restrained perspective parking bay markings behind the vehicle
                val bayTopHalfW = w * 0.24f
                val bayBotHalfW = w * 0.54f
                val bayBottomY = floorHorizonY + h * 0.16f
                val railBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2D3B50).copy(alpha = 0.04f * safeAmbient),
                        Color(0xFF475569).copy(alpha = 0.28f * safeAmbient),
                        Color(0xFF2D3B50).copy(alpha = 0.05f * safeAmbient)
                    ),
                    startY = floorHorizonY,
                    endY = bayBottomY
                )
                val strokePx = 1.2.dp.toPx()
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 10.dp.toPx()), 0f)

                drawLine(
                    brush = railBrush,
                    start = Offset(w * 0.50f - bayTopHalfW, floorHorizonY),
                    end = Offset(w * 0.50f - bayBotHalfW, bayBottomY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = railBrush,
                    start = Offset(w * 0.50f + bayTopHalfW, floorHorizonY),
                    end = Offset(w * 0.50f + bayBotHalfW, bayBottomY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF2D3B50).copy(alpha = 0.22f * safeAmbient),
                    start = Offset(w * 0.50f - bayTopHalfW * 1.45f, floorHorizonY + 6.dp.toPx()),
                    end = Offset(0f, bayBottomY + 24.dp.toPx()),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = dashEffect
                )
                drawLine(
                    color = Color(0xFF2D3B50).copy(alpha = 0.22f * safeAmbient),
                    start = Offset(w * 0.50f + bayTopHalfW * 1.45f, floorHorizonY + 6.dp.toPx()),
                    end = Offset(w, bayBottomY + 24.dp.toPx()),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = dashEffect
                )
            }

            // Gentle dark vignette around screen edges
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.36f)
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = maxOf(w, h) * 0.72f
                )
            )
        }
    }
}
