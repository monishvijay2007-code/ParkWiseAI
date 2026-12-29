package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.data.model.ParkingSlot
import com.example.parkwiseai.data.repository.ParkingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ParkingUiState(
    val isLoading: Boolean = false,
    val locations: List<ParkingLocation> = emptyList(),
    val selectedLocation: ParkingLocation? = null,
    val slots: List<ParkingSlot> = emptyList(),
    val selectedFloor: String = "Level 1",
    val selectedSlot: ParkingSlot? = null,
    val searchQuery: String = "",
    val vehicleFilter: String = "All",
    val availableOnly: Boolean = false,
    val error: String? = null
)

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
                .onSuccess { list ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            locations = list,
                            selectedLocation = state.selectedLocation ?: list.firstOrNull()
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun selectLocation(location: ParkingLocation) {
        val defaultFloor = location.floors.firstOrNull() ?: "Level 1"
        _uiState.update {
            it.copy(
                selectedLocation = location,
                selectedFloor = defaultFloor,
                selectedSlot = null
            )
        }
        loadSlots(location.id, defaultFloor)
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

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
