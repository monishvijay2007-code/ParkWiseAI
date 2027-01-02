package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.SmartScrollingHeader
import com.example.parkwiseai.ui.motion.rememberIsScrolled
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AuthViewModel

/**
 * Screen 44: User Profile — Avatar, editable profile details, My Vehicles, My Permits, Booking History,
 * Saved Parking, Help & Support, Settings, Officer Portal, and Logout confirmation.
 */
@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    onOpenVehicles: () -> Unit,
    onOpenPermits: () -> Unit = {},
    onOpenBookings: () -> Unit = {},
    onOpenSavedParking: () -> Unit = {},
    onOpenEvStations: () -> Unit = {},
    onOpenFuelStations: () -> Unit = {},
    onOpenServiceCentres: () -> Unit = {},
    onOpenMapPreferences: () -> Unit = {},
    onOpenVehicleFuelPrefs: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenAssistant: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSwitchToOfficer: () -> Unit,
    onLoggedOut: () -> Unit,
    bottomNavClearance: Dp = 120.dp
) {
    val colors = ParkWiseTheme.colors
    val state by authViewModel.uiState.collectAsStateWithLifecycle()
    val user = state.user

    var showEditDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (state.user == null) {
            authViewModel.loadProfile()
        }
    }

    val name = user?.fullName?.ifBlank { "ParkWise Driver" } ?: "ParkWise Driver"
    val initials = name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "PW" }
    val scrollState = rememberScrollState()
    val isHeaderCollapsed = rememberIsScrolled(scrollState)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        SmartScrollingHeader(
            title = "Profile",
            isCollapsed = isHeaderCollapsed,
            showHomeShortcut = false
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
                .padding(top = 6.dp, bottom = bottomNavClearance)
        ) {
        // Driver Identity Hero Card
        ParkWiseCard(elevated = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(colors.secondaryBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, color = colors.primaryText, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    Text(user?.email?.ifBlank { "driver@parkwise.ai" } ?: "driver@parkwise.ai", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    if (!user?.phone.isNullOrBlank()) {
                        Text(user!!.phone, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                }
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = colors.mutedText)
                }
            }
        }

        if (state.successMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            StatusChip(label = state.successMessage!!, color = colors.success, icon = Icons.Rounded.CheckCircle)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Account & Parking Shortcuts
        ParkWiseCard {
            ProfileMenuRow(Icons.Rounded.DirectionsCar, "My Vehicles", "Manage registered cars, bikes & EVs", onOpenVehicles)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.QrCode2, "My Digital Permits", "Active, pending & offline QR passes", onOpenPermits)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.CalendarMonth, "Booking History", "Upcoming, active & completed stays", onOpenBookings)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.Favorite, "Saved Map Locations", "Saved parking hubs, EV chargers & fuel stations", onOpenSavedParking)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.EvStation, "Nearby EV Chargers", "Type 2, CCS2 & CHAdeMO stations (OSM)", onOpenEvStations)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.LocalGasStation, "Nearby Fuel & CNG Stations", "Petrol, diesel & CNG stations nearby", onOpenFuelStations)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.Build, "Vehicle Service Centres", "Nearby repair & maintenance workshops", onOpenServiceCentres)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.Notifications, "Notifications", "Alerts, permits & expiry reminders", onOpenNotifications)
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard {
            ProfileMenuRow(Icons.Rounded.Tune, "Advanced Map Preferences", "Default OpenFreeMap style, radius & layers", onOpenMapPreferences)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.ElectricalServices, "Fuel & EV Connector Prefs", "Tailor map picks to your vehicle fuel", onOpenVehicleFuelPrefs)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.Settings, "App Settings", "Dark/Light theme, Tamil/English, Demo Mode", onOpenSettings)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.SupportAgent, "Help & AI Support", "Ask ParkWise Assistant or report issues", onOpenAssistant)
            ProfileDivider()
            ProfileMenuRow(Icons.Rounded.Shield, "Switch to Officer Portal", "Gate security & ANPR verification desk", onSwitchToOfficer)
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = { showLogoutDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = ParkWiseDimens.ButtonShape,
            border = BorderStroke(1.2.dp, colors.error.copy(alpha = 0.55f))
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.error)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Log Out", color = colors.error, style = MaterialTheme.typography.labelLarge)
        }
        }
    }

    if (showEditDialog) {
        var editName by remember { mutableStateOf(user?.fullName ?: "") }
        var editPhone by remember { mutableStateOf(user?.phone ?: "") }
        var editCity by remember { mutableStateOf(user?.city ?: "Chennai") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = colors.cardBackground,
            shape = ParkWiseDimens.CardShape,
            title = { Text("Edit Profile", color = colors.primaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ParkWiseTextField(value = editName, onValueChange = { editName = it }, label = "Full Name")
                    ParkWiseTextField(value = editPhone, onValueChange = { editPhone = it }, label = "Mobile Number")
                    ParkWiseTextField(value = editCity, onValueChange = { editCity = it }, label = "City")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    authViewModel.updateProfile(editName, editPhone, editCity, user?.priorityPreference)
                    showEditDialog = false
                }) {
                    Text("Save", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            }
        )
    }

    if (showLogoutDialog) {
        ConfirmationDialog(
            title = "Log Out?",
            message = "Sign out of ParkWise AI on this device? Your reservations and permits remain safely synced.",
            confirmText = "Log Out",
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                authViewModel.logout(onLoggedOut)
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = colors.mutedText, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.mutedText, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(color = ParkWiseTheme.colors.border.copy(alpha = 0.6f))
}
