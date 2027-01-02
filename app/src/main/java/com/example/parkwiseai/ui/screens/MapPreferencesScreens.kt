package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.parkwiseai.viewmodel.ParkingViewModel
import kotlinx.coroutines.launch

/**
 * Screen 56: Saved Map Locations — Unified Saved Parking Hubs, Saved EV Chargers,
 * and Saved Fuel & Service Stations with GlidingSegmentedTabs and swipe-to-remove + Undo.
 */
@Composable
fun SavedMapLocationsScreen(
    parkingViewModel: ParkingViewModel,
    mapViewModel: MapViewModel,
    settingsViewModel: AppSettingsViewModel,
    onSelectParking: (Int) -> Unit,
    onSelectStation: (MapStation) -> Unit,
    onExploreMap: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val context = LocalContext.current
    val parkingState by parkingViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    var activeTab by remember { mutableStateOf("ALL") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val savedParking = remember(parkingState.locations, settingsState.savedLocationIds) {
        parkingState.locations.filter { it.id in settingsState.savedLocationIds }
    }
    val savedEv = remember(settingsState.savedStations) {
        settingsState.savedStations.filter { it.category == "ev_charging" }
    }
    val savedFuelService = remember(settingsState.savedStations) {
        settingsState.savedStations.filter { it.category != "ev_charging" }
    }

    val tabs = remember(savedParking.size, savedEv.size, savedFuelService.size) {
        listOf(
            GlidingChipItem("ALL", "All (${savedParking.size + settingsState.savedStations.size})", Icons.Rounded.Favorite, Color(0xFF5064FF)),
            GlidingChipItem("PARKING", "Parking (${savedParking.size})", Icons.Rounded.LocalParking, Color(0xFF22C55E)),
            GlidingChipItem("EV", "EV (${savedEv.size})", Icons.Rounded.EvStation, Color(0xFFA855F7)),
            GlidingChipItem("FUEL", "Fuel & Service (${savedFuelService.size})", Icons.Rounded.LocalGasStation, Color(0xFFF97316))
        )
    }

    val shownParking = if (activeTab in listOf("ALL", "PARKING")) savedParking else emptyList()
    val shownStations = when (activeTab) {
        "ALL" -> settingsState.savedStations
        "EV" -> savedEv
        "FUEL" -> savedFuelService
        else -> emptyList()
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.background)
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            ParkWiseTopBar(
                title = "Saved Map Locations",
                subtitle = "Swipe left to remove, Bookable hubs & OSM stations",
                onBackClick = onBack,
                modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            )

            Spacer(modifier = Modifier.height(12.dp))

            GlidingSegmentedTabs(
                items = tabs,
                selectedId = activeTab,
                onSelect = { activeTab = it.id },
                horizontalContentPadding = ParkWiseDimens.ScreenHorizontalPadding
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (shownParking.isEmpty() && shownStations.isEmpty()) {
                Box(modifier = Modifier.padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)) {
                    EmptyState(
                        title = "No Saved Locations Here",
                        description = "Save any parking hub, EV charging point, fuel pump, or service centre directly from the smart map.",
                        icon = Icons.Rounded.FavoriteBorder,
                        actionLabel = "Open Smart Map",
                        onAction = onExploreMap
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
                    itemsIndexed(shownParking, key = { _, loc -> "sp_${loc.id}" }) { idx, loc ->
                        SwipeActionContainer(
                            actionLabel = "Remove",
                            onDismiss = {
                                settingsViewModel.toggleSavedLocation(loc.id)
                                parkingViewModel.syncFavorite(loc.id, false)
                                scope.launch {
                                    val r = snackbarHostState.showSnackbar("Removed ${loc.name}", "Undo", duration = SnackbarDuration.Short)
                                    if (r == SnackbarResult.ActionPerformed) {
                                        settingsViewModel.toggleSavedLocation(loc.id)
                                        parkingViewModel.syncFavorite(loc.id, true)
                                    }
                                }
                            }
                        ) {
                            AnimatedParkingCard(
                                location = loc,
                                index = idx,
                                isFavorite = true,
                                onToggleFavorite = {
                                    settingsViewModel.toggleSavedLocation(loc.id)
                                    parkingViewModel.syncFavorite(loc.id, false)
                                },
                                onClick = {
                                    parkingViewModel.selectLocation(loc)
                                    onSelectParking(loc.id)
                                }
                            )
                        }
                    }

                    itemsIndexed(shownStations, key = { _, st -> "ss_${st.id}" }) { idx, st ->
                        SwipeActionContainer(
                            actionLabel = "Remove",
                            onDismiss = {
                                settingsViewModel.removeSavedStation(st.id)
                                scope.launch {
                                    val r = snackbarHostState.showSnackbar("Removed ${st.displayTitle}", "Undo", duration = SnackbarDuration.Short)
                                    if (r == SnackbarResult.ActionPerformed) {
                                        settingsViewModel.toggleSavedStation(st)
                                    }
                                }
                            }
                        ) {
                            AnimatedStationCard(
                                station = st,
                                index = idx,
                                isSaved = true,
                                onToggleSave = { settingsViewModel.toggleSavedStation(st) },
                                onViewDetails = {
                                    mapViewModel.selectStation(st)
                                    onSelectStation(st)
                                },
                                onViewOnMap = {
                                    mapViewModel.selectStation(st)
                                    onExploreMap()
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
 * Screen 57: Advanced Map Preferences — Default OpenFreeMap style, radius, default EV/Fuel/Service
 * layers, auto-refresh squash toggles, and search history management.
 */
@Composable
fun AdvancedMapPreferencesScreen(
    settingsViewModel: AppSettingsViewModel,
    mapViewModel: MapViewModel,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val settings by settingsViewModel.uiState.collectAsState()
    var historyClearedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 14.dp)
    ) {
        ParkWiseTopBar(
            title = "Advanced Map Preferences",
            subtitle = "Customize OpenFreeMap style, default layers & live polling",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseCard {
            Text("Map Appearance", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))
            GlidingSegmentedTabs(
                items = MapStyleOption.selectableEntries.map { opt ->
                    GlidingChipItem(opt.name, opt.label, Icons.Rounded.Layers, colors.primaryBlue)
                },
                selectedId = settings.defaultMapStyleKey,
                onSelect = { settingsViewModel.setDefaultMapStyleKey(it.id) }
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Default Search Radius: ${settings.defaultMapRadiusKm.toInt()} km",
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText
            )
            Slider(
                value = settings.defaultMapRadiusKm,
                onValueChange = {
                    settingsViewModel.setDefaultMapRadiusKm(it)
                    mapViewModel.setRadiusKm(it.toDouble())
                },
                valueRange = 1f..25f,
                steps = 23
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard {
            Text("Default Map Layers & Refresh", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            PrefSquashRow(
                title = "Auto-Refresh Live Availability",
                subtitle = "Poll visible parking hubs every 30 seconds while map is open",
                checked = settings.autoRefreshMapEnabled,
                onCheckedChange = { settingsViewModel.setAutoRefreshMapEnabled(it) }
            )
            PrefSquashRow(
                title = "Show EV Charging Stations",
                subtitle = "Display purple OpenStreetMap EV charger pins in All mode",
                checked = settings.showEvLayerDefault,
                onCheckedChange = { settingsViewModel.setShowEvLayerDefault(it) }
            )
            PrefSquashRow(
                title = "Show Petrol, Diesel & CNG Stations",
                subtitle = "Display orange/cyan OpenStreetMap fuel station pins",
                checked = settings.showFuelLayerDefault,
                onCheckedChange = { settingsViewModel.setShowFuelLayerDefault(it) }
            )
            PrefSquashRow(
                title = "Show Vehicle Service Centres",
                subtitle = "Display car repair & maintenance workshops on map",
                checked = settings.showServiceLayerDefault,
                onCheckedChange = { settingsViewModel.setShowServiceLayerDefault(it) }
            )
            PrefSquashRow(
                title = "Accessibility Zoom Controls",
                subtitle = "Show +/- zoom buttons on the Explore Map screen",
                checked = settings.showAccessibilityZoomButtons,
                onCheckedChange = { settingsViewModel.setShowAccessibilityZoomButtons(it) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        ParkWiseCard {
            Text("Search Cache & History", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(8.dp))
            if (historyClearedBanner) {
                StatusChip(label = "Recent searches cleared", color = colors.success, icon = Icons.Rounded.CheckCircle)
                Spacer(modifier = Modifier.height(8.dp))
            }
            SecondaryButton(
                text = "Clear Recent Destination History",
                leadingIcon = Icons.Rounded.DeleteSweep,
                onClick = {
                    settingsViewModel.clearRecentSearches()
                    historyClearedBanner = true
                }
            )
        }
    }
}

/**
 * Screen 58: Vehicle Fuel & Connector Preferences (Module 17) —
 * Configures fuel category (Petrol / Diesel / Electric / CNG / Hybrid), optional EV connector,
 * and manual override switch without ever assuming battery % or fuel levels.
 */
@Composable
fun VehicleFuelPreferencesScreen(
    settingsViewModel: AppSettingsViewModel,
    mapViewModel: MapViewModel,
    onBack: () -> Unit
) {
    val colors = ParkWiseTheme.colors
    val settings by settingsViewModel.uiState.collectAsState()
    var savedConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding, vertical = 14.dp)
    ) {
        ParkWiseTopBar(
            title = "Fuel & EV Connector",
            subtitle = "Personalise map recommendations for your vehicle",
            onBackClick = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        ParkWiseCard(elevated = true) {
            Text("Primary Vehicle Fuel Type", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(modifier = Modifier.height(10.dp))

            val fuelColors = mapOf(
                VehicleFuelType.PETROL to Color(0xFFF97316),
                VehicleFuelType.DIESEL to Color(0xFFFB923C),
                VehicleFuelType.ELECTRIC to Color(0xFFA855F7),
                VehicleFuelType.CNG to Color(0xFF06B6D4),
                VehicleFuelType.HYBRID to Color(0xFF22C55E)
            )
            GlidingSegmentedTabs(
                items = VehicleFuelType.entries.map { ft ->
                    GlidingChipItem(
                        id = ft.key,
                        label = ft.label,
                        icon = if (ft == VehicleFuelType.ELECTRIC) Icons.Rounded.EvStation else Icons.Rounded.LocalGasStation,
                        accentColor = fuelColors[ft] ?: colors.primaryBlue
                    )
                },
                selectedId = settings.vehicleFuelType.key,
                onSelect = { item ->
                    val chosen = VehicleFuelType.fromKey(item.id)
                    settingsViewModel.setVehicleFuelType(chosen)
                    savedConfirm = false
                }
            )

            Spacer(modifier = Modifier.height(18.dp))
            Text("Optional EV Connector Preference", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Text(
                text = "Used to prioritise matching Type 2, CCS2, or CHAdeMO stations when known in OpenStreetMap.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(10.dp))

            GlidingSegmentedTabs(
                items = EvConnectorPreference.entries.map { conn ->
                    GlidingChipItem(conn.key, conn.label, Icons.Rounded.ElectricalServices, Color(0xFFA855F7))
                },
                selectedId = settings.vehicleConnectorType.key,
                onSelect = { item ->
                    settingsViewModel.setVehicleConnectorType(EvConnectorPreference.fromKey(item.id))
                    savedConfirm = false
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            PrefSquashRow(
                title = "Manual Override",
                subtitle = "Disable automatic vehicle-based suggestion chip on the map",
                checked = settings.manualRecommendationOverride,
                onCheckedChange = { settingsViewModel.setManualRecommendationOverride(it) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.secondaryBackground,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.primaryBlue, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "ParkWise prioritises stations matching your selected fuel or EV connector and never assumes remaining fuel or battery percentage without vehicle telemetry.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        ProgressActionButton(
            text = "Apply Vehicle Preferences",
            state = if (savedConfirm) ActionButtonState.SUCCESS else ActionButtonState.IDLE,
            successText = "Preferences Applied",
            useLimeAccent = true,
            leadingIcon = Icons.Rounded.CheckCircle,
            onClick = {
                if (!settings.manualRecommendationOverride) {
                    mapViewModel.selectCategory(mapViewModel.recommendedCategoryForFuel(settings.vehicleFuelType))
                }
                savedConfirm = true
            }
        )
    }
}

@Composable
private fun PrefSquashRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ParkWiseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
        }
        Spacer(modifier = Modifier.width(8.dp))
        SquashToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
