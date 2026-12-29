package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.QRCodeGenerator
import com.example.parkwiseai.viewmodel.PermitViewModel

@Composable
fun QRPermitScreen(
    permitViewModel: PermitViewModel,
    onViewSession: () -> Unit,
    onPermitDetails: () -> Unit,
    onBack: () -> Unit
) {
    val state by permitViewModel.uiState.collectAsState()
    val permit = state.selectedPermit ?: state.permits.firstOrNull()

    val qrContent = remember(permit) {
        permit?.qrPayload?.ifBlank {
            "PARKWISE|${permit.permitCode}|${permit.vehicleRegistration}|${permit.slotCode}|${permit.validUntil}|${permit.signature}"
        } ?: ""
    }

    val qrBitmap = remember(qrContent) {
        if (qrContent.isNotBlank()) QRCodeGenerator.generateQrBitmap(qrContent, 640) else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimaryNavy)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppHeader(
            title = "QR Entry Permit",
            subtitle = "Scan at the gate for dual QR + ANPR verification",
            onBackClick = onBack,
            darkSurface = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (permit == null) {
            EmptyStateCard(
                title = "No active permit selected",
                description = "Go to My Permits to select or apply for a digital permit.",
                actionLabel = "Back",
                onAction = onBack
            )
            return
        }

        if (state.isOfflineCache) {
            Surface(
                color = WarningBackground,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Offline signed QR pass displayed from encrypted cache. Sync online for latest status.",
                    modifier = Modifier.padding(10.dp),
                    color = WarningText,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = permit.permitCode,
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryNavy,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(status = permit.status)
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Scannable QR Permit ${permit.permitCode}",
                        modifier = Modifier.size(230.dp)
                    )
                } else {
                    Text("Generating QR code...", color = SecondaryText)
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = SubtleBorder)
                Spacer(modifier = Modifier.height(12.dp))

                QrDetailRow("Vehicle", permit.vehicleRegistration)
                QrDetailRow("Parking Slot", "${permit.slotCode} (${permit.floorName})")
                QrDetailRow("Location", permit.locationName)
                QrDetailRow("Valid Until", permit.validUntil.take(16))
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        PrimaryButton(
            text = "View active session",
            useLimeStyle = true,
            onClick = onViewSession
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(
            text = "Permit details",
            onClick = onPermitDetails
        )
    }
}

@Composable
private fun QrDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = SecondaryText, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, color = PrimaryNavy, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
