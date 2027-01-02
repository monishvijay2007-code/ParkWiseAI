package com.example.parkwiseai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.ui.vehicle.*

/**
 * Minimalist Compact Registered Vehicle Card displaying an optimised photorealistic transparent thumbnail.
 * - Zero overlays or stacked badges covering the vehicle artwork.
 * - Subtle typographic "Default" label and single 3-dot overflow menu with monochrome icons.
 */
@Composable
fun CompactRegisteredVehicleCard(
    vehicle: Vehicle,
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
    onClick: () -> Unit = {},
    onViewDetails: () -> Unit = {},
    onEdit: () -> Unit = {},
    onSetDefault: () -> Unit = {},
    onParkingHistory: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val resolved = remember(vehicle, context) { VehicleAssetResolver.resolve(vehicle, context) }
    var menuExpanded by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.primaryBlue.copy(alpha = 0.65f) else colors.border,
        animationSpec = ParkWiseMotion.cardSelectTween(reducedMotion),
        label = "compact_vehicle_border"
    )

    val title = vehicle.vehicleName.ifBlank {
        listOf(vehicle.brand, vehicle.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Vehicle" }
    }
    val fuelLabel = vehicle.fuelType.ifBlank { if (resolved.isElectric) "ELECTRIC" else "PETROL" }
        .lowercase().replaceFirstChar { it.uppercase() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(if (isFocused) 1.25.dp else 1.dp, borderColor),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT: Crisp, completely unobstructed photorealistic thumbnail
            Box(
                modifier = Modifier
                    .width(98.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.secondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                VehicleStudioVisual(
                    vehicle = vehicle,
                    angle = VehicleAngle.FRONT_3Q,
                    useThumbnail = true,
                    showStudioLighting = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (resolved.customPhotoPath != null) 0.dp else 4.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // CENTRE: Model name, plate, clean colour & fuel text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(5.dp))

                IndianRegistrationPlate(
                    registrationNumber = vehicle.registrationNumber,
                    isElectric = resolved.isElectric,
                    compact = true
                )

                Spacer(modifier = Modifier.height(5.dp))

                val meta = listOf(
                    vehicle.color.ifBlank { resolved.designId.displayName },
                    fuelLabel
                ).filter { it.isNotBlank() }.joinToString(", ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // RIGHT: Subtle text "Default" label + monochrome 3-dot overflow menu
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (vehicle.isDefault) {
                    Text(
                        text = "Default",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentLimeOnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Vehicle options",
                            tint = colors.mutedText
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.elevatedCard
                    ) {
                        DropdownMenuItem(
                            text = { Text("View Details", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, tint = colors.mutedText) },
                            onClick = { menuExpanded = false; onViewDetails() }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Vehicle", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.mutedText) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        if (!vehicle.isDefault) {
                            DropdownMenuItem(
                                text = { Text("Set as Default", color = colors.primaryText) },
                                leadingIcon = { Icon(Icons.Rounded.StarOutline, contentDescription = null, tint = colors.mutedText) },
                                onClick = { menuExpanded = false; onSetDefault() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Parking History", color = colors.primaryText) },
                            leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, tint = colors.mutedText) },
                            onClick = { menuExpanded = false; onParkingHistory() }
                        )
                        HorizontalDivider(color = colors.border)
                        DropdownMenuItem(
                            text = { Text("Remove Vehicle", color = colors.error, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error) },
                            onClick = { menuExpanded = false; onRemove() }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Backward-compatible wrapper delegating legacy VehicleCard usages to [CompactRegisteredVehicleCard].
 */
@Composable
fun VehicleCard(
    vehicle: Vehicle,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    CompactRegisteredVehicleCard(
        vehicle = vehicle,
        modifier = modifier,
        isFocused = isSelected,
        onClick = { onClick?.invoke() },
        onViewDetails = { onClick?.invoke() },
        onEdit = { onEdit?.invoke() },
        onRemove = { onDelete?.invoke() }
    )
}
