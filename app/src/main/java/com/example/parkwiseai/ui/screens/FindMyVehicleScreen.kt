package com.example.parkwiseai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.parkwiseai.data.maps.MapServices
import com.example.parkwiseai.data.model.GeoPoint
import com.example.parkwiseai.data.model.SavedVehiclePin
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.MapViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Screen 38: Find My Vehicle — Real MapLibre walking map with current user marker,
 * saved vehicle GPS marker, OSRM walking route & distance, Navigate to Vehicle action,
 * floor/slot/gate metadata, bay pillar photo & notes, and honest indoor GPS disclosure.
 */
@Composable
fun FindMyVehicleScreen(
    mapViewModel: MapViewModel,
    parkingViewModel: ParkingViewModel,
    bookingViewModel: BookingViewModel,
    settingsViewModel: AppSettingsViewModel,
    onOpenNavigation: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val mapState by mapViewModel.uiState.collectAsState()
    val parkingState by parkingViewModel.uiState.collectAsState()
    val bookingState by bookingViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val mapController = rememberParkWiseMapController()

    val activeBooking = bookingState.activeSessionBooking
        ?: bookingState.bookings.firstOrNull { it.status == "ACTIVE" }
        ?: bookingState.bookings.firstOrNull()

    val bookingLocation = remember(activeBooking, mapState.nearbyLocations, parkingState.locations) {
        activeBooking?.let { bk ->
            mapState.nearbyLocations.firstOrNull { it.id == bk.locationId }
                ?: parkingState.locations.firstOrNull { it.id == bk.locationId }
        }
    }

    val savedPin = settingsState.savedVehiclePin ?: activeBooking?.let {
        SavedVehiclePin(
            locationId = it.locationId,
            locationName = it.locationName,
            floorName = it.floorName,
            slotCode = it.slotCode,
            gateNumber = it.gateNumber,
            vehiclePlate = it.vehicleRegistration,
            latitude = bookingLocation?.effectiveEntranceLat ?: mapState.userLocation.latitude,
            longitude = bookingLocation?.effectiveEntranceLng ?: mapState.userLocation.longitude,
            savedAtIso = it.sessionEntryTime ?: it.bookingDate
        )
    }

    var locationNameInput by remember(savedPin) { mutableStateOf(savedPin?.locationName ?: mapState.userLocation.address.ifBlank { "Parked Spot" }) }
    var floorInput by remember(savedPin) { mutableStateOf(savedPin?.floorName ?: "B1") }
    var slotInput by remember(savedPin) { mutableStateOf(savedPin?.slotCode ?: "B1-05") }
    var gateInput by remember(savedPin) { mutableStateOf(savedPin?.gateNumber ?: "Main Gate / Lift Lobby") }
    var pillarNote by remember(savedPin) { mutableStateOf(savedPin?.note ?: "Near North Elevator — Green Pillar P4") }
    var photoTag by remember(savedPin) { mutableStateOf(savedPin?.photoNote ?: "") }
    var savedBanner by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            photoTag = uri.toString()
            savedBanner = false
        }
    }

    LaunchedEffect(savedPin?.latitude, savedPin?.longitude) {
        mapViewModel.fetchCurrentLocationOnce()
        if (savedPin != null) {
            mapViewModel.loadWalkingRouteToVehicle(savedPin.latitude, savedPin.longitude)
        }
    }

    val walkingRoute = mapState.walkingRouteToVehicle
    val straightLineKm = remember(savedPin, mapState.userLocation) {
        if (savedPin != null) mapViewModel.straightLineDistanceTo(savedPin.latitude, savedPin.longitude) else 0.0
    }
    val straightLineMeters = (straightLineKm * 1000).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 16.dp)
    ) {
        ParkWiseTopBar(
            title = "Find My Vehicle",
            subtitle = "GPS map, walking route & indoor bay memory",
            onBackClick = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        mapViewModel.fetchCurrentLocationOnce()
                        if (savedPin != null) {
                            mapViewModel.loadWalkingRouteToVehicle(savedPin.latitude, savedPin.longitude)
                        }
                    }
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "Refresh location", tint = colors.primaryBlue)
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (savedPin == null) {
            EmptyState(
                title = "No Parked Vehicle Saved",
                description = "Save your current GPS location along with floor, bay number, gate, and pillar photo right when you park.",
                icon = Icons.Rounded.DirectionsCar,
                actionLabel = "Save Current GPS Spot",
                onAction = {
                    val nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    val newPin = SavedVehiclePin(
                        locationName = mapState.userLocation.address.ifBlank { "Chennai Parking Spot" },
                        floorName = "G",
                        slotCode = "G-01",
                        gateNumber = "Main Entrance",
                        vehiclePlate = "TN01AB1234",
                        note = "",
                        latitude = mapState.userLocation.latitude,
                        longitude = mapState.userLocation.longitude,
                        savedAtIso = nowIso
                    )
                    settingsViewModel.saveVehiclePin(newPin)
                    mapViewModel.loadWalkingRouteToVehicle(newPin.latitude, newPin.longitude)
                }
            )
        } else {
            val vehiclePoint = GeoPoint(savedPin.latitude, savedPin.longitude)

            // 1. Real MapLibre Find My Vehicle Map (User Location + Saved Vehicle Marker + Walking Route)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                ParkWiseMapLibreView(
                    locations = listOfNotNull(bookingLocation),
                    selectedLocation = null,
                    userLocation = mapState.userLocation,
                    onSelectLocation = {},
                    controller = mapController,
                    routeCoordinates = walkingRoute?.coordinates.orEmpty(),
                    savedVehiclePoint = vehiclePoint,
                    interactiveGestures = true,
                    initialZoom = 15.0,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardBackground.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colors.border),
                    onClick = {
                        mapController.fitBounds(
                            listOf(
                                GeoPoint(mapState.userLocation.latitude, mapState.userLocation.longitude),
                                vehiclePoint
                            ),
                            paddingPx = 90
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ZoomOutMap, contentDescription = "Fit markers", tint = colors.accentLimeOnSurface, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Show Both", style = MaterialTheme.typography.labelSmall, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Saved Bay Summary & Walking Distance Card
            ParkWiseCard(elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusChip(label = "SAVED VEHICLE PIN", color = colors.accentLimeOnSurface, icon = Icons.Rounded.PushPin)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Floor ${savedPin.floorName}, Bay ${savedPin.slotCode}", style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
                        Text(savedPin.locationName, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                    }
                    TopViewCarCanvas(
                        bodyColor = colors.primaryBlue,
                        isEv = true,
                        accentGlow = colors.accentLime,
                        modifier = Modifier.size(width = 48.dp, height = 74.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colors.border)
                Spacer(modifier = Modifier.height(10.dp))

                PinDetail("Vehicle Plate", savedPin.vehiclePlate.ifBlank { "TN01AB1234" })
                PinDetail("Gate / Elevator", savedPin.gateNumber)
                PinDetail(
                    "GPS Coordinates",
                    "${"%.5f".format(savedPin.latitude)}, ${"%.5f".format(savedPin.longitude)}"
                )
                PinDetail("Parked Timestamp", savedPin.savedAtIso.ifBlank { "Saved on device" })
                PinDetail(
                    label = if (walkingRoute?.isAvailable == true) "Walking Route" else "Straight-Line Distance",
                    value = if (walkingRoute?.isAvailable == true) {
                        "${walkingRoute.distanceKm} km (~${walkingRoute.durationMinutes} min walk)"
                    } else if (straightLineMeters < 1000) {
                        "$straightLineMeters m (straight-line)"
                    } else {
                        "$straightLineKm km (straight-line)"
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Navigate to Vehicle & Capture Current GPS Actions
            ParkWiseButton(
                text = "Navigate to Vehicle (Walking)",
                useLimeAccent = true,
                leadingIcon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                onClick = {
                    MapServices.launchExternalNavigation(
                        context = context,
                        latitude = savedPin.latitude,
                        longitude = savedPin.longitude,
                        walking = true
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondaryButton(
                    text = "Update GPS Here",
                    leadingIcon = Icons.Rounded.AddLocationAlt,
                    onClick = {
                        val nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                        val updated = savedPin.copy(
                            locationName = locationNameInput.ifBlank { mapState.userLocation.address.ifBlank { savedPin.locationName } },
                            floorName = floorInput.ifBlank { savedPin.floorName },
                            slotCode = slotInput.ifBlank { savedPin.slotCode },
                            gateNumber = gateInput.ifBlank { savedPin.gateNumber },
                            note = pillarNote,
                            photoNote = photoTag,
                            latitude = mapState.userLocation.latitude,
                            longitude = mapState.userLocation.longitude,
                            savedAtIso = nowIso
                        )
                        settingsViewModel.saveVehiclePin(updated)
                        mapViewModel.loadWalkingRouteToVehicle(updated.latitude, updated.longitude)
                        savedBanner = true
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "Entrance Route",
                    leadingIcon = Icons.Rounded.Directions,
                    onClick = onOpenNavigation,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Honest Indoor Positioning Disclosure
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.secondaryBackground,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Underground and multi-storey garages block satellite GPS signals. Use GPS walking directions to reach the parking entrance, then follow your saved floor (${savedPin.floorName}), bay (${savedPin.slotCode}), gate, and pillar photo inside.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Floor, Slot, Gate, Pillar Landmark & Parking Photo Memory Card
            ParkWiseCard {
                Text("Indoor Floor, Bay & Photo Memo", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ParkWiseTextField(
                        value = floorInput,
                        onValueChange = { floorInput = it; savedBanner = false },
                        label = "Floor",
                        placeholder = "B1 / G / L1",
                        modifier = Modifier.weight(1f)
                    )
                    ParkWiseTextField(
                        value = slotInput,
                        onValueChange = { slotInput = it; savedBanner = false },
                        label = "Slot / Bay",
                        placeholder = "B1-05",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ParkWiseTextField(
                    value = gateInput,
                    onValueChange = { gateInput = it; savedBanner = false },
                    label = "Gate / Elevator",
                    placeholder = "Gate 2 - North Lift"
                )
                Spacer(modifier = Modifier.height(10.dp))
                ParkWiseTextField(
                    value = pillarNote,
                    onValueChange = { pillarNote = it; savedBanner = false },
                    label = "Pillar / Zone Note",
                    placeholder = "e.g., Pillar B1-4 near Food Court Elevator"
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (photoTag.startsWith("content://") || photoTag.startsWith("file://")) {
                    AsyncImage(
                        model = photoTag,
                        contentDescription = "Saved parking bay photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                SecondaryButton(
                    text = if (photoTag.isBlank()) "Attach Bay Pillar Photo" else "Change Saved Bay Photo",
                    leadingIcon = Icons.Rounded.CameraAlt,
                    onClick = { photoPicker.launch("image/*") }
                )
                if (savedBanner) {
                    Spacer(modifier = Modifier.height(8.dp))
                    StatusChip(label = "Vehicle GPS & indoor bay memo saved", color = colors.success, icon = Icons.Rounded.CheckCircle)
                }
                Spacer(modifier = Modifier.height(12.dp))
                ParkWiseButton(
                    text = "Save Parking Spot Memo",
                    useLimeAccent = false,
                    onClick = {
                        val nowIso = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                        settingsViewModel.saveVehiclePin(
                            savedPin.copy(
                                locationName = locationNameInput.ifBlank { savedPin.locationName },
                                floorName = floorInput.ifBlank { savedPin.floorName },
                                slotCode = slotInput.ifBlank { savedPin.slotCode },
                                gateNumber = gateInput.ifBlank { savedPin.gateNumber },
                                note = pillarNote,
                                photoNote = photoTag,
                                savedAtIso = savedPin.savedAtIso.ifBlank { nowIso }
                            )
                        )
                        savedBanner = true
                    }
                )
            }
        }
    }
}

@Composable
private fun PinDetail(label: String, value: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
}
