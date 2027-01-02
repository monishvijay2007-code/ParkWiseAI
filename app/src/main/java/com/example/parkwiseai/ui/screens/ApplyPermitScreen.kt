package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.PermitViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

/**
 * Screen 31: Apply for Permit — Parking site, Visitor / Daily / Monthly type, vehicle, validity & progress indicator.
 */
@Composable
fun ApplyPermitScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    permitViewModel: PermitViewModel,
    onPermitIssued: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()
    val permitState by permitViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        if (parkingState.locations.isEmpty()) parkingViewModel.loadLocations()
        if (vehicleState.vehicles.isEmpty()) vehicleViewModel.loadVehicles()
    }

    var selectedLocationId by remember(parkingState.selectedLocation, parkingState.locations) {
        mutableIntStateOf(parkingState.selectedLocation?.id ?: parkingState.locations.firstOrNull()?.id ?: 1)
    }
    var selectedVehicleId by remember(vehicleState.selectedVehicle, vehicleState.vehicles) {
        mutableIntStateOf(vehicleState.selectedVehicle?.id ?: vehicleState.vehicles.firstOrNull()?.id ?: 0)
    }
    var permitType by remember { mutableStateOf("Daily") }
    var bookingRef by remember(bookingState.latestConfirmedBooking) {
        mutableStateOf(bookingState.latestConfirmedBooking?.bookingReference ?: "")
    }

    val validityDays = when (permitType) {
        "Monthly" -> 30
        "Daily" -> 1
        else -> 1
    }

    val completionProgress = remember(selectedLocationId, selectedVehicleId, permitType) {
        var p = 0.34f
        if (selectedLocationId > 0) p += 0.33f
        if (selectedVehicleId > 0) p += 0.33f
        p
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
            title = "Apply for Permit",
            subtitle = "Generate a cryptographically signed digital entry pass.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Step Progress Indicator
        LinearProgressIndicator(
            progress = { completionProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = colors.accentLime,
            trackColor = colors.elevatedCard
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Permit Type
        ParkWiseCard {
            Text("Permit Category", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "Visitor" to "Single Entry",
                    "Daily" to "24 Hours",
                    "Monthly" to "30 Days"
                ).forEach { (type, dur) ->
                    val active = permitType == type
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colors.primaryBlue.copy(alpha = 0.18f) else colors.secondaryBackground,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) colors.primaryBlue else colors.border),
                        onClick = { permitType = type }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(type, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text(dur, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Parking Hub", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            parkingState.locations.take(5).forEachIndexed { idx, loc ->
                val selected = loc.id == selectedLocationId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(loc.name, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text(loc.nearestEntrance, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                    RadioButton(selected = selected, onClick = { selectedLocationId = loc.id })
                }
                if (idx < minOf(4, parkingState.locations.lastIndex)) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Registered Vehicle", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            vehicleState.vehicles.forEachIndexed { idx, veh ->
                val selected = veh.id == selectedVehicleId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(veh.registrationNumber, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text("${veh.vehicleName}, ${veh.vehicleType}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                    RadioButton(selected = selected, onClick = { selectedVehicleId = veh.id })
                }
                if (idx < vehicleState.vehicles.lastIndex) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ParkWiseTextField(
                value = bookingRef,
                onValueChange = { bookingRef = it },
                label = "Linked Booking Reference (Optional)",
                placeholder = "PW-2026-0001"
            )

            if (permitState.error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorMessage(message = permitState.error!!)
            }

            Spacer(modifier = Modifier.height(16.dp))
            ParkWiseButton(
                text = "Issue Digital Permit ($validityDays day${if (validityDays > 1) "s" else ""})",
                isLoading = permitState.isLoading,
                enabled = selectedVehicleId > 0 && selectedLocationId > 0,
                useLimeAccent = true,
                leadingIcon = Icons.Rounded.QrCode2,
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
