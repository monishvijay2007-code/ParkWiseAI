package com.example.parkwiseai.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.model.Booking
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import kotlin.math.roundToInt

/**
 * Standard cancellation reasons shared across the Cancellation Bottom Sheet and Cancel Booking screen.
 */
object CancellationReasons {
    val options: List<String> = listOf(
        "Change of plans",
        "Found another parking space",
        "Incorrect booking",
        "Vehicle unavailable",
        "Emergency",
        "Other"
    )
}

/**
 * Feature 10 & 12: Spring-animated Cancellation Bottom Sheet.
 * Shows verified booking metadata, policy-backed cancellation fee & refund estimate,
 * required reason picker, safe default "Keep Booking" button, HoldToCancelButton,
 * and post-cancellation success view with Find Another Parking / View Booking History / Return Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CancellationBottomSheet(
    booking: Booking,
    isCancelling: Boolean,
    cancelledBooking: Booking?,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmCancel: (reason: String) -> Unit,
    onFindAnotherParking: () -> Unit,
    onViewBookingHistory: () -> Unit,
    onReturnHome: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedReason by remember(booking.id) { mutableStateOf(CancellationReasons.options.first()) }
    var customReasonNote by remember(booking.id) { mutableStateOf("") }

    val isCancelled = cancelledBooking != null && cancelledBooking.id == booking.id
    val displayBooking = if (isCancelled) cancelledBooking!! else booking

    ModalBottomSheet(
        onDismissRequest = {
            if (!isCancelling) onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.border)
        },
        modifier = Modifier.testTag("cancellation_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            AnimatedContent(
                targetState = isCancelled,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280)))
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "CancelSheetContentState"
            ) { done ->
                if (done) {
                    BookingCancelledConfirmationContent(
                        booking = displayBooking,
                        onFindAnotherParking = onFindAnotherParking,
                        onViewBookingHistory = onViewBookingHistory,
                        onReturnHome = onReturnHome
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cancel Reservation",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Review charges and hold below to confirm",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                            StatusBadge(status = booking.status)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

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

                        // Safe default primary action: Keep Booking
                        ParkWiseButton(
                            text = "Keep Booking",
                            useLimeAccent = false,
                            enabled = !isCancelling,
                            onClick = onDismiss,
                            modifier = Modifier.testTag("keep_booking_button")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Final destructive action: 2-second Hold-to-Cancel button
                        HoldToCancelButton(
                            onCancelConfirmed = {
                                val finalReason = if (selectedReason == "Other" && customReasonNote.isNotBlank()) {
                                    "Other: ${customReasonNote.trim()}"
                                } else {
                                    selectedReason
                                }
                                onConfirmCancel(finalReason)
                            },
                            enabled = booking.isCancellable && !isCancelling,
                            isLoading = isCancelling,
                            isCancelled = false,
                            errorMessage = errorMessage,
                            onRetryReset = onClearError,
                            accessibleDialogTitle = "Cancel ${booking.bookingReference}?",
                            accessibleDialogMessage = "Cancel reservation at ${booking.locationName} (Slot ${booking.slotCode})? Estimated refund: ₹${booking.policyEstimatedRefund().roundToInt()}."
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CancellationBookingSummaryCard(
    booking: Booking,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val fee = booking.policyCancellationFee()
    val refund = booking.policyEstimatedRefund()
    val isDemo = DemoParkingDataSource.isEnabled || booking.bookingReference.contains("DEMO", ignoreCase = true)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ParkWiseDimens.CardShape,
        color = colors.secondaryBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.locationName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (isDemo) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.warning.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.warning,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            SummaryMetaRow("Booking Reference", booking.bookingReference)
            SummaryMetaRow("Vehicle", "${booking.vehicleRegistration}${if (booking.vehicleName.isNotBlank()) ", ${booking.vehicleName}" else ""}")
            SummaryMetaRow("Parking Slot", "Slot ${booking.slotCode} (${booking.floorName})")
            SummaryMetaRow("Booking Date", booking.bookingDate)
            SummaryMetaRow("Arrival & Departure", "${booking.startTime} – ${booking.endTime} (${booking.durationHours}h)")

            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 4.dp))

            SummaryMetaRow("Amount Paid", "₹${booking.totalAmount.roundToInt()}")
            SummaryMetaRow(
                label = "Cancellation Charges",
                value = if (fee <= 0.0) "₹0 (Free cancellation)" else "₹${fee.roundToInt()}",
                valueColor = if (fee <= 0.0) colors.success else colors.warning
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isDemo) "Estimated Refund (Demo)" else "Estimated Refund",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "₹${refund.roundToInt()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.success,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CancellationReasonPicker(
    selectedReason: String,
    customNote: String,
    onReasonSelected: (String) -> Unit,
    onCustomNoteChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Reason for Cancellation",
            style = MaterialTheme.typography.titleMedium,
            color = colors.primaryText,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        CancellationReasons.options.forEach { reason ->
            val selected = reason == selectedReason
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (selected) colors.primaryBlue.copy(alpha = 0.14f) else colors.secondaryBackground,
                border = BorderStroke(1.dp, if (selected) colors.primaryBlue else colors.border),
                onClick = { onReasonSelected(reason) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onReasonSelected(reason) },
                        colors = RadioButtonDefaults.colors(selectedColor = colors.primaryBlue)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primaryText
                    )
                }
            }
        }
        if (selectedReason == "Other") {
            OutlinedTextField(
                value = customNote,
                onValueChange = onCustomNoteChanged,
                label = { Text("Optional note") },
                placeholder = { Text("Briefly share why you're cancelling") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun CancellationPolicyCard(
    booking: Booking,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val policyText = booking.cancellationPolicySummary?.takeIf { it.isNotBlank() }
        ?: "1. Upcoming bookings cancelled before gate entry receive a 100% refund (₹0 cancellation fee).\n" +
            "2. Active sessions cancelled early incur a 50% usage charge with a 50% pro-rata refund.\n" +
            "3. Completed or expired bookings are not eligible for cancellation.\n" +
            "4. Your reserved bay is released immediately and your linked QR entry permit is invalidated."

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Policy,
                    contentDescription = null,
                    tint = colors.primaryBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cancellation Policy",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = policyText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
        }
    }
}

/**
 * Feature 12: Post-cancellation confirmation & success actions card.
 */
