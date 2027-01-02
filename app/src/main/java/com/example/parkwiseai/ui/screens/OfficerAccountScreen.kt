package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Settings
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
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.AuthViewModel
import com.example.parkwiseai.viewmodel.SecurityViewModel

/**
 * Officer Account Tab (4th Officer Navigation Tab) — Officer shift badge, theme switch, settings, and sign out.
 */
@Composable
fun OfficerAccountScreen(
    authViewModel: AuthViewModel,
    securityViewModel: SecurityViewModel,
    settingsViewModel: AppSettingsViewModel,
    onOpenSettings: () -> Unit,
    onSwitchToDriver: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val authState by authViewModel.uiState.collectAsState()
    val secState by securityViewModel.uiState.collectAsState()
    val settings by settingsViewModel.uiState.collectAsState()
    val officer = authState.officer
    var showLogoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            .padding(top = 14.dp, bottom = 104.dp)
    ) {
        Text("Officer Account", style = MaterialTheme.typography.headlineLarge, color = colors.primaryText)
        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard(elevated = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(colors.primaryBlue.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, tint = colors.accentLimeOnSurface, modifier = Modifier.size(30.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(officer?.fullName ?: "Gate Security Officer", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    Text("${officer?.officerCode ?: "OFF-CM-001"}, ${officer?.organizationName ?: secState.dashboard.locationName}", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    Spacer(modifier = Modifier.height(4.dp))
                    StatusBadge(status = officer?.shiftStatus ?: secState.dashboard.shiftStatus)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Assigned Gate: ${officer?.assignedGate ?: secState.dashboard.gateNumber}", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard {
            Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            ThemeSelector(
                selectedMode = settings.themeMode,
                onSelect = { settingsViewModel.setThemeMode(it) }
            )
            Spacer(modifier = Modifier.height(14.dp))
            SecondaryButton(
                text = "App Settings & Server URL",
                leadingIcon = Icons.Rounded.Settings,
                onClick = onOpenSettings
            )
            Spacer(modifier = Modifier.height(10.dp))
            SecondaryButton(
                text = "Switch to Driver Portal",
                leadingIcon = Icons.Rounded.DirectionsCar,
                onClick = onSwitchToDriver
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = { showLogoutDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = ParkWiseDimens.ButtonShape,
            border = BorderStroke(1.2.dp, colors.error.copy(alpha = 0.6f))
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.error)
            Spacer(modifier = Modifier.width(8.dp))
            Text("End Shift & Sign Out", color = colors.error, style = MaterialTheme.typography.labelLarge)
        }
    }

    if (showLogoutDialog) {
        ConfirmationDialog(
            title = "End Shift & Sign Out?",
            message = "Sign out of the Officer Gate Desk? Pending alerts will remain assigned to your organization.",
            confirmText = "Sign Out",
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                authViewModel.logout(onLoggedOut)
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}
