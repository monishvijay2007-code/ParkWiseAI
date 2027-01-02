package com.example.parkwiseai.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import com.example.parkwiseai.ui.motion.AnimationPreference
import com.example.parkwiseai.ui.motion.LocalAnimationPreference
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val key: String, val label: String) {
    DARK("DARK", "Dark"),
    LIGHT("LIGHT", "Light"),
    SYSTEM("SYSTEM", "System");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DARK
    }
}

private val ParkWiseDarkColorScheme = darkColorScheme(
    primary = DarkPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = DarkElevatedCard,
    onPrimaryContainer = Color.White,
    secondary = DarkAccentLime,
    onSecondary = DarkBackground,
    secondaryContainer = DarkCardBackground,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = DarkAccentLime,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkCardBackground,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSecondaryBackground,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    error = DarkError,
    onError = Color.White,
    errorContainer = Color(0xFF3F1D23),
    onErrorContainer = Color(0xFFFCA5A5)
)

private val ParkWiseLightColorScheme = lightColorScheme(
    primary = LightPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7EBFF),
    onPrimaryContainer = LightPrimaryText,
    secondary = LightPrimaryText,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryBackground,
    onSecondaryContainer = LightPrimaryText,
    tertiary = LightAccentLime,
    onTertiary = LightPrimaryText,
    background = LightThemeBackground,
    onBackground = LightPrimaryText,
    surface = LightCardBackground,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSecondaryBackground,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    error = LightError,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

val LocalParkWiseColors = staticCompositionLocalOf { DarkParkWisePalette }
val LocalParkWiseStrings = staticCompositionLocalOf { EnglishStrings }

object ParkWiseTheme {
    val colors: ParkWiseColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalParkWiseColors.current

    val strings: ParkWiseStrings
        @Composable
        @ReadOnlyComposable
        get() = LocalParkWiseStrings.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalParkWiseColors.current.isDark
}

@Composable
fun ParkWiseAITheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    languageCode: String = "en",
    animationPreference: AnimationPreference = AnimationPreference.SYSTEM_DEFAULT,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val target = if (useDark) DarkParkWisePalette else LightParkWisePalette
    val animSpec: AnimationSpec<Color> = if (animationPreference == AnimationPreference.ANIMATIONS_OFF) {
        snap()
    } else {
        tween(durationMillis = ParkWiseDimens.AnimNormalMs)
    }

    val bg by animateColorAsState(target.background, animSpec, label = "theme_bg")
    val secondaryBg by animateColorAsState(target.secondaryBackground, animSpec, label = "theme_sec_bg")
    val cardBg by animateColorAsState(target.cardBackground, animSpec, label = "theme_card_bg")
    val elevatedBg by animateColorAsState(target.elevatedCard, animSpec, label = "theme_elev_bg")
    val primaryBlue by animateColorAsState(target.primaryBlue, animSpec, label = "theme_blue")
    val primaryText by animateColorAsState(target.primaryText, animSpec, label = "theme_text")
    val secondaryText by animateColorAsState(target.secondaryText, animSpec, label = "theme_sec_text")
    val mutedText by animateColorAsState(target.mutedText, animSpec, label = "theme_muted_text")
    val border by animateColorAsState(target.border, animSpec, label = "theme_border")

    val animatedPalette = target.copy(
        background = bg,
        secondaryBackground = secondaryBg,
        cardBackground = cardBg,
        elevatedCard = elevatedBg,
        primaryBlue = primaryBlue,
        primaryText = primaryText,
        secondaryText = secondaryText,
        mutedText = mutedText,
        border = border
    )
    val colorScheme = if (useDark) ParkWiseDarkColorScheme else ParkWiseLightColorScheme
    val strings = stringsForLanguage(languageCode)

    CompositionLocalProvider(
        LocalParkWiseColors provides animatedPalette,
        LocalParkWiseStrings provides strings,
        LocalAnimationPreference provides animationPreference
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
