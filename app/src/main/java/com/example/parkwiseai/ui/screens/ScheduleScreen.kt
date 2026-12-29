package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel
import java.time.LocalDate

@Composable
fun ScheduleScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    onChooseSpace: () -> Unit,
    onAddVehicle: () -> Unit,
    onBack: () -> Unit
) {
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()

    val location = parkingState.selectedLocation
    var dateText by remember { mutableStateOf(bookingState.draft.bookingDate) }
    var startHour by remember { mutableIntStateOf(10) }
    var durationHours by remember { mutableIntStateOf(bookingState.draft.durationHours) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        vehicleViewModel.loadVehicles()
    }

    val endHour = (startHour + durationHours).coerceAtMost(23)
    val startTimeStr = String.format("%02d:00", startHour)
    val endTimeStr = String.format("%02d:00", endHour)
    val hourlyRate = if (vehicleState.selectedVehicle?.vehicleType?.contains("Two", true) == true) {
        location?.twoWheelerRate ?: 15.0
    } else {
        location?.hourlyRate ?: 40.0
    }
    val estimatedCost = hourlyRate * durationHours

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Plan Your Visit",
            subtitle = location?.name ?: "Choose date, arrival time & vehicle",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                CustomTextField(
                    value = dateText,
                    onValueChange = { dateText = it; validationError = null },
                    label = "Booking Date (YYYY-MM-DD)",
                    placeholder = DateTimeUtils.todayIso()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Arrival Time: ${DateTimeUtils.formatTime24To12(startTimeStr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryNavy
                )
                Slider(
                    value = startHour.toFloat(),
                    onValueChange = { startHour = it.toInt(); validationError = null },
                    valueRange = 6f..21f,
                    steps = 14
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Duration: $durationHours hour(s) • Departure: ${DateTimeUtils.formatTime24To12(endTimeStr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryNavy
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3, 4, 6).forEach { hrs ->
                        FilterChip(
                            selected = durationHours == hrs,
                            onClick = { durationHours = hrs; validationError = null },
                            label = { Text("${hrs}h") }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Select Registered Vehicle",
            style = MaterialTheme.typography.titleMedium,
            color = PrimaryNavy,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (vehicleState.vehicles.isEmpty()) {
            EmptyStateCard(
                title = "No vehicle registered",
                description = "Add a vehicle before booking a parking slot.",
                actionLabel = "Add vehicle",
                onAction = onAddVehicle
            )
        } else {
            vehicleState.vehicles.forEach { vehicle ->
                VehicleCard(
                    vehicle = vehicle,
                    isSelected = vehicleState.selectedVehicle?.id == vehicle.id,
                    onSelect = { vehicleViewModel.selectVehicle(vehicle) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryNavy)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Estimated Parking Cost", color = SubtitleLight, style = MaterialTheme.typography.labelMedium)
                    Text("Includes 15-min arrival grace period", color = LimeGreen, style = MaterialTheme.typography.labelSmall)
                }
                Text(
                    text = "₹${estimatedCost.toInt()}",
                    color = LimeGreen,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (validationError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorMessage(message = validationError!!)
        }

        Spacer(modifier = Modifier.height(16.dp))

        PrimaryButton(
            text = "Choose a space",
            enabled = vehicleState.vehicles.isNotEmpty(),
            onClick = {
                val parsedDate = try {
                    LocalDate.parse(dateText.trim())
                } catch (_: Exception) {
                    null
                }
                if (parsedDate == null || parsedDate.isBefore(LocalDate.now())) {
                    validationError = "Please select today or a future date (YYYY-MM-DD)."
                    return@PrimaryButton
                }
                if (endHour <= startHour) {
                    validationError = "Departure time must be after arrival time."
                    return@PrimaryButton
                }
                bookingViewModel.updateDraft(
                    bookingDate = dateText.trim(),
                    startTime = startTimeStr,
                    endTime = endTimeStr,
                    durationHours = durationHours
                )
                onChooseSpace()
            }
        )
    }
}