@Composable
fun BookingCancelledConfirmationContent(
    booking: Booking,
    onFindAnotherParking: () -> Unit,
    onViewBookingHistory: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val isDemo = DemoParkingDataSource.isEnabled || booking.bookingReference.contains("DEMO", ignoreCase = true)
    val refund = booking.refundAmount.coerceAtLeast(0.0)
    val fee = booking.policyCancellationFee()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("booking_cancelled_confirmation"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        AnimatedSuccessBadge(color = colors.success)
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Booking Cancelled",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.primaryText,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Reservation ${booking.bookingReference} has been cancelled. Slot ${booking.slotCode} is released and its QR permit is now invalid.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ParkWiseDimens.CardShape,
            color = colors.secondaryBackground,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDemo) "Demo Refund Processed (Simulated)" else "Refund Status: Initiated",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.success,
                        fontWeight = FontWeight.Bold
                    )
                }
                SummaryMetaRow("Location", booking.locationName)
                SummaryMetaRow("Released Slot", "${booking.slotCode} (${booking.floorName})")
                SummaryMetaRow("Cancellation Fee", "₹${fee.roundToInt()}")
                SummaryMetaRow("Refund Amount", "₹${refund.roundToInt()}", valueColor = colors.success)
                if (!booking.cancellationReason.isNullOrBlank()) {
                    SummaryMetaRow("Reason", booking.cancellationReason)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        ParkWiseButton(
            text = "Find Another Parking",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.LocalParking,
            onClick = onFindAnotherParking
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(
            text = "View Booking History",
            leadingIcon = Icons.Rounded.CalendarMonth,
            onClick = onViewBookingHistory
        )
        Spacer(modifier = Modifier.height(10.dp))
        TextButton(
            onClick = onReturnHome,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Return Home", color = colors.primaryBlue, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SummaryMetaRow(
    label: String,
    value: String,
    valueColor: Color = ParkWiseTheme.colors.primaryText
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}
