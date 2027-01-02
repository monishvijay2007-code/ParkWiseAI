package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.maps.MapServices
import com.example.parkwiseai.data.model.GeoPoint
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.MapViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel

/**
 * Screen 36: Parking Navigation — Real MapLibre route preview with OSRM blue driving polyline,
 * entrance-targeted coordinates, driving distance & ETA vs straight-line fallback,
 * recalculate route action, and external Google Maps turn-by-turn intent.
 */
@Composable
fun ParkingNavigationScreen(
    mapViewModel: MapViewModel,
    parkingViewModel: ParkingViewModel,
    onArrivedOpenPass: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val mapState by mapViewModel.uiState.collectAsState()
    val parkingState by parkingViewModel.uiState.collectAsState()
    val mapController = rememberParkWiseMapController()

    val loc = parkingState.selectedLocation
        ?: mapState.selectedLocation
        ?: mapState.nearbyLocations.firstOrNull()
        ?: parkingState.locations.firstOrNull()

    var guidanceActive by remember { mutableStateOf(false) }

    LaunchedEffect(loc?.id) {
        mapViewModel.fetchCurrentLocationOnce()
        if (loc != null) {
            mapViewModel.loadRouteToLocation(loc)
        }
    }

    val route = mapState.routePreview
    val straightLineKm = remember(loc, mapState.userLocation) {
        if (loc != null) {
            mapViewModel.straightLineDistanceTo(loc.effectiveEntranceLat, loc.effectiveEntranceLng)
        } else 0.0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Parking Navigation",
            subtitle = loc?.nearestEntrance ?: "Parking Entrance",
            onBackClick = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        mapViewModel.fetchCurrentLocationOnce()
                        if (loc != null) mapViewModel.loadRouteToLocation(loc)
                    }
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Recalculate route", tint = colors.primaryBlue)
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Real MapLibre Route Preview Map with OSRM Blue Polyline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
        ) {
            ParkWiseMapLibreView(
                locations = listOfNotNull(loc),
                selectedLocation = loc,
                userLocation = mapState.userLocation,
                onSelectLocation = {},
                controller = mapController,
                routeCoordinates = route?.coordinates.orEmpty(),
                interactiveGestures = true,
                initialZoom = 13.5,
                modifier = Modifier.fillMaxSize()
            )

            // Fit Route Bounds Floating Button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardBackground.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, colors.border),
                onClick = {
                    if (loc != null) {
                        val pts = route?.coordinates?.takeIf { it.size >= 2 } ?: listOf(
                            GeoPoint(mapState.userLocation.latitude, mapState.userLocation.longitude),
                            GeoPoint(loc.effectiveEntranceLat, loc.effectiveEntranceLng)
                        )
                        mapController.fitBounds(pts, paddingPx = 95)
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ZoomOutMap, contentDescription = "Overview", tint = colors.accentLimeOnSurface, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Overview", style = MaterialTheme.typography.labelSmall, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                }
            }

            if (mapState.isLoadingRoute) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.cardBackground.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.primaryBlue)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Calculating route...", style = MaterialTheme.typography.labelSmall, color = colors.primaryText)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard(elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusChip(
                        label = when {
                            guidanceActive -> "NAVIGATION ACTIVE"
                            route?.isAvailable == true -> "OSRM ROUTE READY"
                            else -> "ENTRANCE PIN READY"
                        },
                        color = if (guidanceActive || route?.isAvailable == true) colors.success else colors.primaryBlue,
                        icon = Icons.Rounded.Navigation
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(loc?.name ?: "Destination Parking", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    Text(loc?.address ?: "", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (route?.isAvailable == true) {
                        Text(
                            text = "${route.durationMinutes} min",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.accentLimeOnSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${route.distanceKm} km drive",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                        if (route.etaLabel.isNotBlank()) {
                            Text(
                                text = "ETA ${route.etaLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = "${straightLineKm} km",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.accentLimeOnSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "straight-line",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            // Honest notice when live OSRM routing is unavailable
            if (route != null && !route.isAvailable && !route.unavailableReason.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = route.unavailableReason,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            RouteStepRow(
                icon = Icons.Rounded.MyLocation,
                text = "From ${mapState.userLocation.address.ifBlank { "Current Location" }}",
                trailing = if (mapState.userLocation.isGpsLive) "Live GPS" else "Manual"
            )
            RouteStepRow(
                icon = Icons.Rounded.DirectionsCar,
                text = "Target: ${loc?.nearestEntrance ?: "Main Entrance"} (${"%.4f".format(loc?.effectiveEntranceLat ?: 13.0827)}, ${"%.4f".format(loc?.effectiveEntranceLng ?: 80.2707)})",
                trailing = if (route?.isAvailable == true) "${route.distanceKm} km" else "${straightLineKm} km air"
            )
            RouteStepRow(
                icon = Icons.Rounded.QrCodeScanner,
                text = "Present Digital QR Pass or ANPR at entry barrier",
                trailing = "Contactless"
            )
            RouteStepRow(
                icon = Icons.Rounded.LocalParking,
                text = "Proceed to Bay ${loc?.bestSlotCode ?: "B1-02"}",
                trailing = "Reserved"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Primary Turn-by-Turn Navigation via Google Maps Intent (Entrance Coordinates)
        ParkWiseButton(
            text = "Start Turn-by-Turn Navigation",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.Navigation,
            onClick = {
                guidanceActive = true
                if (loc != null) {
                    MapServices.launchExternalNavigation(
                        context = context,
                        latitude = loc.effectiveEntranceLat,
                        longitude = loc.effectiveEntranceLng,
                        walking = false
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SecondaryButton(
                text = "Recalculate",
                leadingIcon = Icons.Rounded.Refresh,
                onClick = {
                    mapViewModel.fetchCurrentLocationOnce()
                    if (loc != null) mapViewModel.loadRouteToLocation(loc)
                },
                modifier = Modifier.weight(1f)
            )
            SecondaryButton(
                text = "Open QR Pass",
                leadingIcon = Icons.Rounded.QrCode2,
                onClick = onArrivedOpenPass,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(
            onClick = {
                if (loc != null) {
                    MapServices.launchExternalNavigation(
                        context = context,
                        latitude = loc.effectiveEntranceLat,
                        longitude = loc.effectiveEntranceLng,
                        walking = false
                    )
                }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Fallback: Open Directions in Browser / Maps", color = colors.primaryBlue, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun RouteStepRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, trailing: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Text(trailing, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
    }
}
