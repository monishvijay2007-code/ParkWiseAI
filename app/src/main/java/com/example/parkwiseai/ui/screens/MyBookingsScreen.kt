package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.Booking
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.LightBackground
import com.example.parkwiseai.viewmodel.BookingViewModel

@Composable
fun MyBookingsScreen(
    bookingViewModel: BookingViewModel,
    onViewSession: () -> Unit,
    onFindParking: () -> Unit
) {
    val state by bookingViewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf("ALL") }
    var bookingToCancel by remember { mutableStateOf<Booking?>(null) }
    val tabs = listOf("ALL", "UPCOMING", "ACTIVE", "COMPLETED", "CANCELLED")

    LaunchedEffect(Unit) {
        bookingViewModel.loadBookings()
    }

    val filtered = if (selectedTab == "ALL") state.bookings else state.bookings.filter {
        it.status.equals(selectedTab, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "My Bookings",
            subtitle = "Upcoming, active and past parking reservations"
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (state.error != null) {
            ErrorMessage(message = state.error!!, onRetry = { bookingViewModel.loadBookings() })
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (state.isLoading && state.bookings.isEmpty()) {
            LoadingIndicator("Loading bookings...")
        } else if (filtered.isEmpty()) {
            EmptyStateCard(
                title = "No bookings found",
                description = "Reserve a parking spot ahead of time to guarantee availability.",
                actionLabel = "Find parking",
                onAction = onFindParking
            )
        } else {
            filtered.forEach { booking ->
                BookingCard(
                    booking = booking,
                    onViewSession = {
                        bookingViewModel.setActiveSessionBooking(booking)
                        onViewSession()
                    },
                    onCancel = if (booking.status == "UPCOMING") {
                        { bookingToCancel = booking }
                    } else null
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    bookingToCancel?.let { booking ->
        ConfirmationDialog(
            title = "Cancel reservation?",
            message = "Cancel booking ${booking.bookingReference} at ${booking.locationName}? The slot will be released for other drivers.",
            confirmText = "Cancel booking",
            isDestructive = true,
            onConfirm = {
                bookingViewModel.cancelBooking(booking.id)
                bookingToCancel = null
            },
            onDismiss = { bookingToCancel = null }
        )
    }
}
