package com.example.parkwiseai.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.navigation.Screen
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.splash.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure post-splash destination resolver preserving all ParkWise AI routing rules:
 * - Authenticated Officer -> Officer Dashboard
 * - Authenticated Driver  -> Home Dashboard (with active session restored asynchronously)
 * - First-time user       -> Onboarding 1
 * - Returning signed-out  -> Welcome / Login flow
 */
fun resolvePostSplashDestination(
    isAuthenticated: Boolean,
    role: String?,
    onboardingCompleted: Boolean = true
): String {
    return when {
        isAuthenticated && role.equals("OFFICER", ignoreCase = true) -> Screen.GateDashboard.route
        isAuthenticated -> Screen.Home.route
        !onboardingCompleted -> Screen.Onboarding1.route
        else -> Screen.Welcome.route
    }
}

/**
 * ParkWise AI — Clean Automotive Studio Splash Screen.
 *
 * Keeps: ParkWise AI logo, plain subtitle, photorealistic sports coupe artwork,
 * midnight navy studio background, purposeful headlight ignition, and simple 4dp loading bar.
 * Removes: glowing blobs, sparkles/particles, promotional footer, bullet-separated marketing copy,
 * unnecessary logo outlines/halos, and staggered entrance delays on static brand elements.
 */
@Composable
fun ParkWiseSplashScreen(
    isReady: Boolean = true,
    statusMessage: String = "Getting things ready...",
    onSplashFinished: () -> Unit,
    splashDurationMillis: Long = 1850L,
    reducedMotionOverride: Boolean? = null
) {
    val latestOnFinished by rememberUpdatedState(onSplashFinished)
    val systemReducedMotion = rememberReducedMotion()
    val reducedMotion = reducedMotionOverride ?: systemReducedMotion

    // Brand text and coupe display immediately; only headlight ignition & exit transition animate.
    val drlProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val beamProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val exitAlpha = remember { Animatable(1f) }

    var minSequenceReached by remember { mutableStateOf(reducedMotion) }
    var isCompleting by remember { mutableStateOf(false) }
    var finishDispatched by remember { mutableStateOf(false) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            drlProgress.snapTo(1f)
            beamProgress.snapTo(1f)
            minSequenceReached = true
            return@LaunchedEffect
        }

        val scaleFactor = (splashDurationMillis / 1850f).coerceIn(0.15f, 1.5f)
        fun t(ms: Long): Int = (ms * scaleFactor).toInt().coerceAtLeast(1)
        fun d(ms: Long): Long = (ms * scaleFactor).toLong().coerceAtLeast(0L)

        // Purposeful LED headlight ignition sequence
        launch {
            delay(d(160))
            drlProgress.animateTo(1f, tween(t(240), easing = FastOutSlowInEasing))
        }
        launch {
            delay(d(320))
            beamProgress.animateTo(1f, tween(t(300), easing = FastOutSlowInEasing))
        }

        delay(splashDurationMillis)
        minSequenceReached = true
    }

    // Smooth exit over dark navy once startup is ready
    LaunchedEffect(isReady, minSequenceReached) {
        if (isReady && minSequenceReached && !finishDispatched) {
            finishDispatched = true
            isCompleting = true
            if (!reducedMotion) {
                delay(180L)
                exitAlpha.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
            }
            latestOnFinished()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
    ) {
        val isCompactWidth = maxWidth < 340.dp

        VehicleStudioBackground(ambientAlpha = 1f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.70f))

            AnimatedParkWiseLogo(
                tagline = "Digital Parking & Permit Management",
                compact = isCompactWidth
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.9f),
                contentAlignment = Alignment.Center
            ) {
                CinematicVehicleReveal(
                    vehicleAlpha = 1f,
                    vehicleScale = 1f,
                    drlProgress = drlProgress.value,
                    beamProgress = beamProgress.value,
                    shadowProgress = 1f
                )
            }

            AutomotiveLoadingIndicator(
                statusMessage = statusMessage,
                visibilityProgress = 1f,
                isComplete = isCompleting,
                reducedMotion = reducedMotion
            )

            Spacer(modifier = Modifier.weight(0.55f))
        }
    }
}

/**
 * Backward-compatible entry point delegating to [ParkWiseSplashScreen].
 */
@Composable
fun SplashScreen(
    isReady: Boolean = true,
    statusMessage: String = "Getting things ready...",
    onSplashFinished: () -> Unit,
    splashDurationMillis: Long = 1850L
) {
    ParkWiseSplashScreen(
        isReady = isReady,
        statusMessage = statusMessage,
        onSplashFinished = onSplashFinished,
        splashDurationMillis = splashDurationMillis
    )
}
