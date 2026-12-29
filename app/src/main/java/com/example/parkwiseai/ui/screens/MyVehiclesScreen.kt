package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.R
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.VehicleViewModel

@Composable
fun MyVehiclesScreen(
    vehicleViewModel: VehicleViewModel,
    onAddVehicle: () -> Unit,
    onContinueToHome: () -> Unit,
    onBack: () -> Unit
) {
    val state by vehicleViewModel.uiState.collectAsState()
    var vehicleToDelete by remember { mutableStateOf<Vehicle?>(null) }
    var vehicleToEdit by remember { mutableStateOf<Vehicle?>(null) }

    LaunchedEffect(Unit) {
        vehicleViewModel.loadVehicles()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        AppHeader(
            title = "My Vehicles",
            subtitle = "Select your default vehicle or manage registered plates.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(PureWhite, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.parkwise_car),
                contentDescription = "Vehicle Garage",
                modifier = Modifier.height(105.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.error != null) {
            ErrorMessage(message = state.error!!, onRetry = { vehicleViewModel.loadVehicles() })
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (state.isLoading && state.vehicles.isEmpty()) {
            LoadingIndicator("Loading your vehicles...")
        } else if (state.vehicles.isEmpty()) {
            EmptyStateCard(
                title = "No vehicles registered yet",
                description = "Add your car or two-wheeler to enable smart bookings and digital permits.",
                actionLabel = "Add vehicle",
                onAction = onAddVehicle
            )
        } else {
            state.vehicles.forEach { vehicle ->
                VehicleCard(
                    vehicle = vehicle,
                    isSelected = state.selectedVehicle?.id == vehicle.id || vehicle.isDefault,
                    onSelect = {
                        vehicleViewModel.selectVehicle(vehicle)
                        vehicleViewModel.updateVehicle(
                            id = vehicle.id,
                            vehicleType = vehicle.vehicleType,
                            registrationNumber = vehicle.registrationNumber,
                            vehicleName = vehicle.vehicleName,
                            isDefault = true
                        )
                    },
                    onEdit = { vehicleToEdit = vehicle },
                    onDelete = { vehicleToDelete = vehicle }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SecondaryButton(text = "Add another vehicle", onClick = onAddVehicle)
        Spacer(modifier = Modifier.height(10.dp))
        PrimaryButton(text = "Continue to home", onClick = onContinueToHome)
    }

    vehicleToDelete?.let { vehicle ->
        ConfirmationDialog(
            title = "Delete vehicle?",
            message = "Remove ${vehicle.vehicleName} (${vehicle.registrationNumber}) from your account?",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                vehicleViewModel.deleteVehicle(vehicle.id)
                vehicleToDelete = null
            },
            onDismiss = { vehicleToDelete = null }
        )
    }

    vehicleToEdit?.let { vehicle ->
        var editName by remember(vehicle.id) { mutableStateOf(vehicle.vehicleName) }
        var editPlate by remember(vehicle.id) { mutableStateOf(vehicle.registrationNumber) }
        AlertDialog(
            onDismissRequest = { vehicleToEdit = null },
            title = { Text("Edit Vehicle", fontWeight = FontWeight.Bold, color = PrimaryNavy) },
            text = {
                Column {
                    CustomTextField(value = editName, onValueChange = { editName = it }, label = "Vehicle name")
                    Spacer(modifier = Modifier.height(10.dp))
                    CustomTextField(value = editPlate, onValueChange = { editPlate = it.uppercase() }, label = "Registration number")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vehicleViewModel.updateVehicle(
                            vehicle.id,
                            vehicle.vehicleType,
                            editPlate,
                            editName,
                            vehicle.isDefault
                        )
                        vehicleToEdit = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { vehicleToEdit = null }) { Text("Cancel") }
            },
            containerColor = PureWhite
        )
    }
}
