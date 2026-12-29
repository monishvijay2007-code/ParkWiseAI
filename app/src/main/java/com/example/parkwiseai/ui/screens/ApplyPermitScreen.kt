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
import com.example.parkwiseai.utils.Constants
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.PermitViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

@Composable
fun ApplyPermitScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    permitViewModel: PermitViewModel,
    onPermitIssued: () -> Unit,
    onBack: () -> Unit
) {
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()
    val permitState by permitViewModel.uiState.collectAsState()

    var selectedLocationId by remember {
        mutableIntStateOf(
            bookingState.latestConfirmedBooking?.locationId
                ?: parkingState.selectedLocation?.id
                ?: parkingState.locations.firstOrNull()?.id
                ?: 1
        )
    }
    var selectedVehicleId by remember {
        mutableIntStateOf(
            vehicleState.selectedVehicle?.id ?: vehicleState.vehicles.firstOrNull()?.id ?: 0
        )
    }
    var permitType by remember { mutableStateOf("Single Visit") }
    var bookingRef by remember { mutableStateOf(bookingState.latestConfirmedBooking?.bookingReference ?: "") }

    val validityDays = when (permitType) {
        "Single Visit" -> 1
        "Daily" -> 1
        "Monthly" -> 30
        else -> 1
    }

    LaunchedEffect(Unit) {
        if (parkingState.locations.isEmpty()) parkingViewModel.loadLocations()
        if (vehicleState.vehicles.isEmpty()) vehicleViewModel.loadVehicles()
    }

    LaunchedEffect(vehicleState.vehicles) {
        if (selectedVehicleId == 0 && vehicleState.vehicles.isNotEmpty()) {
            selectedVehicleId = vehicleState.vehicles.first().id
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Apply for Permit",
            subtitle = "Single Visit & Daily permits auto-approve; Monthly permits follow org rules.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Parking Site", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                Spacer(modifier = Modifier.height(6.dp))
                parkingState.locations.take(5).forEach { loc ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RadioButton(
                            selected = selectedLocationId == loc.id,
                            onClick = { selectedLocationId = loc.id }
                        )
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(loc.name, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                            Text(loc.address, style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Permit Type", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Constants.PERMIT_TYPES.forEach { type ->
                        FilterChip(
                            selected = permitType == type,
                            onClick = { permitType = type },
                            label = { Text(type) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Registered Vehicle", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                Spacer(modifier = Modifier.height(6.dp))
                vehicleState.vehicles.forEach { v ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        RadioButton(
                            selected = selectedVehicleId == v.id,
                            onClick = { selectedVehicleId = v.id }
                        )
                        Text(
                            text = "${v.vehicleName} (${v.registrationNumber})",
                            modifier = Modifier.padding(top = 12.dp),
                            color = PrimaryNavy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                CustomTextField(
                    value = bookingRef,
                    onValueChange = { bookingRef = it },
                    label = "Booking Reference (optional)",
                    placeholder = "e.g. PW-2026-0001"
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Validity Period: $validityDays day(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.SemiBold
                )

                if (permitState.error != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ErrorMessage(message = permitState.error!!)
                }

                Spacer(modifier = Modifier.height(16.dp))

                PrimaryButton(
                    text = "Submit application",
                    isLoading = permitState.isLoading,
                    enabled = selectedVehicleId != 0,
                    onClick = {
                        permitViewModel.applyPermit(
                            locationId = selectedLocationId,
                            vehicleId = selectedVehicleId,
                            permitType = permitType,
                            validityDays = validityDays,
                            bookingReference = bookingRef,
                            onSuccess = { onPermitIssued() }
                        )
                    }
                )
            }
        }
    }
}
