package com.example.parkwiseai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.HourlyDemandPoint
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.ErrorMessageFormatter

@Composable
fun LoadingIndicator(
    message: String = "Getting things ready...",
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = colors.accentLimeOnSurface, strokeWidth = 3.dp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = message, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
    }
}

@Composable
fun ErrorMessage(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    val colors = ParkWiseTheme.colors
    val friendlyMessage = remember(message) { ErrorMessageFormatter.format(message) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ParkWiseDimens.ButtonShape,
        color = colors.error.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, colors.error.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = colors.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = friendlyMessage,
                color = colors.primaryText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(
                        text = "Retry",
                        color = colors.error,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) = EmptyState(
    title = title,
    description = description,
    actionLabel = actionLabel,
    onAction = onAction
)

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmText: String = "Confirm",
    dismissText: String = "Cancel",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) colors.error else colors.primaryBlue,
                    contentColor = Color.White
                ),
                shape = ParkWiseShapes.Chip
            ) {
                Text(confirmText, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissText, color = colors.secondaryText, maxLines = 1, softWrap = false)
            }
        },
        containerColor = colors.cardBackground,
        tonalElevation = ParkWiseElevation.Dialog,
        shape = ParkWiseDimens.CardShape,
        modifier = Modifier.coloredShadow(colors.border, ParkWiseElevation.Dialog, ParkWiseDimens.CardShape)
    )
}

@Composable
fun AIChart(
    points: List<HourlyDemandPoint>,
    modifier: Modifier = Modifier,
    selectedHour: Int? = null,
    onSelectPoint: ((HourlyDemandPoint) -> Unit)? = null
) {
    val colors = ParkWiseTheme.colors
    val reducedMotion = rememberReducedMotion()
    ParkWiseCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Predicted Occupancy",
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )
            StatusBadge(status = "FORECAST")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(194.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            var revealed by remember(points) { mutableStateOf(reducedMotion) }
            LaunchedEffect(points, reducedMotion) { revealed = true }
            points.forEach { point ->
                val targetFraction = if (revealed) (point.predictedOccupancyPct.coerceIn(8, 100)) / 100f else 0.05f
                val fraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(
                        durationMillis = if (reducedMotion) 0 else 320,
                        easing = FastOutSlowInEasing
                    ),
                    label = "bar_${point.hour}"
                )
                val isSelected = selectedHour == point.hour
                val barColor = when {
                    isSelected -> colors.accentLime
                    point.predictedOccupancyPct >= 80 -> colors.error
                    point.predictedOccupancyPct >= 60 -> colors.warning
                    else -> colors.primaryBlue
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.elevatedCard else Color.Transparent)
                        .then(
                            if (onSelectPoint != null) Modifier.clickable { onSelectPoint(point) }
                            else Modifier
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "${point.predictedOccupancyPct}%",
                        style = ParkWiseTypography.tabularPrice.copy(fontSize = 12.sp),
                        color = if (isSelected) colors.accentLimeOnSurface else colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((122 * fraction).dp)
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(barColor)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = point.label.take(2),
                        fontSize = 12.sp,
                        color = if (isSelected) colors.accentLimeOnSurface else colors.primaryText,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
