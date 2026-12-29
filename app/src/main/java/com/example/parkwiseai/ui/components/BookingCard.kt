package com.example.parkwiseai.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.Booking
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.DateTimeUtils

@Composable
fun BookingCard(
    booking: Booking,
    onViewSession: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.locationName,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ref: ${booking.bookingReference} • Slot ${booking.slotCode}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
                StatusBadge(status = booking.status)
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = SubtleBorder)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${DateTimeUtils.formatIsoDate(booking.bookingDate)} • ${DateTimeUtils.formatTime24To12(booking.startTime)} - ${DateTimeUtils.formatTime24To12(booking.endTime)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryNavy
                )
                Text(
                    text = "₹${booking.totalAmount.toInt()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Vehicle: ${booking.vehicleRegistration}",
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryText
            )
            if (onViewSession != null || onCancel != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onViewSession != null && booking.status in listOf("ACTIVE", "UPCOMING")) {
                        Button(
                            onClick = onViewSession,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                        ) {
                            Text("View Session", color = PureWhite)
                        }
                    }
                    if (onCancel != null && booking.status == "UPCOMING") {
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", color = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}
