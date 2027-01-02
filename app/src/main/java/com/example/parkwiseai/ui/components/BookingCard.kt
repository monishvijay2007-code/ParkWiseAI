package com.example.parkwiseai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.Booking
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.ParkWiseFormatters

@Composable
fun BookingCard(
    booking: Booking,
    onOpenSession: () -> Unit,
    onCancel: (() -> Unit)? = null,
    onRebook: (() -> Unit)? = null,
    onViewReceipt: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val statusNormalized = booking.status.uppercase()
    val statusLabel = statusNormalized.lowercase().replaceFirstChar { it.uppercase() }
    val statusColor = when (statusNormalized) {
        "ACTIVE", "CONFIRMED" -> colors.success
        "UPCOMING", "PENDING" -> colors.warning
        "CANCELLED", "EXPIRED" -> colors.error
        else -> colors.secondaryText
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (statusNormalized == "ACTIVE") colors.accentLime.copy(alpha = 0.42f) else colors.border
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.locationName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = booking.bookingReference,
                        style = ParkWiseTypography.technicalCode,
                        color = colors.mutedText,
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

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${booking.vehicleRegistration}, Slot ${booking.slotCode}",
                style = ParkWiseTypography.technicalCode,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${booking.bookingDate}, ${booking.startTime}–${booking.endTime} (${booking.durationHours}h)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ParkWiseFormatters.formatInr(booking.totalAmount),
                    style = ParkWiseTypography.tabularPrice,
                    color = colors.primaryText,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            if (booking.isCancellable) {
                if (onCancel != null) {
                    AdaptiveButtonRow(
                        primaryFirstWhenStacked = true,
                        primaryWeight = 1.2f,
                        secondaryWeight = 0.8f,
                        secondary = { mod ->
                            OutlinedButton(
                                onClick = onCancel,
                                modifier = mod.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.55f))
                            ) {
                                Text("Cancel", color = colors.error, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        },
                        primary = { mod ->
                            Button(
                                onClick = onOpenSession,
                                modifier = mod.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = Color.White)
                            ) {
                                Text(
                                    text = if (booking.status == "ACTIVE") "Live Session" else "View Pass",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    )
                } else {
                    Button(
                        onClick = onOpenSession,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = Color.White)
                    ) {
                        Text(
                            text = if (booking.status == "ACTIVE") "Live Session" else "View Pass",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else if (onRebook != null || onViewReceipt != null) {
                if (onRebook != null && onViewReceipt != null) {
                    AdaptiveButtonRow(
                        secondary = { mod ->
                            OutlinedButton(
                                onClick = onViewReceipt,
                                modifier = mod.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text("Receipt", color = colors.primaryText, maxLines = 1, softWrap = false)
                            }
                        },
                        primary = { mod ->
                            Button(
                                onClick = onRebook,
                                modifier = mod.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = Color.White)
                            ) {
                                Text("Rebook", maxLines = 1, softWrap = false)
                            }
                        }
                    )
                } else if (onRebook != null) {
                    Button(
                        onClick = onRebook,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlue, contentColor = Color.White)
                    ) {
                        Text("Rebook", maxLines = 1, softWrap = false)
                    }
                } else if (onViewReceipt != null) {
                    OutlinedButton(
                        onClick = onViewReceipt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text("Receipt", color = colors.primaryText, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (booking.status.equals("CANCELLED", ignoreCase = true) && booking.refundAmount > 0.0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Refund ${ParkWiseFormatters.formatInr(booking.refundAmount)} — ${booking.cancellationReason ?: "Cancelled by driver"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.success,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
