package com.example.parkwiseai.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.parkwiseai.R
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Realistic top-down automotive car illustration drawn natively via Compose Canvas.
 * Used in Interactive Parking Layout, Find My Vehicle, and Splash animations.
 */
@Composable
fun TopViewCarCanvas(
    bodyColor: Color,
    modifier: Modifier = Modifier,
    isEv: Boolean = false,
    accentGlow: Color = Color.Transparent
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = w * 0.14f
        val padY = h * 0.08f
        val carW = w - padX * 2
        val carH = h - padY * 2

        @Suppress("UNUSED_VARIABLE")
        val ignoredGlow = accentGlow

        // Ground shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(padX + 2f, padY + 4f),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(carW * 0.32f, carW * 0.32f)
        )

        // Side mirrors
        val mirrorW = carW * 0.14f
        val mirrorH = carH * 0.07f
        drawRoundRect(
            color = bodyColor.copy(alpha = 0.9f),
            topLeft = Offset(padX - mirrorW * 0.7f, padY + carH * 0.28f),
            size = Size(mirrorW, mirrorH),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = bodyColor.copy(alpha = 0.9f),
            topLeft = Offset(padX + carW - mirrorW * 0.3f, padY + carH * 0.28f),
            size = Size(mirrorW, mirrorH),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Main aerodynamic chassis
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(bodyColor, bodyColor.copy(alpha = 0.82f), bodyColor)
            ),
            topLeft = Offset(padX, padY),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(carW * 0.32f, carW * 0.32f)
        )

        // Metallic highlight border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(padX, padY),
            size = Size(carW, carH),
            cornerRadius = CornerRadius(carW * 0.32f, carW * 0.32f),
            style = Stroke(width = 1.6f)
        )

        // Front windshield
        drawRoundRect(
            color = Color(0xFF0A1224).copy(alpha = 0.85f),
            topLeft = Offset(padX + carW * 0.14f, padY + carH * 0.20f),
            size = Size(carW * 0.72f, carH * 0.19f),
            cornerRadius = CornerRadius(carW * 0.16f, carW * 0.16f)
        )

        // Panoramic roof glass
        drawRoundRect(
            color = Color(0xFF1E293B).copy(alpha = 0.85f),
            topLeft = Offset(padX + carW * 0.18f, padY + carH * 0.40f),
            size = Size(carW * 0.64f, carH * 0.26f),
            cornerRadius = CornerRadius(carW * 0.12f, carW * 0.12f)
        )

        // Rear windshield
        drawRoundRect(
            color = Color(0xFF0A1224).copy(alpha = 0.85f),
            topLeft = Offset(padX + carW * 0.17f, padY + carH * 0.68f),
            size = Size(carW * 0.66f, carH * 0.13f),
            cornerRadius = CornerRadius(carW * 0.12f, carW * 0.12f)
        )

        // LED Headlights
        val lightW = carW * 0.22f
        val lightH = carH * 0.045f
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(padX + carW * 0.12f, padY + carH * 0.03f),
            size = Size(lightW, lightH),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(padX + carW * 0.66f, padY + carH * 0.03f),
            size = Size(lightW, lightH),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // LED Taillights
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(padX + carW * 0.14f, padY + carH * 0.93f),
            size = Size(lightW, lightH * 0.85f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(padX + carW * 0.64f, padY + carH * 0.93f),
            size = Size(lightW, lightH * 0.85f),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // EV accent stripe on roof
        if (isEv) {
            drawLine(
                color = Color(0xFFC1FF57),
                start = Offset(w / 2f, padY + carH * 0.45f),
                end = Offset(w / 2f, padY + carH * 0.61f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Top-down motorcycle/scooter illustration for two-wheeler bays & cards.
 */
@Composable
fun TopViewBikeCanvas(
    bodyColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val h = size.height
        val w = size.width

        // Front & rear tires
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx - w * 0.10f, h * 0.08f),
            size = Size(w * 0.20f, h * 0.22f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(cx - w * 0.11f, h * 0.70f),
            size = Size(w * 0.22f, h * 0.22f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Handlebar
        drawLine(
            color = Color(0xFFCBD5E1),
            start = Offset(cx - w * 0.34f, h * 0.28f),
            end = Offset(cx + w * 0.34f, h * 0.28f),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round
        )

        // Body fairing
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(cx - w * 0.18f, h * 0.24f),
            size = Size(w * 0.36f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )

        // Seat
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(cx - w * 0.13f, h * 0.44f),
            size = Size(w * 0.26f, h * 0.26f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
    }
}

/**
 * Photorealistic studio automotive hero visual backed by locally bundled transparent renders
 * (used on WelcomeScreen, HomeScreen, and Map detail sheet).
 */
@Composable
fun HeroVehicleIllustration(
    vehicleType: String = "Car",
    bodyColor: Color = Color(0xFF5064FF),
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val ignoredTint = bodyColor
    val designId = when {
        vehicleType.contains("Scooter", ignoreCase = true) -> com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_SCOOTER
        vehicleType.contains("Two", ignoreCase = true) ||
            vehicleType.contains("Bike", ignoreCase = true) ||
            vehicleType.contains("Motor", ignoreCase = true) -> com.example.parkwiseai.ui.vehicle.VehicleDesignId.SPORTS_MOTORCYCLE
        vehicleType.equals("EV", ignoreCase = true) -> com.example.parkwiseai.ui.vehicle.VehicleDesignId.ELECTRIC_CROSSOVER
        vehicleType.equals("SUV", ignoreCase = true) -> com.example.parkwiseai.ui.vehicle.VehicleDesignId.COMPACT_SUV
        else -> com.example.parkwiseai.ui.vehicle.VehicleDesignId.SEDAN
    }
    com.example.parkwiseai.ui.vehicle.PhotorealisticDesignVisual(
        designId = designId,
        contentDescription = "$vehicleType preview",
        useThumbnail = false,
        modifier = modifier
    )
}

/**
 * Onboarding 1 illustration: Interactive urban map with smart parking price pins.
 */
@Composable
fun OnboardingMapIllustration(modifier: Modifier = Modifier) {
    val colors = ParkWiseTheme.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Map grid roads
        drawRoundRect(
            color = colors.cardBackground,
            cornerRadius = CornerRadius(32f, 32f)
        )
        for (i in 1..4) {
            val y = h * i / 5f
            drawLine(colors.border.copy(alpha = 0.6f), Offset(18f, y), Offset(w - 18f, y), 3f)
        }
        for (i in 1..4) {
            val x = w * i / 5f
            drawLine(colors.border.copy(alpha = 0.6f), Offset(x, 18f), Offset(x, h - 18f), 3f)
        }

        // Highlighted route path
        val route = Path().apply {
            moveTo(w * 0.22f, h * 0.76f)
            lineTo(w * 0.48f, h * 0.76f)
            lineTo(w * 0.48f, h * 0.42f)
            lineTo(w * 0.72f, h * 0.42f)
        }
        drawPath(
            path = route,
            color = colors.primaryBlue,
            style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Static destination bay pin
        val dest = Offset(w * 0.72f, h * 0.42f)
        drawCircle(colors.accentLime.copy(alpha = 0.22f), 28f, dest)
        drawCircle(colors.accentLime, 18f, dest)
        drawCircle(colors.background, 7f, dest)

        // Secondary pins
        listOf(Offset(w * 0.28f, h * 0.30f), Offset(w * 0.66f, h * 0.72f)).forEach { pt ->
            drawCircle(colors.primaryBlue, 13f, pt)
            drawCircle(Color.White, 5f, pt)
        }

        // Driver origin dot
        val origin = Offset(w * 0.22f, h * 0.76f)
        drawCircle(colors.primaryBlue.copy(alpha = 0.25f), 20f, origin)
        drawCircle(Color.White, 10f, origin)
        drawCircle(colors.primaryBlue, 6f, origin)
    }
}

/**
 * Onboarding 2 illustration: AI demand prediction curve & smart slot ranking bars.
 */
@Composable
fun OnboardingAIIllustration(modifier: Modifier = Modifier) {
    val colors = ParkWiseTheme.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(colors.cardBackground, cornerRadius = CornerRadius(32f, 32f))

        // Forecast bars
        val values = listOf(0.42f, 0.56f, 0.78f, 0.62f, 0.38f, 0.88f, 0.52f)
        val barSpacing = w * 0.105f
        val startX = w * 0.14f
        values.forEachIndexed { idx, v ->
            val x = startX + idx * barSpacing
            val barH = h * 0.48f * v
            val isBest = idx == 4
            drawRoundRect(
                color = if (isBest) colors.accentLime else colors.primaryBlue.copy(alpha = 0.45f + v * 0.4f),
                topLeft = Offset(x, h * 0.78f - barH),
                size = Size(barSpacing * 0.62f, barH),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }

        // Trend line overlay
        val trend = Path().apply {
            values.forEachIndexed { idx, v ->
                val x = startX + idx * barSpacing + barSpacing * 0.31f
                val y = h * 0.72f - h * 0.48f * v
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            trend,
            color = colors.accentLime,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Onboarding 3 illustration: Contactless QR entry gate & scanning laser.
 */
@Composable
fun OnboardingQrIllustration(modifier: Modifier = Modifier) {
    val colors = ParkWiseTheme.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(colors.cardBackground, cornerRadius = CornerRadius(32f, 32f))

        val boxSize = minOf(w, h) * 0.54f
        val left = (w - boxSize) / 2f
        val top = (h - boxSize) / 2f

        // White QR frame
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(left, top),
            size = Size(boxSize, boxSize),
            cornerRadius = CornerRadius(24f, 24f)
        )

        // Geometric QR finder squares
        val cell = boxSize * 0.19f
        val pad = boxSize * 0.11f
        val dark = Color(0xFF0B1120)
        listOf(
            Offset(left + pad, top + pad),
            Offset(left + boxSize - pad - cell, top + pad),
            Offset(left + pad, top + boxSize - pad - cell)
        ).forEach { pos ->
            drawRoundRect(dark, pos, Size(cell, cell), CornerRadius(6f, 6f))
            drawRoundRect(Color.White, Offset(pos.x + cell * 0.24f, pos.y + cell * 0.24f), Size(cell * 0.52f, cell * 0.52f), CornerRadius(3f, 3f))
            drawRoundRect(dark, Offset(pos.x + cell * 0.36f, pos.y + cell * 0.36f), Size(cell * 0.28f, cell * 0.28f), CornerRadius(2f, 2f))
        }

        // Data dots
        val dot = boxSize * 0.08f
        listOf(
            Offset(0.54f, 0.54f), Offset(0.68f, 0.54f), Offset(0.54f, 0.68f),
            Offset(0.72f, 0.72f), Offset(0.42f, 0.44f), Offset(0.60f, 0.42f)
        ).forEach { (fx, fy) ->
            drawRoundRect(dark, Offset(left + boxSize * fx, top + boxSize * fy), Size(dot, dot), CornerRadius(3f, 3f))
        }

        // Static lime scan alignment bar
        val laserY = h * 0.50f
        drawLine(
            color = colors.accentLime,
            start = Offset(left - 14f, laserY),
            end = Offset(left + boxSize + 14f, laserY),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Animated green checkmark ring rendered via locally bundled Lottie JSON
 * with an instant Compose Canvas fallback.
 */
@Composable
fun AnimatedSuccessBadge(
    modifier: Modifier = Modifier.size(104.dp),
    color: Color = Color(0xFF22C55E)
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.lottie_success_check))
    val lottieProgress by animateLottieCompositionAsState(
        composition = composition,
        iterations = 1
    )

    if (composition != null) {
        LottieAnimation(
            composition = composition,
            progress = { lottieProgress },
            modifier = modifier
        )
    } else {
        val progress = androidx.compose.runtime.remember { Animatable(0f) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            progress.animateTo(1f, animationSpec = tween(500, easing = FastOutSlowInEasing))
        }
        Canvas(modifier = modifier) {
            val r = size.minDimension / 2f
            drawCircle(color = color.copy(alpha = 0.16f), radius = r)
            drawCircle(color = color, radius = r * 0.78f, style = Stroke(width = 6f))
            val check = Path().apply {
                moveTo(size.width * 0.30f, size.height * 0.52f)
                lineTo(size.width * 0.44f, size.height * 0.66f)
                lineTo(size.width * 0.72f, size.height * 0.36f)
            }
            drawPath(
                path = check,
                color = color.copy(alpha = progress.value),
                style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}


