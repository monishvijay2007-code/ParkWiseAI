package com.example.parkwiseai.ui.vehicle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.ui.components.AppLogo
import com.example.parkwiseai.ui.components.StatusChip
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Compact realistic Indian HSRP-style registration plate pill.
 * Formats normalized plates (`TN01AB1234`) into readable spaced form (`TN 01 AB 1234`)
 * without mutating the underlying database value.
 * White plate with dark ink for ICE/Hybrid, emerald green plate with white ink for EVs.
 */
@Composable
fun IndianRegistrationPlate(
    registrationNumber: String,
    isElectric: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val formatted = remember(registrationNumber) {
        val clean = registrationNumber.trim()
        if (clean.isEmpty()) "TN 01 AB 1234" else IndianPlateFormatter.formatForDisplay(clean)
    }
    val plateBg = if (isElectric) Color(0xFF14532D) else Color(0xFFF8FAFC)
    val plateInk = if (isElectric) Color.White else Color(0xFF0F172A)
    val borderColor = if (isElectric) Color(0xFF22C55E).copy(alpha = 0.55f) else Color(0xFFCBD5E1)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 7.dp else 9.dp))
            .background(plateBg)
            .border(1.dp, borderColor, RoundedCornerShape(if (compact) 7.dp else 9.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Blue IND strip
        Box(
            modifier = Modifier
                .background(Color(0xFF1D4ED8))
                .padding(horizontal = if (compact) 4.dp else 5.dp, vertical = if (compact) 4.dp else 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "IND",
                color = Color.White,
                fontSize = if (compact) 7.sp else 8.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                softWrap = false
            )
        }
        Text(
            text = formatted,
            color = plateInk,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (compact) 12.sp else 14.sp,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 11.dp, vertical = if (compact) 3.dp else 5.dp)
        )
    }
}

/**
 * Section 8: Digital Vehicle Registration Card — Clean ParkWise digital garage summary card.
 * Explicitly displays a non-official disclaimer so it is never confused with a government RC.
 */
@Composable
fun DigitalVehicleRegistrationCard(
    vehicle: Vehicle,
    modifier: Modifier = Modifier,
    overridePaintColor: Color? = null,
    overrideIsMatte: Boolean? = null
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val resolved = remember(vehicle, context) { VehicleAssetResolver.resolve(vehicle, context) }
    val paintColor = overridePaintColor ?: resolved.paintColor

    val displayTitle = vehicle.vehicleName.ifBlank {
        listOf(vehicle.brand, vehicle.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "ParkWise Vehicle" }
    }
    val fuelDisplay = vehicle.fuelType.ifBlank { if (resolved.isElectric) "ELECTRIC" else "PETROL" }
        .lowercase().replaceFirstChar { it.uppercase() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.2.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .background(colors.cardBackground)
                .padding(16.dp)
        ) {
            // Top bar: ParkWise branding
            AppLogo()
            if (resolved.isElectric || vehicle.isDefault) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (resolved.isElectric) {
                        StatusChip(label = "ELECTRIC", color = colors.accentLimeOnSurface, icon = Icons.Rounded.Bolt)
                    }
                    if (vehicle.isDefault) {
                        StatusChip(label = "DEFAULT VEHICLE", color = colors.success, icon = Icons.Rounded.Star)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Studio Front 3/4 Vehicle Artwork
            VehicleStudioVisual(
                vehicle = vehicle,
                angle = VehicleAngle.FRONT_3Q,
                overridePaintColor = paintColor,
                overrideIsMatte = overrideIsMatte,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(138.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Name, nickname, plate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sub = listOf(vehicle.variant, vehicle.nickname).filter { it.isNotBlank() }.joinToString(", ")
                    if (sub.isNotBlank()) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                IndianRegistrationPlate(
                    registrationNumber = vehicle.registrationNumber,
                    isElectric = resolved.isElectric
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.border.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(10.dp))

            // Spec grid (2 x 2)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RegistrationSpecItem(
                    label = "Body Type",
                    value = resolved.designId.displayName,
                    modifier = Modifier.weight(1f)
                )
                RegistrationSpecItem(
                    label = "Fuel / Powertrain",
                    value = fuelDisplay,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(paintColor)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                    RegistrationSpecItem(
                        label = "Exterior Colour",
                        value = vehicle.color.ifBlank { "Metallic Silver" },
                        modifier = Modifier.weight(1f)
                    )
                }
                RegistrationSpecItem(
                    label = "Category",
                    value = vehicle.vehicleType.ifBlank { resolved.designId.categoryGroup.backendType },
                    modifier = Modifier.weight(1f)
                )
            }

            if (resolved.isElectric && (vehicle.connectorType.isNotBlank() && !vehicle.connectorType.equals("ANY", true) || vehicle.batteryCapacityKwh != null)) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    vehicle.batteryCapacityKwh?.let { kwh ->
                        RegistrationSpecItem(label = "Battery (User Entry)", value = "${kwh} kWh", modifier = Modifier.weight(1f))
                    }
                    if (vehicle.connectorType.isNotBlank() && !vehicle.connectorType.equals("ANY", true)) {
                        RegistrationSpecItem(label = "EV Connector", value = vehicle.connectorType, modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Honest ParkWise disclaimer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "ParkWise Digital Garage Card — For parking reference only (not a government RC).",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }
        }
    }
}

@Composable
private fun RegistrationSpecItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
