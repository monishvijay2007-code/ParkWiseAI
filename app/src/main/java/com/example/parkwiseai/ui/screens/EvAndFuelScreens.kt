package com.example.parkwiseai.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.data.maps.MapServices
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.MapViewModel

/**
 * Screen 51: Nearby EV Charging Stations — OpenStreetMap Overpass EV chargers with
 * Type 2, CCS2, CHAdeMO, AC, DC Fast, Public Access & Distance filters, connector prioritisation,
 * SkeletonHandoff & ElasticPullToRefresh.
 */
@Composable
fun NearbyEvStationsScreen(
    mapViewModel: MapViewModel,
    settingsViewModel: AppSettingsViewModel,
    onOpenDetails: (MapStation) -> Unit,
    onOpenOnMap: (MapStation) -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val mapState by mapViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val filters = mapState.evFilters

    LaunchedEffect(Unit) {
        mapViewModel.ensureStationsLoadedIfNeeded()
    }

    val evStations = remember(mapState.stations, filters, settingsState.vehicleConnectorType) {
        val filtered = mapViewModel.filteredStationsForCategory(
            category = MapPlaceCategory.EV_CHARGING,
            evFilters = filters
        )
        mapViewModel.prioritizeEvStationsByConnector(filtered, settingsState.vehicleConnectorType)
    }

    ElasticPullToRefresh(
        isRefreshing = mapState.isLoadingStations,
        onRefresh = { mapViewModel.refreshNearbyStations(forceRefresh = true) },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            ParkWiseTopBar(
                title = "EV Charging Stations",
                subtitle = "${evStations.size} OpenStreetMap chargers, Connector: ${settingsState.vehicleConnectorType.label}",
                onBackClick = onBack,
                modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // EV Connector & Speed Filter Chips (single-line, horizontally scrollable)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            ) {
                item {
                    FilterChip(
                        selected = filters.type2Only,
                        onClick = { mapViewModel.updateEvFilters(filters.copy(type2Only = !filters.type2Only)) },
                        label = { Text("Type 2", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.ccs2Only,
                        onClick = { mapViewModel.updateEvFilters(filters.copy(ccs2Only = !filters.ccs2Only)) },
                        label = { Text("CCS2", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.chademoOnly,
                        onClick = { mapViewModel.updateEvFilters(filters.copy(chademoOnly = !filters.chademoOnly)) },
                        label = { Text("CHAdeMO", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.acOnly,
                        onClick = { mapViewModel.updateEvFilters(filters.copy(acOnly = !filters.acOnly)) },
                        label = { Text("AC Charging", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.dcFastOnly,
                        onClick = { mapViewModel.updateEvFilters(filters.copy(dcFastOnly = !filters.dcFastOnly)) },
                        label = { Text("DC Fast", maxLines = 1, softWrap = false) }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.publicAccessOnly,
                        onClick = { mapViewModel.updateEvFilters(filters.copy(publicAccessOnly = !filters.publicAccessOnly)) },
                        label = { Text("Public Access", maxLines = 1, softWrap = false) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Distance limit strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Max ${filters.maxDistanceKm.toInt()} km", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                Spacer(modifier = Modifier.width(10.dp))
                Slider(
                    value = filters.maxDistanceKm,
                    onValueChange = { mapViewModel.updateEvFilters(filters.copy(maxDistanceKm = it)) },
                    valueRange = 1f..20f,
                    modifier = Modifier.weight(1f)
                )
            }

            if (mapState.stationNotice != null) {
                Text(
                    text = mapState.stationNotice!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning,
                    modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 4.dp)
                )
            }

            SkeletonHandoff(
                isLoading = mapState.isLoadingStations && evStations.isEmpty(),
                skeleton = {
                    Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                        EvStationCardSkeleton(count = 4)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                if (evStations.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                        EmptyState(
                            title = "No Matching EV Chargers",
                            description = "Clear connector filters or expand the search radius to query nearby OpenStreetMap chargers.",
                            icon = Icons.Rounded.EvStation,
                            actionLabel = "Refresh 10 km",
                            onAction = {
                                mapViewModel.updateEvFilters(EvStationFilters())
                                mapViewModel.refreshNearbyStations(radiusMetres = 10_000, forceRefresh = true)
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = ParkWiseDimens.ScreenHorizontalPadding,
                            end = ParkWiseDimens.ScreenHorizontalPadding,
                            top = 6.dp,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(evStations, key = { _, st -> st.id }) { idx, st ->
                            val isSaved = settingsState.savedStations.any { it.id == st.id }
                            AnimatedStationCard(
                                station = st,
                                index = idx,
                                isSaved = isSaved,
                                onToggleSave = { settingsViewModel.toggleSavedStation(st) },
                                onViewDetails = {
                                    mapViewModel.selectStation(st)
                                    onOpenDetails(st)
                                },
                                onViewOnMap = {
                                    mapViewModel.selectStation(st)
                                    onOpenOnMap(st)
                                },
                                onNavigate = {
                                    MapServices.launchExternalNavigation(context, st.latitude, st.longitude)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screen 52: EV Charging Station Details — Authentic OpenStreetMap metadata only.
 * Displays "Live availability unavailable" transparently and never allows fabricated charger reservations.
 */
@Composable
fun EvStationDetailsScreen(
    mapViewModel: MapViewModel,
    settingsViewModel: AppSettingsViewModel,
    onFindNearbyParking: () -> Unit,
    onViewOnMap: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val mapState by mapViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val station = mapState.selectedStation

    LaunchedEffect(station?.id) {
        if (station != null) mapViewModel.loadRouteToStation(station)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 14.dp)
    ) {
        ParkWiseTopBar(
            title = "EV Charger Details",
            subtitle = station?.operatorName ?: "OpenStreetMap Charging Point",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (station == null) {
            EmptyState(
                title = "No EV Station Selected",
                description = "Pick an EV charger from the map or Nearby EV list.",
                icon = Icons.Rounded.EvStation,
                actionLabel = "Go Back",
                onAction = onBack
            )
            return
        }

        val isSaved = settingsState.savedStations.any { it.id == station.id }
        val route = mapState.routePreview

        ParkWiseCard(elevated = true) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusChip(label = "EV CHARGING", color = Color(0xFFA855F7), icon = Icons.Rounded.EvStation)
                IconButton(onClick = { settingsViewModel.toggleSavedStation(station) }) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Save station",
                        tint = if (isSaved) colors.error else colors.secondaryText
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(station.displayTitle, style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
            if (!station.address.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(station.address, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.secondaryBackground,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = Color(0xFFA855F7), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Live availability unavailable. Details shown directly from ${station.source}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            StationDetailRow("Operator", station.operatorName ?: station.brand ?: "Not listed in OSM")
            StationDetailRow("Distance", "${station.distanceKm} km straight-line")
            if (route?.isAvailable == true) {
                StationDetailRow("Estimated Travel", "${route.distanceKm} km drive, ${route.durationMinutes} min (ETA ${route.etaLabel})")
            }
            StationDetailRow(
                "Connector Types",
                if (station.connectors.isNotEmpty()) station.connectors.joinToString(", ") else "Not specified in OSM"
            )
            StationDetailRow("Charging Power", station.powerKw ?: "Not specified in OSM")
            StationDetailRow("Charging Points", station.capacity ?: "Not specified in OSM")
            StationDetailRow("Opening Hours", station.openingHours ?: "Not listed")
            StationDetailRow("Access", station.access ?: "Not specified")
            StationDetailRow("Charging Fees", station.fee ?: "Check at station")
            StationDetailRow("Contact", station.phone ?: "Not listed")
            StationDetailRow("Data Source", station.source)
            if (station.lastUpdated.isNotBlank()) {
                StationDetailRow("Last Updated", station.lastUpdated.take(19).replace("T", " "))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseButton(
            text = "Get Directions",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.Directions,
            onClick = { MapServices.launchExternalNavigation(context, station.latitude, station.longitude) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SecondaryButton(
                text = "View on Map",
                leadingIcon = Icons.Rounded.Map,
                onClick = onViewOnMap,
                modifier = Modifier.weight(1f)
            )
            if (!station.phone.isNullOrBlank()) {
                SecondaryButton(
                    text = "Call Station",
                    leadingIcon = Icons.Rounded.Call,
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${station.phone}")))
                        } catch (_: Exception) {
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        SecondaryButton(
            text = "Find Nearby Parking",
            leadingIcon = Icons.Rounded.LocalParking,
            onClick = {
                mapViewModel.selectStation(null)
                mapViewModel.selectCategory(MapPlaceCategory.PARKING)
                mapViewModel.searchThisArea(station.latitude, station.longitude, 3.0)
                onFindNearbyParking()
            }
        )
    }
}

/**
 * Screen 53: Nearby Fuel Stations — Gliding tabs for All Fuel, Petrol, Diesel & CNG,
 * dynamic Indian brand filtering from actual OSM data (IndianOil, BPCL, HPCL, Shell, Nayara, Jio-bp).
 */
@Composable
fun NearbyFuelStationsScreen(
    mapViewModel: MapViewModel,
    settingsViewModel: AppSettingsViewModel,
    onOpenDetails: (MapStation) -> Unit,
    onOpenOnMap: (MapStation) -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val mapState by mapViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    var selectedFuelTab by remember { mutableStateOf("ALL") }
    var selectedBrand by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        mapViewModel.ensureStationsLoadedIfNeeded()
    }

    val allFuel = remember(mapState.stations) {
        mapState.stations.filter { it.category == "fuel" }
    }
    val discoveredBrands = remember(allFuel) {
        allFuel.mapNotNull { it.brand?.trim()?.takeIf { b -> b.isNotEmpty() } }
            .distinct()
            .take(8)
    }

    val filteredFuel = remember(allFuel, selectedFuelTab, selectedBrand) {
        allFuel.filter { st ->
            val fuelMatch = when (selectedFuelTab) {
                "PETROL" -> st.fuelPetrol != false
                "DIESEL" -> st.fuelDiesel == true
                "CNG" -> st.fuelCng == true
                else -> true
            }
            val brandMatch = selectedBrand == null ||
                st.brand.equals(selectedBrand, ignoreCase = true) ||
                st.displayTitle.contains(selectedBrand!!, ignoreCase = true)
            fuelMatch && brandMatch
        }
    }

    val fuelTabs = remember {
        listOf(
            GlidingChipItem("ALL", "All Fuel", Icons.Rounded.LocalGasStation, Color(0xFFF97316)),
            GlidingChipItem("PETROL", "Petrol", Icons.Rounded.LocalGasStation, Color(0xFFF97316)),
            GlidingChipItem("DIESEL", "Diesel", Icons.Rounded.LocalGasStation, Color(0xFFFB923C)),
            GlidingChipItem("CNG", "CNG", Icons.Rounded.PropaneTank, Color(0xFF06B6D4))
        )
    }

    ElasticPullToRefresh(
        isRefreshing = mapState.isLoadingStations,
        onRefresh = { mapViewModel.refreshNearbyStations(forceRefresh = true) },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            ParkWiseTopBar(
                title = "Nearby Fuel Stations",
                subtitle = "${filteredFuel.size} stations from OpenStreetMap, Prices shown only with verified feed",
                onBackClick = onBack,
                modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            )

            Spacer(modifier = Modifier.height(10.dp))

            GlidingSegmentedTabs(
                items = fuelTabs,
                selectedId = selectedFuelTab,
                onSelect = { selectedFuelTab = it.id },
                horizontalContentPadding = ParkWiseDimens.ScreenHorizontalPadding
            )

            if (discoveredBrands.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
                ) {
                    item {
                        FilterChip(
                            selected = selectedBrand == null,
                            onClick = { selectedBrand = null },
                            label = { Text("All Brands", maxLines = 1, softWrap = false) }
                        )
                    }
                    items(discoveredBrands) { brand ->
                        FilterChip(
                            selected = selectedBrand == brand,
                            onClick = { selectedBrand = if (selectedBrand == brand) null else brand },
                            label = { Text(brand, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SkeletonHandoff(
                isLoading = mapState.isLoadingStations && allFuel.isEmpty(),
                skeleton = {
                    Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                        FuelStationCardSkeleton(count = 4)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                if (filteredFuel.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                        EmptyState(
                            title = "No Matching Fuel Stations",
                            description = "Try switching back to All Fuel or expanding the search radius.",
                            icon = Icons.Rounded.LocalGasStation,
                            actionLabel = "Search 10 km",
                            onAction = {
                                selectedFuelTab = "ALL"
                                selectedBrand = null
                                mapViewModel.refreshNearbyStations(radiusMetres = 10_000, forceRefresh = true)
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = ParkWiseDimens.ScreenHorizontalPadding,
                            end = ParkWiseDimens.ScreenHorizontalPadding,
                            top = 4.dp,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(filteredFuel, key = { _, st -> st.id }) { idx, st ->
                            val isSaved = settingsState.savedStations.any { it.id == st.id }
                            AnimatedStationCard(
                                station = st,
                                index = idx,
                                isSaved = isSaved,
                                onToggleSave = { settingsViewModel.toggleSavedStation(st) },
                                onViewDetails = {
                                    mapViewModel.selectStation(st)
                                    onOpenDetails(st)
                                },
                                onViewOnMap = {
                                    mapViewModel.selectStation(st)
                                    onOpenOnMap(st)
                                },
                                onNavigate = {
                                    MapServices.launchExternalNavigation(context, st.latitude, st.longitude)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screen 54: Fuel Station Details — Authentic OpenStreetMap tags for brand, petrol/diesel/CNG,
 * opening hours, phone, amenities & navigation. Never fabricates fuel prices.
 */
@Composable
fun FuelStationDetailsScreen(
    mapViewModel: MapViewModel,
    settingsViewModel: AppSettingsViewModel,
    onViewOnMap: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val mapState by mapViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val station = mapState.selectedStation

    LaunchedEffect(station?.id) {
        if (station != null) mapViewModel.loadRouteToStation(station)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 14.dp)
    ) {
        ParkWiseTopBar(
            title = "Fuel Station Details",
            subtitle = station?.brand ?: "OpenStreetMap Fuel Station",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (station == null) {
            EmptyState(
                title = "No Station Selected",
                description = "Pick a petrol, diesel, or CNG station from the map or Nearby Fuel list.",
                icon = Icons.Rounded.LocalGasStation,
                actionLabel = "Go Back",
                onAction = onBack
            )
            return
        }

        val isSaved = settingsState.savedStations.any { it.id == station.id }
        val route = mapState.routePreview
        val accent = if (station.isCngOnlyOrPrimary) Color(0xFF06B6D4) else Color(0xFFF97316)

        ParkWiseCard(elevated = true) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusChip(
                    label = if (station.isCngOnlyOrPrimary) "CNG STATION" else "FUEL STATION",
                    color = accent,
                    icon = Icons.Rounded.LocalGasStation
                )
                IconButton(onClick = { settingsViewModel.toggleSavedStation(station) }) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Save station",
                        tint = if (isSaved) colors.error else colors.secondaryText
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(station.displayTitle, style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
            if (!station.address.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(station.address, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
            }
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            StationDetailRow("Brand", station.brand ?: "Not specified in OSM")
            StationDetailRow("Distance", "${station.distanceKm} km straight-line")
            if (route?.isAvailable == true) {
                StationDetailRow("Estimated Travel", "${route.distanceKm} km drive, ${route.durationMinutes} min")
            }
            StationDetailRow("Opening Hours", station.openingHours ?: "Not listed")
            StationDetailRow("Petrol", tagStatusLabel(station.fuelPetrol))
            StationDetailRow("Diesel", tagStatusLabel(station.fuelDiesel))
            StationDetailRow("CNG", tagStatusLabel(station.fuelCng))
            StationDetailRow("Contact", station.phone ?: "Not listed")
            StationDetailRow(
                "Amenities",
                if (station.amenities.isNotEmpty()) station.amenities.joinToString(", ") else "Not listed in OSM"
            )
            StationDetailRow("Fuel Prices", "Unavailable (no live tariff feed connected)")
            StationDetailRow("Data Source", station.source)
        }

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseButton(
            text = "Start Navigation",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.Directions,
            onClick = { MapServices.launchExternalNavigation(context, station.latitude, station.longitude) }
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SecondaryButton(
                text = "View on Map",
                leadingIcon = Icons.Rounded.Map,
                onClick = onViewOnMap,
                modifier = Modifier.weight(1f)
            )
            if (!station.phone.isNullOrBlank()) {
                SecondaryButton(
                    text = "Call Station",
                    leadingIcon = Icons.Rounded.Call,
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${station.phone}")))
                        } catch (_: Exception) {
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Screen 55: Vehicle Service Centres — Nearby OpenStreetMap `shop=car_repair` service centres.
 */
@Composable
fun VehicleServiceCentresScreen(
    mapViewModel: MapViewModel,
    settingsViewModel: AppSettingsViewModel,
    onOpenOnMap: (MapStation) -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val mapState by mapViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        mapViewModel.ensureStationsLoadedIfNeeded()
    }

    val centres = remember(mapState.stations) {
        mapState.stations.filter { it.category == "service" }
    }

    ElasticPullToRefresh(
        isRefreshing = mapState.isLoadingStations,
        onRefresh = { mapViewModel.refreshNearbyStations(forceRefresh = true) },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            ParkWiseTopBar(
                title = "Vehicle Service Centres",
                subtitle = "${centres.size} nearby repair & maintenance workshops (OpenStreetMap)",
                onBackClick = onBack,
                modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            )

            Spacer(modifier = Modifier.height(12.dp))

            SkeletonHandoff(
                isLoading = mapState.isLoadingStations && centres.isEmpty(),
                skeleton = {
                    Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                        EvStationCardSkeleton(count = 4)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                if (centres.isEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                        EmptyState(
                            title = "No Service Centres Found Nearby",
                            description = "Expand search radius to 10 km to find nearby vehicle workshops from OpenStreetMap.",
                            icon = Icons.Rounded.Build,
                            actionLabel = "Search 10 km",
                            onAction = { mapViewModel.refreshNearbyStations(radiusMetres = 10_000, forceRefresh = true) }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = ParkWiseDimens.ScreenHorizontalPadding,
                            end = ParkWiseDimens.ScreenHorizontalPadding,
                            top = 4.dp,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(centres, key = { _, st -> st.id }) { idx, st ->
                            val isSaved = settingsState.savedStations.any { it.id == st.id }
                            AnimatedStationCard(
                                station = st,
                                index = idx,
                                isSaved = isSaved,
                                onToggleSave = { settingsViewModel.toggleSavedStation(st) },
                                onViewDetails = {
                                    mapViewModel.selectStation(st)
                                    onOpenOnMap(st)
                                },
                                onViewOnMap = {
                                    mapViewModel.selectStation(st)
                                    onOpenOnMap(st)
                                },
                                onNavigate = {
                                    MapServices.launchExternalNavigation(context, st.latitude, st.longitude)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StationDetailRow(label: String, value: String) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, fontWeight = FontWeight.SemiBold)
    }
}

private fun tagStatusLabel(flag: Boolean?): String = when (flag) {
    true -> "Available (Confirmed)"
    false -> "Not available"
    null -> "Not specified in OSM"
}
