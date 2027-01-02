package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.SquashToggleSwitch
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AuthViewModel

/**
 * Screen 06: Login — Email or mobile, password toggle, remember session, forgot password, server URL & demo mode.
 */
@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    rememberSession: Boolean = true,
    onRememberSessionChange: (Boolean) -> Unit = {},
    demoModeEnabled: Boolean = false,
    onToggleDemoMode: (Boolean) -> Unit = {},
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onForgotPassword: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by authViewModel.uiState.collectAsState()
    var identifier by remember { mutableStateOf(if (demoModeEnabled) "arjun.kumar@parkwise.demo" else "") }
    var password by remember { mutableStateOf(if (demoModeEnabled) "Password@123" else "") }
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
        AppLogo(badgeText = "DRIVER")
        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseTopBar(
            title = "Sign In",
            subtitle = "Access reservations, digital QR passes, and live parking sessions.",
            onBackClick = onBack
        )

        if (demoModeEnabled) {
            Spacer(modifier = Modifier.height(12.dp))
            DemoModeBanner(compact = true)
        }

        Spacer(modifier = Modifier.height(18.dp))

        ParkWiseCard {
            ParkWiseTextField(
                value = identifier,
                onValueChange = {
                    identifier = it
                    authViewModel.clearMessages()
                },
                label = "Email or Mobile Number",
                placeholder = "arjun.kumar@parkwise.demo or 9840010001",
                keyboardType = KeyboardType.Email,
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = colors.secondaryText) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            PasswordTextField(
                value = password,
                onValueChange = {
                    password = it
                    authViewModel.clearMessages()
                },
                label = "Password",
                placeholder = "Enter your password"
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = rememberSession,
                        onCheckedChange = onRememberSessionChange
                    )
                    Text("Remember me", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                }
                TextButton(onClick = onForgotPassword) {
                    Text("Forgot password?", color = colors.primaryBlue, fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.error != null) {
                Spacer(modifier = Modifier.height(6.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(14.dp))

            ParkWiseButton(
                text = "Sign In",
                isLoading = state.isLoading,
                onClick = { authViewModel.login(identifier, password, onLoginSuccess) }
            )

            if (demoModeEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryButton(
                    text = "Quick Fill Demo Driver Credentials",
                    onClick = {
                        identifier = "arjun.kumar@parkwise.demo"
                        password = "Password@123"
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Connectivity & Demo Bar
        ParkWiseCard(elevated = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Backend Connection", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Text(state.serverUrl, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                TextButton(onClick = {
                    authViewModel.clearServerTestStatus()
                    showServerDialog = true
                }) {
                    Icon(Icons.Rounded.Dns, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Server URL", color = colors.primaryBlue, fontWeight = FontWeight.SemiBold)
                }
            }
            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Demo Mode (Simulated Chennai Data)", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, modifier = Modifier.weight(1f))
                SquashToggleSwitch(checked = demoModeEnabled, onCheckedChange = onToggleDemoMode)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("New to ParkWise AI?", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
            TextButton(onClick = onNavigateToRegister) {
                Text("Create account", color = colors.accentLimeOnSurface, fontWeight = FontWeight.Bold)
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
