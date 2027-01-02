package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel
import kotlinx.coroutines.delay

/**
 * Screen 40: Smart Waiting List — Distinct states for Not Joined, Active Queue Position, and 5-Min Priority Offer.
 */
@Composable
fun WaitingQueueScreen(
    bookingViewModel: BookingViewModel,
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    onOfferAccepted: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val bookingState by bookingViewModel.uiState.collectAsState()
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()

    val queue = bookingState.queueStatus
    val selectedLocation = parkingState.selectedLocation ?: parkingState.locations.firstOrNull()
    val selectedVehicle = vehicleState.selectedVehicle ?: vehicleState.vehicles.firstOrNull()

    var offerSecs by remember(queue?.offerExpiresAt) {
        mutableLongStateOf(DateTimeUtils.remainingSecondsUntil(queue?.offerExpiresAt).coerceAtLeast(0L))
    }

    LaunchedEffect(Unit) {
        bookingViewModel.loadQueueStatus()
        if (parkingState.locations.isEmpty()) parkingViewModel.loadLocations()
        if (vehicleState.vehicles.isEmpty()) vehicleViewModel.loadVehicles()
    }

    LaunchedEffect(queue?.offerExpiresAt) {
        while (queue?.status == "OFFERED" && offerSecs > 0) {
            delay(1000L)
            offerSecs = (offerSecs - 1).coerceAtLeast(0L)
        }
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
            title = "Smart Waiting List",
            subtitle = "Priority auto-allocation when a bay opens up.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (bookingState.error != null) {
            ErrorMessage(message = bookingState.error!!)
            Spacer(modifier = Modifier.height(12.dp))
        }

        when {
            queue == null || !queue.inQueue -> {
                // STATE 1: Not yet joined
                ParkWiseCard(elevated = true) {
                    StatusChip(label = "NOT IN QUEUE", color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Join Priority Waitlist", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "When a parking location reaches capacity, ParkWise alerts the next driver in queue with a 5-minute exclusive reservation offer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Target Hub: ${selectedLocation?.name ?: "Select from Explore"}", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Text("Vehicle: ${selectedVehicle?.registrationNumber ?: "Register a vehicle first"}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(18.dp))
                    ParkWiseButton(
                        text = "Join Smart Waiting List",
                        enabled = selectedLocation != null && selectedVehicle != null,
                        isLoading = bookingState.isLoading,
                        useLimeAccent = true,
                        leadingIcon = Icons.Rounded.HourglassTop,
                        onClick = {
                            if (selectedLocation != null && selectedVehicle != null) {
                                bookingViewModel.joinQueue(selectedLocation.id, selectedVehicle.id)
                            }
                        }
                    )
                }
            }
            queue.status == "OFFERED" && queue.offerId != null -> {
                // STATE 2: Priority Offer Active
                ParkWiseCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(label = "SPOT OFFERED", color = colors.success, icon = Icons.Rounded.CheckCircleOutline)
                        Text(
                            text = DateTimeUtils.formatCountdown(offerSecs),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.warning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Bay ${queue.offeredSlotCode ?: "A02"} is held for you!", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${queue.locationName}, Vehicle ${queue.vehicleRegistration}", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { (offerSecs / 300f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = colors.accentLime,
                        trackColor = colors.secondaryBackground
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    ParkWiseButton(
                        text = "Accept Offer & Reserve Bay",
                        isLoading = bookingState.isLoading,
                        useLimeAccent = true,
                        onClick = {
                            bookingViewModel.acceptQueueOffer(queue.offerId) { onOfferAccepted() }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SecondaryButton(
                        text = "Decline & Leave Queue",
                        onClick = { bookingViewModel.leaveQueue() }
                    )
                }
            }
            else -> {
                // STATE 3: Actively Waiting in Queue
                val ahead = (queue.position - 1).coerceAtLeast(0)
                ParkWiseCard(elevated = true) {
                    StatusChip(label = "IN QUEUE, LIVE", color = colors.primaryBlue, icon = Icons.Rounded.Schedule)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Position #${queue.position}", style = MaterialTheme.typography.displaySmall, color = colors.accentLimeOnSurface)
                    Text("$ahead vehicle${if (ahead == 1) "" else "s"} ahead, Est. wait ~${queue.estimatedWaitMinutes} mins", style = MaterialTheme.typography.bodyLarge, color = colors.primaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${queue.locationName}, ${queue.vehicleRegistration}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { (1f / queue.position.coerceAtLeast(1)).coerceIn(0.15f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = colors.primaryBlue,
                        trackColor = colors.secondaryBackground
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    SecondaryButton(
                        text = "Refresh Queue Position",
                        leadingIcon = Icons.Rounded.Refresh,
                        onClick = { bookingViewModel.loadQueueStatus() }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ParkWiseButton(
                        text = "Leave Waiting List",
                        containerColor = colors.error,
                        onClick = { bookingViewModel.leaveQueue() }
                    )
                }
            }
        }
    }
}
