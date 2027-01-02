package com.example.parkwiseai.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.maps.MapServices
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.MapViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import kotlin.math.abs

/**
 * Redesigned Minimal Automotive Explore Map (ParkWise AI).
 *
 * Key upgrades:
 * - Premium Dark Map style by default (plus Light & Minimal via DataStore), zero noisy POIs.
 * - Unified MapLibre GeoJSON clustering (radius 60px, maxZoom 15) + circular vector icons.
 * - Single unified 54dp search capsule + single compact 5-category gliding row (Parking default).
 * - Dynamic "Search this area" pill (hidden until user pans >= 1.5 km).
 * - Only 3 permanent right-side controls (Home, Layers, Current Location); Compass only when rotated;
 *   +/- zoom buttons hidden unless enabled via accessibility toggle in Layers sheet.
 * - Compact 52dp Morphing FAB menu + 3-detent Bottom Results Panel (Collapsed / Half / Expanded).
 */
@Composable
fun LiveParkingMapScreen(
    mapViewModel: MapViewModel,
    parkingViewModel: ParkingViewModel,
    settingsViewModel: AppSettingsViewModel,
    onOpenDetails: (Int) -> Unit,
    onReserveNow: (Int) -> Unit,
    onOpenDirections: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenFilters: () -> Unit = {},
    onOpenEvList: () -> Unit = {},
    onOpenFuelList: () -> Unit = {},
    onOpenStationDetails: (MapStation) -> Unit = {},
    onOpenQrPass: () -> Unit = {},
    onOpenFindVehicle: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenMapPreferences: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val mapState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val parkingState by parkingViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val mapController = rememberParkWiseMapController()

    var searchExpanded by remember { mutableStateOf(false) }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showFuelSubFilterMenu by remember { mutableStateOf(false) }
    var resultsDetent by remember { mutableStateOf(ResultsPanelDetent.COLLAPSED) }
    var detailsDetent by remember { mutableStateOf(LiquidSheetDetent.HALF) }
    var showParkingLayer by remember { mutableStateOf(true) }
    var showSavedVehicleLayer by remember { mutableStateOf(true) }
    var currentBearing by remember { mutableDoubleStateOf(mapState.savedCameraBearing) }

    val savedStyleOption = remember(settingsState.defaultMapStyleKey) {
        MapStyleOption.fromKey(settingsState.defaultMapStyleKey)
    }

    // Hydrate remembered category from DataStore once (default = PARKING)
    LaunchedEffect(settingsState.isReady, settingsState.selectedMapCategoryKey) {
        if (settingsState.isReady) {
            mapViewModel.hydrateInitialCategory(settingsState.selectedMapCategoryKey)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        settingsViewModel.setLocationEnabled(granted)
        mapViewModel.refreshPermissionAndGpsStatus()
        if (granted) mapViewModel.startForegroundTracking()
    }

    DisposableEffect(settingsState.autoRefreshMapEnabled) {
        if (settingsState.autoRefreshMapEnabled) {
            mapViewModel.startForegroundTracking()
        } else {
            mapViewModel.refreshPermissionAndGpsStatus()
        }
        onDispose {
            mapViewModel.stopForegroundTracking()
        }
    }

    val activeCategory = mapState.selectedCategory
    val activeTopChipId = if (activeCategory.isFuelGroup) "fuel" else activeCategory.id

    val displayedParking = remember(
        mapState.nearbyLocations,
        parkingState.filters,
        activeCategory,
        showParkingLayer,
        settingsState.savedLocationIds
    ) {
        if (!showParkingLayer) return@remember emptyList()
        val f = parkingState.filters
        val base = mapState.nearbyLocations.filter { loc ->
            loc.hourlyRate in f.minPrice.toDouble()..f.maxPrice.toDouble() &&
                (!f.availableOnly || loc.availableSpaces > 0) &&
                (!f.coveredOnly || loc.isCovered) &&
                (!f.evChargingOnly || loc.supportsEv) &&
                (!f.accessibleOnly || loc.hasAccessible) &&
                (!f.securityOnly || loc.hasSecurity) &&
                (!f.open24HoursOnly || loc.is24Hours)
        }
        when (activeCategory) {
            MapPlaceCategory.PARKING, MapPlaceCategory.ALL -> base
            MapPlaceCategory.SAVED -> base.filter { it.id in settingsState.savedLocationIds }
            else -> emptyList()
        }
    }

    val displayedStations = remember(
        mapState.stations,
        activeCategory,
        mapState.fuelFilterType,
        settingsState.savedStations,
        mapState.evFilters,
        settingsState.showEvLayerDefault,
        settingsState.showFuelLayerDefault,
        settingsState.showServiceLayerDefault
    ) {
        val raw = mapViewModel.filteredStationsForCategory(
            category = activeCategory,
            savedStations = settingsState.savedStations,
            evFilters = mapState.evFilters
        )
        when (activeCategory) {
            MapPlaceCategory.ALL -> raw.filter { st ->
                (st.category == "ev_charging" && settingsState.showEvLayerDefault) ||
                    (st.category == "fuel" && settingsState.showFuelLayerDefault) ||
                    (st.category == "service" && settingsState.showServiceLayerDefault)
            }
            else -> raw
        }
    }

    val selectedParking = mapState.selectedLocation
    val selectedStation = mapState.selectedStation
    val hasSelectionDetails = selectedParking != null || selectedStation != null
    val savedVehicleGeo = remember(showSavedVehicleLayer, settingsState.savedVehiclePin) {
        if (showSavedVehicleLayer) settingsState.savedVehiclePin?.let { GeoPoint(it.latitude, it.longitude) } else null
    }
    val bottomPaddingPxForSheet = with(density) { 210.dp.roundToPx() }
    val savedStationIds = remember(settingsState.savedStations) { settingsState.savedStations.map { it.id }.toSet() }

    val categoryChips = remember {
        listOf(
            GlidingChipItem("parking", "Parking", Icons.Rounded.LocalParking, Color(0xFFC1FF57)),
            GlidingChipItem("ev_charging", "EV Charging", Icons.Rounded.EvStation, Color(0xFFA78BFA)),
            GlidingChipItem("fuel", "Fuel", Icons.Rounded.LocalGasStation, Color(0xFFFB923C)),
            GlidingChipItem("service", "Service", Icons.Rounded.Build, Color(0xFF64748B)),
            GlidingChipItem("all", "All", Icons.Rounded.Layers, Color(0xFF5064FF))
        )
    }

    val savedParkingObjects = remember(settingsState.savedLocationIds, mapState.nearbyLocations, parkingState.locations) {
        (mapState.nearbyLocations + parkingState.locations)
            .distinctBy { it.id }
            .filter { it.id in settingsState.savedLocationIds }
    }

    val fuelSubLabel = when (mapState.fuelFilterType.uppercase()) {
        "PETROL" -> "Petrol"
        "DIESEL" -> "Diesel"
        "CNG" -> "CNG"
        else -> "All Fuel"
    }

    val isRotated = abs(currentBearing) > 2.0 && abs(360.0 - currentBearing) > 2.0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1522))
    ) {
        // 1. Full-Screen Real MapLibre Native Vector Map (Dark default, Light & Minimal supported)
        ParkWiseMapLibreView(
            locations = displayedParking,
            selectedLocation = selectedParking,
            userLocation = mapState.userLocation,
            onSelectLocation = { loc ->
                mapViewModel.selectLocation(loc)
                parkingViewModel.selectLocation(loc)
                settingsViewModel.recordRecentLocation(loc.id)
                detailsDetent = LiquidSheetDetent.HALF
            },
            controller = mapController,
            styleOption = savedStyleOption,
            showHeatmap = mapState.showHeatmap,
            heatmapMode = mapState.heatmapMode,
            routeCoordinates = mapState.routePreview?.coordinates.orEmpty(),
            savedVehiclePoint = savedVehicleGeo,
            interactiveGestures = true,
            initialCameraCenter = if (mapState.savedCameraLat != null && mapState.savedCameraLng != null) {
                GeoPoint(mapState.savedCameraLat!!, mapState.savedCameraLng!!)
            } else null,
            initialZoom = mapState.savedCameraZoom ?: UserLocationState.DEFAULT_ZOOM,
            initialBearing = mapState.savedCameraBearing,
            autoFitMarkersOnFirstLoad = mapState.savedCameraLat == null,
            stations = displayedStations,
            selectedStation = selectedStation,
            onSelectStation = { st ->
                mapViewModel.selectStation(st)
                detailsDetent = LiquidSheetDetent.HALF
            },
            onClusterExpandRequest = {
                resultsDetent = ResultsPanelDetent.EXPANDED
            },
            onOpenListFallback = { resultsDetent = ResultsPanelDetent.EXPANDED },
            attributionBottomPadding = if (hasSelectionDetails) 200.dp else 94.dp,
            onMapClickEmpty = {
                searchExpanded = false
                fabMenuExpanded = false
                showFuelSubFilterMenu = false
                if (hasSelectionDetails) {
                    mapViewModel.selectLocation(null)
                    mapViewModel.selectStation(null)
                }
            },
            onCameraIdle = { lat, lng, zoom, bearing, visibleRadiusKm ->
                currentBearing = bearing
                mapViewModel.saveCameraPosition(lat, lng, zoom, bearing, visibleRadiusKm)
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Clean Floating Top Area: ONE Unified Search Capsule + ONE Compact Category Row + Dynamic Search-Area Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 10.dp)
        ) {
            UnifiedMapSearchCapsule(
                query = mapState.searchQuery,
                expanded = searchExpanded,
                isSearching = mapState.isSearching,
                searchResults = mapState.searchResults,
                noResultsSubmitted = mapState.searchSubmittedWithNoResults,
                recentSearches = settingsState.recentSearches,
                savedLocations = savedParkingObjects,
                onBack = onBack,
                onExpandedChange = {
                    searchExpanded = it
                    if (it) {
                        fabMenuExpanded = false
                        showFuelSubFilterMenu = false
                    }
                },
                onQueryChange = { mapViewModel.updateSearchQuery(it) },
                onSubmitSearch = {
                    if (mapState.searchQuery.isNotBlank()) {
                        settingsViewModel.addRecentSearch(mapState.searchQuery)
                        mapViewModel.submitLocationSearch()
                    }
                },
                onClearSearch = { mapViewModel.clearSearch() },
                onClearRecentSearches = { settingsViewModel.clearRecentSearches() },
                onFilterClick = { showLayersSheet = true },
                onSelectResult = { res ->
                    settingsViewModel.addRecentSearch(res.shortName)
                    mapViewModel.setManualLocation(res.shortName, res.latitude, res.longitude)
                    mapController.animateTo(res.latitude, res.longitude, 14.4)
                    mapViewModel.clearSearch()
                    if (activeCategory != MapPlaceCategory.PARKING) {
                        mapViewModel.ensureStationsLoadedIfNeeded(res.latitude, res.longitude)
                    }
                },
                onSelectSavedLocation = { loc ->
                    mapViewModel.setManualLocation(loc.name, loc.latitude, loc.longitude)
                    mapViewModel.selectLocation(loc)
                    mapController.animateTo(loc.latitude, loc.longitude, 15.2, bottomPaddingPxForSheet)
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            AnimatedVisibility(
                visible = !searchExpanded,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // Single compact horizontally scrollable category row (5 items, gliding lime capsule)
                    CompactMapCategoryRow(
                        chips = categoryChips,
                        selectedId = activeTopChipId,
                        onSelect = { chipId ->
                            val nextCat = when (chipId) {
                                "ev_charging" -> MapPlaceCategory.EV_CHARGING
                                "fuel" -> {
                                    if (activeCategory.isFuelGroup) {
                                        showFuelSubFilterMenu = !showFuelSubFilterMenu
                                    } else {
                                        showFuelSubFilterMenu = true
                                    }
                                    MapPlaceCategory.PETROL
                                }
                                "service" -> MapPlaceCategory.SERVICE
                                "all" -> MapPlaceCategory.ALL
                                else -> MapPlaceCategory.PARKING
                            }
                            if (chipId != "fuel") showFuelSubFilterMenu = false
                            mapViewModel.selectCategory(nextCat)
                            settingsViewModel.setSelectedMapCategoryKey(nextCat.id)
                            resultsDetent = ResultsPanelDetent.COLLAPSED
                        }
                    )

                    // Compact expandable Fuel Sub-Filter (All Fuel / Petrol / Diesel / CNG) ONLY when Fuel is active
                    AnimatedVisibility(visible = activeCategory.isFuelGroup && showFuelSubFilterMenu) {
                        val fuelChoices = listOf("ALL" to "All Fuel", "PETROL" to "Petrol", "DIESEL" to "Diesel", "CNG" to "CNG")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            items(fuelChoices) { (key, label) ->
                                val active = mapState.fuelFilterType.equals(key, true)
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        mapViewModel.setFuelFilterType(key)
                                        val mapped = when (key) {
                                            "DIESEL" -> MapPlaceCategory.DIESEL
                                            "CNG" -> MapPlaceCategory.CNG
                                            else -> MapPlaceCategory.PETROL
                                        }
                                        mapViewModel.selectCategory(mapped)
                                    },
                                    label = { Text(label, fontSize = 12.sp, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color(0xFF111C2E).copy(alpha = 0.92f),
                                        labelColor = Color.White,
                                        selectedContainerColor = Color(0xFFFB923C),
                                        selectedLabelColor = Color(0xFF0B1120)
                                    )
                                )
                            }
                        }
                    }

                    // Dynamic "Search this area" Capsule (hidden until user pans >= 1.5 km)
                    AnimatedVisibility(
                        visible = mapState.showSearchThisArea || mapState.isSearchingThisArea,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF111C2E).copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, Color(0xFFC1FF57).copy(alpha = 0.55f)),
                            shadowElevation = 8.dp,
                            onClick = {
                                val target = mapState.pendingCameraCenter ?: mapController.getCameraCenter() ?: mapState.searchCenter
                                val visRadius = mapState.pendingCameraRadiusKm ?: mapController.getVisibleBoundsRadiusKm()
                                mapViewModel.searchThisArea(target.latitude, target.longitude, visRadius)
                            },
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("search_this_area_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (mapState.isSearchingThisArea) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFFC1FF57)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = Color(0xFFC1FF57),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (mapState.isSearchingThisArea) "Searching…" else "Search this area",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Subtle inline GPS prompt only when location permission is missing
                    if (!mapState.userLocation.permissionGranted && !mapState.showSearchThisArea) {
                        Surface(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF111C2E).copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.LocationOff, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Chennai default view — Enable GPS for live distance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("Enable", color = Color(0xFFC1FF57), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Minimal Right-Side Controls (max 3 permanent: Home, Layers, Current Location)
        //    Compass ONLY when rotated; +/- zoom buttons ONLY when Accessibility Zoom is enabled!
        if (!searchExpanded && resultsDetent != ResultsPanelDetent.EXPANDED) {
            val navigateHome = LocalNavigateHome.current
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(visible = isRotated, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                    MapControlCircleButton(Icons.Rounded.Explore, "Reset North", Color(0xFFC1FF57)) {
                        mapController.resetNorth()
                    }
                }

                if (navigateHome != null) {
                    QuickHomeButton(
                        onClick = {
                            searchExpanded = false
                            fabMenuExpanded = false
                            showLayersSheet = false
                            mapViewModel.selectLocation(null)
                            mapViewModel.selectStation(null)
                            navigateHome()
                        }
                    )
                }

                MapControlCircleButton(
                    icon = Icons.Rounded.Layers,
                    contentDescription = "Map Layers & Filters",
                    tint = Color.White,
                    onClick = { showLayersSheet = true }
                )

                MapControlCircleButton(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = "Current Location",
                    tint = if (mapState.userLocation.isGpsLive) Color(0xFF3B82F6) else Color.White,
                    onClick = {
                        if (!mapState.userLocation.permissionGranted) {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        } else {
                            mapViewModel.fetchCurrentLocationOnce()
                            mapController.animateTo(mapState.userLocation.latitude, mapState.userLocation.longitude, 14.6)
                        }
                    }
                )

                if (settingsState.showAccessibilityZoomButtons) {
                    MapControlCircleButton(Icons.Rounded.Add, "Zoom In", Color.White) { mapController.zoomIn() }
                    MapControlCircleButton(Icons.Rounded.Remove, "Zoom Out", Color.White) { mapController.zoomOut() }
                }
            }
        }

        // 4. Compact 52dp Morphing Action Button (hidden when details or expanded list is visible)
        if (!hasSelectionDetails && resultsDetent != ResultsPanelDetent.EXPANDED && !searchExpanded) {
            val fabOptions = remember(onOpenEvList, onOpenFuelList, onOpenFindVehicle, onOpenAssistant) {
                listOf(
                    FabMenuOption("Find Parking", Icons.Rounded.LocalParking, Color(0xFFC1FF57)) {
                        mapViewModel.selectCategory(MapPlaceCategory.PARKING)
                        settingsViewModel.setSelectedMapCategoryKey(MapPlaceCategory.PARKING.id)
                    },
                    FabMenuOption("Find EV Charging", Icons.Rounded.EvStation, Color(0xFFA78BFA)) {
                        mapViewModel.selectCategory(MapPlaceCategory.EV_CHARGING)
                        settingsViewModel.setSelectedMapCategoryKey(MapPlaceCategory.EV_CHARGING.id)
                    },
                    FabMenuOption("Find Fuel Station", Icons.Rounded.LocalGasStation, Color(0xFFFB923C)) {
                        mapViewModel.selectCategory(MapPlaceCategory.PETROL)
                        settingsViewModel.setSelectedMapCategoryKey(MapPlaceCategory.PETROL.id)
                    },
                    FabMenuOption("Find My Vehicle", Icons.Rounded.DirectionsCar, Color(0xFF3B82F6)) {
                        onOpenFindVehicle()
                    },
                    FabMenuOption("Parking Assistant", Icons.Rounded.ChatBubbleOutline, colors.mutedText) {
                        onOpenAssistant()
                    }
                )
            }
            MorphingFabMenu(
                expanded = fabMenuExpanded,
                onExpandedChange = { fabMenuExpanded = it },
                options = fabOptions,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(
                        end = 16.dp,
                        bottom = if (resultsDetent == ResultsPanelDetent.HALF) 280.dp else 94.dp
                    )
            )
        }

        // 5A. Premium 3-Detent Bottom Results Panel (shown when no individual marker is selected)
        if (!hasSelectionDetails && !searchExpanded) {
            MapResultsBottomSheet(
                detent = resultsDetent,
                onDetentChange = { resultsDetent = it },
                activeCategory = activeCategory,
                fuelSubLabel = if (activeCategory.isFuelGroup) fuelSubLabel else null,
                parkingLocations = displayedParking,
                stations = displayedStations,
                selectedParkingId = selectedParking?.id,
                selectedStationId = selectedStation?.id,
                savedLocationIds = settingsState.savedLocationIds,
                savedStationIds = savedStationIds,
                sortOption = mapState.sortOption,
                isLoading = mapState.isLoadingLocations || mapState.isLoadingStations,
                onSortChange = { mapViewModel.setSortOption(it) },
                onSelectParking = { loc ->
                    mapViewModel.selectLocation(loc)
                    parkingViewModel.selectLocation(loc)
                    mapController.animateTo(loc.latitude, loc.longitude, 15.2, bottomPaddingPxForSheet)
                    detailsDetent = LiquidSheetDetent.HALF
                },
                onToggleSaveParking = { loc ->
                    val wasFav = loc.id in settingsState.savedLocationIds
                    settingsViewModel.toggleSavedLocation(loc.id)
                    parkingViewModel.syncFavorite(loc.id, !wasFav)
                },
                onNavigateParking = { loc ->
                    MapServices.launchExternalNavigation(context, loc.effectiveEntranceLat, loc.effectiveEntranceLng)
                },
                onSelectStation = { st ->
                    mapViewModel.selectStation(st)
                    mapController.animateTo(st.latitude, st.longitude, 15.4, bottomPaddingPxForSheet)
                    detailsDetent = LiquidSheetDetent.HALF
                },
                onToggleSaveStation = { st -> settingsViewModel.toggleSavedStation(st) },
                onNavigateStation = { st ->
                    MapServices.launchExternalNavigation(context, st.latitude, st.longitude)
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // 5B. Liquid 3-Detent Parking Details Bottom Sheet
        if (selectedParking != null) {
            val isFav = selectedParking.id in settingsState.savedLocationIds
            val route = mapState.routePreview
            LiquidBottomSheetSurface(
                detent = detailsDetent,
                onDetentChange = { detailsDetent = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) { detent ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = selectedParking.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (selectedParking.isSimulated) StatusBadge(status = "DEMO")
                        }
                        Text(
                            text = selectedParking.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                            maxLines = if (detent == LiquidSheetDetent.EXPANDED) 3 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = {
                        settingsViewModel.toggleSavedLocation(selectedParking.id)
                        parkingViewModel.syncFavorite(selectedParking.id, !isFav)
                    }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Save parking",
                            tint = if (isFav) colors.error else colors.secondaryText
                        )
                    }
                    IconButton(onClick = {
                        mapViewModel.selectLocation(null)
                        mapViewModel.clearRoute()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = colors.secondaryText)
                    }
                }

                if (detent != LiquidSheetDetent.COLLAPSED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            AnimatedCounterText(
                                count = selectedParking.hourlyRate.toInt(),
                                prefix = "₹",
                                suffix = "/hour",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFC1FF57),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (route?.isAvailable == true) {
                                    "${route.distanceKm} km drive, ${route.durationMinutes} min (ETA ${route.etaLabel})"
                                } else {
                                    "${selectedParking.effectiveStraightLineKm} km, ${selectedParking.availableSpaces} of ${selectedParking.totalCapacity} open"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                        AvailabilityBadge(available = selectedParking.availableSpaces, total = selectedParking.totalCapacity)
                    }

                    if (selectedParking.aiReason.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        StatusChip(
                            label = if (selectedParking.isAiRecommended) "AI Pick: ${selectedParking.aiReason}" else selectedParking.aiReason,
                            color = if (selectedParking.isAiRecommended) Color(0xFFC1FF57) else colors.primaryBlue,
                            icon = Icons.Rounded.LocalParking
                        )
                    }

                    if (detent == LiquidSheetDetent.EXPANDED) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.border)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Entrance: ${selectedParking.nearestEntrance}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC1FF57))
                                val hoursLine = if (selectedParking.rating > 0.0) {
                                    "${selectedParking.operatingHours}, Rating ${String.format("%.1f", selectedParking.rating)}"
                                } else {
                                    selectedParking.operatingHours
                                }
                                Text(hoursLine, style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
                                Text("Occupancy: ${selectedParking.occupancyPct}%", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                            }
                            HeroVehicleIllustration(
                                vehicleType = if (selectedParking.supportsEv) "EV" else "Car",
                                bodyColor = colors.primaryBlue,
                                modifier = Modifier.size(width = 82.dp, height = 54.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(selectedParking.facilities) { fac -> StatusChip(label = fac, color = colors.primaryBlue) }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (route != null) {
                                    parkingViewModel.selectLocation(selectedParking)
                                    onOpenDirections()
                                } else {
                                    mapViewModel.loadRouteToLocation(selectedParking)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = ParkWiseDimens.ButtonShape,
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (route != null) Icons.Rounded.Navigation else Icons.Rounded.Directions,
                                contentDescription = null,
                                tint = colors.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (route != null) "Navigate" else "Directions", color = colors.primaryText, fontSize = 13.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                parkingViewModel.selectLocation(selectedParking)
                                onOpenDetails(selectedParking.id)
                            },
                            shape = ParkWiseDimens.ButtonShape,
                            border = BorderStroke(1.dp, colors.border),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text("Details", color = colors.primaryText, fontSize = 13.sp)
                        }
                        Button(
                            onClick = {
                                mapViewModel.revalidateSelectedAvailability(selectedParking.id) { snap ->
                                    if (snap == null || snap.availableSlots > 0) {
                                        parkingViewModel.selectLocation(selectedParking)
                                        onReserveNow(selectedParking.id)
                                    }
                                }
                            },
                            enabled = selectedParking.availableSpaces > 0,
                            modifier = Modifier.weight(1.1f),
                            shape = ParkWiseDimens.ButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC1FF57), contentColor = Color(0xFF0B1120)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Text(if (selectedParking.availableSpaces > 0) "Reserve" else "Full", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 5C. Liquid 3-Detent Station Details Sheet (EV / Fuel / CNG / Service)
        if (selectedStation != null) {
            val isSaved = settingsState.savedStations.any { it.id == selectedStation.id }
            val route = mapState.routePreview
            val isEv = selectedStation.category == "ev_charging"
            val isService = selectedStation.category == "service"
            val accent = when {
                isEv -> Color(0xFFA78BFA)
                isService -> Color(0xFF64748B)
                selectedStation.isCngOnlyOrPrimary -> Color(0xFF22D3EE)
                else -> Color(0xFFFB923C)
            }

            LiquidBottomSheetSurface(
                detent = detailsDetent,
                onDetentChange = { detailsDetent = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) { detent ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusChip(
                            label = when {
                                isEv -> "EV CHARGING"
                                isService -> "SERVICE CENTRE"
                                selectedStation.isCngOnlyOrPrimary -> "CNG STATION"
                                else -> "FUEL STATION"
                            },
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(selectedStation.displayTitle, style = MaterialTheme.typography.titleLarge, color = colors.primaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val sub = listOfNotNull(selectedStation.brand, selectedStation.operatorName, selectedStation.address)
                            .distinct().joinToString(", ")
                        if (sub.isNotBlank()) {
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, maxLines = if (detent == LiquidSheetDetent.EXPANDED) 3 else 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = { settingsViewModel.toggleSavedStation(selectedStation) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Save station",
                            tint = if (isSaved) colors.error else colors.secondaryText
                        )
                    }
                    IconButton(onClick = {
                        mapViewModel.selectStation(null)
                        mapViewModel.clearRoute()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.secondaryText)
                    }
                }

                if (detent != LiquidSheetDetent.COLLAPSED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (route?.isAvailable == true) {
                            "${route.distanceKm} km drive, ${route.durationMinutes} min (ETA ${route.etaLabel})"
                        } else {
                            "${selectedStation.distanceKm} km away — ${selectedStation.source}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    if (isEv) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Live availability unavailable", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { MapServices.launchExternalNavigation(context, selectedStation.latitude, selectedStation.longitude) },
                            modifier = Modifier.weight(1.1f),
                            shape = ParkWiseDimens.ButtonShape,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Directions", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = { onOpenStationDetails(selectedStation) },
                            modifier = Modifier.weight(1f),
                            shape = ParkWiseDimens.ButtonShape,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text("Details", color = colors.primaryText, fontSize = 13.sp)
                        }
                        if (!selectedStation.phone.isNullOrBlank()) {
                            IconButton(onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${selectedStation.phone}")))
                                } catch (_: Exception) {
                                }
                            }) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call", tint = colors.success)
                            }
                        }
                    }
                }
            }
        }
    }

    // Animated Map Layers & Filters Bottom Sheet (Dark/Light/Minimal styles, toggles, radius, filters)
    if (showLayersSheet) {
        MapLayersBottomSheet(
            current = MapLayersConfig(
                styleOption = savedStyleOption,
                radiusKm = mapState.radiusKm,
                showParking = showParkingLayer,
                showEv = settingsState.showEvLayerDefault,
                showFuel = settingsState.showFuelLayerDefault,
                showService = settingsState.showServiceLayerDefault,
                showHeatmap = mapState.showHeatmap,
                heatmapMode = mapState.heatmapMode,
                showSavedVehicle = showSavedVehicleLayer,
                showSavedPlaces = activeCategory == MapPlaceCategory.SAVED,
                showAccessibilityZoom = settingsState.showAccessibilityZoomButtons,
                parkingFilters = parkingState.filters,
                evFilters = mapState.evFilters
            ),
            onApply = { cfg ->
                settingsViewModel.setDefaultMapStyleKey(cfg.styleOption.name)
                showParkingLayer = cfg.showParking
                showSavedVehicleLayer = cfg.showSavedVehicle
                settingsViewModel.setShowEvLayerDefault(cfg.showEv)
                settingsViewModel.setShowFuelLayerDefault(cfg.showFuel)
                settingsViewModel.setShowServiceLayerDefault(cfg.showService)
                settingsViewModel.setShowAccessibilityZoomButtons(cfg.showAccessibilityZoom)
                if (cfg.showHeatmap != mapState.showHeatmap) mapViewModel.toggleHeatmap()
                mapViewModel.setHeatmapMode(cfg.heatmapMode)
                mapViewModel.setRadiusKm(cfg.radiusKm)
                parkingViewModel.applyFilters(cfg.parkingFilters)
                mapViewModel.updateEvFilters(cfg.evFilters)
                if (cfg.showSavedPlaces) {
                    mapViewModel.selectCategory(MapPlaceCategory.SAVED)
                } else if (activeCategory == MapPlaceCategory.SAVED) {
                    mapViewModel.selectCategory(MapPlaceCategory.PARKING)
                }
            },
            onReset = {
                settingsViewModel.setDefaultMapStyleKey(MapStyleOption.DARK.name)
                showParkingLayer = true
                showSavedVehicleLayer = true
                settingsViewModel.setShowEvLayerDefault(true)
                settingsViewModel.setShowFuelLayerDefault(true)
                settingsViewModel.setShowServiceLayerDefault(false)
                settingsViewModel.setShowAccessibilityZoomButtons(false)
                if (mapState.showHeatmap) mapViewModel.toggleHeatmap()
                parkingViewModel.resetFilters()
                mapViewModel.updateEvFilters(EvStationFilters())
                mapViewModel.setRadiusKm(10.0)
                mapViewModel.selectCategory(MapPlaceCategory.PARKING)
            },
            onDismiss = { showLayersSheet = false }
        )
    }
}

/**
 * Section 7: ONE Unified Floating Search Capsule (`54dp` height, `28dp` corner radius)
 * containing Back arrow | Search icon | Input / Placeholder | Clear button | Filter icon.
 */
@Composable
private fun UnifiedMapSearchCapsule(
    query: String,
    expanded: Boolean,
    isSearching: Boolean,
    searchResults: List<GeocodingResult>,
    noResultsSubmitted: Boolean,
    recentSearches: List<String>,
    savedLocations: List<ParkingLocation>,
    onBack: () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onClearRecentSearches: () -> Unit,
    onFilterClick: () -> Unit,
    onSelectResult: (GeocodingResult) -> Unit,
    onSelectSavedLocation: (ParkingLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParkWiseTheme.colors
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    fun collapse() {
        focusManager.clearFocus()
        keyboard?.hide()
        onExpandedChange(false)
    }

    BackHandler(enabled = expanded) { collapse() }

    LaunchedEffect(expanded) {
        if (expanded) {
            try {
                focusRequester.requestFocus()
                keyboard?.show()
            } catch (_: Exception) {
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("unified_search_capsule"),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF111C2E).copy(alpha = 0.94f),
            border = BorderStroke(1.dp, if (expanded) Color(0xFFC1FF57).copy(alpha = 0.7f) else Color(0xFF29364D)),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (expanded) collapse() else onBack() },
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(21.dp))
                }

                if (!expanded) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onExpandedChange(true) }
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFFC1FF57), modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = query.ifBlank { "Search places or parking" },
                            color = if (query.isBlank()) Color(0xFF8496AD) else Color.White,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    TextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search places or parking", color = Color(0xFF8496AD), fontSize = 15.sp, maxLines = 1) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboard?.hide()
                            onSubmitSearch()
                        }),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFFC1FF57)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                    )
                }

                if (isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFFC1FF57))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClearSearch, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = Color(0xFF94A3B8), modifier = Modifier.size(19.dp))
                    }
                }
                IconButton(
                    onClick = {
                        if (expanded) {
                            keyboard?.hide()
                            onSubmitSearch()
                        } else {
                            onFilterClick()
                        }
                    },
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.Search else Icons.Rounded.Tune,
                        contentDescription = if (expanded) "Submit search" else "Layers and filters",
                        tint = if (expanded) Color(0xFFC1FF57) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Unrolled Search Suggestions / Results Drawer
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInVertically { -it / 4 },
            exit = fadeOut() + slideOutVertically { -it / 4 }
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF111C2E).copy(alpha = 0.98f),
                border = BorderStroke(1.dp, Color(0xFF29364D)),
                shadowElevation = 14.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (noResultsSubmitted) {
                        Text(
                            text = "No places found for \"$query\". Try Phoenix Marketcity, Marina Beach, or Anna Nagar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    } else if (searchResults.isNotEmpty()) {
                        searchResults.take(5).forEach { result ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        collapse()
                                        onSelectResult(result)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Place, contentDescription = null, tint = Color(0xFFC1FF57), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(result.shortName, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(result.displayName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF8496AD), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    } else {
                        if (savedLocations.isNotEmpty()) {
                            Text("Saved Places", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8496AD))
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(savedLocations.take(5)) { loc ->
                                    AssistChip(
                                        onClick = {
                                            collapse()
                                            onSelectSavedLocation(loc)
                                        },
                                        label = { Text(loc.name, maxLines = 1, softWrap = false, color = Color.White) },
                                        leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, tint = colors.error, modifier = Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (recentSearches.isNotEmpty()) "Recent Searches" else "Popular in Chennai", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8496AD))
                            if (recentSearches.isNotEmpty()) {
                                TextButton(onClick = onClearRecentSearches, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                    Text("Clear", fontSize = 11.sp, color = Color(0xFF8496AD))
                                }
                            }
                        }
                        val terms = recentSearches.ifEmpty {
                            listOf("Phoenix Marketcity", "Marina Beach", "Chennai Central", "VR Chennai", "Anna Nagar")
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(terms.take(6)) { term ->
                                AssistChip(
                                    onClick = {
                                        onQueryChange(term)
                                        keyboard?.hide()
                                        onSubmitSearch()
                                    },
                                    label = { Text(term, maxLines = 1, softWrap = false, color = Color.White) },
                                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, tint = Color(0xFFC1FF57), modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Section 6: Single compact horizontally scrollable category row (Parking | EV Charging | Fuel | Service | All)
 * with gliding lime-green selected capsule and 48dp accessible touch targets.
 */
@Composable
private fun CompactMapCategoryRow(
    chips: List<GlidingChipItem>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_map_category_row")
    ) {
        items(chips, key = { it.id }) { chip ->
            val selected = chip.id == selectedId
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(chip.id) },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) Color(0xFFC1FF57) else Color(0xFF111C2E).copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, if (selected) Color(0xFFC1FF57) else Color(0xFF29364D)),
                    shadowElevation = if (selected) 6.dp else 2.dp,
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (chip.icon != null) {
                            Icon(
                                imageVector = chip.icon,
                                contentDescription = null,
                                tint = if (selected) Color(0xFF0B1120) else (chip.accentColor ?: Color.White),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = chip.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) Color(0xFF0B1120) else Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF111C2E).copy(alpha = 0.92f),
            border = BorderStroke(1.dp, Color(0xFF29364D)),
            shadowElevation = 6.dp,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
    }
}
