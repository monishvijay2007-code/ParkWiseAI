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
    val editingVehicle: Vehicle? = null,
    val lastDeletedVehicle: Vehicle? = null,
    val error: String? = null,
    val successMessage: String? = null
)

class VehicleViewModel(private val repository: VehicleRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(VehicleUiState())
    val uiState: StateFlow<VehicleUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }

    fun dismissUndoDelete() {
        _uiState.update { it.copy(lastDeletedVehicle = null) }
    }

    fun startEditing(vehicle: Vehicle?) {
        _uiState.update { it.copy(editingVehicle = vehicle, error = null) }
    }

    fun loadVehicles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getVehicles()
                .onSuccess { list ->
                    val defaultVehicle = list.firstOrNull { it.isDefault } ?: list.firstOrNull()
                    _uiState.update { state ->
                        val preservedSelection = state.selectedVehicle?.let { sel ->
                            list.firstOrNull { it.id == sel.id }
                        }
                        state.copy(
                            isLoading = false,
                            vehicles = list,
                            selectedVehicle = preservedSelection ?: defaultVehicle
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun isDuplicatePlate(registrationNumber: String, ignoreVehicleId: Int? = null): Boolean {
        val normalized = Validation.normalizePlate(registrationNumber)
        if (normalized.isBlank()) return false
        return _uiState.value.vehicles.any {
            it.id != ignoreVehicleId && it.registrationNumber.equals(normalized, ignoreCase = true)
        }
    }

    fun addVehicle(
        vehicleType: String,
        registrationNumber: String,
        vehicleName: String,
        isDefault: Boolean = false,
        brand: String = "",
        model: String = "",
        color: String = "Metallic Silver",
        nickname: String = "",
        bodyType: String = "",
        variant: String = "",
        fuelType: String = if (vehicleType.equals("EV", true)) "ELECTRIC" else "PETROL",
        connectorType: String = "ANY",
        batteryCapacityKwh: Double? = null,
        preferredChargingSpeed: String = "",
        preferredChargingNetwork: String = "",
        customColorHex: String? = null,
        customPhotoPath: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val normalized = Validation.normalizePlate(registrationNumber)
        if (!Validation.isValidIndianPlate(normalized)) {
            _uiState.update {
                it.copy(error = "Enter a valid Indian registration number (e.g., TN01AB1234, KA03EF7890, or 22BH1234AA).")
            }
            return
        }
        val existingEdit = _uiState.value.editingVehicle
        if (isDuplicatePlate(normalized, ignoreVehicleId = existingEdit?.id)) {
            _uiState.update {
                it.copy(error = "Registration $normalized is already saved in your garage.")
            }
            return
        }
        val finalName = vehicleName.ifBlank { "$brand $model".trim() }
        if (finalName.isBlank()) {
            _uiState.update { it.copy(error = "Please enter manufacturer and model or vehicle name.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val req = VehicleRequest(
                vehicleType = vehicleType,
                registrationNumber = normalized,
                vehicleName = finalName,
                isDefault = isDefault || _uiState.value.vehicles.isEmpty(),
                brand = brand.ifBlank { null },
                model = model.ifBlank { null },
                variant = variant.ifBlank { null },
                bodyType = bodyType.ifBlank { null },
                color = color.ifBlank { null },
                customColorHex = customColorHex,
                nickname = nickname.ifBlank { null },
                fuelType = fuelType.ifBlank { null },
                connectorType = connectorType.ifBlank { null },
                batteryCapacityKwh = batteryCapacityKwh,
                preferredChargingSpeed = preferredChargingSpeed.ifBlank { null },
                preferredChargingNetwork = preferredChargingNetwork.ifBlank { null },
                customPhotoPath = customPhotoPath
            )
            val result = if (existingEdit != null) {
                repository.updateVehicle(existingEdit.id, req)
            } else {
                repository.addVehicle(req)
            }
            result
                .onSuccess { vehicle ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedVehicle = vehicle,
                            editingVehicle = null,
                            successMessage = "${vehicle.vehicleName} (${vehicle.registrationNumber}) saved to garage."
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

    fun setDefaultVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val req = vehicleToRequest(vehicle.copy(isDefault = true))
            repository.updateVehicle(vehicle.id, req)
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedVehicle = updated,
                            successMessage = "${updated.vehicleName} set as your default vehicle."
                        )
                    }
                    loadVehicles()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun updateVehicleColor(vehicle: Vehicle, colorName: String, customHex: String?) {
        viewModelScope.launch {
            val req = vehicleToRequest(vehicle.copy(color = colorName, customColorHex = customHex))
            repository.updateVehicle(vehicle.id, req)
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            selectedVehicle = updated,
                            successMessage = "Updated exterior colour to $colorName."
                        )
                    }
                    loadVehicles()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(error = err.message) }
                }
        }
    }

    fun updateVehiclePhoto(vehicle: Vehicle, localPhotoPath: String?) {
        viewModelScope.launch {
            repository.saveCustomPhotoPath(vehicle.registrationNumber, localPhotoPath)
            val updatedVehicle = vehicle.copy(customPhotoPath = localPhotoPath)
            _uiState.update { state ->
                state.copy(
                    vehicles = state.vehicles.map { if (it.id == vehicle.id) updatedVehicle else it },
                    selectedVehicle = if (state.selectedVehicle?.id == vehicle.id) updatedVehicle else state.selectedVehicle,
                    successMessage = if (localPhotoPath != null) "Custom vehicle photo saved locally." else "Default studio illustration restored."
                )
            }
            if (com.example.parkwiseai.data.demo.DemoParkingDataSource.isEnabled) {
                repository.updateVehicle(vehicle.id, vehicleToRequest(updatedVehicle))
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
        val target = _uiState.value.vehicles.firstOrNull { it.id == id }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.deleteVehicle(id)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastDeletedVehicle = target,
                            successMessage = "${target?.vehicleName ?: "Vehicle"} removed from garage."
                        )
                    }
                    loadVehicles()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun restoreDeletedVehicle() {
        val deleted = _uiState.value.lastDeletedVehicle ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, lastDeletedVehicle = null, error = null) }
            repository.restoreVehicle(deleted)
                .onSuccess { restored ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedVehicle = restored,
                            successMessage = "Restored ${restored.vehicleName} to your garage."
                        )
                    }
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

    private fun vehicleToRequest(v: Vehicle): VehicleRequest = VehicleRequest(
        vehicleType = v.vehicleType,
        registrationNumber = v.registrationNumber,
        vehicleName = v.vehicleName,
        isDefault = v.isDefault,
        brand = v.brand.ifBlank { null },
        model = v.model.ifBlank { null },
        variant = v.variant.ifBlank { null },
        bodyType = v.bodyType.ifBlank { null },
        color = v.color.ifBlank { null },
        customColorHex = v.customColorHex,
        nickname = v.nickname.ifBlank { null },
        fuelType = v.fuelType.ifBlank { null },
        connectorType = v.connectorType.ifBlank { null },
        batteryCapacityKwh = v.batteryCapacityKwh,
        preferredChargingSpeed = v.preferredChargingSpeed.ifBlank { null },
        preferredChargingNetwork = v.preferredChargingNetwork.ifBlank { null },
        customPhotoPath = v.customPhotoPath
    )
}
