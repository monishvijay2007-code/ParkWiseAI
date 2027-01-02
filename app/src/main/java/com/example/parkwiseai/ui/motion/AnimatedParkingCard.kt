package com.example.parkwiseai.ui.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.MapStation
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.ui.components.ParkingLocationCard
import com.example.parkwiseai.ui.components.StatusChip
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Animated wrapper for ParkingLocationCard adding press-scale micro-interaction & staggered entrance.
 */
@Composable
fun AnimatedParkingCard(
    location: ParkingLocation,
    index: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "parking_card_scale"
    )

    StaggeredRevealItem(index = index, modifier = modifier) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        ) {
            ParkingLocationCard(
                location = location,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                onClick = onClick
            )
        }
    }
}

/**
 * Reusable Animated Card for OpenStreetMap-sourced EV Charging, Fuel, and Vehicle Service stations.
 * Displays ONLY verified source metadata; never fabricates charger availability, power, or fuel prices.
 */
@Composable
fun AnimatedStationCard(
    station: MapStation,
    index: Int,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onViewDetails: () -> Unit,
    onViewOnMap: () -> Unit,
    onNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "station_card_scale"
    )

    val (accentColor, icon, badgeLabel) = when {
        station.category == "ev_charging" -> Triple(Color(0xFFA855F7), Icons.Rounded.EvStation, "EV CHARGER")
        station.category == "service" -> Triple(Color(0xFF94A3B8), Icons.Rounded.Build, "SERVICE")
        station.isCngOnlyOrPrimary -> Triple(Color(0xFF06B6D4), Icons.Rounded.PropaneTank, "CNG")
        else -> Triple(Color(0xFFF97316), Icons.Rounded.LocalGasStation, "FUEL")
    }

    StaggeredRevealItem(index = index, modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(ParkWiseDimens.CardShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onViewDetails
                ),
            shape = ParkWiseDimens.CardShape,
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = badgeLabel, tint = accentColor, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusChip(label = badgeLabel, color = accentColor)
                            Text(
                                text = "${station.distanceKm} km",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentLimeOnSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = station.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.primaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = listOfNotNull(
                            station.brand?.takeIf { it.isNotBlank() && !station.displayTitle.contains(it, true) },
                            station.operatorName?.takeIf { it.isNotBlank() && !station.displayTitle.contains(it, true) },
                            station.address?.takeIf { it.isNotBlank() }
                        ).joinToString(", ")
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = {
                        MicroHaptics.toggle(haptic)
                        onToggleSave()
                    }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isSaved) "Remove saved station" else "Save station",
                            tint = if (isSaved) colors.error else colors.secondaryText
                        )
                    }
                }

                // Authentic known tags strip (only displayed if actually present in OSM source)
                val infoTags = buildList {
                    if (station.category == "ev_charging") {
                        station.connectors.take(3).forEach { add(it) }
                        station.powerKw?.takeIf { it.isNotBlank() }?.let { add(it) }
                        station.capacity?.takeIf { it.isNotBlank() }?.let { add("$it points") }
                    } else if (station.category == "fuel") {
                        if (station.fuelPetrol == true) add("Petrol")
                        if (station.fuelDiesel == true) add("Diesel")
                        if (station.fuelCng == true) add("CNG")
                    }
                    station.openingHours?.takeIf { it.isNotBlank() }?.let { add(it) }
                }

                if (infoTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        infoTags.take(3).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.secondaryBackground,
                                border = BorderStroke(0.8.dp, colors.border)
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 11.sp,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (station.category == "ev_charging") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Live availability unavailable — Source: ${station.source}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onViewOnMap,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View on Map", fontSize = 13.sp, color = colors.primaryText, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = onNavigate,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directions", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
