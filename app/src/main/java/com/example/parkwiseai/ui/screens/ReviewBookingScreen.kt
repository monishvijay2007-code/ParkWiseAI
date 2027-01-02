package com.example.parkwiseai.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

/**
 * Screen 25: Booking Review — Location, slot, floor/gate, vehicle, times, fee breakdown & proceed to payment.
 */
@Composable
fun ReviewBookingScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    onProceedToPayment: () -> Unit,
    onChangeSlot: () -> Unit,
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

    val baseFee = (slot?.hourlyRate ?: loc?.hourlyRate ?: 40.0) * draft.durationHours
    val convenienceFee = 5.0
    val totalAmount = baseFee + convenienceFee
    var showLeaveReviewDialog by remember { mutableStateOf(false) }
    var breakdownExpanded by remember { mutableStateOf(true) }
    val reducedMotion = rememberReducedMotion()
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
            title = "Review Booking",
            subtitle = "Verify slot, schedule and transparent INR charges.",
            onBackClick = onBack,
            onHomeClick = navigateHome?.let {
                { showLeaveReviewDialog = true }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseCard {
            Text(loc?.name ?: "Parking Hub", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            Text(loc?.address ?: "", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 12.dp))
            SummaryPair("Selected Bay", "${slot?.slotCode ?: "--"} (${slot?.floorName ?: "--"})")
            SummaryPair("Entry Gate", loc?.nearestEntrance ?: "Gate A")
            SummaryPair("Vehicle", "${vehicle?.vehicleName ?: "--"}, ${vehicle?.registrationNumber ?: "--"}")
            SummaryPair("Date", draft.bookingDate)
            SummaryPair("Time Window", "${draft.startTime} – ${draft.endTime} (${draft.durationHours} hrs)")
            SummaryPair("Grace Period", "15 mins arrival buffer")
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard(
            elevated = true,
            modifier = Modifier.animateContentSize(ParkWiseMotion.cardSelectTween(reducedMotion))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { breakdownExpanded = !breakdownExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fare Breakdown (INR)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Icon(
                    imageVector = if (breakdownExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (breakdownExpanded) "Collapse fare breakdown" else "Expand fare breakdown",
                    tint = colors.mutedText
                )
            }
            if (breakdownExpanded) {
                Spacer(modifier = Modifier.height(10.dp))
                SummaryPair("Parking Charges (${draft.durationHours}h × ₹${(slot?.hourlyRate ?: 40.0).toInt()})", "₹${baseFee.toInt()}")
                SummaryPair("Digital Gate & Platform Fee", "₹${convenienceFee.toInt()}")
            }
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total Payable", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                Text("₹${totalAmount.toInt()}", style = MaterialTheme.typography.headlineMedium, color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
            }
        }

        if (bookingState.error != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorMessage(message = bookingState.error!!)
        }

        Spacer(modifier = Modifier.height(20.dp))

        ParkWiseButton(
            text = "Continue to Payment (₹${totalAmount.toInt()})",
            enabled = loc != null && slot != null && vehicle != null,
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.Payment,
            onClick = onProceedToPayment
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Change Parking Bay", onClick = onChangeSlot)
    }

    if (showLeaveReviewDialog) {
        ConfirmationDialog(
            title = "Leave Booking Review?",
            message = "This parking bay has not been reserved yet. Any existing confirmed bookings remain safe.",
            confirmText = "Return Home",
            dismissText = "Continue Booking",
            onConfirm = {
                showLeaveReviewDialog = false
                navigateHome?.invoke()
            },
            onDismiss = { showLeaveReviewDialog = false }
        )
    }
}

@Composable
private fun SummaryPair(label: String, value: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
}
