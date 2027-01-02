package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.SecurityViewModel

/**
 * Screen 49: Permit Verified — Animated green success check, registered vs detected plate confirmation,
 * bay details, Record Entry / Record Exit, and Scan Next Vehicle.
 */
@Composable
fun VerifiedScreen(
    securityViewModel: SecurityViewModel,
    onScanNext: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by securityViewModel.uiState.collectAsState()
    val res = state.lastVerification

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        AnimatedSuccessBadge(color = colors.success)
        Spacer(modifier = Modifier.height(16.dp))
        StatusChip(label = "PERMIT VERIFIED, GATE AUTHORIZED", color = colors.success, icon = Icons.Rounded.CheckCircleOutline)
        Spacer(modifier = Modifier.height(10.dp))
        Text(res?.registeredPlate ?: "TN01AB1234", style = MaterialTheme.typography.displaySmall, color = colors.primaryText)
        Text("Registered & detected plates match", style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)

        Spacer(modifier = Modifier.height(18.dp))

        if (res?.staleDataWarning == true) {
            OfflineBanner("Verified using cached offline permit — sync with server once reconnected.")
            Spacer(modifier = Modifier.height(12.dp))
        }

        ParkWiseCard(elevated = true) {
            VerifiedPair("Permit Code", res?.permitCode ?: "--")
            VerifiedPair("Status", res?.permitStatus ?: "ACTIVE")
            VerifiedPair("Registered Plate", res?.registeredPlate ?: "--")
            VerifiedPair("Detected Plate", res?.detectedPlate ?: "--")
            VerifiedPair("Assigned Slot", res?.assignedSlot ?: "--")
            VerifiedPair("Parking Hub", res?.locationName ?: "--")
        }

        if (state.successMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            StatusChip(label = state.successMessage!!, color = colors.success, icon = Icons.Rounded.CheckCircle)
        }
        if (state.error != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorMessage(message = state.error!!)
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ParkWiseButton(
                text = "Record Entry",
                useLimeAccent = true,
                leadingIcon = Icons.AutoMirrored.Rounded.Login,
                isLoading = state.isLoading,
                onClick = {
                    if (res != null) securityViewModel.recordEntry(res.permitId, res.registeredPlate)
                },
                modifier = Modifier.weight(1f)
            )
            ParkWiseButton(
                text = "Record Exit",
                leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                isLoading = state.isLoading,
                onClick = {
                    if (res != null) securityViewModel.recordExit(res.permitId, res.registeredPlate)
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        SecondaryButton(text = "Scan Next Vehicle", leadingIcon = Icons.Rounded.QrCodeScanner, onClick = onScanNext)
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Back to Officer Dashboard", onClick = onBackToDashboard)
    }
}

@Composable
private fun VerifiedPair(label: String, value: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
}
