package com.example.parkwiseai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.ui.theme.*
import com.example.parkwiseai.utils.ParkWiseFormatters
import java.util.Locale

@Composable
fun ParkingLocationCard(
    location: ParkingLocation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val colors = ParkWiseTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(ParkWiseDimens.CardShape)
            .clickable(onClick = onClick),
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = location.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (location.isSimulated) {
                            StatusBadge(status = "DEMO")
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = location.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onToggleFavorite != null) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Save parking",
                            tint = if (isFavorite) colors.error else colors.secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvailabilityBadge(available = location.availableSpaces, total = location.totalCapacity)
                Text(
                    text = "${String.format(Locale.US, "%.1f", location.rating)} rating",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ParkWiseFormatters.formatDistanceKm(location.distanceKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                    if (location.supportsEv) {
                        Icon(Icons.Rounded.EvStation, contentDescription = "EV charging", tint = colors.mutedText, modifier = Modifier.size(16.dp))
                    }
                    if (location.isCovered) {
                        Icon(Icons.Rounded.Roofing, contentDescription = "Covered parking", tint = colors.mutedText, modifier = Modifier.size(16.dp))
                    }
                    if (location.is24Hours) {
                        Text("24h", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, fontWeight = FontWeight.Medium)
                    }
                }
                Text(
                    text = ParkWiseFormatters.formatInrPerHour(location.hourlyRate),
                    style = ParkWiseTypography.tabularPrice.copy(fontSize = 15.sp),
                    color = colors.primaryText,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun ParkingCard(
    location: ParkingLocation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) = ParkingLocationCard(location = location, onClick = onClick, modifier = modifier)
