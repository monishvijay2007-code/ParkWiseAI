package com.example.parkwiseai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Principle 10 & 13: Accessible Status Badge (>= 12sp SemiBold + semantic icon alongside colour
 * so status is never communicated by colour alone).
 */
@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val normalized = status.uppercase()
    val (tint: Color, icon: ImageVector?) = when {
        normalized in listOf("ACTIVE", "AVAILABLE", "VERIFIED", "APPROVED", "CONFIRMED", "ON_DUTY", "OPEN", "SUCCESS") ->
            colors.success to Icons.Rounded.CheckCircleOutline
        normalized in listOf("PENDING", "UPCOMING", "RESERVED", "OFFERED", "MEDIUM", "WAITING") ->
            colors.warning to Icons.Rounded.Schedule
        normalized in listOf("EXPIRED", "CANCELLED", "OCCUPIED", "REJECTED", "HIGH", "INVALID", "FAILED") ->
            colors.error to Icons.Rounded.ErrorOutline
        normalized == "EV" ->
            colors.secondaryText to null
        normalized == "PRIORITY" ->
            colors.primaryBlue to null
        normalized in listOf("FORECAST", "ESTIMATE", "AI ESTIMATE") ->
            colors.primaryBlue to null
        normalized == "DEMO" ->
            colors.secondaryText to null
        else ->
            colors.secondaryText to null
    }

    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = if (normalized == "AI ESTIMATE") "FORECAST" else normalized.replace("_", " "),
                color = tint,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
