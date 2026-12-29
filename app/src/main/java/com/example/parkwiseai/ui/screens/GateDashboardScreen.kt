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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.viewmodel.SecurityViewModel

@Composable
fun GateDashboardScreen(
    securityViewModel: SecurityViewModel,
    onScanPermit: () -> Unit,
    onReviewAlerts: () -> Unit
) {
    val state by securityViewModel.uiState.collectAsState()
    val dash = state.dashboard

    LaunchedEffect(Unit) {
        securityViewModel.loadDashboard()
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
        AppLogo(darkSurface = false, badgeText = "GATE DESK")
        Spacer(modifier = Modifier.height(14.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryNavy)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(dash.locationName, color = LimeGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(dash.gateNumber, color = PureWhite, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    StatusBadge(status = dash.shiftStatus)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile("Total", "${dash.totalSpaces}", Modifier.weight(1f))
                    StatTile("Occupied", "${dash.occupiedSpaces}", Modifier.weight(1f))
                    StatTile("Available", "${dash.availableSpaces}", Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Latest Vehicle Entry", style = MaterialTheme.typography.labelLarge, color = SecondaryText)
                Text(dash.latestVehicleEntry, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = SubtleBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Manual Review Alerts", color = PrimaryNavy, fontWeight = FontWeight.SemiBold)
                    StatusBadge(status = "${dash.pendingAlerts} PENDING")
                }
            }
        }

        if (state.error != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorMessage(message = state.error!!, onRetry = { securityViewModel.loadDashboard() })
        }

        Spacer(modifier = Modifier.height(20.dp))

        PrimaryButton(
            text = "Scan permit & vehicle plate",
            onClick = onScanPermit
        )
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(
            text = "Review fraud alerts (${state.alerts.count { it.reviewStatus == "PENDING" }})",
            onClick = onReviewAlerts
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = DriverBadgeBg,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = LimeGreen, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(label, color = SubtitleLight, fontSize = 11.sp)
        }
    }
}
