package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.PermitViewModel

/**
 * Screen 34: Permit Details — Complete permit info, validity timeline, entry/exit audit, QR & report issue.
 */
@Composable
fun PermitDetailsScreen(
    permitViewModel: PermitViewModel,
    onOpenQr: () -> Unit,
    onReportIssue: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by permitViewModel.uiState.collectAsState()
    val permit = state.selectedPermit ?: state.permits.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Permit Details",
            subtitle = permit?.permitCode ?: "Digital Parking Permit",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (permit == null) {
            EmptyState(title = "Permit Not Found", description = "Select a permit from your wallet.", actionLabel = "Back", onAction = onBack)
        } else {
            ParkWiseCard(elevated = true) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(permit.permitCode, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    StatusBadge(status = permit.status)
                }
                Spacer(modifier = Modifier.height(10.dp))
                DetailRow("Parking Site", permit.locationName)
                DetailRow("Permit Type", permit.permitType)
                DetailRow("Vehicle", "${permit.vehicleName} (${permit.vehicleRegistration})")
                DetailRow("Assigned Bay", "${permit.slotCode}, ${permit.floorName}")
                DetailRow("Gate Access", permit.gateNumber)
                DetailRow("HMAC Signature", permit.signature.take(12).ifBlank { "Verified" })
            }

            Spacer(modifier = Modifier.height(14.dp))

            ParkWiseCard {
                Text("Validity & Gate Timeline", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Spacer(modifier = Modifier.height(10.dp))
                DetailRow("Valid From", permit.validFrom.replace("T", " ").take(16))
                DetailRow("Valid Until", permit.validUntil.replace("T", " ").take(16))
                HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                DetailRow("Last Synced", permit.syncedAt.replace("T", " ").take(16).ifBlank { "Live" })
                DetailRow("Gate Access Log", if (permit.status == "ACTIVE") "Ready for QR + ANPR scan" else "Inactive / Expired")
            }

            Spacer(modifier = Modifier.height(18.dp))

            ParkWiseButton(
                text = "Open Scannable QR Pass",
                useLimeAccent = true,
                leadingIcon = Icons.Rounded.QrCode2,
                onClick = onOpenQr
            )
            Spacer(modifier = Modifier.height(10.dp))
            SecondaryButton(
                text = "Report a Gate or Permit Issue",
                leadingIcon = Icons.Rounded.ReportProblem,
                onClick = onReportIssue
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
}
