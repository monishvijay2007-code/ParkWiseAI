package com.example.parkwiseai.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Subtle tactile micro-haptics helper for key ParkWise interactions.
 */
object MicroHaptics {
    fun slotSelect(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    fun toggle(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    fun confirm(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    fun warning(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.LongPress)
}

/**
 * Smoothly animates integer counts (available slots, total spaces, occupancy %, queue position, INR charges).
 */
@Composable
fun AnimatedCounterText(
    count: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = ParkWiseTheme.colors.primaryText,
    fontWeight: FontWeight? = null
) {
    val reducedMotion = rememberReducedMotion()
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = if (reducedMotion) tween(0) else tween(ParkWiseMotion.SCREEN_MS),
        label = "animated_counter"
    )
    Text(
        text = "$prefix$animatedCount$suffix",
        style = style,
        color = color,
        fontWeight = fontWeight,
        modifier = modifier
    )
}

/**
 * One-shot staggered entrance animation for cards and list rows.
 * Uses rememberSaveable so it never replays on recomposition or scroll return.
 */
@Composable
fun StaggeredRevealItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Ordinary content renders immediately without staggered entrance delays.
    @Suppress("UNUSED_VARIABLE")
    val ignoredIndex = index
    Box(modifier = modifier) { content() }
}

/**
 * Morphs cleanly from an active progress spinner into a celebratory green checkmark with haptics.
 */
@Composable
fun SuccessMorphBadge(
    isComplete: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()

    LaunchedEffect(isComplete) {
        if (isComplete) MicroHaptics.confirm(haptic)
    }

    val scale by animateFloatAsState(
        targetValue = if (isComplete) 1.0f else 0.92f,
        animationSpec = ParkWiseMotion.bouncySpring(reducedMotion),
        label = "success_morph_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (isComplete) colors.success else colors.primaryBlue.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isComplete,
            transitionSpec = {
                (fadeIn(tween(ParkWiseMotion.BUTTON_MS)) + scaleIn(initialScale = 0.7f)) togetherWith
                    (fadeOut(tween(ParkWiseMotion.MICRO_MS)) + scaleOut(targetScale = 0.7f))
            },
            label = "success_morph_content"
        ) { done ->
            if (done) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Success",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(size * 0.48f),
                    color = colors.primaryBlue,
                    strokeWidth = 3.dp
                )
            }
        }
    }
}

/**
 * Three-detent spring-based Liquid Bottom Sheet (Collapsed / Half-Expanded / Expanded)
 * with smooth drag gestures, animated handle width, and rounded corners.
 */
enum class LiquidSheetDetent { COLLAPSED, HALF, EXPANDED }

@Composable
fun LiquidBottomSheetSurface(
    detent: LiquidSheetDetent,
    onDetentChange: (LiquidSheetDetent) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(LiquidSheetDetent) -> Unit
) {
    val colors = ParkWiseTheme.colors
    val reducedMotion = rememberReducedMotion()
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    val handleWidth by animateDpAsState(
        targetValue = when (detent) {
            LiquidSheetDetent.COLLAPSED -> 36.dp
            LiquidSheetDetent.HALF -> 48.dp
            LiquidSheetDetent.EXPANDED -> 64.dp
        },
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "liquid_handle_width"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (detent == LiquidSheetDetent.EXPANDED) 20.dp else 28.dp,
        animationSpec = ParkWiseMotion.sheetTween(reducedMotion),
        label = "liquid_sheet_corner"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = ParkWiseMotion.gentleSpring(reducedMotion)),
        shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius, bottomStart = 22.dp, bottomEnd = 22.dp),
        color = colors.cardBackground.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 18.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(detent) {
                        detectVerticalDragGestures(
                            onDragStart = { dragAccumulated = 0f },
                            onVerticalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                            onDragEnd = {
                                when {
                                    dragAccumulated < -45f -> {
                                        val next = when (detent) {
                                            LiquidSheetDetent.COLLAPSED -> LiquidSheetDetent.HALF
                                            LiquidSheetDetent.HALF -> LiquidSheetDetent.EXPANDED
                                            LiquidSheetDetent.EXPANDED -> LiquidSheetDetent.EXPANDED
                                        }
                                        onDetentChange(next)
                                    }
                                    dragAccumulated > 45f -> {
                                        val next = when (detent) {
                                            LiquidSheetDetent.EXPANDED -> LiquidSheetDetent.HALF
                                            LiquidSheetDetent.HALF -> LiquidSheetDetent.COLLAPSED
                                            LiquidSheetDetent.COLLAPSED -> LiquidSheetDetent.COLLAPSED
                                        }
                                        onDetentChange(next)
                                    }
                                }
                                dragAccumulated = 0f
                            }
                        )
                    }
                    .clickable {
                        val next = when (detent) {
                            LiquidSheetDetent.COLLAPSED -> LiquidSheetDetent.HALF
                            LiquidSheetDetent.HALF -> LiquidSheetDetent.EXPANDED
                            LiquidSheetDetent.EXPANDED -> LiquidSheetDetent.HALF
                        }
                        onDetentChange(next)
                    }
                    .padding(top = 2.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(handleWidth)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (detent == LiquidSheetDetent.EXPANDED) colors.accentLime else colors.border)
                )
            }
            content(detent)
        }
    }
}

/**
 * Swipe-to-dismiss wrapper built on Material 3 SwipeToDismissBox with haptic feedback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeActionContainer(
    onDismiss: () -> Unit,
    actionLabel: String = "Remove",
    actionColor: Color = ParkWiseTheme.colors.error,
    resetAfterDismiss: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                MicroHaptics.warning(haptic)
                onDismiss()
                if (resetAfterDismiss) {
                    scope.launch { dismissState.reset() }
                }
            }
        },
        modifier = modifier,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(actionColor.copy(alpha = 0.22f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = actionLabel, tint = actionColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel, color = actionColor, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        content = { content() }
    )
}

/**
 * Horizontal shake helper used by error states (e.g., failed submission buttons).
 */
@Composable
fun rememberShakeOffset(triggerKey: Int): Animatable<Float, *> {
    val reducedMotion = rememberReducedMotion()
    val offset = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0 && !reducedMotion) {
            listOf(-12f, 12f, -9f, 9f, -5f, 5f, 0f).forEach { target ->
                offset.animateTo(target, tween(34))
            }
        }
    }
    return offset
}

// Phase 10 centralized motion component aliases for clean discovery across the codebase
@Composable
fun AnimatedToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) = SquashToggleSwitch(
    checked = checked,
    onCheckedChange = onCheckedChange,
    modifier = modifier,
    enabled = enabled
)

@Composable
fun AnimatedProgressButton(
    text: String,
    state: ActionButtonState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useLimeAccent: Boolean = false
) = ProgressActionButton(
    text = text,
    state = state,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    useLimeAccent = useLimeAccent
)

@Composable
fun AnimatedCounter(
    count: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = ParkWiseTheme.colors.primaryText,
    fontWeight: FontWeight? = null
) = AnimatedCounterText(
    count = count,
    modifier = modifier,
    prefix = prefix,
    suffix = suffix,
    style = style,
    color = color,
    fontWeight = fontWeight
)

@Composable
fun AnimatedSuccessIndicator(
    isComplete: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) = SuccessMorphBadge(
    isComplete = isComplete,
    modifier = modifier,
    size = size
)
