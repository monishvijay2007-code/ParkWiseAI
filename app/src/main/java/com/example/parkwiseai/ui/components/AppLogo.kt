package com.example.parkwiseai.ui.components

import androidx.compose.foundation.background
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
import com.example.parkwiseai.ui.theme.DriverBadgeBg
import com.example.parkwiseai.ui.theme.LimeGreen
import com.example.parkwiseai.ui.theme.PrimaryNavy

@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    darkSurface: Boolean = true,
    badgeText: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    color = if (darkSurface) LimeGreen else PrimaryNavy,
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "P",
                color = if (darkSurface) PrimaryNavy else LimeGreen,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = "ParkWise",
            color = if (darkSurface) Color.White else PrimaryNavy,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = " AI",
            color = if (darkSurface) LimeGreen else com.example.parkwiseai.ui.theme.PrimaryBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = badgeText.uppercase(),
                modifier = Modifier
                    .background(
                        color = if (darkSurface) DriverBadgeBg else com.example.parkwiseai.ui.theme.LightPurple,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 20.dp, vertical = 7.dp),
                color = if (darkSurface) Color.White else PrimaryNavy,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
