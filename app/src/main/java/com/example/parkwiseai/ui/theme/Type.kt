package com.example.parkwiseai.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ParkWiseFontFamily: FontFamily = FontFamily.SansSerif

/**
 * V5.0 readable typography system:
 * - Minimum font weight >= 400 across all content
 * - Minimum readable size >= 12sp
 * - Comfortable line heights and accessible scaling
 */
val Typography = Typography(
    // Display heading: 32sp Bold
    displaySmall = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.sp
    ),
    // Screen title: 28sp SemiBold
    headlineLarge = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    // Section heading: 20sp SemiBold
    headlineMedium = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    // Card title: 17sp SemiBold
    titleMedium = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    // Body text: 16sp Regular
    bodyLarge = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    // Secondary text: 14sp Medium
    bodyMedium = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    // Compact body: 13sp Medium
    bodySmall = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    // Button text: 16sp SemiBold
    labelLarge = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp
    ),
    // Navigation / compact chip label: 12sp Medium
    labelMedium = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    // Caption: 12sp Medium
    labelSmall = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

/**
 * Principle 7 ("Slash the Zeros"): specialized typographic presets for identifiers
 * and live changing numeric readouts.
 */
object ParkWiseTypography {
    val technicalCode = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "zero, tnum"
    )

    val technicalCodeLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.7.sp,
        fontFeatureSettings = "zero, tnum"
    )

    val tabularPrice = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    )

    val tabularTimer = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.8.sp,
        fontFeatureSettings = "tnum"
    )

    val navigationLabel = TextStyle(
        fontFamily = ParkWiseFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 15.sp
    )
}
