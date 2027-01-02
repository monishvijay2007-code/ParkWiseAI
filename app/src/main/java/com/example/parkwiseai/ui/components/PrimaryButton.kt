package com.example.parkwiseai.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.motion.ActionButtonState
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.ProgressActionButton
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.*

@Composable
fun ParkWiseButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    useLimeAccent: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    actionState: ActionButtonState? = null,
    successText: String = "Done",
    errorTriggerKey: Int = 0
) {
    if (actionState != null || (containerColor == null && contentColor == null)) {
        val resolvedState = actionState ?: if (isLoading) ActionButtonState.LOADING else ActionButtonState.IDLE
        ProgressActionButton(
            text = text,
            state = resolvedState,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            leadingIcon = leadingIcon,
            useLimeAccent = useLimeAccent,
            successText = successText,
            errorTriggerKey = errorTriggerKey
        )
        return
    }
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "btn_scale"
    )

    val bg = containerColor ?: if (useLimeAccent) colors.accentLime else colors.primaryBlue
    val fg = contentColor ?: if (useLimeAccent) DarkBackground else Color.White

    val shadowMod = when {
        !enabled -> Modifier
        useLimeAccent -> Modifier.limeButtonShadow()
        else -> Modifier.blueButtonShadow()
    }

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .height(ParkWiseDimens.PrimaryButtonHeight)
            .then(shadowMod)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = ParkWiseDimens.ButtonShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = colors.elevatedCard,
            disabledContentColor = colors.mutedText
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = fg,
                strokeWidth = 2.4.dp
            )
        } else {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null
) = ParkWiseButton(
    text = text,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    isLoading = isLoading,
    containerColor = containerColor,
    contentColor = contentColor
)

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "sec_btn_scale"
    )
    OutlinedButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .height(ParkWiseDimens.PrimaryButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ParkWiseDimens.ButtonShape,
        border = BorderStroke(1.dp, colors.border),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.cardBackground,
            contentColor = colors.primaryText
        )
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.primaryBlue
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
