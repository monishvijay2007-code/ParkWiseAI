package com.example.parkwiseai.ui.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * User-configurable Motion Accessibility preference persisted in DataStore.
 */
enum class AnimationPreference(val key: String, val label: String, val description: String) {
    SYSTEM_DEFAULT("SYSTEM", "System default", "Follow Android system animation settings"),
    REDUCED_MOTION("REDUCED", "Reduced motion", "Use subtle fades and minimal movement"),
    ANIMATIONS_OFF("OFF", "Animations off", "Instant transitions without motion effects");

    companion object {
        fun fromKey(key: String?): AnimationPreference =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM_DEFAULT
    }
}

val LocalAnimationPreference = staticCompositionLocalOf { AnimationPreference.SYSTEM_DEFAULT }

/**
 * Centralized ParkWise AI Motion Design System.
 *
 * Standard motion timing tiers (milliseconds):
 * - Touch feedback:      80–120ms  (100ms)
 * - Button press:       120–180ms  (150ms)
 * - Icon transitions:   150–200ms  (180ms)
 * - Card selection:     180–250ms  (220ms)
 * - Loading transitions:200–300ms  (250ms)
 * - Page transitions:   220–320ms  (280ms)
 * - Bottom sheets:      250–350ms  (320ms)
 * - Vehicle transitions:300–450ms  (380ms)
 * - Success confirm:    350–500ms  (450ms)
 */
object ParkWiseMotion {
    const val TOUCH_FEEDBACK_MS = 100
    const val MICRO_MS = 120
    const val BUTTON_MS = 150
    const val ICON_MS = 180
    const val CARD_SELECT_MS = 220
    const val LOADING_MS = 250
    const val SCREEN_MS = 280
    const val NAVIGATION_MS = 280
    const val CONTENT_RESIZE_MS = 220
    const val SHEET_MS = 320
    const val VEHICLE_MS = 380
    const val SUCCESS_MS = 450

    fun <T> snappySpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = 0.78f,
            stiffness = 500f
        )

    fun <T> gentleSpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )

    fun <T> bouncySpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = 0.72f,
            stiffness = 440f
        )

    fun <T> glidingSpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else spring(
            dampingRatio = 0.82f,
            stiffness = 440f
        )

    fun <T> vehicleSnapSpring(reducedMotion: Boolean = false): SpringSpec<T> =
        spring(
            dampingRatio = if (reducedMotion) Spring.DampingRatioNoBouncy else 0.84f,
            stiffness = if (reducedMotion) Spring.StiffnessHigh else 380f
        )

    fun <T> toggleSquashSpring(reducedMotion: Boolean = false): SpringSpec<T> =
        spring(
            dampingRatio = if (reducedMotion) Spring.DampingRatioNoBouncy else 0.68f,
            stiffness = if (reducedMotion) Spring.StiffnessHigh else 500f
        )

    fun <T> microTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else MICRO_MS, easing = FastOutSlowInEasing)

    fun <T> buttonTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else BUTTON_MS, easing = FastOutSlowInEasing)

    fun <T> iconTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else ICON_MS, easing = FastOutSlowInEasing)

    fun <T> cardSelectTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else CARD_SELECT_MS, easing = FastOutSlowInEasing)

    fun <T> loadingTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else LOADING_MS, easing = FastOutSlowInEasing)

    fun <T> screenTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else SCREEN_MS, easing = FastOutSlowInEasing)

    fun <T> sheetTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else SHEET_MS, easing = FastOutSlowInEasing)

    fun <T> vehicleTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else VEHICLE_MS, easing = FastOutSlowInEasing)

    fun <T> successTween(reducedMotion: Boolean = false): TweenSpec<T> =
        tween(durationMillis = if (reducedMotion) 0 else SUCCESS_MS, easing = FastOutSlowInEasing)

    fun isReducedMotionEnabled(context: Context): Boolean {
        return try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    val pref = LocalAnimationPreference.current
    val systemReduced = remember(context) { ParkWiseMotion.isReducedMotionEnabled(context) }
    return pref != AnimationPreference.SYSTEM_DEFAULT || systemReduced
}

@Composable
fun rememberAnimationsOff(): Boolean {
    val context = LocalContext.current
    val pref = LocalAnimationPreference.current
    val systemReduced = remember(context) { ParkWiseMotion.isReducedMotionEnabled(context) }
    return pref == AnimationPreference.ANIMATIONS_OFF || systemReduced
}
