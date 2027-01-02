package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.local.UserPreferences
import com.example.parkwiseai.data.model.SecurityOfficer
import com.example.parkwiseai.data.model.User
import com.example.parkwiseai.data.remote.RetrofitClient
import com.example.parkwiseai.data.repository.AuthRepository
import com.example.parkwiseai.utils.Constants
import com.example.parkwiseai.utils.Validation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val role: String? = null,
    val user: User? = null,
    val officer: SecurityOfficer? = null,
    val error: String? = null,
    val successMessage: String? = null,
    val serverUrl: String = RetrofitClient.getCurrentBaseUrl(),
    val isTestingServer: Boolean = false,
    val serverTestMessage: String? = null,
    val serverTestSuccess: Boolean? = null,
    val recoveryIdentifier: String = "",
    val recoveryResetToken: String = "",
    val demoOtpHint: String? = null
)

class AuthViewModel(
    private val repository: AuthRepository,
    private val userPreferences: UserPreferences? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isAuthenticated = repository.isLoggedIn(),
            role = repository.currentRole(),
            serverUrl = RetrofitClient.getCurrentBaseUrl()
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        userPreferences?.let { prefs ->
            viewModelScope.launch {
                prefs.baseUrl.collect { savedUrl ->
                    if (RetrofitClient.updateBaseUrl(savedUrl)) {
                        _uiState.update { it.copy(serverUrl = RetrofitClient.getCurrentBaseUrl()) }
                    }
                }
            }
        }
        if (repository.isLoggedIn() && repository.currentRole() != "OFFICER") {
            loadProfile()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }

    fun clearServerTestStatus() {
        _uiState.update { it.copy(serverTestMessage = null, serverTestSuccess = null) }
    }

    fun updateServerUrl(rawUrl: String, testConnection: Boolean = true) {
        val normalized = Constants.normalizeBaseUrl(rawUrl)
        if (!RetrofitClient.updateBaseUrl(normalized)) {
            _uiState.update {
                it.copy(
                    serverTestMessage = "Invalid URL format. Example: http://127.0.0.1:5000/",
                    serverTestSuccess = false
                )
            }
            return
        }
        viewModelScope.launch {
            userPreferences?.setBaseUrl(normalized)
            _uiState.update {
                it.copy(
                    serverUrl = RetrofitClient.getCurrentBaseUrl(),
                    error = null,
                    isTestingServer = testConnection,
                    serverTestMessage = if (testConnection) null else "Server URL updated.",
                    serverTestSuccess = if (testConnection) null else true
                )
            }
            if (testConnection) {
                repository.checkServerHealth()
                    .onSuccess { msg ->
                        _uiState.update {
                            it.copy(isTestingServer = false, serverTestMessage = msg, serverTestSuccess = true)
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isTestingServer = false,
                                serverTestMessage = err.message ?: "Server unreachable",
                                serverTestSuccess = false
                            )
                        }
                    }
            }
        }
    }

    fun resetServerUrl() {
        viewModelScope.launch {
            userPreferences?.resetBaseUrl()
            val defaultUrl = Constants.defaultBaseUrl()
            RetrofitClient.updateBaseUrl(defaultUrl)
            _uiState.update {
                it.copy(
                    serverUrl = RetrofitClient.getCurrentBaseUrl(),
                    serverTestMessage = "Reset to default ($defaultUrl)",
                    serverTestSuccess = true,
                    error = null
                )
            }
        }
    }

    fun login(identifier: String, password: String, onSuccess: () -> Unit) {
        val trimmed = identifier.trim()
        val isPhone = trimmed.filter { it.isDigit() }.length >= 10
        if (!Validation.isValidEmail(trimmed) && !isPhone) {
            _uiState.update { it.copy(error = "Enter a valid email address or 10-digit mobile number.") }
            return
        }
        if (!Validation.isValidPassword(password)) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.login(trimmed, password)
                .onSuccess { auth ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            role = auth.user?.role ?: "DRIVER",
                            user = auth.user,
                            officer = null
                        )
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Login failed") }
                }
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        phone: String = "",
        onSuccess: () -> Unit
    ) {
        if (!Validation.isValidFullName(fullName)) {
            _uiState.update { it.copy(error = "Please enter your full name.") }
            return
        }
        if (!Validation.isValidEmail(email)) {
            _uiState.update { it.copy(error = "Please enter a valid email address.") }
            return
        }
        if (!Validation.isValidPassword(password)) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters.") }
            return
        }
        if (password != confirmPassword) {
            _uiState.update { it.copy(error = "Passwords do not match.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.register(fullName, email, password, phone = phone)
                .onSuccess { auth ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            role = auth.user?.role ?: "DRIVER",
                            user = auth.user,
                            officer = null
                        )
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Registration failed") }
                }
        }
    }

    fun requestPasswordResetOtp(identifier: String, onSent: () -> Unit) {
        val trimmed = identifier.trim()
        val isPhone = trimmed.filter { it.isDigit() }.length >= 10
        if (!Validation.isValidEmail(trimmed) && !isPhone) {
            _uiState.update { it.copy(error = "Enter a valid registered email or mobile number.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.forgotPassword(trimmed)
                .onSuccess { resp ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            recoveryIdentifier = trimmed,
                            demoOtpHint = resp.demoOtpHint,
                            successMessage = "Verification code sent via ${resp.deliveryChannel}."
                        )
                    }
                    onSent()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun verifyOtp(otp: String, onVerified: () -> Unit) {
        if (otp.length != 6 || !otp.all { it.isDigit() }) {
            _uiState.update { it.copy(error = "Enter the complete 6-digit verification code.") }
            return
        }
        val identifier = _uiState.value.recoveryIdentifier
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.verifyOtp(identifier, otp)
                .onSuccess { resp ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            recoveryResetToken = resp.resetToken,
                            successMessage = "OTP verified."
                        )
                    }
                    onVerified()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun resetPassword(newPassword: String, confirmPassword: String, onSuccess: () -> Unit) {
        if (newPassword.length < 8) {
            _uiState.update { it.copy(error = "Password must be at least 8 characters.") }
            return
        }
        if (newPassword != confirmPassword) {
            _uiState.update { it.copy(error = "Passwords do not match.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.resetPassword(
                identifier = _uiState.value.recoveryIdentifier,
                resetToken = _uiState.value.recoveryResetToken,
                newPassword = newPassword
            )
                .onSuccess { msg ->
                    _uiState.update {
                        it.copy(isLoading = false, successMessage = msg, recoveryResetToken = "")
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun officerLogin(organizationName: String, officerCode: String, password: String, onSuccess: () -> Unit) {
        if (organizationName.isBlank() || officerCode.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(error = "Organization, Officer ID, and password are required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.officerLogin(organizationName, officerCode, password)
                .onSuccess { auth ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            role = "OFFICER",
                            officer = auth.officer,
                            user = null
                        )
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message ?: "Officer sign-in failed") }
                }
        }
    }

    fun loadProfile() {
        viewModelScope.launch {
            repository.getProfile()
                .onSuccess { user -> _uiState.update { it.copy(user = user) } }
        }
    }

    fun updateProfile(fullName: String, phone: String?, city: String?, preference: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.updateProfile(fullName, phone, city, preference)
                .onSuccess { user ->
                    _uiState.update {
                        it.copy(isLoading = false, user = user, successMessage = "Profile updated successfully.")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        if (!Validation.isValidPassword(newPassword)) {
            _uiState.update { it.copy(error = "New password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.changePassword(currentPassword, newPassword)
                .onSuccess { msg ->
                    _uiState.update { it.copy(isLoading = false, successMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.deleteAccount()
                .onSuccess {
                    _uiState.value = AuthUiState(serverUrl = RetrofitClient.getCurrentBaseUrl())
                    onComplete()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, error = err.message) }
                }
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState(serverUrl = RetrofitClient.getCurrentBaseUrl())
            onComplete()
        }
    }
}
