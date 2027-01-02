package com.example.parkwiseai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.theme.ParkWiseTheme

@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    darkSurface: Boolean? = null,
    badgeText: String? = null
) {
    val colors = ParkWiseTheme.colors
    val useDark = darkSurface ?: colors.isDark
    val badgeBg = if (useDark) colors.accentLime else colors.primaryBlue
    val badgeLetter = if (useDark) Color(0xFF0B1120) else Color.White
    val primaryWordColor = if (useDark) Color.White else colors.primaryText
    val aiWordColor = if (useDark) colors.accentLime else colors.primaryBlue

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(color = badgeBg, shape = RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "P",
                color = badgeLetter,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "ParkWise",
            color = primaryWordColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.sp
        )
        Text(
            text = " AI",
            color = aiWordColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .background(
                        color = if (useDark) colors.elevatedCard else colors.secondaryBackground,
                        shape = RoundedCornerShape(50)
                    )
                    .border(
                        width = 1.dp,
                        color = if (useDark) colors.border else colors.border,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = badgeText.uppercase(),
                    color = if (useDark) colors.accentLime else colors.primaryBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
