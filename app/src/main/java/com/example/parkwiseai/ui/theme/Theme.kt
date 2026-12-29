package com.example.parkwiseai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ParkWiseLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = PureWhite,
    primaryContainer = LightPurple,
    onPrimaryContainer = PrimaryNavy,
    secondary = PrimaryNavy,
    onSecondary = PureWhite,
    secondaryContainer = DriverBadgeBg,
    onSecondaryContainer = PureWhite,
    tertiary = LimeGreen,
    onTertiary = PrimaryNavy,
    background = LightBackground,
    onBackground = PrimaryNavy,
    surface = PureWhite,
    onSurface = PrimaryNavy,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SecondaryText,
    outline = SubtleBorder,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = WarningBackground,
    onErrorContainer = WarningText
)

@Composable
fun ParkWiseAITheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ParkWiseLightColorScheme,
        typography = Typography,
        content = content
    )
}
