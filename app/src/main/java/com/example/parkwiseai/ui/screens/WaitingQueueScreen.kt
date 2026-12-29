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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel
import kotlinx.coroutines.delay

@Composable
fun WaitingQueueScreen(
    bookingViewModel: BookingViewModel,
    parkingViewModel: ParkingViewModel,
    vehicleViewModel: VehicleViewModel,
    onOfferAccepted: () -> Unit,
    onBack: () -> Unit
) {
    val bookingState by bookingViewModel.uiState.collectAsState()
    val parkingState by parkingViewModel.uiState.collectAsState()
    val vehicleState by vehicleViewModel.uiState.collectAsState()
    val queue = bookingState.queueStatus

    var selectedLocationId by remember {
        mutableIntStateOf(parkingState.selectedLocation?.id ?: parkingState.locations.firstOrNull()?.id ?: 1)
    }

    var offerRemainingSec by remember(queue?.offerExpiresAt) {
        mutableLongStateOf(DateTimeUtils.remainingSecondsFromIso(queue?.offerExpiresAt))
    }

    LaunchedEffect(Unit) {
        bookingViewModel.loadQueueStatus()
        if (parkingState.locations.isEmpty()) parkingViewModel.loadLocations()
        if (vehicleState.vehicles.isEmpty()) vehicleViewModel.loadVehicles()
    }

    LaunchedEffect(queue?.offerExpiresAt) {
        while (queue?.offerId != null) {
            offerRemainingSec = DateTimeUtils.remainingSecondsFromIso(queue.offerExpiresAt)
            delay(1000L)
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
            title = "Virtual Waiting Queue",
            subtitle = "Automatic space reallocation with 5-minute offer window",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (bookingState.error != null) {
            ErrorMessage(message = bookingState.error!!)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (queue != null && queue.inQueue) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PrimaryNavy)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StatusBadge(status = queue.status)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("QUEUE POSITION", color = SubtitleLight, fontSize = 12.sp)
                    Text(
                        text = "#${queue.position}",
                        color = LimeGreen,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Est. Wait: ${queue.estimatedWaitMinutes} mins • ${queue.locationName}",
                        color = PureWhite,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Vehicle: ${queue.vehicleRegistration}",
                        color = SubtitleLight,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (queue.offerId != null && queue.status == "OFFERED") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = LightPurple)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Slot ${queue.offeredSlotCode ?: "Available"} Offered!",
                            style = MaterialTheme.typography.titleLarge,
                            color = PrimaryNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Expires in ${DateTimeUtils.formatCountdown(offerRemainingSec)} (5-minute window)",
                            color = ErrorRed,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PrimaryButton(
                            text = "Accept parking offer",
                            onClick = {
                                bookingViewModel.acceptQueueOffer(queue.offerId) { onOfferAccepted() }
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            SecondaryButton(
                text = "Refresh queue status",
                onClick = { bookingViewModel.loadQueueStatus() }
            )
            Spacer(modifier = Modifier.height(10.dp))
            SecondaryButton(
                text = "Leave waiting queue",
                contentColor = ErrorRed,
                onClick = { bookingViewModel.leaveQueue() }
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Join a Waiting Queue",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    parkingState.locations.take(5).forEach { loc ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedLocationId == loc.id,
                                onClick = { selectedLocationId = loc.id }
                            )
                            Text("${loc.name} (${loc.availableSpaces} open)", color = PrimaryNavy)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val vehicleId = vehicleState.selectedVehicle?.id ?: vehicleState.vehicles.firstOrNull()?.id
                    PrimaryButton(
                        text = "Join waiting queue",
                        enabled = vehicleId != null,
                        isLoading = bookingState.isLoading,
                        onClick = {
                            if (vehicleId != null) {
                                bookingViewModel.joinQueue(selectedLocationId, vehicleId)
                            }
                        }
                    )
                }
            }
        }
    }
}
