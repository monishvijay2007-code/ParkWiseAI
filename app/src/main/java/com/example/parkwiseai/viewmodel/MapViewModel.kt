package com.example.parkwiseai.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.maps.GeoMath
import com.example.parkwiseai.data.maps.LocationTracker
import com.example.parkwiseai.data.maps.MapServices
import com.example.parkwiseai.data.maps.OverpassStationService
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.repository.ParkingRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class MapUiState(
    val userLocation: UserLocationState = UserLocationState(),
    val searchCenter: GeoPoint = GeoPoint(
        UserLocationState.DEFAULT_CHENNAI_LAT,
        UserLocationState.DEFAULT_CHENNAI_LNG
    ),
    val savedCameraLat: Double? = null,
    val savedCameraLng: Double? = null,
    val savedCameraZoom: Double? = null,
    val savedCameraBearing: Double = 0.0,
    val nearbyLocations: List<ParkingLocation> = emptyList(),
    val selectedLocation: ParkingLocation? = null,
    val radiusKm: Double = 15.0,
    val sortOption: MapSortOption = MapSortOption.NEAREST,
    val evOnly: Boolean = false,
    val showHeatmap: Boolean = false,
    val heatmapMode: HeatmapDataMode = HeatmapDataMode.CURRENT,
    val routePreview: RoutePreview? = null,
    val walkingRouteToVehicle: RoutePreview? = null,
    val isLoadingRoute: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<GeocodingResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchSubmittedWithNoResults: Boolean = false,
    val isLoadingLocations: Boolean = false,
    val isOfflineCache: Boolean = false,
    val lastUpdatedLabel: String = "",
    val statusNotice: String? = null,
    val error: String? = null,
    // ParkWise AI 3.0 — Overpass EV Charging, Fuel & Vehicle Service Stations
    // Default category is PARKING so parking hubs always take first visual priority.
    val selectedCategory: MapPlaceCategory = MapPlaceCategory.PARKING,
    val stations: List<MapStation> = emptyList(),
    val selectedStation: MapStation? = null,
    val isLoadingStations: Boolean = false,
    val stationNotice: String? = null,
    val stationsSource: String = "OpenStreetMap / Overpass",
    val stationsLastUpdated: String = "",
    val evFilters: EvStationFilters = EvStationFilters(),
    val fuelFilterType: String = "ALL", // ALL | PETROL | DIESEL | CNG
    // Smart "Search this area" button state (shown only after meaningful manual pan)
    val showSearchThisArea: Boolean = false,
    val isSearchingThisArea: Boolean = false,
    val pendingCameraCenter: GeoPoint? = null,
    val pendingCameraRadiusKm: Double? = null,
    val hasHydratedPrefs: Boolean = false
)

