package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.Constants
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

@Composable
fun ReviewBookingScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    onBookingConfirmed: () -> Unit,
    onChangeSlot: () -> Unit,
    onBack: () -> Unit
) {
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()

    val location = parkingState.selectedLocation
    val slot = parkingState.selectedSlot
    val vehicle = vehicleState.selectedVehicle ?: vehicleState.vehicles.firstOrNull()
    val draft = bookingState.draft
    var selectedPayment by remember { mutableStateOf(draft.paymentMethod) }

    val hourlyRate = slot?.hourlyRate ?: location?.hourlyRate ?: 40.0
    val subtotal = hourlyRate * draft.durationHours
    val serviceFee = 5.0
    val total = subtotal + serviceFee

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Review Booking",
            subtitle = "Confirm slot details & simulated academic payment",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryLine("Location", location?.name ?: "Parking Site")
                SummaryLine("Parking Slot", "${slot?.slotCode ?: "A01"} (${slot?.floorName ?: "Level 1"})")
                SummaryLine("Vehicle", "${vehicle?.vehicleName ?: "Vehicle"} • ${vehicle?.registrationNumber ?: "--"}")
                SummaryLine("Date", DateTimeUtils.formatIsoDate(draft.bookingDate))
                SummaryLine(
                    "Time",
                    "${DateTimeUtils.formatTime24To12(draft.startTime)} - ${DateTimeUtils.formatTime24To12(draft.endTime)}"
                )
                SummaryLine("Duration", "${draft.durationHours} hour(s)")
                HorizontalDivider(color = SubtleBorder)
                SummaryLine("Parking Charges", "₹${subtotal.toInt()}")
                SummaryLine("Platform Fee", "₹${serviceFee.toInt()}")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Payable", fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    Text(
                        "₹${total.toInt()}",
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Payment Method (Academic Demo)",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryNavy,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Constants.PAYMENT_METHODS.forEach { method ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPayment == method,
                            onClick = {
                                selectedPayment = method
                                bookingViewModel.updateDraft(paymentMethod = method)
                            }
                        )
                        Text(method, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (bookingState.error != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorMessage(message = bookingState.error!!)
        }

        Spacer(modifier = Modifier.height(18.dp))

        PrimaryButton(
            text = "Confirm booking • ₹${total.toInt()}",
            isLoading = bookingState.isLoading,
            enabled = location != null && slot != null && vehicle != null,
            onClick = {
                if (location != null && slot != null && vehicle != null) {
                    bookingViewModel.createBooking(
                        vehicleId = vehicle.id,
                        locationId = location.id,
                        slotId = slot.id,
                        onConfirmed = { onBookingConfirmed() }
                    )
                }
            }
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Change parking slot", onClick = onChangeSlot)
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
