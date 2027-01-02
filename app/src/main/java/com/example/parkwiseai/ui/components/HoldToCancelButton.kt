package com.example.parkwiseai.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class HoldToCancelVisualState {
    IDLE,
    HOLDING,
    CANCELLING,
    CANCELLED,
    ERROR
}

private val HoldDefaultDarkBg = Color(0xFF2A1720)
private val HoldDefaultLightBg = Color(0xFFFEE2E2)
private val HoldBorderRed = Color(0xFFEF4444)
private val HoldFillRed = Color(0xFFDC2626)
private val HoldTextPinkDark = Color(0xFFFF7070)
private val HoldTextRedLight = Color(0xFFB91C1C)
private val HoldSuccessGreen = Color(0xFF22C55E)

/**
 * Reusable Hold-to-Cancel Booking button with timed linear fill progress, press compression,
 * haptic feedback, strict boundary & lifecycle cancellation safety, idempotent single-fire guard,
 * checkmark success morph, error shake retry, and accessible confirmation dialog fallback.
 *
 * Strictly guarantees:
 * - Short taps NEVER trigger [onCancelConfirmed].
 * - Releasing early, dragging outside button bounds, scroll interruption, disposal,
 *   backgrounding (`ON_PAUSE`/`ON_STOP`), or becoming disabled immediately cancels the hold
 *   and resets progress back to `0f` without firing [onCancelConfirmed].
 * - Completing the full [holdDurationMillis] invokes [onCancelConfirmed] exactly once.
 */
