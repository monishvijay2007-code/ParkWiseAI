package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AuthViewModel

/**
 * Screen 46: Officer Login — Separate authorized staff login with organization selection & role-based navigation.
 */
@Composable
fun OfficerLoginScreen(
    authViewModel: AuthViewModel,
    demoModeEnabled: Boolean = false,
    onToggleDemoMode: (Boolean) -> Unit = {},
    onOfficerSignedIn: () -> Unit,
    onSwitchToDriver: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by authViewModel.uiState.collectAsState()

    val organizations = listOf(
        "City Mall Management",
        "Phoenix Marketcity Ops (Demo)",
        "VR Chennai Smart Plaza",
        "Saveetha Smart Campus"
    )
    var orgName by remember { mutableStateOf(if (demoModeEnabled) organizations[1] else organizations[0]) }
    var officerCode by remember { mutableStateOf(if (demoModeEnabled) "OFF-CH-001" else "OFF-CM-001") }
    var password by remember { mutableStateOf(if (demoModeEnabled) "Officer@123" else "") }
    var showServerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        AppLogo(badgeText = "SECURITY PORTAL")
        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseTopBar(
            title = "Officer Sign In",
            subtitle = "Authorized gate staff access for QR & ANPR permit verification.",
            onBackClick = onSwitchToDriver
        )

        if (demoModeEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            DemoModeBanner(compact = true)
        }

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseCard(elevated = true) {
            Text("Select Organization", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(organizations) { org ->
                    FilterChip(
                        selected = orgName == org,
                        onClick = { orgName = org },
                        label = { Text(org) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            ParkWiseTextField(
                value = orgName,
                onValueChange = { orgName = it; authViewModel.clearMessages() },
                label = "Organization Name",
                placeholder = "City Mall Management"
            )
            Spacer(modifier = Modifier.height(12.dp))
            ParkWiseTextField(
                value = officerCode,
                onValueChange = { officerCode = it.uppercase(); authViewModel.clearMessages() },
                label = "Officer ID",
                placeholder = "OFF-CM-001"
            )
            Spacer(modifier = Modifier.height(12.dp))
            PasswordTextField(
                value = password,
                onValueChange = { password = it; authViewModel.clearMessages() },
                label = "Staff Password",
                placeholder = "Enter officer password"
            )

            if (state.error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(16.dp))
            ParkWiseButton(
                text = "Sign In to Gate Desk",
                isLoading = state.isLoading,
                useLimeAccent = true,
                leadingIcon = Icons.Rounded.Shield,
                onClick = {
                    authViewModel.officerLogin(orgName, officerCode, password, onOfficerSignedIn)
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Server URL", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Text(state.serverUrl, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                TextButton(onClick = {
                    authViewModel.clearServerTestStatus()
                    showServerDialog = true
                }) {
                    Icon(Icons.Rounded.Dns, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Configure", color = colors.primaryBlue, fontWeight = FontWeight.SemiBold)
                }
            }
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Demo Mode (Simulated Gate Desk)", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, modifier = Modifier.weight(1f))
                SquashToggleSwitch(checked = demoModeEnabled, onCheckedChange = onToggleDemoMode)
            }
        }
    }

    if (showServerDialog) {
        ServerConfigDialog(
            currentUrl = state.serverUrl,
            isTesting = state.isTestingServer,
            testMessage = state.serverTestMessage,
            testSuccess = state.serverTestSuccess,
            onSaveAndTest = { authViewModel.updateServerUrl(it, testConnection = true) },
            onResetDefault = { authViewModel.resetServerUrl() },
            onDismiss = { showServerDialog = false }
        )
    }
}
