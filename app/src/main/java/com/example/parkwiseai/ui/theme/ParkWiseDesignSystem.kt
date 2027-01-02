package com.example.parkwiseai.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Centralized V5.0 Design System tokens: colors, spacing, shapes, elevation,
 * soft gradients, and low-opacity coloured shadows.
 */
object ParkWiseColors {
    val current: ParkWiseColorPalette
        @Composable
        @ReadOnlyComposable
        get() = ParkWiseTheme.colors

    val Lime = DarkAccentLime
    val Blue = DarkPrimaryBlue
    val EvPurple = DarkEvPurple
    val FuelAmber = DarkFuelAmber
    val LocationBlue = DarkLocationBlue
    val Success = DarkSuccess
    val Warning = DarkWarning
    val Error = DarkError
}

object ParkWiseSpacing {
    val Xxs = 4.dp
    val Xs = 8.dp
    val Sm = 12.dp
    val Md = 16.dp
    val ScreenHorizontal = 20.dp
    val SectionGap = 24.dp
    val Xl = 32.dp
}

object ParkWiseShapes {
    val Card = RoundedCornerShape(20.dp)
    val Button = RoundedCornerShape(16.dp)
    val Input = RoundedCornerShape(16.dp)
    val Chip = RoundedCornerShape(12.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Pill = RoundedCornerShape(50)
}

object ParkWiseElevation {
    val None = 0.dp
    val Card = 3.dp
    val FloatingButton = 7.dp
    val BottomNav = 10.dp
    val Dialog = 14.dp
}

object ParkWiseGradients {
    fun dashboardCard(isDark: Boolean): Brush = if (isDark) {
        Brush.verticalGradient(listOf(DarkDashboardGradStart, DarkDashboardGradEnd))
    } else {
        Brush.verticalGradient(listOf(Color.White, LightElevatedCard))
    }

    fun activeSessionCard(isDark: Boolean): Brush = if (isDark) {
        Brush.linearGradient(listOf(DarkSessionGradStart, DarkSessionGradEnd))
    } else {
        Brush.linearGradient(listOf(Color(0xFFEEF2FF), Color.White))
    }

    fun primaryBlueButton(): Brush =
        Brush.horizontalGradient(listOf(PrimaryBlueGradStart, PrimaryBlueGradEnd))

    fun limeActionButton(): Brush =
        Brush.horizontalGradient(listOf(LimeGradStart, LimeGradEnd))
}

/**
 * Principle 16 ("Coloured Shadows"): native hardware-accelerated low-opacity coloured shadows
 * that match the element's semantic accent instead of harsh flat black drop shadows.
 */
fun Modifier.coloredShadow(
    color: Color,
    elevation: Dp = ParkWiseElevation.Card,
    shape: Shape = ParkWiseShapes.Card
): Modifier = this.shadow(
    elevation = elevation,
    shape = shape,
    clip = false,
    ambientColor = color.copy(alpha = 0.34f),
    spotColor = color.copy(alpha = 0.48f)
)

fun Modifier.limeButtonShadow(shape: Shape = ParkWiseShapes.Button): Modifier =
    coloredShadow(DarkAccentLime, elevation = 6.dp, shape = shape)

fun Modifier.blueButtonShadow(shape: Shape = ParkWiseShapes.Button): Modifier =
    coloredShadow(DarkPrimaryBlue, elevation = 6.dp, shape = shape)

fun Modifier.activeCardShadow(shape: Shape = ParkWiseShapes.Card): Modifier =
    coloredShadow(DarkPrimaryBlue.copy(alpha = 0.72f), elevation = 6.dp, shape = shape)

fun Modifier.evCardShadow(shape: Shape = ParkWiseShapes.Card): Modifier =
    coloredShadow(DarkEvPurple, elevation = 4.dp, shape = shape)

fun Modifier.fuelCardShadow(shape: Shape = ParkWiseShapes.Card): Modifier =
    coloredShadow(DarkFuelAmber, elevation = 4.dp, shape = shape)

fun Modifier.floatingNavShadow(shape: Shape = ParkWiseShapes.Pill): Modifier =
    coloredShadow(Color(0xFF0A1630), elevation = ParkWiseElevation.BottomNav, shape = shape)
