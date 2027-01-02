package com.example.parkwiseai.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.parkwiseai.navigation.Screen
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * CompositionLocal providing a clean Return-to-Home action exclusively on eligible secondary driver screens.
 * Explicitly null on Home Dashboard, Splash, Onboarding, Auth, and Officer-only screens.
 */
val LocalNavigateHome = staticCompositionLocalOf<(() -> Unit)?> { null }

private val QuickHomeDarkBg = Color(0xFF151F32)
private val QuickHomeDarkBorder = Color(0xFF2D3B50)
private val QuickHomeDarkIcon = Color(0xFFC1FF57)
private val QuickHomeLightBg = Color(0xFFFFFFFF)
private val QuickHomeLightBorder = Color(0xFFCBD5E1)
private val QuickHomeLightIcon = Color(0xFF384BEE)

/**
 * Navigates directly to the Home dashboard without creating duplicate destinations,
 * handling both standard back stacks (where Home exists) and direct deep/onboarding stacks
 * (where Home is not yet present). Never cancels active bookings or sessions.
 */
fun navigateToHome(navController: NavHostController) {
    val homeInBackStack = runCatching {
        navController.getBackStackEntry(Screen.Home.route)
    }.isSuccess

    if (homeInBackStack) {
        navController.navigate(Screen.Home.route) {
            popUpTo(Screen.Home.route) {
                inclusive = false
            }
            launchSingleTop = true
            restoreState = true
        }
    } else {
        navController.navigate(Screen.Home.route) {
            popUpTo(0) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }
}

/**
 * Section 8: Compact circular Return-to-Home shortcut for secondary screens.
 *
 * - Visual size: `44.dp` circle inside a `48.dp` minimum touch target
 * - Icon: `Icons.Rounded.Home` (`22.dp`)
 * - Dark palette: `#172338` bg, `#C1FF57` icon, `#344158` border (Light-theme adapted cleanly)
 * - Press compression (`0.92f`) with smooth spring release (`1.0f`) + light haptic feedback
 * - Automatically hides soft keyboard and clears input focus before navigating Home
 * - Accessibility label: "Return to Home"
 */
@Composable
fun QuickHomeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val isDark = ParkWiseTheme.isDark
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1.0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f),
        label = "QuickHomeButtonScale"
    )

    val bg = if (isDark) QuickHomeDarkBg else QuickHomeLightBg
    val border = if (isDark) QuickHomeDarkBorder else QuickHomeLightBorder
    val iconTint = if (isDark) QuickHomeDarkIcon else QuickHomeLightIcon

    Box(
        modifier = modifier
            .size(48.dp)
            .testTag("quick_home_button")
            .semantics {
                role = Role.Button
                contentDescription = "Return to Home"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                MicroHaptics.slotSelect(haptic)
                keyboardController?.hide()
                focusManager.clearFocus(force = true)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f)
                ),
            shape = CircleShape,
            color = bg,
            border = BorderStroke(1.dp, border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = if (enabled) iconTint else iconTint.copy(alpha = 0.4f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
