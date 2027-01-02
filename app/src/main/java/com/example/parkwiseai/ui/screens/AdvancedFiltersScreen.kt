package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.ParkingFilters
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.ParkingViewModel

/**
 * Screen 17: Advanced Filters — Price range, max distance, vehicle type, covered, EV, accessible, security, 24h.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedFiltersScreen(
    parkingViewModel: ParkingViewModel,
    onApplyAndBack: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by parkingViewModel.uiState.collectAsState()
    var draft by remember(state.filters) { mutableStateOf(state.filters) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Advanced Filters",
            subtitle = "Refine parking hubs by tariff, distance, and amenities.",
            onBackClick = onBack,
            trailing = {
                TextButton(onClick = { draft = ParkingFilters() }) {
                    Text("Reset", color = colors.error)
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseCard {
            Text("Hourly Price Range: ₹${draft.minPrice.toInt()} – ₹${draft.maxPrice.toInt()}/hr", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(6.dp))
            RangeSlider(
                value = draft.minPrice..draft.maxPrice,
                onValueChange = { range -> draft = draft.copy(minPrice = range.start, maxPrice = range.endInclusive) },
                valueRange = 0f..150f,
                steps = 14
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text("Maximum Distance: ${draft.maxDistanceKm.toInt()} km", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Slider(
                value = draft.maxDistanceKm,
                onValueChange = { draft = draft.copy(maxDistanceKm = it) },
                valueRange = 1f..25f
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text("Vehicle Type", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("All", "Car", "Two-Wheeler", "EV").forEach { type ->
                    FilterChip(
                        selected = draft.vehicleType == type,
                        onClick = { draft = draft.copy(vehicleType = type) },
                        label = { Text(type, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard {
            Text("Amenities & Availability", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            FilterSwitchRow("Available spaces only", draft.availableOnly) { draft = draft.copy(availableOnly = it) }
            FilterSwitchRow("Covered parking", draft.coveredOnly) { draft = draft.copy(coveredOnly = it) }
            FilterSwitchRow("EV charging stations", draft.evChargingOnly) { draft = draft.copy(evChargingOnly = it) }
            FilterSwitchRow("Wheelchair accessible bays", draft.accessibleOnly) { draft = draft.copy(accessibleOnly = it) }
            FilterSwitchRow("24/7 CCTV & security guards", draft.securityOnly) { draft = draft.copy(securityOnly = it) }
            FilterSwitchRow("Open 24 hours", draft.open24HoursOnly) { draft = draft.copy(open24HoursOnly = it) }
        }

        Spacer(modifier = Modifier.height(20.dp))

        AdaptiveButtonRow(
            secondaryWeight = 0.42f,
            primaryWeight = 0.58f,
            secondary = { mod ->
                SecondaryButton(
                    text = "Reset",
                    onClick = {
                        parkingViewModel.resetFilters()
                        draft = ParkingFilters()
                    },
                    modifier = mod
                )
            },
            primary = { mod ->
                ParkWiseButton(
                    text = "Apply Filters",
                    useLimeAccent = true,
                    onClick = {
                        parkingViewModel.applyFilters(draft)
                        onApplyAndBack()
                    },
                    modifier = mod
                )
            }
        )
    }
}

@Composable
private fun FilterSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.primaryText)
        SquashToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
