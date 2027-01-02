package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.SavedVehiclePin
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.utils.ParkingExpiryWorker
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.BookingViewModel
import kotlinx.coroutines.delay

/**
 * Screen 37: Active Parking Session — Large animated circular countdown, session metadata,
 * Extend Parking, Find My Vehicle, Show Exit QR, Report Issue, and expiry reminder switch.
 */
@Composable
fun ParkingSessionScreen(
    bookingViewModel: BookingViewModel,
    settingsViewModel: AppSettingsViewModel,
    onExtendParking: () -> Unit,
    onFindMyVehicle: () -> Unit,
    onShowExitPass: () -> Unit,
    onReportIssue: () -> Unit,
    onRateExperience: () -> Unit = {},
    onFindAnotherParking: () -> Unit = {},
    onViewBookingHistory: () -> Unit = {},
    onReturnHome: () -> Unit = {},
    onBookingCancelled: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val bookingState by bookingViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val booking = bookingState.activeSessionBooking
        ?: bookingState.bookings.firstOrNull { it.status == "ACTIVE" }
        ?: bookingState.bookings.firstOrNull { it.status == "UPCOMING" }

    var showCancelSheet by remember { mutableStateOf(false) }

    var remainingSecs by remember(booking) {
        mutableLongStateOf(DateTimeUtils.remainingSecondsUntil(booking?.sessionEndTime))
    }

    LaunchedEffect(booking) {
        if (booking != null) {
            val existing = settingsState.savedVehiclePin
            val preserveCoords = existing != null && existing.locationId == booking.locationId
            val demoCoords = com.example.parkwiseai.data.demo.DemoParkingDataSource.getLocations()
                .firstOrNull { it.id == booking.locationId }
            settingsViewModel.saveVehiclePin(
                SavedVehiclePin(
                    locationId = booking.locationId,
                    locationName = booking.locationName,
                    floorName = booking.floorName,
                    slotCode = booking.slotCode,
                    gateNumber = booking.gateNumber,
                    vehiclePlate = booking.vehicleRegistration,
                    note = if (preserveCoords) existing?.note.orEmpty() else "",
                    photoNote = if (preserveCoords) existing?.photoNote.orEmpty() else "",
                    latitude = if (preserveCoords) existing!!.latitude else (demoCoords?.effectiveEntranceLat ?: 13.0827),
                    longitude = if (preserveCoords) existing!!.longitude else (demoCoords?.effectiveEntranceLng ?: 80.2707),
                    savedAtIso = booking.sessionEntryTime ?: booking.bookingDate
                )
            )
        }
        while (booking != null) {
            remainingSecs = DateTimeUtils.remainingSecondsUntil(booking.sessionEndTime)
            delay(1000L)
        }
    }

    val totalSeconds = ((booking?.durationHours ?: 2) * 3600L).coerceAtLeast(1800L)
    val progress = (remainingSecs.toFloat() / totalSeconds.toFloat()).coerceIn(0.05f, 1f)
    val isExpiringSoon = remainingSecs in 1..900

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Active Session",
            subtitle = booking?.bookingReference ?: "Live Parking Timer",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (booking == null) {
            EmptyState(
                title = "No Active Parking Session",
                description = "Book a slot and scan in at the gate to start live countdown tracking.",
                actionLabel = "Go Back",
                onAction = onBack
            )
        } else {
            if (isExpiringSoon) {
                OfflineBanner("Parking expires in under 15 minutes — extend now to avoid overstay penalties.")
                Spacer(modifier = Modifier.height(12.dp))
            }

            ParkWiseCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CountdownTimer(
                        formattedTime = DateTimeUtils.formatCountdown(remainingSecs),
                        progress = progress,
                        label = "Time Remaining",
                        isLowWarning = isExpiringSoon
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(booking.locationName, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${booking.vehicleRegistration}, Bay ${booking.slotCode} (${booking.floorName})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.accentLimeOnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 14.dp))

                SessionMetaRow("Entry Time", booking.startTime)
                SessionMetaRow("Exit Deadline", booking.endTime)
                SessionMetaRow("Duration", "${booking.durationHours} hr${if (booking.durationHours > 1) "s" else ""}")
                SessionMetaRow("Current Charge", "₹${booking.totalAmount.toInt()}")
                HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("15-Min Expiry Reminder", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text("Alert before session ends", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                    SquashToggleSwitch(
                        checked = settingsState.expiryRemindersEnabled,
                        onCheckedChange = { enabled ->
                            settingsViewModel.setExpiryRemindersEnabled(enabled)
                            if (enabled) {
                                val delayMins = ((remainingSecs - 900L) / 60L).coerceAtLeast(1L)
                                ParkingExpiryWorker.schedule(
                                    context = context,
                                    bookingRef = booking.bookingReference,
                                    locationName = booking.locationName,
                                    slotCode = booking.slotCode,
                                    delayMinutes = delayMins
                                )
                            } else {
                                ParkingExpiryWorker.cancel(context, booking.bookingReference)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ParkWiseButton(
                    text = "Extend",
                    useLimeAccent = true,
                    leadingIcon = Icons.Rounded.MoreTime,
                    onClick = onExtendParking,
                    modifier = Modifier.weight(1f)
                )
                ParkWiseButton(
                    text = "Exit QR",
                    leadingIcon = Icons.Rounded.QrCode2,
                    onClick = onShowExitPass,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SecondaryButton(
                    text = "Find My Vehicle",
                    leadingIcon = Icons.Rounded.DirectionsCar,
                    onClick = onFindMyVehicle,
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "Report Issue",
                    leadingIcon = Icons.Rounded.ReportProblem,
                    onClick = onReportIssue,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            TextButton(
                onClick = onRateExperience,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rate This Parking Hub", color = colors.primaryBlue, fontWeight = FontWeight.SemiBold)
            }

            // Only show cancellation option when the booking is eligible under cancellation policy
            if (booking.isCancellable) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        bookingViewModel.selectBookingForCancel(booking)
                        showCancelSheet = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.error.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.Cancel, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cancel Reservation", color = colors.error, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showCancelSheet && booking != null) {
        val isCancellingThis = bookingState.cancellingBookingId == booking.id
        val cancelledResult = bookingState.lastCancelledBooking?.takeIf { it.id == booking.id }
        CancellationBottomSheet(
            booking = booking,
            isCancelling = isCancellingThis,
            cancelledBooking = cancelledResult,
            errorMessage = bookingState.cancelError,
            onClearError = { bookingViewModel.clearMessages() },
            onDismiss = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                if (cancelledResult != null) onViewBookingHistory()
            },
            onConfirmCancel = { reason ->
                bookingViewModel.cancelBooking(booking.id, reason) {
                    onBookingCancelled()
                }
            },
            onFindAnotherParking = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                onFindAnotherParking()
            },
            onViewBookingHistory = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                onViewBookingHistory()
            },
            onReturnHome = {
                showCancelSheet = false
                bookingViewModel.clearCancellationState()
                onReturnHome()
            }
        )
    }
}

@Composable
private fun SessionMetaRow(label: String, value: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
}
