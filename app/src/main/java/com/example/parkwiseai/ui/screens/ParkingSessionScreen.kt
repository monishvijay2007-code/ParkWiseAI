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
import kotlinx.coroutines.delay

@Composable
fun ParkingSessionScreen(
    bookingViewModel: BookingViewModel,
    onShowExitPass: () -> Unit,
    onReportIssue: () -> Unit,
    onBack: () -> Unit
) {
    val state by bookingViewModel.uiState.collectAsState()
    val session = state.activeSessionBooking ?: state.bookings.firstOrNull {
        it.status in listOf("ACTIVE", "UPCOMING")
    }

    // Calculate live countdown strictly from stored ISO end timestamp so it never resets on reopen
    val targetIso = session?.sessionEndTime
        ?: session?.let { "${it.bookingDate}T${it.endTime}:00" }

    var remainingSeconds by remember(targetIso) {
        mutableLongStateOf(DateTimeUtils.remainingSecondsFromIso(targetIso))
    }

    LaunchedEffect(targetIso) {
        while (true) {
            remainingSeconds = DateTimeUtils.remainingSecondsFromIso(targetIso)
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
            title = "Active Parking Session",
            subtitle = session?.locationName ?: "Live session timer",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (session == null) {
            EmptyStateCard(
                title = "No active parking session",
                description = "Your active or upcoming booking countdown will appear here once booked.",
                actionLabel = "Back",
                onAction = onBack
            )
            return
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryNavy)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusBadge(status = session.status)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "REMAINING DURATION",
                    color = SubtitleLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = DateTimeUtils.formatCountdown(remainingSeconds),
                    color = LimeGreen,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Slot ${session.slotCode} • ${session.floorName}",
                    color = PureWhite,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SessionRow("Booking Ref", session.bookingReference)
                SessionRow("Vehicle", session.vehicleRegistration)
                SessionRow("Entry Time", session.sessionEntryTime?.take(16) ?: "${session.bookingDate} ${session.startTime}")
                SessionRow("Scheduled Exit", session.sessionEndTime?.take(16) ?: "${session.bookingDate} ${session.endTime}")
                SessionRow("Parking Charges", "₹${session.totalAmount.toInt()}")
                SessionRow("Grace Period", "${session.gracePeriodMinutes} mins")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        PrimaryButton(text = "Show exit pass (QR)", onClick = onShowExitPass)
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Report an issue", onClick = onReportIssue)
    }
}

@Composable
private fun SessionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
