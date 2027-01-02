package com.example.parkwiseai.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Default Dark Theme tokens — Single Cool Blue-Grey Neutral Family (V5.0)
val DarkBackground = Color(0xFF0B1120)
val DarkSecondaryBackground = Color(0xFF101827)
val DarkCardBackground = Color(0xFF151F32)
val DarkElevatedCard = Color(0xFF1B273A)
val DarkPrimaryBlue = Color(0xFF5064FF)
val DarkAccentLime = Color(0xFFC1FF57)
val DarkSuccess = Color(0xFF22C55E)
val DarkWarning = Color(0xFFF59E0B)
val DarkError = Color(0xFFEF4444)
val DarkEvPurple = Color(0xFFA78BFA)
val DarkFuelAmber = Color(0xFFFB923C)
val DarkLocationBlue = Color(0xFF5085FF)
val DarkPrimaryText = Color(0xFFF8FAFC)
val DarkSecondaryText = Color(0xFFA8B3C7)
val DarkMutedText = Color(0xFF94A3B8)
val DarkBorder = Color(0xFF29364D)

// Soft Gradient Endpoints (Dark Theme)
val DarkDashboardGradStart = Color(0xFF182641)
val DarkDashboardGradEnd = Color(0xFF111C2E)
val DarkSessionGradStart = Color(0xFF192A48)
val DarkSessionGradEnd = Color(0xFF151F32)
val PrimaryBlueGradStart = Color(0xFF5064FF)
val PrimaryBlueGradEnd = Color(0xFF4055EA)
val LimeGradStart = Color(0xFFCAFF67)
val LimeGradEnd = Color(0xFFB5F34D)

// Light Theme tokens (Matching cool slate-blue neutral family)
val LightThemeBackground = Color(0xFFF5F7FC)
val LightSecondaryBackground = Color(0xFFEEF2FA)
val LightCardBackground = Color(0xFFFFFFFF)
val LightElevatedCard = Color(0xFFF8FAFC)
val LightPrimaryBlue = Color(0xFF384BEE)
val LightAccentLime = Color(0xFFC1FF57)
val LightAccentLimeDeep = Color(0xFF3F6212)
val LightSuccess = Color(0xFF16A34A)
val LightWarning = Color(0xFFD97706)
val LightError = Color(0xFFDC2626)
val LightEvPurple = Color(0xFF7C3AED)
val LightFuelAmber = Color(0xFFEA580C)
val LightLocationBlue = Color(0xFF2563EB)
val LightPrimaryText = Color(0xFF101828)
val LightSecondaryText = Color(0xFF526175)
val LightMutedText = Color(0xFF64748B)
val LightBorder = Color(0xFFDCE3EE)

// Backward-compatible named tokens referenced across modules
val PrimaryNavy = DarkBackground
val PrimaryBlue = DarkPrimaryBlue
val LimeGreen = DarkAccentLime
val LightBackground = LightThemeBackground
val PureWhite = DarkPrimaryText
val SecondaryText = DarkSecondaryText
val LightPurple = Color(0xFFE9EDFF)
val DriverBadgeBg = DarkElevatedCard
val ErrorRed = DarkError
val SuccessGreen = DarkSuccess
val WarningBackground = Color(0xFF1E2538)
val WarningText = DarkWarning
val SubtleBorder = DarkBorder
val SubtitleLight = DarkSecondaryText
val SlotOccupiedGray = Color(0xFF334155)
val SlotReservedOrange = DarkWarning
val SlotPriorityPurple = DarkEvPurple
val SurfaceMuted = DarkSecondaryBackground

@Immutable
data class ParkWiseColorPalette(
    val background: Color,
    val secondaryBackground: Color,
    val cardBackground: Color,
    val elevatedCard: Color,
    val primaryBlue: Color,
    val accentLime: Color,
    val accentLimeOnSurface: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val evPurple: Color,
    val fuelAmber: Color,
    val locationBlue: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val border: Color,
    val onPrimaryBlue: Color,
    val onAccentLime: Color,
    val slotAvailableBg: Color,
    val slotOccupiedBg: Color,
    val slotReservedBg: Color,
    val isDark: Boolean
)

val DarkParkWisePalette = ParkWiseColorPalette(
    background = DarkBackground,
    secondaryBackground = DarkSecondaryBackground,
    cardBackground = DarkCardBackground,
    elevatedCard = DarkElevatedCard,
    primaryBlue = DarkPrimaryBlue,
    accentLime = DarkAccentLime,
    accentLimeOnSurface = DarkAccentLime,
    success = DarkSuccess,
    warning = DarkWarning,
    error = DarkError,
    evPurple = DarkEvPurple,
    fuelAmber = DarkFuelAmber,
    locationBlue = DarkLocationBlue,
    primaryText = DarkPrimaryText,
    secondaryText = DarkSecondaryText,
    mutedText = DarkMutedText,
    border = DarkBorder,
    onPrimaryBlue = DarkPrimaryText,
    onAccentLime = DarkBackground,
    slotAvailableBg = Color(0xFF0E2420),
    slotOccupiedBg = Color(0xFF1A2234),
    slotReservedBg = Color(0xFF1E2436),
    isDark = true
)

val LightParkWisePalette = ParkWiseColorPalette(
    background = LightThemeBackground,
    secondaryBackground = LightSecondaryBackground,
    cardBackground = LightCardBackground,
    elevatedCard = LightElevatedCard,
    primaryBlue = LightPrimaryBlue,
    accentLime = LightAccentLime,
    accentLimeOnSurface = LightAccentLimeDeep,
    success = LightSuccess,
    warning = LightWarning,
    error = LightError,
    evPurple = LightEvPurple,
    fuelAmber = LightFuelAmber,
    locationBlue = LightLocationBlue,
    primaryText = LightPrimaryText,
    secondaryText = LightSecondaryText,
    mutedText = LightMutedText,
    border = LightBorder,
    onPrimaryBlue = Color.White,
    onAccentLime = LightPrimaryText,
    slotAvailableBg = Color(0xFFECFDF5),
    slotOccupiedBg = Color(0xFFE2E8F0),
    slotReservedBg = Color(0xFFF1F5F9),
    isDark = false
)
