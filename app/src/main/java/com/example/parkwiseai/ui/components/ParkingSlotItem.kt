package com.example.parkwiseai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.ParkingSlot
import com.example.parkwiseai.ui.theme.*

@Composable
fun ParkingSlotItem(
    slot: ParkingSlot,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = slot.displayStatus
    val bgColor = when {
        isSelected -> LimeGreen
        status == "OCCUPIED" -> SlotOccupiedGray
        status == "RESERVED" -> SlotReservedOrange.copy(alpha = 0.28f)
        status == "PRIORITY" -> SlotPriorityPurple.copy(alpha = 0.22f)
        else -> PureWhite
    }
    val borderColor = when {
        isSelected -> PrimaryNavy
        status == "OCCUPIED" -> SlotOccupiedGray
        status == "RESERVED" -> SlotReservedOrange
        status == "PRIORITY" -> SlotPriorityPurple
        else -> SubtleBorder
    }
    val textColor = when {
        isSelected -> PrimaryNavy
        status == "OCCUPIED" -> SecondaryText
        status == "RESERVED" -> WarningText
        status == "PRIORITY" -> SlotPriorityPurple
        else -> PrimaryNavy
    }
    val labelText = when {
        isSelected -> "Selected"
        status == "OCCUPIED" -> "Occupied"
        status == "RESERVED" -> "Reserved"
        status == "PRIORITY" -> "Priority"
        else -> "Open"
    }

    Card(
        modifier = modifier
            .height(74.dp)
            .clickable(enabled = slot.isSelectable, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = slot.slotCode,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = labelText,
                fontSize = 10.sp,
                color = textColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
