package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.ApplyPermitRequest
import com.example.parkwiseai.data.model.Permit
import com.example.parkwiseai.data.repository.PermitRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PermitUiState(
    val isLoading: Boolean = false,
    val permits: List<Permit> = emptyList(),
    val selectedPermit: Permit? = null,
    val isOfflineCache: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

class PermitViewModel(private val repository: PermitRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(PermitUiState())
    val uiState: StateFlow<PermitUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }

    fun loadPermits() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.getPermits()
                .onSuccess { (list, offline) ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            permits = list,
                            isOfflineCache = offline,
                            selectedPermit = state.selectedPermit ?: list.firstOrNull { it.status == "ACTIVE" } ?: list.firstOrNull()
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun selectPermit(permit: Permit) {
        _uiState.update { it.copy(selectedPermit = permit) }
    }

    fun applyPermit(
        locationId: Int,
        vehicleId: Int,
        permitType: String,
        validityDays: Int,
        bookingReference: String?,
        onSuccess: (Permit) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.applyPermit(
                ApplyPermitRequest(
                    locationId = locationId,
                    vehicleId = vehicleId,
                    permitType = permitType,
                    validityDays = validityDays,
                    bookingReference = bookingReference?.ifBlank { null }
                )
            )
                .onSuccess { permit ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedPermit = permit,
                            successMessage = "Permit ${permit.permitCode} issued (${permit.status})."
                        )
                    }
                    loadPermits()
                    onSuccess(permit)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun renewPermit(permitId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.renewPermit(permitId)
                .onSuccess { permit ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedPermit = permit,
                            successMessage = "Permit ${permit.permitCode} renewed."
                        )
                    }
                    loadPermits()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }
}
