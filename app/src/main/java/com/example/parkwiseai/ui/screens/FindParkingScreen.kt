package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

@Composable
fun FindParkingScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    onLocationSelected: () -> Unit,
    onOpenBestMatches: () -> Unit,
    onOpenWaitingQueue: () -> Unit
) {
    val state by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    var query by remember { mutableStateOf(state.searchQuery) }
    val filters = listOf("All", "Car", "Two-Wheeler", "EV")

    LaunchedEffect(Unit) {
        parkingViewModel.loadLocations()
        vehicleViewModel.loadVehicles()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Find Parking",
            subtitle = "Real-time availability across ParkWise locations"
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                parkingViewModel.loadLocations(query = it)
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search City Mall, Metro Plaza, Marina...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PrimaryBlue) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PureWhite,
                unfocusedContainerColor = PureWhite,
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = SubtleBorder
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { filter ->
                FilterChip(
                    selected = state.vehicleFilter == filter,
                    onClick = { parkingViewModel.loadLocations(vehicleFilter = filter) },
                    label = { Text(filter) }
                )
            }
            FilterChip(
                selected = state.availableOnly,
                onClick = { parkingViewModel.loadLocations(availableOnly = !state.availableOnly) },
                label = { Text("Available only") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SecondaryButton(
                text = "AI Best Matches",
                onClick = onOpenBestMatches,
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = "Waiting Queue",
                onClick = onOpenWaitingQueue,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.error != null) {
            ErrorMessage(message = state.error!!, onRetry = { parkingViewModel.loadLocations() })
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (state.isLoading && state.locations.isEmpty()) {
            LoadingIndicator("Searching parking locations...")
        } else if (state.locations.isEmpty()) {
            EmptyStateCard(
                title = "No matching parking locations",
                description = "Try clearing filters or join a virtual waiting queue for busy locations."
            )
        } else {
            state.locations.forEach { location ->
                ParkingCard(
                    location = location,
                    onClick = {
                        parkingViewModel.selectLocation(location)
                        onLocationSelected()
                    },
                    onJoinQueue = {
                        val vehicleId = vehicleState.selectedVehicle?.id ?: vehicleState.vehicles.firstOrNull()?.id
                        if (vehicleId != null) {
                            bookingViewModel.joinQueue(location.id, vehicleId) {
                                onOpenWaitingQueue()
                            }
                        } else {
                            onOpenWaitingQueue()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
