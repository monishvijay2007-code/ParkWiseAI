package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.repository.ParkingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ParkingUiState(
    val isLoading: Boolean = false,
    val isOfflineCache: Boolean = false,
    val locations: List<ParkingLocation> = emptyList(),
    val selectedLocation: ParkingLocation? = null,
    val slots: List<ParkingSlot> = emptyList(),
    val selectedFloor: String = "B1",
    val selectedSlot: ParkingSlot? = null,
    val searchQuery: String = "",
    val vehicleFilter: String = "All",
    val availableOnly: Boolean = false,
    val filters: ParkingFilters = ParkingFilters(),
    val reviews: List<ParkingReview> = emptyList(),
    val reviewSubmittedMessage: String? = null,
    val error: String? = null
) {
    val filteredLocations: List<ParkingLocation>
        get() {
            val f = filters
            val q = searchQuery.trim().lowercase()
            val matched = locations.filter { loc ->
                val matchesQuery = q.isBlank() ||
                    loc.name.lowercase().contains(q) ||
                    loc.address.lowercase().contains(q) ||
                    loc.city.lowercase().contains(q)
                val matchesPrice = loc.hourlyRate in f.minPrice.toDouble()..f.maxPrice.toDouble()
                val matchesDist = loc.distanceKm <= f.maxDistanceKm
                val matchesVeh = when (f.vehicleType) {
                    "Two-Wheeler" -> loc.supportsTwoWheeler
                    "EV" -> loc.supportsEv
                    else -> true
                }
                val matchesAvail = (!f.availableOnly && !availableOnly) || loc.availableSpaces > 0
                val matchesCovered = !f.coveredOnly || loc.isCovered
                val matchesEv = !f.evChargingOnly || loc.supportsEv
                val matchesAccess = !f.accessibleOnly || loc.hasAccessible
                val matchesSec = !f.securityOnly || loc.hasSecurity
                val matches24h = !f.open24HoursOnly || loc.is24Hours
                matchesQuery && matchesPrice && matchesDist && matchesVeh &&
                    matchesAvail && matchesCovered && matchesEv && matchesAccess && matchesSec && matches24h
            }
            return when (f.sortBy) {
                "PRICE_LOW" -> matched.sortedBy { it.hourlyRate }
                "AVAILABILITY" -> matched.sortedByDescending { it.availableSpaces }
                "RATING" -> matched.sortedByDescending { it.rating }
                else -> matched.sortedBy { it.distanceKm }
            }
        }
}

class ParkingViewModel(private val repository: ParkingRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ParkingUiState())
    val uiState: StateFlow<ParkingUiState> = _uiState.asStateFlow()

    fun loadLocations(
        query: String = _uiState.value.searchQuery,
        vehicleFilter: String = _uiState.value.vehicleFilter,
        availableOnly: Boolean = _uiState.value.availableOnly
    ) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                vehicleFilter = vehicleFilter,
                availableOnly = availableOnly,
                isLoading = true,
                error = null
            )
        }
        viewModelScope.launch {
            val typeParam = if (vehicleFilter == "All") null else vehicleFilter
            repository.getLocations(
                query = query.ifBlank { null },
                vehicleType = typeParam,
                availableOnly = if (availableOnly) true else null
            )
                .onSuccess { (list, offline) ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isOfflineCache = offline,
                            locations = list,
                            selectedLocation = state.selectedLocation?.let { cur ->
                                list.firstOrNull { it.id == cur.id } ?: cur
                            } ?: list.firstOrNull()
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun applyFilters(filters: ParkingFilters) {
        _uiState.update {
            it.copy(
                filters = filters,
                vehicleFilter = filters.vehicleType,
                availableOnly = filters.availableOnly
            )
        }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                filters = ParkingFilters(),
                vehicleFilter = "All",
                availableOnly = false
            )
        }
    }

    fun updateSortBy(sortBy: String) {
        _uiState.update { it.copy(filters = it.filters.copy(sortBy = sortBy)) }
    }

    fun selectLocation(location: ParkingLocation) {
        val defaultFloor = location.floors.firstOrNull() ?: "B1"
        _uiState.update {
            it.copy(
                selectedLocation = location,
                selectedFloor = defaultFloor,
                selectedSlot = null
            )
        }
        loadSlots(location.id, defaultFloor)
        loadReviews(location.id)
    }

    fun loadLocationById(locationId: Int) {
        val existing = _uiState.value.locations.firstOrNull { it.id == locationId }
        if (existing != null) {
            selectLocation(existing)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getLocationById(locationId)
                .onSuccess { loc ->
                    _uiState.update { it.copy(isLoading = false) }
                    selectLocation(loc)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun loadSlots(locationId: Int, floor: String? = _uiState.value.selectedFloor) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    selectedFloor = floor ?: it.selectedFloor,
                    error = null
                )
            }
            repository.getSlots(locationId, floor)
                .onSuccess { slots ->
                    _uiState.update { it.copy(isLoading = false, slots = slots) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun selectSlot(slot: ParkingSlot) {
        if (!slot.isSelectable) {
            _uiState.update { it.copy(error = "Slot ${slot.slotCode} is currently ${slot.displayStatus.lowercase()}.") }
            return
        }
        _uiState.update { it.copy(selectedSlot = slot, error = null) }
    }

    fun loadReviews(locationId: Int? = _uiState.value.selectedLocation?.id) {
        viewModelScope.launch {
            repository.getReviews(locationId)
                .onSuccess { list -> _uiState.update { it.copy(reviews = list) } }
        }
    }

    fun submitReview(
        locationId: Int,
        overallRating: Int,
        cleanliness: Int,
        safety: Int,
        accessibility: Int,
        valueForMoney: Int,
        comment: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, reviewSubmittedMessage = null) }
            repository.submitReview(
                SubmitReviewRequest(
                    locationId = locationId,
                    overallRating = overallRating,
                    cleanliness = cleanliness,
                    safety = safety,
                    accessibility = accessibility,
                    valueForMoney = valueForMoney,
                    comment = comment.trim()
                )
            )
                .onSuccess { review ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            reviews = listOf(review) + it.reviews,
                            reviewSubmittedMessage = "Thank you! Your review has been published."
                        )
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun syncFavorite(locationId: Int, isFav: Boolean) {
        viewModelScope.launch { repository.syncFavorite(locationId, isFav) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null, reviewSubmittedMessage = null) }
    }
}
