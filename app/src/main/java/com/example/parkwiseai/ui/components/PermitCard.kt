package com.example.parkwiseai.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.Permit
import com.example.parkwiseai.ui.theme.*

@Composable
fun PermitCard(
    permit: Permit,
    onShowQr: () -> Unit,
    onViewDetails: () -> Unit,
    onRenew: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = permit.locationName,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${permit.permitCode} • ${permit.permitType}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
                StatusBadge(status = permit.status)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Vehicle: ${permit.vehicleRegistration} • Slot ${permit.slotCode} (${permit.floorName})",
                style = MaterialTheme.typography.bodyMedium,
                color = PrimaryNavy
            )
            Text(
                text = "Valid until: ${permit.validUntil.take(16)}",
                style = MaterialTheme.typography.labelMedium,
                color = SecondaryText
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onShowQr,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy)
                ) {
                    Text("Show QR", color = LimeGreen, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Details", color = PrimaryNavy)
                }
                if (onRenew != null && permit.status in listOf("EXPIRED", "ACTIVE")) {
                    TextButton(onClick = onRenew) {
                        Text("Renew", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
