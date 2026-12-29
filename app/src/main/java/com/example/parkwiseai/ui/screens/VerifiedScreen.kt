package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.SecurityViewModel

@Composable
fun VerifiedScreen(
    securityViewModel: SecurityViewModel,
    onScanNext: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    val state by securityViewModel.uiState.collectAsState()
    val result = state.lastVerification

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .background(SuccessGreen.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = "Verified",
                tint = SuccessGreen,
                modifier = Modifier.size(52.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("Permit Verified", style = MaterialTheme.typography.headlineLarge, color = PrimaryNavy, fontWeight = FontWeight.Bold)
        Text("QR signature and vehicle plate matched", color = SecondaryText)

        if (result?.staleDataWarning == true) {
            Spacer(modifier = Modifier.height(10.dp))
            ErrorMessage(message = "Stale-data warning: verified against offline cached permit. Sync when network returns.")
        }

        Spacer(modifier = Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VerifyRow("Permit Code", result?.permitCode ?: "--")
                VerifyRow("Registered Vehicle", result?.registeredPlate ?: "--")
                VerifyRow("Camera-Recognized Plate", result?.detectedPlate ?: "--")
                VerifyRow("Vehicle Match", if (result?.plateMatch == true) "EXACT MATCH" else "CHECK")
                VerifyRow("Assigned Slot", result?.assignedSlot ?: "--")
                VerifyRow("Location", result?.locationName ?: "--")
            }
        }

        if (state.successMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = LightPurple)) {
                Text(state.successMessage!!, modifier = Modifier.padding(12.dp), color = PrimaryNavy, fontWeight = FontWeight.SemiBold)
            }
        }

        if (state.error != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorMessage(message = state.error!!)
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(
                text = "Record entry",
                containerColor = SuccessGreen,
                isLoading = state.isLoading,
                onClick = {
                    if (result != null) securityViewModel.recordEntry(result.permitId, result.detectedPlate)
                },
                modifier = Modifier.weight(1f)
            )
            PrimaryButton(
                text = "Record exit",
                containerColor = PrimaryNavy,
                isLoading = state.isLoading,
                onClick = {
                    if (result != null) securityViewModel.recordExit(result.permitId, result.detectedPlate)
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        SecondaryButton(text = "Scan next permit", onClick = onScanNext)
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onBackToDashboard) {
            Text("Return to gate dashboard", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun VerifyRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
