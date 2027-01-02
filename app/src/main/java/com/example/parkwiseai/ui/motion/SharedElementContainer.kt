package com.example.parkwiseai.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/**
 * CompositionLocals powering Shared Element Transitions & Container Transformations (#02, #03)
 * across ParkWise NavHost screens while gracefully degrading to no-op when animations are off
 * or inside isolated previews/dialogs.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.parkWiseSharedBounds(
    key: String,
    resizeDurationMs: Int = ParkWiseMotion.SCREEN_MS
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val animatedScope = LocalAnimatedVisibilityScope.current
    val animationsOff = rememberAnimationsOff()
    val reducedMotion = rememberReducedMotion()
    if (sharedScope == null || animatedScope == null || animationsOff) return this

    val duration = if (reducedMotion) 120 else resizeDurationMs
    return with(sharedScope) {
        this@parkWiseSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
            boundsTransform = { _, _ -> tween(durationMillis = duration) }
        )
    }
}
