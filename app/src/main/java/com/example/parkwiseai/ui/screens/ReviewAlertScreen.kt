package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.SecurityViewModel

@Composable
fun ReviewAlertScreen(
    securityViewModel: SecurityViewModel,
    onRescanPlate: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    val state by securityViewModel.uiState.collectAsState()
    val latestVer = state.lastVerification
    val activeAlert = state.selectedAlert ?: state.alerts.firstOrNull()
    var officerNotes by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        securityViewModel.loadAlerts()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Manual Review Alert",
            subtitle = "Low-confidence OCR or mismatch requires officer verification — no automatic penalty applied.",
            onBackClick = onBackToDashboard
        )

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = WarningBackground)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Warning, contentDescription = "Alert", tint = WarningText, modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = activeAlert?.riskCategory ?: latestVer?.riskCategory ?: "MANUAL REVIEW",
                        color = WarningText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = activeAlert?.reason ?: latestVer?.mismatchReason ?: "Please verify vehicle plate visually before gate action.",
                        color = WarningText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AlertDetailRow("Registered Plate", activeAlert?.registeredPlate?.ifBlank { latestVer?.registeredPlate } ?: "--")
                AlertDetailRow("Camera-Detected Plate", activeAlert?.detectedPlate?.ifBlank { latestVer?.detectedPlate } ?: "--")
                AlertDetailRow("Permit Code", activeAlert?.permitCode?.ifBlank { latestVer?.permitCode } ?: "--")
                AlertDetailRow("Permit Validity", latestVer?.permitStatus ?: "CHECK REQUIRED")
                AlertDetailRow("Review Status", activeAlert?.reviewStatus ?: "PENDING")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        CustomTextField(
            value = officerNotes,
            onValueChange = { officerNotes = it },
            label = "Officer Verification Notes",
            placeholder = "e.g. Visually confirmed plate TN01AB1234 in low light"
        )

        Spacer(modifier = Modifier.height(14.dp))

        val alertId = activeAlert?.id ?: latestVer?.fraudAlertId
        if (alertId != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimaryButton(
                    text = "Approve manually",
                    containerColor = SuccessGreen,
                    onClick = {
                        securityViewModel.submitManualReview(alertId, "APPROVED", officerNotes) {
                            onBackToDashboard()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = "Deny entry",
                    containerColor = ErrorRed,
                    onClick = {
                        securityViewModel.submitManualReview(alertId, "REJECTED", officerNotes) {
                            onBackToDashboard()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        SecondaryButton(text = "Rescan number plate", onClick = onRescanPlate)
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Return to security dashboard", onClick = onBackToDashboard)

        if (state.alerts.size > 1) {
            Spacer(modifier = Modifier.height(18.dp))
            Text("Recent Alerts", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            state.alerts.forEach { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    onClick = { securityViewModel.selectAlert(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.alertCode} • ${item.detectedPlate}", fontWeight = FontWeight.Bold, color = PrimaryNavy)
                            Text(item.reason, style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                        }
                        StatusBadge(status = item.reviewStatus)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