@Composable
fun HoldToCancelButton(
    onCancelConfirmed: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean,
    holdDurationMillis: Int = 2000,
    modifier: Modifier = Modifier,
    isCancelled: Boolean = false,
    errorMessage: String? = null,
    onRetryReset: (() -> Unit)? = null,
    accessibleDialogTitle: String = "Confirm Booking Cancellation",
    accessibleDialogMessage: String = "Cancel this parking reservation? The bay will be released and the QR permit invalidated."
) {
    val colors = ParkWiseTheme.colors
    val isDark = ParkWiseTheme.isDark
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val progress = remember { Animatable(0f) }
    val shakeOffsetX = remember { Animatable(0f) }

    var isHolding by remember { mutableStateOf(false) }
    var hasSubmitted by remember { mutableStateOf(false) }
    var activeHoldJob by remember { mutableStateOf<Job?>(null) }
    var showAccessibleDialog by remember { mutableStateOf(false) }

    val latestOnCancelConfirmed by rememberUpdatedState(onCancelConfirmed)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestIsLoading by rememberUpdatedState(isLoading)
    val latestIsCancelled by rememberUpdatedState(isCancelled)
    val latestHoldDuration by rememberUpdatedState(holdDurationMillis.coerceAtLeast(100))

    fun abortHold(animateBack: Boolean) {
        activeHoldJob?.cancel()
        activeHoldJob = null
        isHolding = false
        if (!hasSubmitted && !latestIsCancelled) {
            coroutineScope.launch {
                if (animateBack) {
                    progress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 200, easing = LinearEasing)
                    )
                } else {
                    progress.snapTo(0f)
                }
            }
        }
    }

    // Cancel immediately if booking becomes ineligible / disabled or already cancelled
    LaunchedEffect(enabled, isCancelled) {
        if (!enabled || isCancelled) {
            activeHoldJob?.cancel()
            activeHoldJob = null
            isHolding = false
            if (!isCancelled && !isLoading) {
                progress.snapTo(0f)
            }
        }
        if (isCancelled) {
            progress.snapTo(1f)
            MicroHaptics.confirm(haptic)
        }
    }

    // Restore interactive retry state and run subtle shake animation if backend fails
    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            activeHoldJob?.cancel()
            activeHoldJob = null
            isHolding = false
            hasSubmitted = false
            progress.animateTo(0f, tween(180))
            MicroHaptics.warning(haptic)
            val offsets = listOf(-10f, 10f, -7f, 7f, -4f, 4f, 0f)
            for (target in offsets) {
                shakeOffsetX.animateTo(target, tween(34))
            }
        }
    }

    // Cancel active hold immediately if app enters background (ON_PAUSE / ON_STOP) or composable disposes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                abortHold(animateBack = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activeHoldJob?.cancel()
            activeHoldJob = null
            isHolding = false
        }
    }

    val visualState = when {
        isCancelled -> HoldToCancelVisualState.CANCELLED
        isLoading || hasSubmitted -> HoldToCancelVisualState.CANCELLING
        isHolding -> HoldToCancelVisualState.HOLDING
        !errorMessage.isNullOrBlank() -> HoldToCancelVisualState.ERROR
        else -> HoldToCancelVisualState.IDLE
    }

    val buttonScale by animateFloatAsState(
        targetValue = if (isHolding) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "HoldCancelPressScale"
    )

    val containerBg by animateColorAsState(
        targetValue = when (visualState) {
            HoldToCancelVisualState.CANCELLED -> HoldSuccessGreen
            HoldToCancelVisualState.CANCELLING -> HoldFillRed
            else -> if (isDark) HoldDefaultDarkBg else HoldDefaultLightBg
        },
        animationSpec = tween(220),
        label = "HoldCancelContainerBg"
    )

    val borderColor by animateColorAsState(
        targetValue = when (visualState) {
            HoldToCancelVisualState.CANCELLED -> HoldSuccessGreen
            HoldToCancelVisualState.CANCELLING -> HoldFillRed
            else -> if (enabled) HoldBorderRed else colors.border
        },
        animationSpec = tween(200),
        label = "HoldCancelBorderColor"
    )

    val contentTint by animateColorAsState(
        targetValue = when (visualState) {
            HoldToCancelVisualState.CANCELLED,
            HoldToCancelVisualState.CANCELLING,
            HoldToCancelVisualState.HOLDING -> Color.White
            else -> if (enabled) {
                if (isDark) HoldTextPinkDark else HoldTextRedLight
            } else {
                colors.secondaryText
            }
        },
        animationSpec = tween(160),
        label = "HoldCancelContentTint"
    )

    val shape = RoundedCornerShape(18.dp)
    val interactive = enabled && !isLoading && !isCancelled && !hasSubmitted

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .testTag("hold_to_cancel_button")
                .graphicsLayer {
                    scaleX = buttonScale
                    scaleY = buttonScale
                    translationX = shakeOffsetX.value
                }
                .clip(shape)
                .background(containerBg)
                .border(BorderStroke(1.5.dp, borderColor), shape)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = when (visualState) {
                        HoldToCancelVisualState.IDLE -> "Hold for ${holdDurationMillis / 1000} seconds to cancel booking"
                        HoldToCancelVisualState.HOLDING -> "Keep holding to cancel booking"
                        HoldToCancelVisualState.CANCELLING -> "Cancelling booking"
                        HoldToCancelVisualState.CANCELLED -> "Booking cancelled"
                        HoldToCancelVisualState.ERROR -> "Cancellation failed. Hold again to retry"
                    }
                    if (!interactive && visualState != HoldToCancelVisualState.CANCELLED) {
                        disabled()
                    }
                    if (interactive) {
                        customActions = listOf(
                            CustomAccessibilityAction(
                                label = "Cancel booking via confirmation dialog"
                            ) {
                                showAccessibleDialog = true
                                true
                            }
                        )
                    }
                }
                .pointerInput(enabled, isLoading, isCancelled, holdDurationMillis) {
                    if (!enabled || isLoading || isCancelled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!latestEnabled || latestIsLoading || latestIsCancelled || hasSubmitted) {
                            return@awaitEachGesture
                        }

                        onRetryReset?.invoke()
                        isHolding = true
                        MicroHaptics.slotSelect(haptic)

                        activeHoldJob?.cancel()
                        val holdJob = coroutineScope.launch {
                            try {
                                progress.snapTo(0f)
                                progress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = latestHoldDuration,
                                        easing = LinearEasing
                                    )
                                )
                                // Only confirm if the coroutine finished cleanly without cancellation
                                // and the user is still holding an eligible booking.
                                if (isHolding && !hasSubmitted && latestEnabled && !latestIsLoading && !latestIsCancelled) {
                                    hasSubmitted = true
                                    isHolding = false
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    latestOnCancelConfirmed()
                                }
                            } catch (_: CancellationException) {
                                // Hold cancelled cleanly before reaching 100%
                            }
                        }
                        activeHoldJob = holdJob

                        // Track pointer until lifted, cancelled, interrupted, or dragged outside bounds
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed || change.isConsumed) {
                                break
                            }
                            val pos = change.position
                            val insideBounds = pos.x >= 0f &&
                                pos.x <= size.width.toFloat() &&
                                pos.y >= 0f &&
                                pos.y <= size.height.toFloat()
                            if (!insideBounds) {
                                break
                            }
                            if (hasSubmitted || !latestEnabled || latestIsLoading || latestIsCancelled) {
                                break
                            }
                        }

                        // If finger lifted/cancelled/left bounds before hold reached 100%, cancel & reset
                        if (!hasSubmitted) {
                            abortHold(animateBack = true)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Left-to-right animated red progress fill
            if (visualState == HoldToCancelVisualState.HOLDING || visualState == HoldToCancelVisualState.IDLE || visualState == HoldToCancelVisualState.ERROR) {
                val fraction = progress.value.coerceIn(0f, 1f)
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .background(HoldFillRed)
                    )
                }
            }

            // State-aware label + icon / progress / checkmark
            AnimatedContent(
                targetState = visualState,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)))
                        .togetherWith(fadeOut(tween(120)))
                },
                label = "HoldCancelContentTransition"
            ) { state ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    when (state) {
                        HoldToCancelVisualState.IDLE,
                        HoldToCancelVisualState.ERROR -> {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Hold to cancel booking",
                                color = contentTint,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        HoldToCancelVisualState.HOLDING -> {
                            CircularProgressIndicator(
                                progress = { progress.value.coerceIn(0f, 1f) },
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.30f),
                                strokeWidth = 2.5.dp,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Keep holding…",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        HoldToCancelVisualState.CANCELLING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Cancelling…",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        HoldToCancelVisualState.CANCELLED -> {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Booking cancelled",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Backend error banner with retry guidance
        if (!errorMessage.isNullOrBlank() && !isCancelled) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hold_cancel_error_text")
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
            }
        }

        // Accessible fallback trigger for TalkBack, Switch Access, and keyboard users
        if (interactive) {
            TextButton(
                onClick = { showAccessibleDialog = true },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("hold_cancel_accessible_trigger")
            ) {
                Text(
                    text = "Need accessible confirmation? Tap to confirm",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText
                )
            }
        }
    }

    if (showAccessibleDialog) {
        AlertDialog(
            onDismissRequest = { showAccessibleDialog = false },
            containerColor = colors.cardBackground,
            shape = ParkWiseDimens.CardShape,
            title = {
                Text(
                    text = accessibleDialogTitle,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = accessibleDialogMessage,
                    color = colors.secondaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccessibleDialog = false
                        if (!hasSubmitted && enabled && !isLoading && !isCancelled) {
                            hasSubmitted = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCancelConfirmed()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HoldFillRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("hold_cancel_accessible_confirm")
                ) {
                    Text("Confirm Cancellation", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAccessibleDialog = false },
                    modifier = Modifier.testTag("hold_cancel_accessible_dismiss")
                ) {
                    Text("Keep Booking", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
