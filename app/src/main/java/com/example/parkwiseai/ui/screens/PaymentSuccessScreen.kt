package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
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

/**
 * Screen 27: Payment Success — Animated checkmark, INR paid, txn ref, receipt dialog & continue to booking confirmed.
 */
@Composable
fun PaymentSuccessScreen(
    bookingViewModel: BookingViewModel,
    onContinueToConfirmed: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by bookingViewModel.uiState.collectAsState()
    val outcome = state.lastPaymentOutcome
    val booking = outcome?.booking ?: state.latestConfirmedBooking
    var showReceipt by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        AnimatedSuccessBadge(color = colors.success)
        Spacer(modifier = Modifier.height(18.dp))
        StatusChip(label = "DEMO PAYMENT CONFIRMED", color = colors.success)
        Spacer(modifier = Modifier.height(10.dp))
        Text("₹${(outcome?.amount ?: booking?.totalAmount ?: 0.0).toInt()}", style = MaterialTheme.typography.displaySmall, color = colors.primaryText)
        Spacer(modifier = Modifier.height(6.dp))
        Text("Paid via ${outcome?.method ?: booking?.paymentMethod ?: "UPI (Demo)"}", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)

        Spacer(modifier = Modifier.height(22.dp))

        ParkWiseCard {
            ReceiptRow("Transaction Ref", outcome?.transactionRef ?: "TXN-DEMO-2026")
            ReceiptRow("Booking Ref", booking?.bookingReference ?: "--")
            ReceiptRow("Parking Site", booking?.locationName ?: "--")
            ReceiptRow("Bay & Floor", "${booking?.slotCode ?: "--"} (${booking?.floorName ?: "--"})")
            ReceiptRow("Vehicle", booking?.vehicleRegistration ?: "--")
            ReceiptRow("Schedule", "${booking?.bookingDate ?: "--"}, ${booking?.startTime ?: "--"}–${booking?.endTime ?: "--"}")
        }

        Spacer(modifier = Modifier.height(18.dp))

        SecondaryButton(
            text = "View Digital Receipt",
            leadingIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
            onClick = { showReceipt = true }
        )
        Spacer(modifier = Modifier.height(12.dp))
        ParkWiseButton(
            text = "Continue to Booking Confirmation",
            useLimeAccent = true,
            onClick = onContinueToConfirmed
        )
    }

    if (showReceipt) {
        AlertDialog(
            onDismissRequest = { showReceipt = false },
            containerColor = colors.cardBackground,
            shape = ParkWiseDimens.CardShape,
            title = { Text("ParkWise Digital Receipt", color = colors.primaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Transaction: ${outcome?.transactionRef ?: "TXN-DEMO"}", color = colors.secondaryText)
                    Text("Reference: ${booking?.bookingReference ?: "--"}", color = colors.secondaryText)
                    Text("Location: ${booking?.locationName ?: "--"}", color = colors.secondaryText)
                    Text("Amount: ₹${(outcome?.amount ?: booking?.totalAmount ?: 0.0).toInt()} (Simulated Demo)", color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                TextButton(onClick = { showReceipt = false }) {
                    Text("Close", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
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
