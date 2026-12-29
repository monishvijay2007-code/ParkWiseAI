package com.example.parkwiseai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.theme.*

@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val upper = status.uppercase()
    val (bg, fg) = when {
        upper in listOf("ACTIVE", "CONFIRMED", "VERIFIED", "AVAILABLE", "ON_DUTY", "APPROVED", "COMPLETED") ->
            Color(0xFFDCFCE7) to SuccessGreen
        upper in listOf("PENDING", "UPCOMING", "WAITING", "OFFERED", "RESERVED", "MEDIUM") ->
            WarningBackground to WarningText
        upper in listOf("EXPIRED", "CANCELLED", "REJECTED", "HIGH", "MISMATCH", "ALERT", "OCCUPIED") ->
            Color(0xFFFEE2E2) to ErrorRed
        upper in listOf("PRIORITY", "AI ESTIMATE") ->
            LightPurple to PrimaryBlue
        else ->
            SurfaceMuted to SecondaryText
    }
    Text(
        text = status.replace("_", " "),
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )
}
