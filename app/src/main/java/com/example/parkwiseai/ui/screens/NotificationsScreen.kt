package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.BookingViewModel

@Composable
fun NotificationsScreen(
    bookingViewModel: BookingViewModel,
    onBack: () -> Unit
) {
    val state by bookingViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        bookingViewModel.loadNotifications()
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
            title = "Notifications",
            subtitle = "Bookings, permits, queue offers & security updates",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (state.notifications.isEmpty()) {
            EmptyStateCard(
                title = "You're all caught up",
                description = "Booking confirmations, permit approvals, and queue offers will appear here."
            )
        } else {
            state.notifications.forEach { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!item.isRead) bookingViewModel.markNotificationRead(item.id)
                        },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.isRead) PureWhite else LightPurple
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryNavy,
                                fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(status = if (item.isRead) item.category else "UNREAD")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.createdAt.take(19),
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
