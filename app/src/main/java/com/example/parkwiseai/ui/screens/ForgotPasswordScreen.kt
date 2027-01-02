package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AuthViewModel

/**
 * Screen 08: Forgot Password — Email or mobile recovery and OTP request.
 */
@Composable
fun ForgotPasswordScreen(
    authViewModel: AuthViewModel,
    onOtpSent: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by authViewModel.uiState.collectAsState()
    var identifier by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Forgot Password",
            subtitle = "We'll send a 6-digit verification code to reset your password.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(24.dp))

        ParkWiseCard {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(colors.primaryBlue.copy(alpha = 0.16f), ParkWiseDimens.ButtonShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.LockReset, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("Account Recovery", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enter your registered email address or 10-digit Indian mobile number.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(16.dp))
            ParkWiseTextField(
                value = identifier,
                onValueChange = { identifier = it; authViewModel.clearMessages() },
                label = "Email or Mobile Number",
                placeholder = "arjun.kumar@parkwise.demo",
                keyboardType = KeyboardType.Email
            )

            if (state.error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(18.dp))
            ParkWiseButton(
                text = "Send Verification Code",
                isLoading = state.isLoading,
                onClick = { authViewModel.requestPasswordResetOtp(identifier, onOtpSent) }
            )
        }
    }
}
