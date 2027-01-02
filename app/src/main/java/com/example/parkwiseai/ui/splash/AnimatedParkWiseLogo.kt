package com.example.parkwiseai.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.theme.ParkWiseFontFamily

/**
 * Clean ParkWise AI emblem, wordmark, and optional subtitle.
 * Displays immediately without glowing radial halos, diagonal sheen sweeps, or squeezed tracking.
 */
@Composable
fun AnimatedParkWiseLogo(
    logoProgress: Float = 1f,
    titleProgress: Float = 1f,
    taglineProgress: Float = 1f,
    sweepProgress: Float = 0f,
    tagline: String? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val ignored = listOf(logoProgress, titleProgress, taglineProgress, sweepProgress)

    val emblemSize = if (compact) 48.dp else 56.dp
    val emblemCorner = if (compact) 14.dp else 16.dp
    val emblemFontSize = if (compact) 26.sp else 32.sp
    val wordmarkSize = if (compact) 30.sp else 36.sp
    val aiSize = if (compact) 24.sp else 28.sp
    val subtitleSize = if (compact) 13.sp else 15.sp

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(emblemSize)
                .background(
                    color = SplashStudioColors.AccentLime,
                    shape = RoundedCornerShape(emblemCorner)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "P",
                color = SplashStudioColors.TopBackground,
                fontFamily = ParkWiseFontFamily,
                fontSize = emblemFontSize,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "ParkWise",
                color = SplashStudioColors.PrimaryText,
                fontFamily = ParkWiseFontFamily,
                fontSize = wordmarkSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.sp,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = " AI",
                color = SplashStudioColors.AccentLime,
                fontFamily = ParkWiseFontFamily,
                fontSize = aiSize,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        if (!tagline.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 6.dp))
            Text(
                text = tagline,
                color = SplashStudioColors.SecondaryText,
                fontFamily = ParkWiseFontFamily,
                fontSize = subtitleSize,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
