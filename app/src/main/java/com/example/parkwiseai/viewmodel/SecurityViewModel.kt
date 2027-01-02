package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.repository.AIRepository
import com.example.parkwiseai.data.repository.PermitRepository
import com.example.parkwiseai.utils.Validation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SecurityUiState(
    val isLoading: Boolean = false,
    val dashboard: GateDashboardSummary = GateDashboardSummary(),
    val alerts: List<FraudAlert> = emptyList(),
    val selectedAlert: FraudAlert? = null,
    val detectedPlate: String = "",
    val ocrConfidence: Double = 0.0,
    val scannedQrPayload: String = "",
    val lastVerification: VerificationResult? = null,
    val error: String? = null,
    val successMessage: String? = null
)

class SecurityViewModel(
    private val permitRepository: PermitRepository,
    private val aiRepository: AIRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState: StateFlow<SecurityUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }

    fun onLiveQrDetected(payload: String) {
        if (payload.isNotBlank() && payload != _uiState.value.scannedQrPayload) {
            _uiState.update { it.copy(scannedQrPayload = payload) }
        }
    }

    fun onLivePlateDetected(plate: String) {
        val clean = Validation.normalizePlate(plate)
        if (Validation.isValidIndianPlate(clean) && clean != _uiState.value.detectedPlate) {
            _uiState.update { it.copy(detectedPlate = clean, ocrConfidence = 0.91) }
        }
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            permitRepository.getGateDashboard()
                .onSuccess { summary ->
                    _uiState.update { it.copy(isLoading = false, dashboard = summary) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun loadAlerts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            permitRepository.getSecurityAlerts()
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            alerts = list,
                            selectedAlert = it.selectedAlert ?: list.firstOrNull()
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun selectAlert(alert: FraudAlert) {
        _uiState.update { it.copy(selectedAlert = alert) }
    }

    fun recognizePlate(imageBase64: String? = null, manualPlate: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            aiRepository.recognizePlate(imageBase64, manualPlate)
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            detectedPlate = res.plateNumber,
                            ocrConfidence = res.confidence,
                            scannedQrPayload = res.matchedPermit ?: it.scannedQrPayload,
                            successMessage = "Detected plate: ${res.plateNumber} (${res.method})"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun verifyPermit(
        permitCodeOrQr: String,
        plateNumber: String,
        ocrConfidence: Double = 0.94,
        onVerified: () -> Unit,
        onAlert: () -> Unit
    ) {
        val normalizedPlate = Validation.normalizePlate(plateNumber)
        if (permitCodeOrQr.isBlank() && normalizedPlate.isBlank()) {
            _uiState.update { it.copy(error = "Scan a QR pass or enter a permit code / vehicle registration.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            permitRepository.securityVerify(
                VerifyPermitRequest(
                    qrPayload = if (permitCodeOrQr.contains("|") || permitCodeOrQr.contains("{")) permitCodeOrQr else null,
                    permitCode = if (!permitCodeOrQr.contains("|") && !permitCodeOrQr.contains("{")) permitCodeOrQr.trim() else null,
                    detectedPlate = normalizedPlate,
                    ocrConfidence = ocrConfidence,
                    gateNumber = _uiState.value.dashboard.gateNumber
                )
            )
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastVerification = result,
                            detectedPlate = result.detectedPlate
                        )
                    }
                    if (result.verified && !result.requiresManualReview) {
                        onVerified()
                    } else {
                        loadAlerts()
                        onAlert()
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun recordEntry(permitId: Int, plate: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            permitRepository.recordEntry(
                GateActionRequest(permitId, plate, _uiState.value.dashboard.gateNumber)
            )
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun recordExit(permitId: Int, plate: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            permitRepository.recordExit(
                GateActionRequest(permitId, plate, _uiState.value.dashboard.gateNumber)
            )
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun submitManualReview(alertId: Int, decision: String, notes: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            permitRepository.submitManualReview(ManualReviewRequest(alertId, decision, notes))
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = "Manual review recorded: $decision"
                        )
                    }
                    loadAlerts()
                    loadDashboard()
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun recordIncident(
        permitCode: String?,
        registeredPlate: String,
        detectedPlate: String,
        reason: String,
        notes: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            permitRepository.recordIncident(
                RecordIncidentRequest(permitCode, registeredPlate, detectedPlate, reason, notes)
            )
                .onSuccess { alert ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = "Incident ${alert.alertCode} logged to security audit trail."
                        )
                    }
                    loadAlerts()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }
}
