package com.example.parkwiseai.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.R

/**
 * Natural aspect ratio of the bundled `splash_electric_sports_coupe.png` asset (1123 × 494).
 */
private const val SPORTS_COUPE_ASPECT = 1123f / 494f

/**
 * Hero vehicle stage presenting the photorealistic metallic silver electric sports coupe
 * at 86% screen width (capped cleanly for tablets), with:
 * - Natural ambient ground contact shadow directly beneath tyres
 * - Subtle feathered floor reflection
 * - Uniform GPU camera push-in (`0.92f -> 1.0f`) preserving exact proportions
 * - Aspect-locked LED [HeadlightAnimation] overlay aligned directly to the real headlights
 */
@Composable
fun CinematicVehicleReveal(
    vehicleAlpha: Float,
    vehicleScale: Float,
    drlProgress: Float,
    beamProgress: Float,
    shadowProgress: Float,
    modifier: Modifier = Modifier
) {
    val safeAlpha = vehicleAlpha.coerceIn(0f, 1f)
    val safeScale = vehicleScale.coerceIn(0.85f, 1.05f)
    val safeShadow = shadowProgress.coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // 86% width target within 82–90% spec, capped by height so wheels are NEVER cropped
        val targetWidthByScreen = (maxWidth * 0.88f).coerceAtMost(560.dp)
        val maxAllowedHeight = (maxHeight * 0.78f).coerceAtLeast(110.dp)
        val targetWidthByHeight = maxAllowedHeight * SPORTS_COUPE_ASPECT
        val finalWidth = minOf(targetWidthByScreen, targetWidthByHeight)
        val finalHeight = finalWidth / SPORTS_COUPE_ASPECT
        val reflectionHeight = finalHeight * 0.24f

        val painter = painterResource(id = R.drawable.splash_electric_sports_coupe)

        Box(
            modifier = Modifier
                .width(finalWidth)
                .height(finalHeight + reflectionHeight * 0.55f)
                .graphicsLayer {
                    scaleX = safeScale
                    scaleY = safeScale
                    clip = false
                },
            contentAlignment = Alignment.TopCenter
        ) {
            // Subtle studio floor contact shadow beneath the tyres
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = finalHeight * 0.78f)
                    .width(finalWidth * 1.06f)
                    .height(finalHeight * 0.30f)
            ) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.65f * safeShadow),
                            Color.Black.copy(alpha = 0.28f * safeShadow),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * 0.48f),
                        radius = size.width * 0.50f
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height)
                )
            }

            // Subtle feathered vertical studio floor reflection of the coupe
            if (safeAlpha > 0.08f) {
                Image(
                    painter = painter,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = finalHeight * 0.88f)
                        .width(finalWidth)
                        .height(finalHeight)
                        .graphicsLayer {
                            scaleY = -0.32f
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                            alpha = 0.16f * safeAlpha * safeShadow
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White, Color.Transparent),
                                    startY = 0f,
                                    endY = size.height * 0.65f
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                )
            }

            // Main photorealistic metallic silver electric sports coupe
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(finalWidth)
                    .height(finalHeight)
            ) {
                Image(
                    painter = painter,
                    contentDescription = "ParkWise electric sports coupe",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = safeAlpha }
                )

                // Exact aspect-locked LED headlight ignition overlay
                HeadlightAnimation(
                    drlProgress = drlProgress,
                    beamProgress = beamProgress,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
