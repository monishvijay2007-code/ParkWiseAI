package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AuthViewModel

/**
 * Screen 10: Reset Password — New password, confirm password, live requirement checks & confirmation.
 */
@Composable
fun ResetPasswordScreen(
    authViewModel: AuthViewModel,
    onResetComplete: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by authViewModel.uiState.collectAsState()
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isCompleted by remember { mutableStateOf(false) }

    val hasLength = newPassword.length >= 8
    val hasUpper = newPassword.any { it.isUpperCase() }
    val hasNumber = newPassword.any { it.isDigit() }
    val matches = newPassword.isNotEmpty() && newPassword == confirmPassword

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Reset Password",
            subtitle = "Choose a strong new password for your ParkWise account.",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (isCompleted) {
            ParkWiseCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedSuccessBadge()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Password Updated!", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your password has been securely updated. You can now sign in with your new credentials.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    ParkWiseButton(text = "Back to Sign In", onClick = onResetComplete, useLimeAccent = true)
                }
            }
        } else {
            ParkWiseCard {
                PasswordTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; authViewModel.clearMessages() },
                    label = "New Password",
                    placeholder = "At least 8 characters"
                )
                Spacer(modifier = Modifier.height(12.dp))
                PasswordTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; authViewModel.clearMessages() },
                    label = "Confirm New Password",
                    placeholder = "Re-enter new password"
                )

                Spacer(modifier = Modifier.height(14.dp))
                RequirementRow("At least 8 characters", hasLength)
                RequirementRow("Contains an uppercase letter", hasUpper)
                RequirementRow("Contains at least one number", hasNumber)
                RequirementRow("Passwords match", matches)

                if (state.error != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ErrorMessage(message = state.error!!)
                }

                Spacer(modifier = Modifier.height(18.dp))
                ParkWiseButton(
                    text = "Update Password",
                    enabled = hasLength && matches,
                    isLoading = state.isLoading,
                    onClick = {
                        authViewModel.resetPassword(newPassword, confirmPassword) {
                            isCompleted = true
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun RequirementRow(text: String, met: Boolean) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) colors.success else colors.secondaryText,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = if (met) colors.primaryText else colors.secondaryText)
    }
}
