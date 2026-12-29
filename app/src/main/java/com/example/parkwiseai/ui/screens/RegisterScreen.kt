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
fun RegisterScreen(
    authViewModel: AuthViewModel,
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val state by authViewModel.uiState.collectAsState()
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        AppLogo(darkSurface = false, badgeText = "NEW DRIVER")
        Spacer(modifier = Modifier.height(18.dp))

        AppHeader(
            title = "Create account",
            subtitle = "Register once to book spaces and receive digital QR permits.",
            onBackClick = onNavigateToLogin
        )

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                CustomTextField(
                    value = fullName,
                    onValueChange = { fullName = it; authViewModel.clearMessages() },
                    label = "Full name",
                    placeholder = "e.g. Priya Sundaram"
                )
                Spacer(modifier = Modifier.height(12.dp))
                CustomTextField(
                    value = email,
                    onValueChange = { email = it; authViewModel.clearMessages() },
                    label = "Email address",
                    placeholder = "name@example.com",
                    keyboardType = KeyboardType.Email
                )
                Spacer(modifier = Modifier.height(12.dp))
                PasswordTextField(
                    value = password,
                    onValueChange = { password = it; authViewModel.clearMessages() },
                    label = "Password",
                    placeholder = "Minimum 6 characters"
                )
                Spacer(modifier = Modifier.height(12.dp))
                PasswordTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; authViewModel.clearMessages() },
                    label = "Confirm password",
                    placeholder = "Re-enter password"
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (state.error != null) {
                    ErrorMessage(message = state.error!!)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    text = "Continue",
                    isLoading = state.isLoading,
                    onClick = {
                        authViewModel.register(fullName, email, password, confirmPassword, onRegisterSuccess)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Already registered?", color = SecondaryText)
            TextButton(onClick = onNavigateToLogin) {
                Text("Sign in", color = PrimaryBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}
