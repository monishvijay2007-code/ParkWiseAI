package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.AnimatedCounterText
import com.example.parkwiseai.ui.motion.ElasticPullToRefresh
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.SecurityViewModel

/**
 * Screen 47: Officer Dashboard — Total/Occupied/Available stats, occupancy ring chart,
 * today's entries & exits, recent vehicle activity feed, pending alerts, scan CTA & shift badge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GateDashboardScreen(
    securityViewModel: SecurityViewModel,
    onScanPermit: () -> Unit,
    onReviewAlerts: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by securityViewModel.uiState.collectAsState()
    val dash = state.dashboard

    LaunchedEffect(Unit) {
        securityViewModel.loadDashboard()
        securityViewModel.loadAlerts()
    }

    val occupancyPct = if (dash.totalSpaces > 0) {
        ((dash.occupiedSpaces.toFloat() / dash.totalSpaces) * 100f).toInt().coerceIn(0, 100)
    } else 0

    ElasticPullToRefresh(
        isRefreshing = state.isLoading,
        onRefresh = {
            securityViewModel.loadDashboard()
            securityViewModel.loadAlerts()
        },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            .padding(top = 14.dp, bottom = 104.dp)
    ) {
        AppLogo(badgeText = dash.shiftStatus)
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dash.locationName, style = MaterialTheme.typography.headlineLarge, color = colors.primaryText)
                Text(dash.gateNumber, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
            }
            IconButton(onClick = { securityViewModel.loadDashboard() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = colors.primaryBlue)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Occupancy Percentage Ring Chart + 3 KPI stats
        ParkWiseCard(elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(colors.secondaryBackground, 0f, 360f, false, style = stroke)
                        drawArc(
                            color = when {
                                occupancyPct >= 85 -> colors.error
                                occupancyPct >= 65 -> colors.warning
                                else -> colors.accentLime
                            },
                            startAngle = -90f,
                            sweepAngle = 360f * (occupancyPct / 100f),
                            useCenter = false,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedCounterText(
                            count = occupancyPct,
                            suffix = "%",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Occupied", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                }
                Spacer(modifier = Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatLine("Total Bays", "${dash.totalSpaces}", colors.primaryText)
                    StatLine("Occupied", "${dash.occupiedSpaces}", colors.warning)
                    StatLine("Available", "${dash.availableSpaces}", colors.success)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Today's Entries, Exits & Pending Alerts consolidated in one card
        ParkWiseCard {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${dash.entriesToday}", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                    Text("Entries Today", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp))
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${dash.exitsToday}", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                    Text("Exits Today", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
                VerticalDivider(color = colors.border, modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp))
                Surface(
                    onClick = onReviewAlerts,
                    color = androidx.compose.ui.graphics.Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.error, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${dash.pendingAlerts}", style = MaterialTheme.typography.headlineMedium, color = colors.error)
                        Text("Alerts", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseButton(
            text = "Scan QR Permit & Number Plate",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.QrCodeScanner,
            onClick = onScanPermit
        )

        Spacer(modifier = Modifier.height(10.dp))

        SecondaryButton(
            text = "Review Pending Security Alerts (${dash.pendingAlerts})",
            leadingIcon = Icons.Rounded.Shield,
            onClick = onReviewAlerts
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text("Recent Gate Activity", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
        Spacer(modifier = Modifier.height(10.dp))

        if (dash.recentActivity.isEmpty()) {
            ParkWiseCard {
                Text("Latest Entry", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text(dash.latestVehicleEntry.ifBlank { "No recent gate activity" }, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            }
        } else {
            dash.recentActivity.forEach { act ->
                ParkWiseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(act.vehicleRegistration, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, fontWeight = FontWeight.Bold)
                            Text("${act.gateNumber}, Slot ${act.slotCode.ifBlank { "--" }}${if (!act.notes.isNullOrBlank()) ", ${act.notes}" else ""}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusBadge(status = act.actionType)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(act.loggedAt, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
    }
}

@Composable
private fun StatLine(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    val colors = ParkWiseTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
    }
}
