package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.AuthViewModel

@Composable
fun OfficerLoginScreen(
    authViewModel: AuthViewModel,
    onOfficerSignedIn: () -> Unit,
    onSwitchToDriver: () -> Unit
) {
    val state by authViewModel.uiState.collectAsState()
    var orgName by remember { mutableStateOf("City Mall Management") }
    var officerId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showServerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryNavy)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        AppLogo(darkSurface = true, badgeText = "SECURITY")
        Spacer(modifier = Modifier.height(22.dp))

        AppHeader(
            title = "Officer Sign In",
            subtitle = "Gate verification desk & fraud monitoring portal",
            onBackClick = onSwitchToDriver,
            darkSurface = true
        )

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                CustomTextField(
                    value = orgName,
                    onValueChange = { orgName = it; authViewModel.clearMessages() },
                    label = "Organization name",
                    placeholder = "City Mall Management"
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomTextField(
                    value = officerId,
                    onValueChange = { officerId = it.uppercase(); authViewModel.clearMessages() },
                    label = "Officer ID",
                    placeholder = "e.g. OFF-CM-001"
                )
                Spacer(modifier = Modifier.height(12.dp))
                PasswordTextField(
                    value = password,
                    onValueChange = { password = it; authViewModel.clearMessages() },
                    label = "Password",
                    placeholder = "Enter officer password"
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (state.error != null) {
                    ErrorMessage(message = state.error!!)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    text = "Sign in to gate desk",
                    useLimeStyle = true,
                    isLoading = state.isLoading,
                    onClick = {
                        authViewModel.officerLogin(orgName, officerId, password, onOfficerSignedIn)
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryButton(
                    text = "Driver sign in",
                    onClick = onSwitchToDriver
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DriverBadgeBg)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Demo Officer Credentials (Seeded)", color = LimeGreen, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Org: City Mall Management  •  ID: OFF-CM-001  •  Pass: Officer@123",
                    color = SubtitleLight,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                text = "Server: ${state.serverUrl}",
                style = MaterialTheme.typography.bodySmall,
                color = SubtitleLight,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    authViewModel.clearServerTestStatus()
                    showServerDialog = true
                }
            ) {
                Text("Server URL", color = LimeGreen, fontWeight = FontWeight.SemiBold)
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
