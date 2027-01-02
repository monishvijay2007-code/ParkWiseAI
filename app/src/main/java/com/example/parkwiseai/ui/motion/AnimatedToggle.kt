package com.example.parkwiseai.ui.motion

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Module 2: Custom Toggle Squash Animation Switch.
 * - Thumb compresses & stretches horizontally during press and transit via graphicsLayer.
 * - Smoothly slides across the track and snaps back to circular shape with spring physics.
 * - ON: #C1FF57, OFF: #334155, subtle haptic feedback, full Switch accessibility semantics.
 */
@Composable
fun SquashToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onTrackColor: Color = Color(0xFFC1FF57),
    offTrackColor: Color = Color(0xFF2D3B50)
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isSliding by remember { mutableStateOf(false) }

    LaunchedEffect(checked) {
        if (!reducedMotion) {
            isSliding = true
            delay(150L)
            isSliding = false
        }
    }

    val isSquashed = (isPressed || isSliding) && !reducedMotion

    val scaleX by animateFloatAsState(
        targetValue = if (isSquashed) 1.24f else 1f,
        animationSpec = ParkWiseMotion.toggleSquashSpring(reducedMotion),
        label = "ToggleSquash"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isSquashed) 0.82f else 1f,
        animationSpec = ParkWiseMotion.toggleSquashSpring(reducedMotion),
        label = "ToggleStretch"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) onTrackColor else offTrackColor,
        animationSpec = tween(if (reducedMotion) 0 else ParkWiseMotion.BUTTON_MS),
        label = "ToggleTrackColor"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF0B1120) else Color(0xFFF8FAFC),
        animationSpec = tween(if (reducedMotion) 0 else ParkWiseMotion.BUTTON_MS),
        label = "ToggleThumbColor"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "ToggleSlideOffset"
    )

    // Maintain minimum 48dp accessible touch target around the 54x32dp visual track
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
            .semantics(mergeDescendants = true) {
                stateDescription = if (checked) "On" else "Off"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = {
                    MicroHaptics.toggle(haptic)
                    onCheckedChange(!checked)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(50))
                .background(if (enabled) trackColor else trackColor.copy(alpha = 0.45f))
                .border(
                    width = 1.dp,
                    color = if (checked) Color(0xFF9DE83B) else Color(0xFF475569),
                    shape = RoundedCornerShape(50)
                )
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .graphicsLayer {
                        this.scaleX = scaleX
                        this.scaleY = scaleY
                    }
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
