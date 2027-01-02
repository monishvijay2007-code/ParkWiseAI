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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AuthViewModel

/**
 * Screen 07: Register — Full name, email, mobile number, password strength indicator, confirm password, terms.
 */
@Composable
fun RegisterScreen(
    authViewModel: AuthViewModel,
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by authViewModel.uiState.collectAsState()
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }

    val strengthScore = remember(password) {
        var score = 0
        if (password.length >= 6) score++
        if (password.length >= 8) score++
        if (password.any { it.isUpperCase() } && password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        score
    }
    val strengthLabel = when (strengthScore) {
        0 -> ""
        1 -> "Weak"
        2 -> "Fair"
        3 -> "Good"
        else -> "Strong"
    }
    val strengthColor = when (strengthScore) {
        1 -> colors.error
        2 -> colors.warning
        3 -> colors.primaryBlue
        else -> colors.success
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        AppLogo(badgeText = "NEW DRIVER")
        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseTopBar(
            title = "Create Account",
            subtitle = "Set up your smart parking profile and register your first vehicle.",
            onBackClick = onNavigateToLogin
        )

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseCard {
            ParkWiseTextField(
                value = fullName,
                onValueChange = { fullName = it; authViewModel.clearMessages() },
                label = "Full Name",
                placeholder = "Arjun Kumar"
            )
            Spacer(modifier = Modifier.height(12.dp))
            ParkWiseTextField(
                value = email,
                onValueChange = { email = it; authViewModel.clearMessages() },
                label = "Email Address",
                placeholder = "arjun.kumar@example.com",
                keyboardType = KeyboardType.Email
            )
            Spacer(modifier = Modifier.height(12.dp))
            ParkWiseTextField(
                value = mobile,
                onValueChange = { mobile = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(15); authViewModel.clearMessages() },
                label = "Mobile Number",
                placeholder = "+91 98400 10001",
                keyboardType = KeyboardType.Phone
            )
            Spacer(modifier = Modifier.height(12.dp))
            PasswordTextField(
                value = password,
                onValueChange = { password = it; authViewModel.clearMessages() },
                label = "Password",
                placeholder = "Min 8 characters with numbers"
            )

            if (password.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (idx < strengthScore) strengthColor else colors.border)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strengthLabel, style = MaterialTheme.typography.labelSmall, color = strengthColor, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            PasswordTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; authViewModel.clearMessages() },
                label = "Confirm Password",
                placeholder = "Re-enter password",
                isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                supportingText = if (confirmPassword.isNotEmpty() && confirmPassword != password) "Passwords do not match" else null
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = acceptedTerms, onCheckedChange = { acceptedTerms = it })
                Text(
                    text = "I agree to ParkWise AI Terms of Service & Privacy Policy",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            if (state.error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(14.dp))
            ParkWiseButton(
                text = "Create Account",
                enabled = acceptedTerms,
                isLoading = state.isLoading,
                onClick = {
                    authViewModel.register(
                        fullName = fullName,
                        email = email,
                        password = password,
                        confirmPassword = confirmPassword,
                        phone = mobile,
                        onSuccess = onRegisterSuccess
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Already registered?", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
            TextButton(onClick = onNavigateToLogin) {
                Text("Sign In", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
            }
        }
    }
}
