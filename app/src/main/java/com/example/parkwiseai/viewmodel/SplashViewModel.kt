package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SplashUiState(
    val statusMessage: String = "Getting things ready...",
    val isStartupReady: Boolean = false,
    val isAuthenticated: Boolean = false,
    val role: String? = null,
    val hasCompletedSplash: Boolean = false
)

/**
 * Coordinates fast, non-blocking cold startup state for ParkWise AI Splash Screen V4.0.
 * Never blocks on network requests, map tiles, or non-critical API calls.
 */
class SplashViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    private var started = false
    private var prefetchedDriverData = false

    fun coordinateStartup(
        settingsReady: Boolean,
        isAuthenticated: Boolean,
        role: String?,
        onboardingCompleted: Boolean,
        onPrefetchDriverData: () -> Unit = {}
    ) {
        if (!settingsReady) {
            _uiState.update {
                it.copy(
                    statusMessage = "Getting things ready...",
                    isStartupReady = false,
                    isAuthenticated = isAuthenticated,
                    role = role
                )
            }
            return
        }

        val isDriver = isAuthenticated && !role.equals("OFFICER", ignoreCase = true)

        if (isDriver && !prefetchedDriverData) {
            prefetchedDriverData = true
            // Fire-and-forget async prefetch so Home dashboard renders with fresh data without blocking exit
            onPrefetchDriverData()
        }

        if (started) {
            _uiState.update {
                it.copy(
                    isStartupReady = true,
                    isAuthenticated = isAuthenticated,
                    role = role
                )
            }
            return
        }
        started = true

        _uiState.update {
            it.copy(
                isStartupReady = true,
                isAuthenticated = isAuthenticated,
                role = role,
                statusMessage = when {
                    isDriver -> "Checking your parking session..."
                    isAuthenticated && role.equals("OFFICER", ignoreCase = true) -> "Preparing officer console..."
                    !onboardingCompleted -> "Getting things ready..."
                    else -> "Preparing your dashboard..."
                }
            )
        }

        if (isDriver) {
            viewModelScope.launch(Dispatchers.Default) {
                delay(420L)
                if (!_uiState.value.hasCompletedSplash) {
                    _uiState.update { it.copy(statusMessage = "Loading your vehicles...") }
                }
                delay(460L)
                if (!_uiState.value.hasCompletedSplash) {
                    _uiState.update { it.copy(statusMessage = "Preparing your dashboard...") }
                }
            }
        }
    }

    fun markSplashCompleted() {
        _uiState.update { it.copy(hasCompletedSplash = true) }
    }
}
