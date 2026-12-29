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
import com.example.parkwiseai.viewmodel.VehicleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVehicleScreen(
    vehicleViewModel: VehicleViewModel,
    onVehicleSaved: () -> Unit,
    onBack: () -> Unit
) {
    val state by vehicleViewModel.uiState.collectAsState()
    var selectedType by remember { mutableStateOf("Car") }
    var expanded by remember { mutableStateOf(false) }
    var regNumber by remember { mutableStateOf("") }
    var vehicleName by remember { mutableStateOf("") }
    var setAsDefault by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        AppHeader(
            title = "Add Vehicle",
            subtitle = "Register your car or two-wheeler for instant ANPR & QR gate access.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Vehicle type",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryNavy,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedType,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        Constants.VEHICLE_TYPES.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type) },
                                onClick = {
                                    selectedType = type
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                CustomTextField(
                    value = regNumber,
                    onValueChange = {
                        regNumber = it.uppercase()
                        vehicleViewModel.clearMessages()
                    },
                    label = "Registration number",
                    placeholder = "e.g. TN01AB1234 or KA03EF7890"
                )

                Spacer(modifier = Modifier.height(14.dp))

                CustomTextField(
                    value = vehicleName,
                    onValueChange = {
                        vehicleName = it
                        vehicleViewModel.clearMessages()
                    },
                    label = "Vehicle name",
                    placeholder = "e.g. Hyundai i20 White / Honda Activa"
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Set as default vehicle",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryNavy
                    )
                    Switch(
                        checked = setAsDefault,
                        onCheckedChange = { setAsDefault = it }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (state.error != null) {
                    ErrorMessage(message = state.error!!)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    text = "Save vehicle",
                    isLoading = state.isLoading,
                    onClick = {
                        vehicleViewModel.addVehicle(
                            vehicleType = selectedType,
                            registrationNumber = regNumber,
                            vehicleName = vehicleName,
                            isDefault = setAsDefault,
                            onSuccess = onVehicleSaved
                        )
                    }
                )
            }
        }
    }
}
