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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onBack: () -> Unit
) {
    val state by authViewModel.uiState.collectAsState()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        AppLogo(darkSurface = false, badgeText = "DRIVER")

        Spacer(modifier = Modifier.height(22.dp))

        AppHeader(
            title = "Welcome back",
            subtitle = "Sign in to manage bookings, permits and gate passes.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                CustomTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        authViewModel.clearMessages()
                    },
                    label = "Email address",
                    placeholder = "arjun.kumar@parkwise.demo",
                    keyboardType = KeyboardType.Email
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

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = { showForgotDialog = true }) {
                        Text("Forgot password?", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (state.error != null) {
                    ErrorMessage(message = state.error!!)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    text = "Sign in",
                    isLoading = state.isLoading,
                    onClick = { authViewModel.login(email, password, onLoginSuccess) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                SecondaryButton(
                    text = "Create account",
                    onClick = onNavigateToRegister
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LightPurple)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Demo Driver Account (Seeded in MySQL)",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrimaryNavy
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Email: arjun.kumar@parkwise.demo  •  Password: Password@123",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Server: ${state.serverUrl}",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    authViewModel.clearServerTestStatus()
                    showServerDialog = true
                }
            ) {
                Text("Server URL", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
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

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Password Recovery", fontWeight = FontWeight.Bold, color = PrimaryNavy) },
            text = {
                Text(
                    "For security, password resets are verified through your organization administrator or registered email. Contact support@parkwise.ai or sign in with your demo account.",
                    color = SecondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Got it", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = PureWhite
        )
    }
}
