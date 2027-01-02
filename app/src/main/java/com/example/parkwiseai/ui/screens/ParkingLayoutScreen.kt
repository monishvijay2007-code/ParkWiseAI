package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

/**
 * Screen 24: Signature Interactive Top-View Parking Floor Selection.
 * Includes B2/B1/G/L1/L2 floor selector, pinch-to-zoom & pan, driving lane with arrows,
 * entrance/exit, elevator/stairs, EV/accessible/AI-recommended/occupied car illustrations,
 * legend, and fixed bottom booking summary bar.
 */
@Composable
fun ParkingLayoutScreen(
    parkingViewModel: ParkingViewModel,
    bookingViewModel: BookingViewModel? = null,
    onReserveSlot: () -> Unit,
    onChangeTime: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by parkingViewModel.uiState.collectAsState()
    val durationHours = bookingViewModel?.uiState?.collectAsState()?.value?.draft?.durationHours ?: 2
    val location = state.selectedLocation
    val floors = location?.floors?.ifEmpty { listOf("B2", "B1", "G", "L1", "L2") } ?: listOf("B2", "B1", "G", "L1", "L2")

    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(location?.id) {
        location?.let {
            val initialFloor = if (state.selectedFloor in floors) state.selectedFloor else floors.first()
            parkingViewModel.loadSlots(it.id, initialFloor)
        }
    }

    val aiRecommendedSlotId = remember(state.slots) {
        state.slots.filter { it.isSelectable }.minByOrNull { it.walkingDistanceMeters }?.id
    }

    val leftBank = remember(state.slots) { state.slots.filterIndexed { i, _ -> i % 2 == 0 } }
    val rightBank = remember(state.slots) { state.slots.filterIndexed { i, _ -> i % 2 == 1 } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
                .padding(top = 12.dp, bottom = 144.dp)
        ) {
            ParkWiseTopBar(
                title = "Select Parking Bay",
                subtitle = "${location?.name ?: "Smart Parking"}, Pinch to zoom or pan floor plan",
                onBackClick = onBack,
                trailing = {
                    Row {
                        IconButton(onClick = { zoom = (zoom + 0.2f).coerceAtMost(1.8f) }) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = colors.primaryText)
                        }
                        IconButton(onClick = { zoom = 1f; pan = Offset.Zero }) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Reset zoom", tint = colors.primaryBlue)
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Floor Selector Pills (B2, B1, G, L1, L2)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(floors) { floor ->
                    val active = state.selectedFloor == floor
                    FilterChip(
                        selected = active,
                        onClick = {
                            zoom = 1f
                            pan = Offset.Zero
                            location?.let { parkingViewModel.loadSlots(it.id, floor) }
                        },
                        label = {
                            Text(floor, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Legend Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FloorLegendItem("Available", colors.success) }
                item { FloorLegendItem("Occupied", colors.secondaryText) }
                item { FloorLegendItem("Reserved", colors.warning) }
                item { FloorLegendItem("Selected", colors.primaryBlue) }
                item { FloorLegendItem("AI Pick", colors.accentLimeOnSurface) }
                item { FloorLegendItem("EV / Access", colors.primaryBlue) }
            }

            if (state.error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive Zoomable & Pannable Top-View Floor Map
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, gesturePan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(0.85f, 1.9f)
                            pan = Offset(
                                (pan.x + gesturePan.x).coerceIn(-180f, 180f),
                                (pan.y + gesturePan.y).coerceIn(-220f, 220f)
                            )
                        }
                    },
                shape = RoundedCornerShape(22.dp),
                color = colors.secondaryBackground,
                border = BorderStroke(1.dp, colors.border)
            ) {
                if (state.isLoading && state.slots.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingIndicator("Rendering floor ${state.selectedFloor}...")
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .graphicsLayer(
                                scaleX = zoom,
                                scaleY = zoom,
                                translationX = pan.x,
                                translationY = pan.y
                            )
                            .padding(14.dp)
                    ) {
                        // Top Architectural Bar: Entry Gate + Elevator + Stairs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FacilityMarker(Icons.AutoMirrored.Rounded.Login, "ENTRY", colors.accentLimeOnSurface)
                            FacilityMarker(Icons.Rounded.Elevator, "LIFT", colors.primaryBlue)
                            FacilityMarker(Icons.Rounded.Stairs, "STAIRS", colors.secondaryText)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Top-View Parking Floor: Left Bays | Central Driving Lane | Right Bays
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Left Bay Bank (2 columns)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                leftBank.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { slot ->
                                            ParkingSlotItem(
                                                slot = slot,
                                                isSelected = state.selectedSlot?.id == slot.id,
                                                isAiRecommended = slot.id == aiRecommendedSlotId,
                                                onClick = { parkingViewModel.selectSlot(slot) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            // Central Driving Lane with painted dashed center line & direction arrows
                            Column(
                                modifier = Modifier
                                    .width(44.dp)
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Drive in", tint = colors.accentLimeOnSurface, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Canvas(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height((maxOf(leftBank.size, rightBank.size) / 2 * 96).coerceAtLeast(240).dp)
                                ) {
                                    drawLine(
                                        color = colors.border,
                                        start = Offset(0f, 0f),
                                        end = Offset(0f, size.height),
                                        strokeWidth = 2f
                                    )
                                    drawLine(
                                        color = colors.border,
                                        start = Offset(size.width, 0f),
                                        end = Offset(size.width, size.height),
                                        strokeWidth = 2f
                                    )
                                    drawLine(
                                        color = colors.accentLime.copy(alpha = 0.5f),
                                        start = Offset(size.width / 2f, 0f),
                                        end = Offset(size.width / 2f, size.height),
                                        strokeWidth = 3f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Drive out", tint = colors.primaryBlue, modifier = Modifier.size(18.dp))
                            }

                            // Right Bay Bank (2 columns)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rightBank.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { slot ->
                                            ParkingSlotItem(
                                                slot = slot,
                                                isSelected = state.selectedSlot?.id == slot.id,
                                                isAiRecommended = slot.id == aiRecommendedSlotId,
                                                onClick = { parkingViewModel.selectSlot(slot) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Bottom Exit Gate Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FacilityMarker(Icons.Rounded.EvStation, "EV ZONE", colors.accentLimeOnSurface)
                            FacilityMarker(Icons.AutoMirrored.Rounded.Logout, "EXIT GATE", colors.primaryBlue)
                        }
                    }
                }
            }
        }

        // Fixed Bottom Booking Summary Bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 14.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                val chosen = state.selectedSlot
                if (chosen != null) {
                    val totalAmount = chosen.hourlyRate * durationHours + 5.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Slot ${chosen.slotCode}, Floor ${chosen.floorName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${durationHours}h, ${chosen.walkingDistanceMeters}m walk to lift, ${chosen.slotType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                        Text(
                            text = "₹${totalAmount.toInt()}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.accentLimeOnSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tap any available green or AI-starred bay", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                        TextButton(onClick = onChangeTime) {
                            Text("Change Time", color = colors.primaryBlue)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                ParkWiseButton(
                    text = if (chosen != null) "Reserve Slot ${chosen.slotCode}" else "Select a Parking Bay",
                    enabled = chosen != null,
                    useLimeAccent = true,
                    onClick = onReserveSlot
                )
            }
        }
    }
}

@Composable
private fun FloorLegendItem(label: String, color: Color) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .background(colors.cardBackground, RoundedCornerShape(8.dp))
            .border(1.dp, colors.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, fontSize = 12.sp, color = colors.primaryText, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FacilityMarker(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .background(colors.cardBackground, RoundedCornerShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
