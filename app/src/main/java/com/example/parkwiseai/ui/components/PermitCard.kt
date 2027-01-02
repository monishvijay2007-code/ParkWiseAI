package com.example.parkwiseai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.Permit
import com.example.parkwiseai.ui.theme.*

@Composable
fun DigitalPermitCard(
    permit: Permit,
    onShowQr: () -> Unit,
    onOpenDetails: () -> Unit,
    onRenew: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val statusNormalized = permit.status.uppercase()
    val statusLabel = statusNormalized.lowercase().replaceFirstChar { it.uppercase() }
    val statusColor = when (statusNormalized) {
        "ACTIVE", "APPROVED", "VERIFIED" -> colors.success
        "PENDING", "UPCOMING" -> colors.warning
        "EXPIRED", "CANCELLED", "REVOKED" -> colors.error
        else -> colors.secondaryText
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        onClick = onOpenDetails
    ) {
        Column {
            // Minimal neutral pass header with clean bottom rule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.secondaryBackground)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${permit.permitType.lowercase().replaceFirstChar { it.uppercase() }} permit",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = permit.permitCode,
                        style = ParkWiseTypography.technicalCodeLarge,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
            HorizontalDivider(color = colors.border)

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = permit.locationName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${permit.vehicleRegistration}, Slot ${permit.slotCode} (${permit.floorName}), ${permit.gateNumber}",
                    style = ParkWiseTypography.technicalCode,
                    color = colors.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Valid until ${permit.validUntil.replace("T", " ").take(16)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (onRenew != null) {
                    AdaptiveButtonRow(
                        primaryWeight = 1.25f,
                        secondaryWeight = 0.85f,
                        secondary = { mod ->
                            OutlinedButton(
                                onClick = onRenew,
                                modifier = mod.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text("Renew", color = colors.primaryText, maxLines = 1, softWrap = false)
                            }
                        },
                        primary = { mod ->
                            Button(
                                onClick = onShowQr,
                                modifier = mod.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentLime, contentColor = DarkBackground)
                            ) {
                                Text("Open QR", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                    )
                } else {
                    Button(
                        onClick = onShowQr,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentLime, contentColor = DarkBackground)
                    ) {
                        Text("Open QR", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
fun PermitCard(
    permit: Permit,
    onShowQr: () -> Unit,
    onOpenDetails: () -> Unit,
    onRenew: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) = DigitalPermitCard(
    permit = permit,
    onShowQr = onShowQr,
    onOpenDetails = onOpenDetails,
    onRenew = onRenew,
    modifier = modifier
)
