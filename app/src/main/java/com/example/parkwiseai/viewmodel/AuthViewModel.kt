package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.model.SecurityOfficer
import com.example.parkwiseai.data.model.User
import com.example.parkwiseai.data.repository.AuthRepository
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
    val successMessage: String? = null
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isAuthenticated = repository.isLoggedIn(),
            role = repository.currentRole()
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        if (repository.isLoggedIn() && repository.currentRole() != "OFFICER") {
            loadProfile()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (!Validation.isValidEmail(email)) {
            _uiState.update { it.copy(error = "Please enter a valid email address.") }
            return
        }
        if (!Validation.isValidPassword(password)) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repository.login(email, password)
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

    fun register(fullName: String, email: String, password: String, confirmPassword: String, onSuccess: () -> Unit) {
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
            repository.register(fullName, email, password)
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

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState()
            onComplete()
        }
    }
}
