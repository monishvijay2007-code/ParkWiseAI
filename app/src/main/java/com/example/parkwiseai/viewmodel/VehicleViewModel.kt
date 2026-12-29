package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.data.model.VehicleRequest
import com.example.parkwiseai.data.repository.VehicleRepository
import com.example.parkwiseai.utils.Validation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleUiState(
    val isLoading: Boolean = false,
    val vehicles: List<Vehicle> = emptyList(),
    val selectedVehicle: Vehicle? = null,
    val error: String? = null,
    val successMessage: String? = null
)

class VehicleViewModel(private val repository: VehicleRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(VehicleUiState())
    val uiState: StateFlow<VehicleUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }

    fun loadVehicles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getVehicles()
                .onSuccess { list ->
                    val defaultVehicle = list.firstOrNull { it.isDefault } ?: list.firstOrNull()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            vehicles = list,
                            selectedVehicle = it.selectedVehicle ?: defaultVehicle
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun addVehicle(
        vehicleType: String,
        registrationNumber: String,
        vehicleName: String,
        isDefault: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val normalized = Validation.normalizePlate(registrationNumber)
        if (!Validation.isValidIndianPlate(normalized)) {
            _uiState.update {
                it.copy(error = "Enter a valid Indian registration number (e.g., TN01AB1234, KA03EF7890).")
            }
            return
        }
        if (vehicleName.isBlank()) {
            _uiState.update { it.copy(error = "Please enter a vehicle name.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.addVehicle(
                VehicleRequest(
                    vehicleType = vehicleType,
                    registrationNumber = normalized,
                    vehicleName = vehicleName.trim(),
                    isDefault = isDefault || _uiState.value.vehicles.isEmpty()
                )
            )
                .onSuccess { vehicle ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedVehicle = vehicle,
                            successMessage = "Vehicle ${vehicle.registrationNumber} saved."
                        )
                    }
                    loadVehicles()
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun updateVehicle(
        id: Int,
        vehicleType: String,
        registrationNumber: String,
        vehicleName: String,
        isDefault: Boolean
    ) {
        val normalized = Validation.normalizePlate(registrationNumber)
        if (!Validation.isValidIndianPlate(normalized)) {
            _uiState.update { it.copy(error = "Invalid Indian registration format.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.updateVehicle(id, VehicleRequest(vehicleType, normalized, vehicleName.trim(), isDefault))
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Vehicle updated.") }
                    loadVehicles()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun deleteVehicle(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.deleteVehicle(id)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Vehicle removed.") }
                    loadVehicles()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun selectVehicle(vehicle: Vehicle) {
        _uiState.update { it.copy(selectedVehicle = vehicle) }
    }
}
