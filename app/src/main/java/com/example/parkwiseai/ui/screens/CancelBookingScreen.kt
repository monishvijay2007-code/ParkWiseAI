package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel
import kotlin.math.roundToInt

/**
 * Screen 30: Cancel Booking — Summary, reason picker, real policy charges/refund,
 * safe "Keep Booking" default, Hold-to-Cancel button, and animated success confirmation.
 */
@Composable
fun CancelBookingScreen(
    bookingViewModel: BookingViewModel,
    onFindAnotherParking: () -> Unit,
    onViewBookingHistory: () -> Unit,
    onReturnHome: () -> Unit,
    onBookingCancelled: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by bookingViewModel.uiState.collectAsState()
    val booking = state.bookingToCancel ?: state.bookings.firstOrNull { it.isCancellable }

    var selectedReason by remember(booking?.id) { mutableStateOf(CancellationReasons.options.first()) }
    var customReasonNote by remember(booking?.id) { mutableStateOf("") }

    val cancelledResult = state.lastCancelledBooking?.takeIf { booking != null && it.id == booking.id }
    val isCancellingThis = booking != null && state.cancellingBookingId == booking.id

    DisposableEffect(Unit) {
        onDispose {
            bookingViewModel.clearCancellationState()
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
            title = "Cancel Booking",
            subtitle = booking?.bookingReference ?: "Reservation cancellation",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (cancelledResult != null) {
            ParkWiseCard {
                BookingCancelledConfirmationContent(
                    booking = cancelledResult,
                    onFindAnotherParking = onFindAnotherParking,
                    onViewBookingHistory = onViewBookingHistory,
                    onReturnHome = onReturnHome
                )
            }
        } else if (booking == null) {
            EmptyState(
                title = "No Eligible Booking Selected",
                description = "Select an upcoming or active booking from My Bookings to cancel.",
                actionLabel = "Go Back",
                onAction = onBack
            )
        } else if (!booking.isCancellable) {
            ParkWiseCard {
                Text(
                    text = "Cancellation Unavailable",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Booking ${booking.bookingReference} has status ${booking.status} and is no longer eligible for cancellation under the parking policy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText
                )
                Spacer(modifier = Modifier.height(14.dp))
                ParkWiseButton(text = "View Booking History", onClick = onViewBookingHistory)
            }
        } else {
            CancellationBookingSummaryCard(booking = booking)

            Spacer(modifier = Modifier.height(14.dp))

            CancellationReasonPicker(
                selectedReason = selectedReason,
                customNote = customReasonNote,
                onReasonSelected = { selectedReason = it },
                onCustomNoteChanged = { customReasonNote = it }
            )

            Spacer(modifier = Modifier.height(14.dp))

            CancellationPolicyCard(booking = booking)

            Spacer(modifier = Modifier.height(18.dp))

            // Safe default action: Keep Booking
            ParkWiseButton(
                text = "Keep Booking",
                enabled = !isCancellingThis,
                onClick = onBack
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Final destructive action: Hold-to-Cancel button
            HoldToCancelButton(
                onCancelConfirmed = {
                    val finalReason = if (selectedReason == "Other" && customReasonNote.isNotBlank()) {
                        "Other: ${customReasonNote.trim()}"
                    } else {
                        selectedReason
                    }
                    bookingViewModel.cancelBooking(booking.id, finalReason) {
                        onBookingCancelled()
                    }
                },
                enabled = booking.isCancellable && !isCancellingThis,
                isLoading = isCancellingThis,
                isCancelled = false,
                errorMessage = state.cancelError,
                onRetryReset = { bookingViewModel.clearMessages() },
                accessibleDialogTitle = "Cancel ${booking.bookingReference}?",
                accessibleDialogMessage = "Cancel reservation at ${booking.locationName} (Slot ${booking.slotCode})? Estimated refund: ₹${booking.policyEstimatedRefund().roundToInt()}."
            )
        }
    }
}
