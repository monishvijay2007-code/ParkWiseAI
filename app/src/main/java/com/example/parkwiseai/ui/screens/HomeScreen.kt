package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.R
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.DateTimeUtils
import com.example.parkwiseai.viewmodel.AuthViewModel
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

@Composable
fun HomeScreen(
    authViewModel: AuthViewModel,
    parkingViewModel: ParkingViewModel,
    bookingViewModel: BookingViewModel,
    onFindParking: () -> Unit,
    onMyBookings: () -> Unit,
    onOpenForecast: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenBestMatches: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLocationDetails: (Int) -> Unit,
    onOpenActiveSession: () -> Unit
) {
    val authState by authViewModel.uiState.collectAsState()
    val parkingState by parkingViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        authViewModel.loadProfile()
        parkingViewModel.loadLocations()
        bookingViewModel.loadBookings()
        bookingViewModel.loadNotifications()
    }

    val displayName = authState.user?.fullName?.ifBlank { "Driver" } ?: "Driver"
    val city = authState.user?.city?.ifBlank { "Chennai" } ?: "Chennai"
    val unreadCount = bookingState.notifications.count { !it.isRead }
    val nearestLocation = parkingState.locations.firstOrNull()
    val activeBooking = bookingState.bookings.firstOrNull { it.status in listOf("ACTIVE", "UPCOMING") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .verticalScroll(rememberScrollState())
    ) {
        // Navy Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    PrimaryNavy,
                    RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
                .statusBarsPadding()
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DateTimeUtils.greetingPrefix()},",
                            color = SubtitleLight,
                            fontSize = 13.sp
                        )
                        Text(
                            text = displayName,
                            color = PureWhite,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${DateTimeUtils.todayDisplay()} • $city",
                            color = LimeGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(DriverBadgeBg)
                            .clickable(onClick = onOpenNotifications),
                        contentAlignment = Alignment.Center
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = LimeGreen, contentColor = PrimaryNavy) {
                                        Text("$unreadCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = PureWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Parking Ready",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Real-time AI demand & instant QR gate entry.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Image(
                            painter = painterResource(id = R.drawable.parkwise_car),
                            contentDescription = "Car",
                            modifier = Modifier.size(72.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp)) {
            // Quick Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryButton(
                    text = "Find parking",
                    onClick = onFindParking,
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "My bookings",
                    onClick = onMyBookings,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Active Booking Card
            if (activeBooking != null) {
                Text(
                    text = "Active Booking",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryNavy,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                BookingCard(
                    booking = activeBooking,
                    onViewSession = {
                        bookingViewModel.setActiveSessionBooking(activeBooking)
                        onOpenActiveSession()
                    }
                )
                Spacer(modifier = Modifier.height(18.dp))
            }

            // AI Intelligence Cards
            Text(
                text = "AI Smart Features",
                style = MaterialTheme.typography.titleMedium,
                color = PrimaryNavy,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenForecast),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = LightPurple)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Default.AutoGraph, contentDescription = null, tint = PrimaryBlue)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("AI Forecast", fontWeight = FontWeight.Bold, color = PrimaryNavy)
                        Text(
                            "Predict future demand",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenAssistant),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PrimaryNavy)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = LimeGreen)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("AI Assistant", fontWeight = FontWeight.Bold, color = PureWhite)
                        Text(
                            "Ask parking queries",
                            style = MaterialTheme.typography.labelMedium,
                            color = SubtitleLight
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBestMatches),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Recommend, contentDescription = null, tint = PrimaryBlue)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Best AI Matches", fontWeight = FontWeight.Bold, color = PrimaryNavy)
                        Text(
                            "Personalized slots ranked by walk distance & cost",
                            style = MaterialTheme.typography.labelMedium,
                            color = SecondaryText
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SecondaryText)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Nearby Location
            if (nearestLocation != null) {
                Text(
                    text = "Nearby Parking",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryNavy,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                ParkingCard(
                    location = nearestLocation,
                    onClick = {
                        parkingViewModel.selectLocation(nearestLocation)
                        onOpenLocationDetails(nearestLocation.id)
                    }
                )
            }
        }
    }
}
