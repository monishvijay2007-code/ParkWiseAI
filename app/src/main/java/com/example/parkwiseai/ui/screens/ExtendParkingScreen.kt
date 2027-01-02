package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Screen 39: Extend Parking — Current expiry, +30m/+1h/+2h/+3h options, extra INR cost,
 * new expiry preview, availability validation & confirmation.
 */
@Composable
fun ExtendParkingScreen(
    bookingViewModel: BookingViewModel,
    onExtended: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by bookingViewModel.uiState.collectAsState()
    val booking = state.activeSessionBooking ?: state.bookings.firstOrNull { it.status in listOf("ACTIVE", "UPCOMING") }

    val options = listOf(
        30 to "+30 mins",
        60 to "+1 hour",
        120 to "+2 hours",
        180 to "+3 hours"
    )
    var selectedMinutes by remember { mutableIntStateOf(60) }

    val hourlyEstimate = if ((booking?.durationHours ?: 1) > 0) {
        ((booking?.totalAmount ?: 45.0) - 5.0).coerceAtLeast(20.0) / (booking?.durationHours ?: 1)
    } else 40.0
    val extraCharge = (hourlyEstimate * (selectedMinutes / 60.0)).coerceAtLeast(15.0)

    val newEndTime = remember(booking?.endTime, selectedMinutes) {
        try {
            val base = LocalTime.parse(booking?.endTime ?: "18:00")
            base.plusMinutes(selectedMinutes.toLong()).format(DateTimeFormatter.ofPattern("HH:mm"))
        } catch (_: Exception) {
            "Extended +${selectedMinutes}m"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Extend Parking",
            subtitle = "Add extra time to your active parking session.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (booking == null) {
            EmptyState(title = "No Active Session", description = "Open an active session to extend parking.", actionLabel = "Back", onAction = onBack)
        } else {
            ParkWiseCard {
                Text(booking.locationName, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                Text("Bay ${booking.slotCode} (${booking.floorName}), ${booking.vehicleRegistration}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Current Exit Time", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        Text(booking.endTime, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("New Exit Time", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        Text(newEndTime, style = MaterialTheme.typography.titleLarge, color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text("Select Additional Duration", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))

            options.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { (mins, label) ->
                        val active = mins == selectedMinutes
                        val cost = (hourlyEstimate * (mins / 60.0)).coerceAtLeast(15.0)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) colors.primaryBlue.copy(alpha = 0.18f) else colors.cardBackground,
                            border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) colors.primaryBlue else colors.border),
                            onClick = { selectedMinutes = mins }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("+₹${cost.toInt()}", style = MaterialTheme.typography.bodyMedium, color = colors.accentLimeOnSurface)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            StatusChip(label = "Bay ${booking.slotCode} confirmed open for next window", color = colors.success)

            Spacer(modifier = Modifier.height(14.dp))

            PriceCard(
                title = "Extension Charges",
                amountInr = extraCharge,
                subtitle = "Demo UPI Checkout — Updated expiry: $newEndTime",
                highlight = true
            )

            if (state.error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(18.dp))

            ParkWiseButton(
                text = "Confirm Extension (+₹${extraCharge.toInt()})",
                isLoading = state.isLoading,
                useLimeAccent = true,
                leadingIcon = Icons.Rounded.MoreTime,
                onClick = {
                    bookingViewModel.extendParkingSession(
                        bookingId = booking.id,
                        additionalMinutes = selectedMinutes,
                        onSuccess = { onExtended() }
                    )
                }
            )
        }
    }
}
