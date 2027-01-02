package com.example.parkwiseai.ui.splash

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.theme.ParkWiseFontFamily

/**
 * Minimal automotive 4dp horizontal loading track with lime-green moving highlight
 * and subtle glowing leading edge. Displays real startup messages without fake percentages.
 */
@Composable
fun AutomotiveLoadingIndicator(
    statusMessage: String,
    visibilityProgress: Float,
    isComplete: Boolean,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val safeAlpha = visibilityProgress.coerceIn(0f, 1f)
    val completionFill by animateFloatAsState(
        targetValue = if (isComplete) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 180, easing = FastOutSlowInEasing),
        label = "splash_loader_complete"
    )

    val shimmerOffset = if (reducedMotion || isComplete) {
        0.5f
    } else {
        val infinite = rememberInfiniteTransition(label = "splash_loader_track")
        val value by infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "splash_loader_sweep"
        )
        value
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = safeAlpha }
            .semantics { contentDescription = "Loading: $statusMessage" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 4dp rounded horizontal loading track (approx. 60% width capped cleanly)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.60f)
                .widthIn(min = 180.dp, max = 260.dp)
                .height(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
            ) {
                val trackW = size.width
                val trackH = size.height
                val radius = CornerRadius(trackH / 2f, trackH / 2f)

                // Dark slate background track
                drawRoundRect(
                    color = SplashStudioColors.TrackDark,
                    size = size,
                    cornerRadius = radius
                )

                if (completionFill > 0.02f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                SplashStudioColors.AccentLime.copy(alpha = 0.7f),
                                SplashStudioColors.AccentLime
                            ),
                            startX = 0f,
                            endX = trackW * completionFill
                        ),
                        size = Size(trackW * completionFill, trackH),
                        cornerRadius = radius
                    )
                } else {
                    val segW = trackW * 0.42f
                    val startX = shimmerOffset * trackW
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                SplashStudioColors.AccentLime.copy(alpha = 0.55f),
                                SplashStudioColors.AccentLime,
                                Color(0xFFE7FFAD)
                            ),
                            startX = startX,
                            endX = startX + segW
                        ),
                        topLeft = Offset(startX, 0f),
                        size = Size(segW, trackH),
                        cornerRadius = radius
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = statusMessage,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "splash_status_msg"
        ) { msg ->
            Text(
                text = msg,
                color = SplashStudioColors.SecondaryText.copy(alpha = 0.88f),
                fontFamily = ParkWiseFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
