package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.utils.ParkWiseFormatters
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

/**
 * Screen 26: Payment Methods — UPI, Card, Pay at Parking, clearly labelled Demo Checkout,
 * processing state, and zero real card storage.
 */
@Composable
fun PaymentMethodsScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    onPaymentSuccess: () -> Unit,
    onPaymentFailed: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()

    val loc = parkingState.selectedLocation
    val slot = parkingState.selectedSlot
    val vehicle = vehicleState.selectedVehicle ?: vehicleState.vehicles.firstOrNull()
    val draft = bookingState.draft
    val totalAmount = ((slot?.hourlyRate ?: loc?.hourlyRate ?: 40.0) * draft.durationHours) + 5.0

    val methods = listOf(
        Triple("UPI (Demo Checkout)", "GPay, PhonePe, Paytm — Instant Simulated", Icons.Rounded.QrCodeScanner),
        Triple("Card (Demo Checkout)", "Debit / Credit — Academic Demo Only (No Card Stored)", Icons.Rounded.CreditCard),
        Triple("Pay at Parking Gate", "Pay directly at entry kiosk on arrival", Icons.Rounded.Storefront)
    )
    var selectedMethod by remember { mutableStateOf(methods.first().first) }
    var simulateDecline by remember { mutableStateOf(false) }
    var showLeaveCheckoutDialog by remember { mutableStateOf(false) }
    val navigateHome = LocalNavigateHome.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Payment Method",
            subtitle = "Confirm checkout for Slot ${slot?.slotCode ?: "--"}",
            onBackClick = onBack,
            onHomeClick = navigateHome?.let {
                { showLeaveCheckoutDialog = true }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Honest Academic Demo Checkout Notice
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.primaryBlue.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, colors.primaryBlue.copy(alpha = 0.4f))
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = colors.accentLimeOnSurface)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Academic Demo Checkout: No real financial charges are processed and no card details are stored.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        methods.forEach { (title, subtitle, icon) ->
            PaymentOptionCard(
                title = title,
                subtitle = subtitle,
                icon = icon,
                selected = selectedMethod == title,
                onClick = { selectedMethod = title }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Demo testing toggle for Failure state demonstration
        ParkWiseCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Simulate Payment Failure", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Text("Toggle ON to preview the Payment Failed recovery screen", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                SquashToggleSwitch(checked = simulateDecline, onCheckedChange = { simulateDecline = it })
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        PriceCard(
            title = "Amount Payable",
            amountInr = totalAmount,
            subtitle = "${loc?.name ?: "Parking"}, ${draft.durationHours}h",
            highlight = true
        )

        Spacer(modifier = Modifier.height(18.dp))

        ParkWiseButton(
            text = if (bookingState.isProcessingPayment) "Processing Checkout..." else "Complete Checkout, ${ParkWiseFormatters.formatInr(totalAmount)}",
            isLoading = bookingState.isProcessingPayment,
            enabled = loc != null && slot != null && vehicle != null,
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.Lock,
            onClick = {
                if (loc != null && slot != null && vehicle != null) {
                    bookingViewModel.processCheckoutAndBook(
                        vehicleId = vehicle.id,
                        locationId = loc.id,
                        slotId = slot.id,
                        expectedAmount = totalAmount,
                        paymentMethod = selectedMethod,
                        simulateFailure = simulateDecline,
                        onPaymentSuccess = { onPaymentSuccess() },
                        onPaymentFailed = onPaymentFailed
                    )
                }
            }
        )
    }

    if (showLeaveCheckoutDialog) {
        ConfirmationDialog(
            title = "Leave Unfinished Checkout?",
            message = "Your current checkout has not been completed yet. No payment has been taken, and any existing reservations remain active.",
            confirmText = "Return Home",
            dismissText = "Stay on Checkout",
            onConfirm = {
                showLeaveCheckoutDialog = false
                navigateHome?.invoke()
            },
            onDismiss = { showLeaveCheckoutDialog = false }
        )
    }
}

@Composable
private fun PaymentOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ParkWiseDimens.CardShape,
        color = if (selected) colors.elevatedCard else colors.cardBackground,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, if (selected) colors.primaryBlue else colors.border),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) colors.accentLimeOnSurface else colors.secondaryText)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}
