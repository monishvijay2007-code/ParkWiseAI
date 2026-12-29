package com.example.parkwiseai.ui.screens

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.AuthViewModel

@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    onOpenVehicles: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSwitchToOfficer: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val state by authViewModel.uiState.collectAsState()
    val user = state.user

    var showEditDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var selectedPref by remember(user?.priorityPreference) {
        mutableStateOf(user?.priorityPreference ?: "BALANCED")
    }

    LaunchedEffect(Unit) {
        authViewModel.loadProfile()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(title = "My Profile", subtitle = "Account settings & AI preferences")

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryNavy)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(LimeGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (user?.fullName?.firstOrNull() ?: 'D').uppercase(),
                        color = PrimaryNavy,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user?.fullName?.ifBlank { "Driver Account" } ?: "Driver Account",
                        color = PureWhite,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = user?.email ?: "",
                        color = SubtitleLight,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "City: ${user?.city ?: "Chennai"}",
                        color = LimeGreen,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        if (state.successMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = LightPurple)) {
                Text(
                    text = state.successMessage!!,
                    modifier = Modifier.padding(12.dp),
                    color = PrimaryNavy
                )
            }
        }

        if (state.error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            ErrorMessage(message = state.error!!)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Parking Recommendation Preference",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryNavy
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BALANCED" to "Balanced", "LOWER_PRICE" to "Lower Price", "SHORTER_WALK" to "Short Walk").forEach { (key, label) ->
                        FilterChip(
                            selected = selectedPref == key,
                            onClick = {
                                selectedPref = key
                                authViewModel.updateProfile(
                                    fullName = user?.fullName ?: "Driver",
                                    phone = user?.phone,
                                    city = user?.city,
                                    preference = key
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column {
                ProfileRow(Icons.Default.Edit, "Edit profile") { showEditDialog = true }
                HorizontalDivider(color = SubtleBorder)
                ProfileRow(Icons.Default.DirectionsCar, "My vehicles", onOpenVehicles)
                HorizontalDivider(color = SubtleBorder)
                ProfileRow(Icons.Default.Notifications, "Notifications", onOpenNotifications)
                HorizontalDivider(color = SubtleBorder)
                ProfileRow(Icons.Default.Lock, "Change password") { showPasswordDialog = true }
                HorizontalDivider(color = SubtleBorder)
                ProfileRow(Icons.Default.Security, "Switch to officer login", onSwitchToOfficer)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        SecondaryButton(
            text = "Logout",
            contentColor = ErrorRed,
            onClick = { showLogoutDialog = true }
        )
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(user?.fullName ?: "") }
        var city by remember { mutableStateOf(user?.city ?: "Chennai") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    CustomTextField(value = name, onValueChange = { name = it }, label = "Full name")
                    Spacer(modifier = Modifier.height(10.dp))
                    CustomTextField(value = city, onValueChange = { city = it }, label = "City")
                }
            },
            confirmButton = {
                Button(onClick = {
                    authViewModel.updateProfile(name, user?.phone, city, selectedPref)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
            containerColor = PureWhite
        )
    }

    if (showPasswordDialog) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Change Password", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    PasswordTextField(value = currentPwd, onValueChange = { currentPwd = it }, label = "Current password")
                    Spacer(modifier = Modifier.height(10.dp))
                    PasswordTextField(value = newPwd, onValueChange = { newPwd = it }, label = "New password")
                }
            },
            confirmButton = {
                Button(onClick = {
                    authViewModel.changePassword(currentPwd, newPwd)
                    showPasswordDialog = false
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") }
            },
            containerColor = PureWhite
        )
    }

    if (showLogoutDialog) {
        ConfirmationDialog(
            title = "Logout of ParkWise AI?",
            message = "Your secure session will be cleared from this device.",
            confirmText = "Logout",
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
private fun ProfileRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = PrimaryBlue)
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = PrimaryNavy, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SecondaryText)
    }
}
