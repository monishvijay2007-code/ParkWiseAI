package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel

/**
 * Screen 29: Booking Confirmed — Animated confirmation, ref, bay/vehicle/time summary,
 * Get Digital Permit, Start Navigation, and View Bookings CTAs.
 */
@Composable
fun BookingConfirmedScreen(
    bookingViewModel: BookingViewModel,
    onGetDigitalPermit: () -> Unit,
    onStartNavigation: () -> Unit = {},
    onViewBookings: () -> Unit,
    onFindAnotherParking: () -> Unit = {},
    onReturnHome: () -> Unit = {},
    onBookingCancelled: () -> Unit = {}
) {
    val colors = ParkWiseTheme.colors
    val state by bookingViewModel.uiState.collectAsState()
    val booking = state.latestConfirmedBooking ?: state.bookings.firstOrNull()
    var showCancelSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val navigateHome = LocalNavigateHome.current
        if (navigateHome != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                QuickHomeButton(onClick = {
                    showCancelSheet = false
                    navigateHome()
                })
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        AnimatedSuccessBadge(color = colors.accentLimeOnSurface)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Booking Confirmed!", style = MaterialTheme.typography.headlineLarge, color = colors.primaryText)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Reference ${booking?.bookingReference ?: "--"} is locked in with a 15-minute arrival grace period.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText
        )

        Spacer(modifier = Modifier.height(20.dp))

        ParkWiseCard(elevated = true) {
            ConfirmedRow("Parking Hub", booking?.locationName ?: "--")
            ConfirmedRow("Assigned Bay", "${booking?.slotCode ?: "--"} (${booking?.floorName ?: "--"})")
            ConfirmedRow("Vehicle", "${booking?.vehicleName ?: ""}, ${booking?.vehicleRegistration ?: "--"}")
            ConfirmedRow("Date & Time", "${booking?.bookingDate ?: "--"}, ${booking?.startTime ?: "--"}–${booking?.endTime ?: "--"}")
            ConfirmedRow("Amount", "₹${(booking?.totalAmount ?: 0.0).toInt()} (${booking?.paymentMethod ?: "Demo"})")
        }

        Spacer(modifier = Modifier.height(22.dp))

        ParkWiseButton(
            text = "Get Digital QR Permit",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.QrCode2,
            onClick = onGetDigitalPermit
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(
            text = "Start Navigation to Entrance",
            leadingIcon = Icons.Rounded.Directions,
            onClick = onStartNavigation
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "View My Bookings", onClick = onViewBookings)

        if (booking?.isCancellable == true) {
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = {
                    bookingViewModel.selectBookingForCancel(booking)
                    showCancelSheet = true
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Need to cancel this reservation?", color = colors.error, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showCancelSheet && booking != null) {
        val isCancellingThis = state.cancellingBookingId == booking.id
        val cancelledResult = state.lastCancelledBooking?.takeIf { it.id == booking.id }
        CancellationBottomSheet(
            booking = booking,
            isCancelling = isCancellingThis,
            cancelledBooking = cancelledResult,
            errorMessage = state.cancelError,
            onClearError = { bookingViewModel.clearMessages() },
            onDismiss = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                if (cancelledResult != null) onViewBookings()
            },
            onConfirmCancel = { reason ->
                bookingViewModel.cancelBooking(booking.id, reason) {
                    onBookingCancelled()
                }
            },
            onFindAnotherParking = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                onFindAnotherParking()
            },
            onViewBookingHistory = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                onViewBookings()
            },
            onReturnHome = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                onReturnHome()
            }
        )
    }
}

@Composable
private fun ConfirmedRow(label: String, value: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
}
