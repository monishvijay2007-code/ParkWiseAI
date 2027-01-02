package com.example.parkwiseai.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Screens 02, 03, and 04: Onboarding Flow.
 * Clean functional presentation without decorative 3-card rows, sparkles, nested badges, or button arrows.
 */
@Composable
fun OnboardingPageScreen(
    pageIndex: Int, // 0, 1, or 2
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onGetStarted: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val strings = ParkWiseTheme.strings

    val title = when (pageIndex) {
        0 -> "Find nearby parking"
        1 -> "Compare parking options"
        else -> "Contactless gate permits"
    }
    val subtitle = when (pageIndex) {
        0 -> "Check open spaces, hourly rates and EV bays across Chennai before you drive."
        1 -> "Review hourly occupancy trends, walking distance and rates to choose a practical bay."
        else -> "Access signed digital QR passes for gate entry and keep your active permit available offline."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f)) {
                AppLogo()
            }
            if (pageIndex < 2) {
                TextButton(onClick = onSkip) {
                    Text(strings.skip, color = colors.secondaryText, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Clean illustration surface (single layer, no nested floating badge)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (pageIndex) {
                    0 -> OnboardingMapIllustration(modifier = Modifier.fillMaxSize())
                    1 -> OnboardingAIIllustration(modifier = Modifier.fillMaxSize())
                    else -> OnboardingQrIllustration(modifier = Modifier.fillMaxSize())
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = colors.primaryText
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.secondaryText
        )

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { idx ->
                    val active = idx == pageIndex
                    val width by animateDpAsState(if (active) 28.dp else 8.dp, tween(250), label = "dot_w")
                    val dotColor by animateColorAsState(
                        if (active) colors.accentLime else colors.border,
                        tween(250),
                        label = "dot_c"
                    )
                    Box(
                        modifier = Modifier
                            .width(width)
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(dotColor)
                    )
                }
            }

            if (pageIndex < 2) {
                Button(
                    onClick = onNext,
                    modifier = Modifier.height(54.dp),
                    shape = ParkWiseDimens.ButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryBlue,
                        contentColor = Color.White
                    )
                ) {
                    Text(strings.next, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                }
            } else {
                Button(
                    onClick = onGetStarted,
                    modifier = Modifier.height(54.dp),
                    shape = ParkWiseDimens.ButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentLime,
                        contentColor = Color(0xFF0B1120)
                    )
                ) {
                    Text(
                        strings.getStarted,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