class MapViewModel(
    private val parkingRepository: ParkingRepository,
    private val locationTracker: LocationTracker,
    private val mapServices: MapServices,
    private val overpassService: OverpassStationService? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss")
    private var gpsJob: Job? = null
    private var pollingJob: Job? = null
    private var stationJob: Job? = null
    private var lastStationQueryCenter: GeoPoint? = null
    private var lastStationQueryRadiusM: Int = 0
    private var lastStationQueryTimeMs: Long = 0L

    init {
        refreshPermissionAndGpsStatus()
        // Cold-start optimization: nearby parking & GPS refresh lazily when Home or Explore is opened
    }

    fun saveCameraPosition(lat: Double, lng: Double, zoom: Double, bearing: Double = 0.0, visibleRadiusKm: Double? = null) {
        val lastCenter = _uiState.value.searchCenter
        val movedKm = GeoMath.haversineKm(lastCenter.latitude, lastCenter.longitude, lat, lng)
        val shouldShowSearchArea = movedKm >= SEARCH_THIS_AREA_THRESHOLD_KM
        _uiState.update {
            it.copy(
                savedCameraLat = lat,
                savedCameraLng = lng,
                savedCameraZoom = zoom,
                savedCameraBearing = bearing,
                showSearchThisArea = shouldShowSearchArea,
                pendingCameraCenter = if (shouldShowSearchArea) GeoPoint(lat, lng) else null,
                pendingCameraRadiusKm = visibleRadiusKm
            )
        }
    }

    fun hydrateInitialCategory(categoryKey: String) {
        if (_uiState.value.hasHydratedPrefs) return
        val restored = MapPlaceCategory.fromId(categoryKey)
        _uiState.update { it.copy(selectedCategory = restored, hasHydratedPrefs = true) }
        if (restored != MapPlaceCategory.PARKING && restored != MapPlaceCategory.SAVED) {
            ensureStationsLoadedIfNeeded()
        }
    }

    fun dismissSearchThisArea() {
        _uiState.update { it.copy(showSearchThisArea = false, pendingCameraCenter = null) }
    }

    fun refreshPermissionAndGpsStatus() {
        val granted = locationTracker.hasAnyLocationPermission()
        val gpsEnabled = locationTracker.isGpsEnabled()
        val approx = granted && !locationTracker.hasFinePermission()
        _uiState.update {
            it.copy(
                userLocation = it.userLocation.copy(
                    permissionGranted = granted,
                    isGpsEnabled = gpsEnabled,
                    isApproximate = approx
                )
            )
        }
        if (granted && gpsEnabled) {
            Log.d("ParkWiseMap", "GPS permission granted and location enabled")
            fetchCurrentLocationOnce()
        } else {
            Log.d("ParkWiseMap", "GPS inactive (granted=$granted, gpsEnabled=$gpsEnabled) — showing Chennai default")
        }
    }

    fun startForegroundTracking() {
        refreshPermissionAndGpsStatus()
        if (locationTracker.hasAnyLocationPermission() && locationTracker.isGpsEnabled()) {
            gpsJob?.cancel()
            gpsJob = viewModelScope.launch {
                locationTracker.foregroundLocationUpdates(intervalMs = 8000L).collect { reading ->
                    updateUserCoordinates(
                        lat = reading.latitude,
                        lng = reading.longitude,
                        accuracy = reading.accuracyMeters,
                        isLive = true,
                        isApproximate = reading.isApproximate
                    )
                }
            }
        }
        startAvailabilityPolling()
    }

    fun stopForegroundTracking() {
        gpsJob?.cancel()
        gpsJob = null
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun startAvailabilityPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(30_000L) // Refresh visible availability every 30 seconds when map is active
                refreshNearbyParking(silent = true)
            }
        }
    }

    fun fetchCurrentLocationOnce() {
        val granted = locationTracker.hasAnyLocationPermission()
        val gpsOn = locationTracker.isGpsEnabled()
        _uiState.update {
            it.copy(
                userLocation = it.userLocation.copy(
                    permissionGranted = granted,
                    isGpsEnabled = gpsOn
                )
            )
        }
        if (!granted || !gpsOn) return

        viewModelScope.launch {
            val reading = locationTracker.getCurrentLocationOnce()
            if (reading != null) {
                updateUserCoordinates(
                    lat = reading.latitude,
                    lng = reading.longitude,
                    accuracy = reading.accuracyMeters,
                    isLive = true,
                    isApproximate = reading.isApproximate
                )
                // In Demo Mode keep search centered on Chennai when physical GPS is outside Chennai metro
                val distFromChennaiKm = GeoMath.haversineKm(
                    reading.latitude,
                    reading.longitude,
                    UserLocationState.DEFAULT_CHENNAI_LAT,
                    UserLocationState.DEFAULT_CHENNAI_LNG
                )
                if (DemoParkingDataSource.isEnabled && distFromChennaiKm > 15.0) {
                    refreshNearbyParking(
                        centerLat = UserLocationState.DEFAULT_CHENNAI_LAT,
                        centerLng = UserLocationState.DEFAULT_CHENNAI_LNG
                    )
                } else {
                    _uiState.update { it.copy(searchCenter = GeoPoint(reading.latitude, reading.longitude)) }
                    refreshNearbyParking(centerLat = reading.latitude, centerLng = reading.longitude)
                }
            }
        }
    }

    private fun updateUserCoordinates(
        lat: Double,
        lng: Double,
        accuracy: Float,
        isLive: Boolean,
        isApproximate: Boolean
    ) {
        val now = LocalTime.now().format(timeFmt)
        _uiState.update { state ->
            state.copy(
                userLocation = state.userLocation.copy(
                    latitude = lat,
                    longitude = lng,
                    accuracyMeters = accuracy,
                    isGpsLive = isLive,
                    isGpsEnabled = locationTracker.isGpsEnabled(),
                    permissionGranted = locationTracker.hasAnyLocationPermission(),
                    isApproximate = isApproximate,
                    lastUpdatedLabel = now
                )
            )
        }
        viewModelScope.launch {
            val geo = mapServices.reverseGeocode(lat, lng)
            _uiState.update { state ->
                state.copy(
                    userLocation = state.userLocation.copy(
                        address = geo.shortName.ifBlank { geo.displayName }
                    )
                )
            }
        }
    }

    fun setManualLocation(name: String, lat: Double, lng: Double) {
        _uiState.update { state ->
            state.copy(
                userLocation = state.userLocation.copy(
                    latitude = lat,
                    longitude = lng,
                    address = name,
                    isGpsLive = false,
                    lastUpdatedLabel = LocalTime.now().format(timeFmt)
                ),
                searchCenter = GeoPoint(lat, lng),
                searchResults = emptyList(),
                statusNotice = "Map centered on $name"
            )
        }
        refreshNearbyParking(centerLat = lat, centerLng = lng)
    }

    fun searchThisArea(centerLat: Double, centerLng: Double, visibleRadiusKm: Double? = null) {
        val nextRadius = visibleRadiusKm?.coerceIn(0.5, 35.0) ?: _uiState.value.radiusKm
        _uiState.update {
            it.copy(
                searchCenter = GeoPoint(centerLat, centerLng),
                radiusKm = nextRadius,
                isSearchingThisArea = true,
                statusNotice = "Searching within ${"%.1f".format(nextRadius)} km"
            )
        }
        viewModelScope.launch {
            refreshNearbyParking(centerLat = centerLat, centerLng = centerLng)
            if (_uiState.value.selectedCategory != MapPlaceCategory.PARKING &&
                _uiState.value.selectedCategory != MapPlaceCategory.SAVED
            ) {
                refreshNearbyStations(
                    centerLat = centerLat,
                    centerLng = centerLng,
                    radiusMetres = (nextRadius * 1000).toInt().coerceIn(1000, 12_000),
                    forceRefresh = false
                )
            }
            _uiState.update {
                it.copy(
                    isSearchingThisArea = false,
                    showSearchThisArea = false,
                    pendingCameraCenter = null
                )
            }
        }
    }

    fun refreshNearbyParking(
        centerLat: Double = _uiState.value.searchCenter.latitude,
        centerLng: Double = _uiState.value.searchCenter.longitude,
        vehicleType: String = "Car",
        silent: Boolean = false
    ) {
        val state = _uiState.value
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(isLoadingLocations = true, error = null) }
            parkingRepository.getNearbyLocations(
                lat = centerLat,
                lng = centerLng,
                radiusKm = state.radiusKm,
                sort = state.sortOption.key,
                vehicleType = vehicleType,
                evOnly = state.evOnly
            )
                .onSuccess { (list, offline) ->
                    val updatedSelected = state.selectedLocation?.let { cur ->
                        list.firstOrNull { it.id == cur.id } ?: cur
                    }
                    _uiState.update {
                        it.copy(
                            isLoadingLocations = false,
                            isOfflineCache = offline,
                            nearbyLocations = list,
                            selectedLocation = updatedSelected,
                            lastUpdatedLabel = LocalTime.now().format(timeFmt),
                            error = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingLocations = false, error = err.message) }
                }
        }
    }

    fun setRadiusKm(radiusKm: Double) {
        _uiState.update { it.copy(radiusKm = radiusKm.coerceIn(0.5, 50.0)) }
        refreshNearbyParking()
    }

    fun setSortOption(option: MapSortOption) {
        _uiState.update { it.copy(sortOption = option) }
        refreshNearbyParking()
    }

    fun toggleEvOnly() {
        _uiState.update { it.copy(evOnly = !it.evOnly) }
        refreshNearbyParking()
    }

    fun toggleHeatmap() {
        _uiState.update { it.copy(showHeatmap = !it.showHeatmap) }
    }

    fun setHeatmapMode(mode: HeatmapDataMode) {
        _uiState.update { it.copy(heatmapMode = mode) }
    }

    fun selectLocation(location: ParkingLocation?) {
        _uiState.update {
            it.copy(
                selectedLocation = location,
                selectedStation = if (location != null) null else it.selectedStation,
                routePreview = if (location?.id != it.selectedLocation?.id) null else it.routePreview
            )
        }
        if (location != null) {
            revalidateSelectedAvailability(location.id)
        }
    }

    fun selectCategory(category: MapPlaceCategory) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedLocation = if (category in listOf(MapPlaceCategory.ALL, MapPlaceCategory.PARKING, MapPlaceCategory.SAVED)) it.selectedLocation else null,
                selectedStation = if (category == MapPlaceCategory.PARKING) null else it.selectedStation
            )
        }
        if (category != MapPlaceCategory.PARKING && category != MapPlaceCategory.SAVED) {
            ensureStationsLoadedIfNeeded()
        }
    }

    fun selectStation(station: MapStation?) {
        _uiState.update {
            it.copy(
                selectedStation = station,
                selectedLocation = if (station != null) null else it.selectedLocation,
                routePreview = if (station?.id != it.selectedStation?.id) null else it.routePreview
            )
        }
    }

    fun updateEvFilters(filters: EvStationFilters) {
        _uiState.update { it.copy(evFilters = filters) }
    }

    fun setFuelFilterType(fuelType: String) {
        _uiState.update { it.copy(fuelFilterType = fuelType.uppercase()) }
    }

    fun ensureStationsLoadedIfNeeded(
        centerLat: Double = _uiState.value.searchCenter.latitude,
        centerLng: Double = _uiState.value.searchCenter.longitude
    ) {
        val lastCenter = lastStationQueryCenter
        val movedKm = if (lastCenter != null) {
            GeoMath.haversineKm(lastCenter.latitude, lastCenter.longitude, centerLat, centerLng)
        } else 999.0
        val cacheExpired = (System.currentTimeMillis() - lastStationQueryTimeMs) > 15 * 60 * 1000L
        if (_uiState.value.stations.isEmpty() || movedKm > 2.0 || cacheExpired) {
            refreshNearbyStations(centerLat = centerLat, centerLng = centerLng)
        }
    }

    fun refreshNearbyStations(
        centerLat: Double = _uiState.value.searchCenter.latitude,
        centerLng: Double = _uiState.value.searchCenter.longitude,
        radiusMetres: Int = 5000,
        forceRefresh: Boolean = false
    ) {
        val service = overpassService ?: return
        stationJob?.cancel()
        stationJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStations = true, stationNotice = null) }
            val resp = service.fetchNearbyStations(
                lat = centerLat,
                lng = centerLng,
                radiusMetres = radiusMetres,
                forceRefresh = forceRefresh
            )
            lastStationQueryCenter = GeoPoint(centerLat, centerLng)
            lastStationQueryRadiusM = radiusMetres
            lastStationQueryTimeMs = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        isLoadingStations = false,
                        stations = deduplicateStations(resp.stations),
                        stationsSource = resp.source,
                        stationsLastUpdated = LocalTime.now().format(timeFmt),
                        stationNotice = resp.notice
                    )
                }
        }
    }

    suspend fun fetchStationsSyncForAssistant(
        centerLat: Double = _uiState.value.searchCenter.latitude,
        centerLng: Double = _uiState.value.searchCenter.longitude,
        radiusMetres: Int = 5000
    ): List<MapStation> {
        val current = _uiState.value.stations
        if (current.isNotEmpty()) return current
        val service = overpassService ?: return emptyList()
        val resp = service.fetchNearbyStations(centerLat, centerLng, radiusMetres, forceRefresh = false)
        _uiState.update {
            it.copy(
                stations = resp.stations,
                stationsSource = resp.source,
                stationsLastUpdated = LocalTime.now().format(timeFmt),
                stationNotice = resp.notice
            )
        }
        return resp.stations
    }

    fun loadRouteToStation(station: MapStation) {
        val origin = _uiState.value.userLocation
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRoute = true, selectedStation = station, selectedLocation = null) }
            val route = mapServices.fetchRoute(
                fromLat = origin.latitude,
                fromLng = origin.longitude,
                toLat = station.latitude,
                toLng = station.longitude,
                profile = "driving"
            )
            _uiState.update { it.copy(isLoadingRoute = false, routePreview = route) }
        }
    }

    fun filteredStationsForCategory(
        category: MapPlaceCategory = _uiState.value.selectedCategory,
        savedStations: List<MapStation> = emptyList(),
        evFilters: EvStationFilters = _uiState.value.evFilters
    ): List<MapStation> {
        val base = _uiState.value.stations
        return when (category) {
            MapPlaceCategory.PARKING -> emptyList()
            MapPlaceCategory.ALL -> base
            MapPlaceCategory.EV_CHARGING -> base.filter { st ->
                st.category == "ev_charging" &&
                    st.distanceKm <= evFilters.maxDistanceKm &&
                    (!evFilters.type2Only || st.supportsType2) &&
                    (!evFilters.ccs2Only || st.supportsCcs2) &&
                    (!evFilters.chademoOnly || st.supportsChademo) &&
                    (!evFilters.acOnly || st.chargingType?.contains("AC", true) == true) &&
                    (!evFilters.dcFastOnly || st.chargingType?.contains("DC", true) == true) &&
                    (!evFilters.publicAccessOnly || st.access == null || st.access.equals("yes", true) || st.access.equals("public", true))
            }
            MapPlaceCategory.PETROL, MapPlaceCategory.DIESEL, MapPlaceCategory.CNG -> {
                val sub = when (category) {
                    MapPlaceCategory.DIESEL -> "DIESEL"
                    MapPlaceCategory.CNG -> "CNG"
                    else -> _uiState.value.fuelFilterType.uppercase()
                }
                base.filter { st ->
                    st.category == "fuel" && when (sub) {
                        "PETROL" -> st.fuelPetrol != false
                        "DIESEL" -> st.fuelDiesel == true
                        "CNG" -> st.fuelCng == true
                        else -> true
                    }
                }
            }
            MapPlaceCategory.SERVICE -> base.filter { it.category == "service" }
            MapPlaceCategory.SAVED -> savedStations
        }
    }

    companion object {
        const val SEARCH_THIS_AREA_THRESHOLD_KM = 1.5

        fun shouldShowSearchThisArea(
            lastSearchCenter: GeoPoint,
            currentCameraCenter: GeoPoint
        ): Boolean = GeoMath.haversineKm(
            lastSearchCenter.latitude,
            lastSearchCenter.longitude,
            currentCameraCenter.latitude,
            currentCameraCenter.longitude
        ) >= SEARCH_THIS_AREA_THRESHOLD_KM

        /**
         * Deduplicates stations strictly by source OSM ID without merging genuinely distinct businesses.
         */
        fun deduplicateStations(raw: List<MapStation>): List<MapStation> {
            val seen = HashSet<String>(raw.size)
            val result = ArrayList<MapStation>(raw.size)
            for (st in raw) {
                val key = st.id.ifBlank { "${st.osmType}:${st.osmId}" }
                if (seen.add(key)) {
                    result.add(st)
                }
            }
            return result
        }
    }

    /**
     * Module 17: Vehicle fuel & connector based station prioritisation.
     */
    fun recommendedCategoryForFuel(fuelType: VehicleFuelType): MapPlaceCategory = when (fuelType) {
        VehicleFuelType.ELECTRIC -> MapPlaceCategory.EV_CHARGING
        VehicleFuelType.DIESEL -> MapPlaceCategory.DIESEL
        VehicleFuelType.CNG -> MapPlaceCategory.CNG
        VehicleFuelType.PETROL, VehicleFuelType.HYBRID -> MapPlaceCategory.PETROL
    }

    fun prioritizeEvStationsByConnector(
        evStations: List<MapStation>,
        connectorPref: EvConnectorPreference
    ): List<MapStation> {
        if (connectorPref == EvConnectorPreference.ANY) return evStations.sortedBy { it.distanceKm }
        return evStations.sortedWith(
            compareByDescending<MapStation> { st ->
                when (connectorPref) {
                    EvConnectorPreference.TYPE2 -> st.supportsType2
                    EvConnectorPreference.CCS2 -> st.supportsCcs2
                    EvConnectorPreference.CHADEMO -> st.supportsChademo
                    EvConnectorPreference.ANY -> false
                }
            }.thenBy { it.distanceKm }
        )
    }

    fun revalidateSelectedAvailability(locationId: Int, onResult: ((LiveAvailabilitySnapshot?) -> Unit)? = null) {
        viewModelScope.launch {
            parkingRepository.revalidateAvailability(locationId)
                .onSuccess { snap ->
                    _uiState.update { state ->
                        val updatedList = state.nearbyLocations.map { loc ->
                            if (loc.id == snap.parkingId) {
                                loc.copy(
                                    availableSpaces = snap.availableSlots,
                                    occupiedSlots = snap.occupiedSlots,
                                    reservedSlots = snap.reservedSlots,
                                    totalCapacity = snap.totalSlots.coerceAtLeast(loc.totalCapacity),
                                    status = snap.status,
                                    lastUpdated = snap.lastUpdated
                                )
                            } else loc
                        }
                        val updatedSel = if (state.selectedLocation?.id == snap.parkingId) {
                            updatedList.firstOrNull { it.id == snap.parkingId } ?: state.selectedLocation
                        } else state.selectedLocation
                        state.copy(
                            nearbyLocations = updatedList,
                            selectedLocation = updatedSel,
                            lastUpdatedLabel = LocalTime.now().format(timeFmt)
                        )
                    }
                    onResult?.invoke(snap)
                }
                .onFailure { onResult?.invoke(null) }
        }
    }

    fun updateSearchQuery(query: String) {
        val localMatches = if (query.isBlank()) emptyList() else mapServices.localInstantSuggestions(query)
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchResults = localMatches,
                searchSubmittedWithNoResults = false
            )
        }
    }

    /**
     * Explicit submitted Nominatim search (compliant: never called per keystroke).
     */
    fun submitLocationSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.length < 2) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchSubmittedWithNoResults = false) }
            val result = mapServices.searchLocation(query)
            val list = result.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchResults = list,
                    searchSubmittedWithNoResults = list.isEmpty()
                )
            }
        }
    }

    fun clearSearch() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                searchResults = emptyList(),
                searchSubmittedWithNoResults = false
            )
        }
    }

    fun loadRouteToLocation(location: ParkingLocation) {
        val origin = _uiState.value.userLocation
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRoute = true, selectedLocation = location) }
            val route = mapServices.fetchRoute(
                fromLat = origin.latitude,
                fromLng = origin.longitude,
                toLat = location.effectiveEntranceLat,
                toLng = location.effectiveEntranceLng,
                profile = "driving"
            )
            _uiState.update { it.copy(isLoadingRoute = false, routePreview = route) }
        }
    }

    fun clearRoute() {
        _uiState.update { it.copy(routePreview = null) }
    }

    fun loadWalkingRouteToVehicle(vehicleLat: Double, vehicleLng: Double) {
        val origin = _uiState.value.userLocation
        viewModelScope.launch {
            val route = mapServices.fetchRoute(
                fromLat = origin.latitude,
                fromLng = origin.longitude,
                toLat = vehicleLat,
                toLng = vehicleLng,
                profile = "foot"
            )
            _uiState.update { it.copy(walkingRouteToVehicle = route) }
        }
    }

    fun straightLineDistanceTo(lat: Double, lng: Double): Double {
        val u = _uiState.value.userLocation
        return GeoMath.haversineKm(u.latitude, u.longitude, lat, lng)
    }

    override fun onCleared() {
        stopForegroundTracking()
        stationJob?.cancel()
        super.onCleared()
    }
}
