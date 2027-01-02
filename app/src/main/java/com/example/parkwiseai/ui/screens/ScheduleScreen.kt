package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.vehicle.*
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Screen 23: Plan Your Visit — Date picker chips, arrival/departure times, duration selector,
 * vehicle selector, live INR estimate, and availability validation.
 */
@Composable
fun ScheduleScreen(
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    onChooseSpace: () -> Unit,
    onAddVehicle: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()

    val loc = parkingState.selectedLocation
    val draft = bookingState.draft

    val upcomingDates = remember {
        val today = LocalDate.now()
        val labelFmt = DateTimeFormatter.ofPattern("EEE, dd MMM")
        (0L..5L).map { offset ->
            val d = today.plusDays(offset)
            val label = when (offset) {
                0L -> "Today"
                1L -> "Tomorrow"
                else -> d.format(labelFmt)
            }
            label to d.toString()
        }
    }
    val arrivalTimes = listOf("08:00", "09:00", "10:00", "11:00", "12:00", "14:00", "16:00", "18:00", "20:00")
    val durations = listOf(1, 2, 3, 4, 6, 8)

    LaunchedEffect(Unit) {
        if (vehicleState.vehicles.isEmpty()) vehicleViewModel.loadVehicles()
    }

    val selectedVehicle = vehicleState.selectedVehicle ?: vehicleState.vehicles.firstOrNull()
    val hourlyRate = if (selectedVehicle?.vehicleType?.contains("Two", true) == true) {
        loc?.twoWheelerRate ?: 15.0
    } else {
        loc?.hourlyRate ?: 40.0
    }
    val estimatedTotal = hourlyRate * draft.durationHours + 5.0

    fun computeEndTime(start: String, hours: Int): String {
        val h = start.substringBefore(":").toIntOrNull() ?: 10
        val m = start.substringAfter(":", "00")
        val endH = (h + hours) % 24
        return "${endH.toString().padStart(2, '0')}:$m"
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
            title = "Plan Your Visit",
            subtitle = loc?.name ?: "Select arrival date, duration & vehicle",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Calendar Date Selector
        ParkWiseCard {
            Text("Select Date", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(upcomingDates) { (label, iso) ->
                    FilterChip(
                        selected = draft.bookingDate == iso,
                        onClick = { bookingViewModel.updateDraft(bookingDate = iso) },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Arrival Time", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(arrivalTimes) { t ->
                    FilterChip(
                        selected = draft.startTime == t,
                        onClick = {
                            bookingViewModel.updateDraft(
                                startTime = t,
                                endTime = computeEndTime(t, draft.durationHours)
                            )
                        },
                        label = { Text(t) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Parking Duration", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(durations) { hrs ->
                    FilterChip(
                        selected = draft.durationHours == hrs,
                        onClick = {
                            bookingViewModel.updateDraft(
                                durationHours = hrs,
                                endTime = computeEndTime(draft.startTime, hrs)
                            )
                        },
                        label = { Text("$hrs hr${if (hrs > 1) "s" else ""}") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.secondaryBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Window: ${draft.bookingDate}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    Text("${draft.startTime} → ${draft.endTime}", style = MaterialTheme.typography.titleMedium, color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Vehicle Selector
        ParkWiseCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Select Vehicle", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                TextButton(onClick = onAddVehicle) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add New", color = colors.primaryBlue)
                }
            }

            if (vehicleState.vehicles.isEmpty()) {
                Text("No vehicles added yet. Add a vehicle to continue.", style = MaterialTheme.typography.bodySmall, color = colors.warning)
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                vehicleState.vehicles.forEach { veh ->
                    val chosen = selectedVehicle?.id == veh.id
                    val resolved = remember(veh, context) { VehicleAssetResolver.resolve(veh, context) }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (chosen) colors.primaryBlue.copy(alpha = 0.16f) else colors.secondaryBackground,
                        border = BorderStroke(if (chosen) 1.5.dp else 1.dp, if (chosen) colors.primaryBlue else colors.border),
                        onClick = { vehicleViewModel.selectVehicle(veh) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.cardBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                VehicleStudioVisual(
                                    vehicle = veh,
                                    angle = VehicleAngle.SIDE,
                                    showStudioLighting = false,
                                    modifier = Modifier.fillMaxSize().padding(3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = veh.vehicleName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IndianRegistrationPlate(
                                        registrationNumber = veh.registrationNumber,
                                        isElectric = resolved.isElectric,
                                        compact = true
                                    )
                                    Text(
                                        text = resolved.designId.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            RadioButton(selected = chosen, onClick = { vehicleViewModel.selectVehicle(veh) })
                        }
                    }
                }

                // Section 13: Vehicle-to-Hub Compatibility Warning
                val selectedResolved = selectedVehicle?.let { remember(it, context) { VehicleAssetResolver.resolve(it, context) } }
                val compatibilityWarning = remember(selectedVehicle, selectedResolved, loc) {
                    if (selectedVehicle == null || selectedResolved == null || loc == null) return@remember null
                    val isTwoWheeler = selectedResolved.designId.categoryGroup == VehicleCategoryGroup.MOTORCYCLE ||
                        selectedResolved.designId.categoryGroup == VehicleCategoryGroup.SCOOTER ||
                        selectedVehicle.vehicleType.contains("Two", true)
                    val isCommercial = selectedResolved.designId.categoryGroup == VehicleCategoryGroup.COMMERCIAL
                    when {
                        isTwoWheeler && !loc.supportsTwoWheeler ->
                            "Heads up: ${loc.name} does not list dedicated two-wheeler bays. Please confirm bay clearance before booking."
                        selectedResolved.isElectric && !loc.supportsEv ->
                            "Note: ${loc.name} supports regular parking for your EV, but on-site EV charging is not listed here."
                        isCommercial ->
                            "Height & bay clearance advisory: Confirm commercial vehicle clearance at ${loc.name} entrance."
                        else -> null
                    }
                }
                if (compatibilityWarning != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                            Text(
                                text = compatibilityWarning,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryText
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        PriceCard(
            title = "Estimated Total (${draft.durationHours}h + ₹5 booking fee)",
            amountInr = estimatedTotal,
            subtitle = "₹${hourlyRate.toInt()}/hr, ${loc?.availableSpaces ?: 0} bays currently open",
            highlight = true
        )

        Spacer(modifier = Modifier.height(18.dp))

        ParkWiseButton(
            text = "Choose Interactive Parking Bay",
            enabled = selectedVehicle != null && (loc?.availableSpaces ?: 1) > 0,
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.GridView,
            onClick = onChooseSpace
        )
    }
}
