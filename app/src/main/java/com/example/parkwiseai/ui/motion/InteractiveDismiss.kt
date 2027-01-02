package com.example.parkwiseai.ui.motion

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Interactive swipe-down dismissal container (#10):
 * - Follows vertical drag with subtle scale-down (1.0f -> 0.94f) and fade feedback.
 * - Dismisses cleanly when dragged past [dismissThreshold] or snaps back via spring on early release.
 * - Respects user reduced motion & animations-off settings.
 */
@Composable
fun SwipeDownDismissContainer(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dismissThreshold: Dp = 110.dp,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val animationsOff = rememberAnimationsOff()
    val reducedMotion = rememberReducedMotion()
    val thresholdPx = with(density) { dismissThreshold.toPx() }
    val dragOffsetY = remember { Animatable(0f) }

    val progress = (dragOffsetY.value / (thresholdPx * 2.2f)).coerceIn(0f, 1f)
    val scale = if (animationsOff || reducedMotion) 1f else (1f - progress * 0.06f)
    val alpha = if (animationsOff) 1f else (1f - progress * 0.25f)

    Box(
        modifier = modifier
            .testTag("swipe_down_dismiss_container")
            .graphicsLayer {
                translationY = if (animationsOff) 0f else dragOffsetY.value
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .then(
                if (enabled) {
                    Modifier.pointerInput(thresholdPx, animationsOff, reducedMotion) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (dragOffsetY.value >= thresholdPx) {
                                        if (!animationsOff) {
                                            dragOffsetY.animateTo(
                                                targetValue = thresholdPx * 2.6f,
                                                animationSpec = tween(ParkWiseMotion.BUTTON_MS)
                                            )
                                        }
                                        onDismiss()
                                    } else {
                                        dragOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = if (animationsOff) {
                                                tween(0)
                                            } else {
                                                ParkWiseMotion.snappySpring(reducedMotion)
                                            }
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = if (animationsOff) tween(0) else ParkWiseMotion.snappySpring(reducedMotion)
                                    )
                                }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                scope.launch { dragOffsetY.snapTo(next) }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

/**
 * Predictive Back gesture wrapper (#18):
 * - Smoothly scales and offsets modal/sheet content following Android 14+/15+ predictive back progress.
 * - Falls back immediately to standard dismiss when animations are disabled.
 */
@Composable
fun PredictiveBackDismissWrapper(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val animationsOff = rememberAnimationsOff()
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            progressFlow.collect { event ->
                backProgress = if (animationsOff) 0f else event.progress
            }
            backProgress = 0f
            onDismiss()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                if (!animationsOff && backProgress > 0f) {
                    val scale = 1f - (backProgress * 0.08f)
                    scaleX = scale
                    scaleY = scale
                    translationY = backProgress * 42f
                    alpha = 1f - (backProgress * 0.22f)
                }
            }
    ) {
        content()
    }
}
