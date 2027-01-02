package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

/**
 * Screen 09: OTP Verification — 6-digit auto-advancing inputs, paste support, resend countdown & backend validation.
 */
@Composable
fun OtpVerificationScreen(
    authViewModel: AuthViewModel,
    onOtpVerified: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by authViewModel.uiState.collectAsState()
    val digits = remember { mutableStateListOf("", "", "", "", "", "") }
    val focusRequesters = remember { List(6) { FocusRequester() } }
    var resendSeconds by remember { mutableIntStateOf(45) }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000L)
            resendSeconds--
        }
    }

    val fullCode = digits.joinToString("")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Verify OTP",
            subtitle = "Enter the 6-digit code sent to ${state.recoveryIdentifier.ifBlank { "your account" }}",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (!state.demoOtpHint.isNullOrBlank()) {
            StatusChip(
                label = "Demo / Dev OTP Hint: ${state.demoOtpHint}",
                color = colors.accentLimeOnSurface
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        ParkWiseCard {
            Text("6-Digit Verification Code", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Supports direct typing or pasting a 6-digit code.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (index in 0 until 6) {
                    val value = digits[index]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .background(colors.secondaryBackground, RoundedCornerShape(14.dp))
                            .border(
                                width = if (value.isNotEmpty()) 1.6.dp else 1.dp,
                                color = if (value.isNotEmpty()) colors.primaryBlue else colors.border,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicTextField(
                            value = value,
                            onValueChange = { input ->
                                authViewModel.clearMessages()
                                val clean = input.filter { it.isDigit() }
                                if (clean.length > 1) {
                                    // Paste support
                                    clean.take(6).forEachIndexed { idx, ch -> digits[idx] = ch.toString() }
                                    focusRequesters[minOf(clean.length - 1, 5)].requestFocus()
                                } else if (clean.length == 1) {
                                    digits[index] = clean
                                    if (index < 5) focusRequesters[index + 1].requestFocus()
                                } else {
                                    digits[index] = ""
                                    if (index > 0) focusRequesters[index - 1].requestFocus()
                                }
                            },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                color = colors.primaryText,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(colors.accentLime),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequesters[index])
                        )
                    }
                }
            }

            if (state.error != null) {
                Spacer(modifier = Modifier.height(12.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(18.dp))

            ParkWiseButton(
                text = "Verify Code",
                enabled = fullCode.length == 6,
                isLoading = state.isLoading,
                onClick = { authViewModel.verifyOtp(fullCode, onOtpVerified) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (resendSeconds > 0) {
                    Text(
                        text = "Resend code in 00:${resendSeconds.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                } else {
                    TextButton(onClick = {
                        resendSeconds = 45
                        authViewModel.requestPasswordResetOtp(state.recoveryIdentifier) {}
                    }) {
                        Text("Resend OTP", color = colors.primaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
