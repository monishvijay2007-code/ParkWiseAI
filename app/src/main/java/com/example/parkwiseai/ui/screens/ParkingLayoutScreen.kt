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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.ParkingViewModel

@Composable
fun ParkingLayoutScreen(
    parkingViewModel: ParkingViewModel,
    onReserveSlot: () -> Unit,
    onChangeTime: () -> Unit,
    onBack: () -> Unit
) {
    val state by parkingViewModel.uiState.collectAsState()
    val location = state.selectedLocation
    val floors = location?.floors?.ifEmpty { listOf("Level 1", "Level 2") } ?: listOf("Level 1", "Level 2")

    LaunchedEffect(location?.id) {
        location?.let { parkingViewModel.loadSlots(it.id, state.selectedFloor) }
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
            title = "Select Parking Slot",
            subtitle = "${location?.name ?: "Parking"} • ${location?.nearestEntrance ?: "Main Entrance"}",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Floor Selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            floors.forEach { floor ->
                FilterChip(
                    selected = state.selectedFloor == floor,
                    onClick = {
                        location?.let { parkingViewModel.loadSlots(it.id, floor) }
                    },
                    label = { Text(floor) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Color & Label Legend
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendChip("Available", PureWhite, PrimaryNavy)
                LegendChip("Occupied", SlotOccupiedGray, SecondaryText)
                LegendChip("Selected", LimeGreen, PrimaryNavy)
                LegendChip("Reserved", SlotReservedOrange.copy(alpha = 0.35f), WarningText)
                LegendChip("Priority", SlotPriorityPurple.copy(alpha = 0.25f), SlotPriorityPurple)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Entrance indicator
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = PrimaryNavy
        ) {
            Text(
                text = "▲  ENTRY GATE • ${location?.nearestEntrance ?: "Gate A"}  ▲",
                modifier = Modifier.padding(vertical = 8.dp),
                color = LimeGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.error != null) {
            ErrorMessage(message = state.error!!)
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (state.isLoading && state.slots.isEmpty()) {
            LoadingIndicator("Loading floor layout...")
        } else {
            val rows = state.slots.chunked(4)
            rows.forEach { rowSlots ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowSlots.forEach { slot ->
                        ParkingSlotItem(
                            slot = slot,
                            isSelected = state.selectedSlot?.id == slot.id,
                            onClick = { parkingViewModel.selectSlot(slot) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(4 - rowSlots.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        state.selectedSlot?.let { slot ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Selected Slot: ${slot.slotCode} (${slot.floorName})",
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        Text(
                            text = "Type: ${slot.slotType} • Walk ${slot.walkingDistanceMeters}m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    }
                    Text(
                        text = "₹${slot.hourlyRate.toInt()}/hr",
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        PrimaryButton(
            text = "Reserve slot",
            enabled = state.selectedSlot != null,
            onClick = onReserveSlot
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Change time", onClick = onChangeTime)
    }
}

@Composable
private fun LegendChip(label: String, bg: Color, textColor: Color) {
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}
