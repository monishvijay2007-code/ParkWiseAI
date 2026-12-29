package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.PermitViewModel

@Composable
fun PermitDetailsScreen(
    permitViewModel: PermitViewModel,
    onOpenQr: () -> Unit,
    onReportIssue: () -> Unit,
    onBack: () -> Unit
) {
    val state by permitViewModel.uiState.collectAsState()
    val permit = state.selectedPermit ?: state.permits.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        AppHeader(
            title = "Permit Details",
            subtitle = permit?.permitCode ?: "Digital Permit Record",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (permit == null) {
            EmptyStateCard(
                title = "Permit not found",
                description = "Return to My Permits to choose a permit.",
                actionLabel = "Back",
                onAction = onBack
            )
            return
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(permit.permitCode, style = MaterialTheme.typography.titleLarge, color = PrimaryNavy, fontWeight = FontWeight.Bold)
                    StatusBadge(status = permit.status)
                }
                HorizontalDivider(color = SubtleBorder)
                PermitInfoRow("Vehicle", "${permit.vehicleName} (${permit.vehicleRegistration})")
                PermitInfoRow("Permit Type", permit.permitType)
                PermitInfoRow("Valid From", permit.validFrom.take(16))
                PermitInfoRow("Valid Until", permit.validUntil.take(16))
                PermitInfoRow("Parking Location", permit.locationName)
                PermitInfoRow("Parking Floor", permit.floorName)
                PermitInfoRow("Assigned Slot", permit.slotCode)
                PermitInfoRow("Gate Number", permit.gateNumber)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        PrimaryButton(text = "Open QR code", onClick = onOpenQr)
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(text = "Report an issue", onClick = onReportIssue)
    }
}

@Composable
private fun PermitInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
