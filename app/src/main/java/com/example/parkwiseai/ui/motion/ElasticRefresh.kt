package com.example.parkwiseai.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Module 8: Elastic Pull-to-Refresh wrapper built on Material 3 PullToRefreshBox.
 * Stretches indicator elastically with resistance, rotates refresh glyph proportionally to pull
 * progress, fires subtle haptic when crossing threshold, and springs smoothly back on release.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElasticPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val pullState = rememberPullToRefreshState()
    var thresholdHapticFired by remember { mutableStateOf(false) }

    val fraction = pullState.distanceFraction.coerceIn(0f, 1.5f)
    LaunchedEffect(fraction) {
        if (fraction >= 1f && !thresholdHapticFired) {
            thresholdHapticFired = true
            MicroHaptics.toggle(haptic)
        } else if (fraction < 0.2f) {
            thresholdHapticFired = false
        }
    }

    val contentOffset by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else (fraction * 28f).coerceAtMost(42f),
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "elastic_content_pull"
    )

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
        indicator = {
            if (isRefreshing || fraction > 0.04f) {
                val scaleX = if (reducedMotion) 1f else (0.75f + fraction * 0.30f).coerceIn(0.75f, 1.18f)
                val scaleY = if (reducedMotion) 1f else (0.75f + fraction * 0.16f).coerceIn(0.75f, 1.05f)
                val rotation = if (reducedMotion) 0f else fraction * 270f

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp)
                        .size(44.dp)
                        .graphicsLayer {
                            this.scaleX = scaleX
                            this.scaleY = scaleY
                            alpha = if (isRefreshing) 1f else fraction.coerceIn(0f, 1f)
                        },
                    shape = CircleShape,
                    color = colors.cardBackground,
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = colors.accentLime,
                                strokeWidth = 2.6.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Pull to refresh",
                                tint = if (fraction >= 1f) colors.accentLime else colors.primaryBlue,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = rotation }
                            )
                        }
                    }
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = contentOffset
                },
            content = content
        )
    }
}
