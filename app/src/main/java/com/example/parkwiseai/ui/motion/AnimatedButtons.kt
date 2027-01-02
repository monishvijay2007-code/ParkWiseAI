package com.example.parkwiseai.ui.motion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Module 7: Button-to-Progress states.
 */
enum class ActionButtonState {
    IDLE,
    LOADING,
    SUCCESS,
    ERROR
}

/**
 * Reusable Animated Progress Action Button supporting IDLE -> LOADING -> SUCCESS / ERROR flows.
 * - Compresses slightly on press, morphs label into CircularProgressIndicator while disabled.
 * - Transforms into a green checkmark on real completion, or shakes subtly on error with retry.
 */
@Composable
fun ProgressActionButton(
    text: String,
    state: ActionButtonState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    useLimeAccent: Boolean = false,
    successText: String = "Done",
    errorTriggerKey: Int = 0
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val shakeKey = remember(state, errorTriggerKey) {
        if (state == ActionButtonState.ERROR) errorTriggerKey.coerceAtLeast(1) else 0
    }
    val shakeOffset = rememberShakeOffset(shakeKey)

    LaunchedEffect(state) {
        when (state) {
            ActionButtonState.SUCCESS -> MicroHaptics.confirm(haptic)
            ActionButtonState.ERROR -> MicroHaptics.warning(haptic)
            else -> Unit
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled && state != ActionButtonState.LOADING) 0.96f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "progress_btn_scale"
    )

    val targetContainer = when (state) {
        ActionButtonState.SUCCESS -> colors.success
        ActionButtonState.ERROR -> colors.error
        else -> if (useLimeAccent) colors.accentLime else colors.primaryBlue
    }
    val targetContent = when (state) {
        ActionButtonState.SUCCESS, ActionButtonState.ERROR -> Color.White
        else -> if (useLimeAccent) Color(0xFF0B1120) else Color.White
    }

    val animatedContainer by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = ParkWiseMotion.buttonTween(reducedMotion),
        label = "progress_btn_bg"
    )
    val animatedContent by animateColorAsState(
        targetValue = targetContent,
        animationSpec = ParkWiseMotion.buttonTween(reducedMotion),
        label = "progress_btn_fg"
    )

    Button(
        onClick = {
            MicroHaptics.slotSelect(haptic)
            onClick()
        },
        enabled = enabled && state != ActionButtonState.LOADING,
        interactionSource = interactionSource,
        shape = ParkWiseDimens.ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = animatedContainer,
            contentColor = animatedContent,
            disabledContainerColor = animatedContainer.copy(alpha = 0.72f),
            disabledContentColor = animatedContent
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(ParkWiseDimens.PrimaryButtonHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationX = shakeOffset.value
            }
    ) {
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                (fadeIn(ParkWiseMotion.buttonTween(reducedMotion)) + scaleIn(initialScale = 0.85f)) togetherWith
                    (fadeOut(ParkWiseMotion.microTween(reducedMotion)) + scaleOut(targetScale = 0.85f))
            },
            label = "progress_btn_content"
        ) { curState ->
            when (curState) {
                ActionButtonState.LOADING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = animatedContent,
                        strokeWidth = 2.6.dp
                    )
                }
                ActionButtonState.SUCCESS -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Success", modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(successText, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    }
                }
                ActionButtonState.ERROR -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Retry", modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry — $text", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                ActionButtonState.IDLE -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (leadingIcon != null) {
                            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * Module 3: Morphing Floating Action Button Menu.
 * Expands from a floating trigger button, rotates icon into Close, reveals staggered action cards
 * above a subtle scrim, closes on outside tap or Android Back, and never blocks map gestures when closed.
 */
data class FabMenuOption(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun MorphingFabMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<FabMenuOption>,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()

    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "fab_rotation"
    )
    val fabBg by animateColorAsState(
        targetValue = if (expanded) colors.cardBackground else colors.accentLime,
        animationSpec = ParkWiseMotion.buttonTween(reducedMotion),
        label = "fab_bg"
    )
    val fabFg by animateColorAsState(
        targetValue = if (expanded) colors.primaryText else Color(0xFF0B1120),
        animationSpec = ParkWiseMotion.buttonTween(reducedMotion),
        label = "fab_fg"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle scrim ONLY when menu is open so map gestures stay untouched when closed
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(ParkWiseMotion.BUTTON_MS)),
            exit = fadeOut(tween(ParkWiseMotion.MICRO_MS))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF050A14).copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onExpandedChange(false) }
            )
        }

        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            options.forEachIndexed { idx, opt ->
                val reverseOrder = (options.lastIndex - idx).coerceAtLeast(0)
                val delayMs = if (reducedMotion) 0 else reverseOrder * 32
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(ParkWiseMotion.BUTTON_MS, delayMillis = delayMs)) +
                        slideInVertically(tween(ParkWiseMotion.BUTTON_MS, delayMillis = delayMs)) { it / 2 } +
                        scaleIn(initialScale = 0.88f, animationSpec = tween(ParkWiseMotion.BUTTON_MS, delayMillis = delayMs)),
                    exit = fadeOut(tween(ParkWiseMotion.MICRO_MS)) +
                        slideOutVertically(tween(ParkWiseMotion.MICRO_MS)) { it / 3 } +
                        scaleOut(targetScale = 0.9f, animationSpec = tween(ParkWiseMotion.MICRO_MS))
                ) {
                    Surface(
                        onClick = {
                            MicroHaptics.slotSelect(haptic)
                            onExpandedChange(false)
                            opt.onClick()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.cardBackground.copy(alpha = 0.98f),
                        border = BorderStroke(1.dp, colors.border),
                        shadowElevation = 10.dp,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(opt.accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = opt.icon,
                                    contentDescription = opt.title,
                                    tint = opt.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = opt.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primaryText,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Primary Compact Morphing Trigger FAB (52dp, press compression, smooth icon rotation)
            val fabInteraction = remember { MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            val fabScale by animateFloatAsState(
                targetValue = if (fabPressed) 0.90f else 1.0f,
                animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
                label = "fab_press_scale"
            )
            Surface(
                onClick = {
                    MicroHaptics.toggle(haptic)
                    onExpandedChange(!expanded)
                },
                interactionSource = fabInteraction,
                shape = RoundedCornerShape(18.dp),
                color = fabBg,
                border = BorderStroke(1.2.dp, if (expanded) colors.border else Color(0xFF0B1120).copy(alpha = 0.2f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer {
                        scaleX = fabScale
                        scaleY = fabScale
                    }
                    .shadow(8.dp, RoundedCornerShape(18.dp))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (expanded) "Close quick actions" else "Open quick actions",
                        tint = fabFg,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = iconRotation }
                    )
                }
            }
        }
    }
}
