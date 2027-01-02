package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.BookingViewModel

/**
 * Screen 28: Payment Failed — Clear error explanation, retry payment, change payment method, or return.
 */
@Composable
fun PaymentFailedScreen(
    bookingViewModel: BookingViewModel,
    onRetryPayment: () -> Unit,
    onChangeMethod: () -> Unit,
    onReturnToBooking: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by bookingViewModel.uiState.collectAsState()
    val outcome = state.lastPaymentOutcome

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(colors.error.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(52.dp))
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Payment Failed", style = MaterialTheme.typography.headlineLarge, color = colors.primaryText)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = outcome?.failureReason ?: "We couldn't complete your parking checkout or the slot was reserved by another driver.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.secondaryText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        ParkWiseCard {
            Text("Recovery Options", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "1. Verify your chosen parking slot is still available.\n2. Retry with UPI, Card, or Pay at Parking Gate.\n3. No amount has been deducted.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        ParkWiseButton(
            text = "Retry Payment",
            leadingIcon = Icons.Rounded.Refresh,
            onClick = onRetryPayment
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Change Payment Method", onClick = onChangeMethod)
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Return to Booking Review", onClick = onReturnToBooking)
    }
}
