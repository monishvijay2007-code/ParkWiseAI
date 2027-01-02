package com.example.parkwiseai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.parkwiseai.ui.components.*
import com.example.parkwiseai.ui.motion.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.viewmodel.AppSettingsViewModel
import com.example.parkwiseai.viewmodel.BookingViewModel
import com.example.parkwiseai.viewmodel.ParkingViewModel
import com.example.parkwiseai.viewmodel.VehicleViewModel

/**
 * Screen 15: Find Parking — Destination search, recent searches, map/list toggle, sorting, favourites, filters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FindParkingScreen(
    parkingViewModel: ParkingViewModel,
    mapViewModel: com.example.parkwiseai.viewmodel.MapViewModel,
    vehicleViewModel: VehicleViewModel,
    bookingViewModel: BookingViewModel,
    settingsViewModel: AppSettingsViewModel,
    onLocationSelected: (Int) -> Unit,
    onOpenLiveMap: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenBestMatches: () -> Unit,
    onOpenWaitingQueue: () -> Unit,
    bottomNavClearance: Dp = 120.dp
) {
    val colors = ParkWiseTheme.colors
    val state by parkingViewModel.uiState.collectAsStateWithLifecycle()
    val mapState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    var showMapMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (state.locations.isEmpty()) parkingViewModel.loadLocations()
        if (mapState.nearbyLocations.isEmpty()) mapViewModel.refreshNearbyParking()
    }

    val displayed = state.filteredLocations

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = ParkWiseDimens.ScreenHorizontalPadding)
            .padding(top = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Explore Parking", style = MaterialTheme.typography.headlineLarge, color = colors.primaryText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showMapMode,
                    onClick = { showMapMode = !showMapMode },
                    label = { Text(if (showMapMode) "List" else "Map") },
                    leadingIcon = {
                        Icon(
                            if (showMapMode) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.Map,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                IconButton(onClick = onOpenLiveMap) {
                    Icon(Icons.Rounded.OpenInFull, contentDescription = "Full map", tint = colors.primaryBlue)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        ParkWiseSearchBar(
            query = state.searchQuery,
            onQueryChange = {
                parkingViewModel.updateSearchQuery(it)
                if (it.length >= 3) settingsViewModel.addRecentSearch(it)
            },
            onFilterClick = onOpenFilters,
            filterCount = state.filters.activeFilterCount
        )

        // Recent searches chips
        if (settingsState.recentSearches.isNotEmpty() && state.searchQuery.isBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(settingsState.recentSearches) { recent ->
                    AssistChip(
                        onClick = { parkingViewModel.updateSearchQuery(recent) },
                        label = { Text(recent) },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Sorting & Quick AI Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val sorts = listOf(
                "DISTANCE" to "Nearest",
                "PRICE_LOW" to "Lowest Price",
                "AVAILABILITY" to "Most Open",
                "RATING" to "Top Rated"
            )
            items(sorts) { (key, label) ->
                FilterChip(
                    selected = state.filters.sortBy == key,
                    onClick = { parkingViewModel.updateSortBy(key) },
                    label = { Text(label) }
                )
            }
            item {
                AssistChip(
                    onClick = onOpenBestMatches,
                    label = { Text("Recommended") },
                    leadingIcon = { Icon(Icons.Rounded.LocalParking, contentDescription = null, tint = colors.accentLimeOnSurface, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (showMapMode) {
            ParkWiseMapLibreView(
                locations = displayed,
                selectedLocation = state.selectedLocation,
                userLocation = mapState.userLocation,
                onSelectLocation = { loc ->
                    parkingViewModel.selectLocation(loc)
                    mapViewModel.selectLocation(loc)
                    settingsViewModel.recordRecentLocation(loc.id)
                },
                initialCameraCenter = if (mapState.savedCameraLat != null && mapState.savedCameraLng != null) {
                    com.example.parkwiseai.data.model.GeoPoint(mapState.savedCameraLat!!, mapState.savedCameraLng!!)
                } else null,
                initialZoom = mapState.savedCameraZoom ?: com.example.parkwiseai.data.model.UserLocationState.DEFAULT_ZOOM,
                initialBearing = mapState.savedCameraBearing,
                autoFitMarkersOnFirstLoad = mapState.savedCameraLat == null,
                onOpenListFallback = { showMapMode = false },
                onCameraIdle = { lat, lng, zoom, bearing, visKm ->
                    mapViewModel.saveCameraPosition(lat, lng, zoom, bearing, visKm)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            state.selectedLocation?.let { loc ->
                Spacer(modifier = Modifier.height(10.dp))
                ParkingLocationCard(
                    location = loc,
                    isFavorite = loc.id in settingsState.savedLocationIds,
                    onToggleFavorite = { settingsViewModel.toggleSavedLocation(loc.id) },
                    onClick = { onLocationSelected(loc.id) }
                )
            }
            Spacer(modifier = Modifier.height(bottomNavClearance))
        } else {
            ElasticPullToRefresh(
                isRefreshing = state.isLoading,
                onRefresh = { parkingViewModel.loadLocations() },
                modifier = Modifier.weight(1f)
            ) {
                SkeletonHandoff(
                    isLoading = state.isLoading && displayed.isEmpty(),
                    skeleton = { ParkingCardSkeleton(count = 3) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = bottomNavClearance)
                    ) {
                        if (state.error != null) {
                            item { ErrorMessage(message = state.error!!, onRetry = { parkingViewModel.loadLocations() }) }
                        }
                        if (displayed.isEmpty()) {
                            item {
                                EmptyState(
                                    title = "No Matching Parking",
                                    description = "Try clearing filters or join the smart waiting list for peak locations.",
                                    actionLabel = "Reset Filters",
                                    onAction = {
                                        parkingViewModel.updateSearchQuery("")
                                        parkingViewModel.resetFilters()
                                    }
                                )
                            }
                        } else {
                            items(displayed.indices.toList(), key = { displayed[it].id }) { idx ->
                                val loc = displayed[idx]
                                AnimatedParkingCard(
                                    location = loc,
                                    index = idx,
                                    isFavorite = loc.id in settingsState.savedLocationIds,
                                    onToggleFavorite = {
                                        settingsViewModel.toggleSavedLocation(loc.id)
                                        parkingViewModel.syncFavorite(loc.id, loc.id !in settingsState.savedLocationIds)
                                    },
                                    onClick = {
                                        parkingViewModel.selectLocation(loc)
                                        settingsViewModel.recordRecentLocation(loc.id)
                                        onLocationSelected(loc.id)
                                    }
                                )
                            }
                            item {
                                SecondaryButton(
                                    text = "All Bays Full? Join Smart Waiting List",
                                    leadingIcon = Icons.Rounded.HourglassTop,
                                    onClick = onOpenWaitingQueue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
