package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.SecurityViewModel

/**
 * Screen 50: Permit Mismatch Alert — Red/amber warning screen with character-level plate diff highlighting,
 * expired/invalid notices, Rescan, Manual Review decision, and Record Incident (never auto-approves).
 */
@Composable
fun ReviewAlertScreen(
    securityViewModel: SecurityViewModel,
    onRescanPlate: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val state by securityViewModel.uiState.collectAsState()
    val verification = state.lastVerification
    val alert = state.selectedAlert ?: state.alerts.firstOrNull()

    var officerNotes by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        securityViewModel.loadAlerts()
    }

    val regPlate = (verification?.registeredPlate?.ifBlank { null } ?: alert?.registeredPlate ?: "TN01AB1234").uppercase()
    val detPlate = (verification?.detectedPlate?.ifBlank { null } ?: alert?.detectedPlate ?: "TN01AB1284").uppercase()
    val reason = verification?.mismatchReason ?: alert?.reason ?: "Verification mismatch — manual officer inspection required."
    val permitStatus = verification?.permitStatus ?: "ALERT"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            .padding(top = 14.dp, bottom = 104.dp)
    ) {
        ParkWiseTopBar(
            title = "Security Alerts",
            subtitle = "Hold barrier until officer completes visual verification",
            onBackClick = onBackToDashboard
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Red / Amber Warning Hero Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ParkWiseDimens.CardShape,
            color = colors.error.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, colors.error.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GppBad, contentDescription = null, tint = colors.error, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("PERMIT MISMATCH / HOLD GATE", style = MaterialTheme.typography.titleMedium, color = colors.error, fontWeight = FontWeight.ExtraBold)
                        Text("Status: $permitStatus, Auto-approval disabled", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(reason, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Character-level Plate Diff Card
        ParkWiseCard(elevated = true) {
            Text("Plate Comparison (Differing Characters Highlighted)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("REGISTERED", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(regPlate, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.success, letterSpacing = 1.sp)
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.error.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("DETECTED", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = buildAnnotatedString {
                                detPlate.forEachIndexed { idx, ch ->
                                    val differs = idx >= regPlate.length || regPlate[idx] != ch
                                    withStyle(
                                        SpanStyle(
                                            color = if (differs) colors.error else colors.primaryText,
                                            background = if (differs) colors.error.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    ) {
                                        append(ch)
                                    }
                                }
                            },
                            fontSize = 18.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            ParkWiseTextField(
                value = officerNotes,
                onValueChange = { officerNotes = it },
                label = "Officer Inspection Notes (Required for Review)",
                placeholder = "e.g., Visually verified RC card / muddy plate digit 3 vs 8",
                singleLine = false,
                maxLines = 3
            )

            if (state.successMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                StatusChip(label = state.successMessage!!, color = colors.success)
            }
            if (state.error != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorMessage(message = state.error!!)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ParkWiseButton(
                    text = "Reject Entry",
                    containerColor = colors.error,
                    isLoading = state.isLoading,
                    onClick = {
                        val id = verification?.fraudAlertId ?: alert?.id ?: 0
                        if (id > 0) {
                            securityViewModel.submitManualReview(id, "REJECTED", officerNotes.ifBlank { "Rejected at gate" }) {}
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                ParkWiseButton(
                    text = "Manual Approve",
                    enabled = officerNotes.trim().length >= 4,
                    isLoading = state.isLoading,
                    onClick = {
                        val id = verification?.fraudAlertId ?: alert?.id ?: 0
                        if (id > 0) {
                            securityViewModel.submitManualReview(id, "APPROVED", officerNotes) {}
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SecondaryButton(
                    text = "Rescan Plate",
                    leadingIcon = Icons.Rounded.QrCodeScanner,
                    onClick = onRescanPlate,
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "Record Incident",
                    leadingIcon = Icons.Rounded.Report,
                    onClick = {
                        securityViewModel.recordIncident(
                            permitCode = verification?.permitCode ?: alert?.permitCode,
                            registeredPlate = regPlate,
                            detectedPlate = detPlate,
                            reason = reason,
                            notes = officerNotes.ifBlank { "Security incident logged by gate officer" }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.alerts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(18.dp))
            Text("All Security Alerts (${state.alerts.size})", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            state.alerts.forEach { item ->
                ParkWiseCard(onClick = { securityViewModel.selectAlert(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.alertCode}, ${item.detectedPlate}", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text(item.reason, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, maxLines = 2)
                        }
                        StatusBadge(status = item.reviewStatus)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
