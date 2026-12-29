package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.PrimaryButton
import com.example.parkwiseai.ui.components.SecondaryButton
import com.example.parkwiseai.ui.components.StatusBadge
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.BookingViewModel

@Composable
fun BookingConfirmedScreen(
    bookingViewModel: BookingViewModel,
    onGetDigitalPermit: () -> Unit,
    onViewBookings: () -> Unit
) {
    val state by bookingViewModel.uiState.collectAsState()
    val booking = state.latestConfirmedBooking

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryNavy)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(84.dp)
                .background(LimeGreen.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Confirmed",
                tint = LimeGreen,
                modifier = Modifier.size(54.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Booking Confirmed!",
            style = MaterialTheme.typography.headlineLarge,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your parking slot is reserved with a 15-minute arrival grace period.",
            style = MaterialTheme.typography.bodyMedium,
            color = SubtitleLight
        )

        Spacer(modifier = Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = booking?.bookingReference ?: "PW-CONFIRMED",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryNavy,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(status = booking?.status ?: "CONFIRMED")
                }
                HorizontalDivider(color = SubtleBorder)
                ConfirmRow("Location", booking?.locationName ?: "--")
                ConfirmRow("Parking Slot", "${booking?.slotCode ?: "--"} (${booking?.floorName ?: "Level 1"})")
                ConfirmRow("Vehicle", booking?.vehicleRegistration ?: "--")
                ConfirmRow("Date & Time", "${booking?.bookingDate ?: "--"} • ${booking?.startTime ?: "--"} - ${booking?.endTime ?: "--"}")
                ConfirmRow("Total Paid", "₹${booking?.totalAmount?.toInt() ?: 0}")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = "Get digital permit",
            useLimeStyle = true,
            onClick = onGetDigitalPermit
        )
        Spacer(modifier = Modifier.height(12.dp))
        SecondaryButton(
            text = "View bookings",
            onClick = onViewBookings
        )
    }
}

@Composable
private fun ConfirmRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
