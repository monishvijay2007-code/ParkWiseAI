package com.example.parkwiseai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.local.UserPreferences
import com.example.parkwiseai.data.model.EvConnectorPreference
import com.example.parkwiseai.data.model.MapStation
import com.example.parkwiseai.data.model.SavedVehiclePin
import com.example.parkwiseai.data.model.VehicleFuelType
import com.example.parkwiseai.ui.motion.AnimationPreference
import com.example.parkwiseai.ui.theme.ThemeMode
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AppSettingsUiState(
    val isReady: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val animationPreference: AnimationPreference = AnimationPreference.SYSTEM_DEFAULT,
    val languageCode: String = "en",
    val demoModeEnabled: Boolean = false,
    val selectedCity: String = "Chennai",
    val notificationsEnabled: Boolean = true,
    val locationEnabled: Boolean = true,
    val expiryRemindersEnabled: Boolean = true,
    val analyticsPrivacyEnabled: Boolean = true,
    val rememberSession: Boolean = true,
    val savedLocationIds: Set<Int> = emptySet(),
    val recentLocationIds: List<Int> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val savedVehiclePin: SavedVehiclePin? = null,
    // ParkWise AI 3.0 Map, Fuel, Connector & Saved Stations state
    val autoRefreshMapEnabled: Boolean = true,
    val defaultMapStyleKey: String = "DARK",
    val selectedMapCategoryKey: String = "parking",
    val showAccessibilityZoomButtons: Boolean = false,
    val defaultMapRadiusKm: Float = 10f,
    val showEvLayerDefault: Boolean = true,
    val showFuelLayerDefault: Boolean = true,
    val showServiceLayerDefault: Boolean = false,
    val vehicleFuelType: VehicleFuelType = VehicleFuelType.PETROL,
    val vehicleConnectorType: EvConnectorPreference = EvConnectorPreference.ANY,
    val manualRecommendationOverride: Boolean = false,
    val savedStations: List<MapStation> = emptyList()
)

class AppSettingsViewModel(
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val gson = Gson()
    private val _uiState = MutableStateFlow(AppSettingsUiState())
    val uiState: StateFlow<AppSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                userPreferences.onboardingCompleted,
                userPreferences.themeMode,
                userPreferences.languageCode,
                userPreferences.demoModeEnabled,
                userPreferences.selectedCity
            ) { onboard, theme, lang, demo, city ->
                DemoParkingDataSource.isEnabled = demo
                _uiState.value.copy(
                    isReady = true,
                    onboardingCompleted = onboard,
                    themeMode = ThemeMode.fromKey(theme),
                    languageCode = lang,
                    demoModeEnabled = demo,
                    selectedCity = city
                )
            }.collect { partial ->
                _uiState.update {
                    it.copy(
                        isReady = partial.isReady,
                        onboardingCompleted = partial.onboardingCompleted,
                        themeMode = partial.themeMode,
                        languageCode = partial.languageCode,
                        demoModeEnabled = partial.demoModeEnabled,
                        selectedCity = partial.selectedCity
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                userPreferences.notificationsEnabled,
                userPreferences.locationEnabled,
                userPreferences.expiryRemindersEnabled,
                userPreferences.analyticsPrivacyEnabled,
                userPreferences.rememberSession
            ) { notif, loc, exp, priv, rem ->
                listOf(notif, loc, exp, priv, rem)
            }.collect { flags ->
                _uiState.update {
                    it.copy(
                        notificationsEnabled = flags[0],
                        locationEnabled = flags[1],
                        expiryRemindersEnabled = flags[2],
                        analyticsPrivacyEnabled = flags[3],
                        rememberSession = flags[4]
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                userPreferences.savedLocationIds,
                userPreferences.recentLocationIds,
                userPreferences.recentSearches,
                userPreferences.savedVehiclePinJson
            ) { saved, recent, searches, pinJson ->
                val pin = try {
                    if (pinJson.isNotBlank()) gson.fromJson(pinJson, SavedVehiclePin::class.java) else null
                } catch (_: Exception) {
                    null
                }
                _uiState.value.copy(
                    savedLocationIds = saved,
                    recentLocationIds = recent,
                    recentSearches = searches,
                    savedVehiclePin = pin
                )
            }.collect { merged ->
                _uiState.update {
                    it.copy(
                        savedLocationIds = merged.savedLocationIds,
                        recentLocationIds = merged.recentLocationIds,
                        recentSearches = merged.recentSearches,
                        savedVehiclePin = merged.savedVehiclePin
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                userPreferences.autoRefreshMapEnabled,
                userPreferences.defaultMapStyleKey,
                userPreferences.defaultMapRadiusKm,
                userPreferences.showEvLayerDefault,
                userPreferences.showFuelLayerDefault
            ) { autoRef, styleKey, radiusKm, showEv, showFuel ->
                listOf(autoRef, styleKey, radiusKm, showEv, showFuel)
            }.collect { vals ->
                _uiState.update {
                    it.copy(
                        autoRefreshMapEnabled = vals[0] as Boolean,
                        defaultMapStyleKey = vals[1] as String,
                        defaultMapRadiusKm = vals[2] as Float,
                        showEvLayerDefault = vals[3] as Boolean,
                        showFuelLayerDefault = vals[4] as Boolean
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                userPreferences.selectedMapCategoryKey,
                userPreferences.showAccessibilityZoomButtons,
                userPreferences.animationPreference
            ) { catKey, showZoom, animPref ->
                Triple(catKey, showZoom, AnimationPreference.fromKey(animPref))
            }.collect { (catKey, showZoom, animPref) ->
                _uiState.update {
                    it.copy(
                        selectedMapCategoryKey = catKey,
                        showAccessibilityZoomButtons = showZoom,
                        animationPreference = animPref
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                userPreferences.showServiceLayerDefault,
                userPreferences.vehicleFuelType,
                userPreferences.vehicleConnectorType,
                userPreferences.manualRecommendationOverride,
                userPreferences.savedStationsJson
            ) { showSvc, fuel, conn, manualOverride, stationsJson ->
                val listType = object : TypeToken<List<MapStation>>() {}.type
                val stations: List<MapStation> = try {
                    gson.fromJson(stationsJson, listType) ?: emptyList()
                } catch (_: Exception) {
                    emptyList()
                }
                listOf(showSvc, VehicleFuelType.fromKey(fuel), EvConnectorPreference.fromKey(conn), manualOverride, stations)
            }.collect { vals ->
                @Suppress("UNCHECKED_CAST")
                _uiState.update {
                    it.copy(
                        showServiceLayerDefault = vals[0] as Boolean,
                        vehicleFuelType = vals[1] as VehicleFuelType,
                        vehicleConnectorType = vals[2] as EvConnectorPreference,
                        manualRecommendationOverride = vals[3] as Boolean,
                        savedStations = vals[4] as List<MapStation>
                    )
                }
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { userPreferences.setOnboardingCompleted(true) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userPreferences.setThemeMode(mode.key) }
    }

    fun setAnimationPreference(preference: AnimationPreference) {
        viewModelScope.launch { userPreferences.setAnimationPreference(preference.key) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { userPreferences.setLanguageCode(code) }
    }

    fun setDemoMode(enabled: Boolean) {
        DemoParkingDataSource.isEnabled = enabled
        viewModelScope.launch { userPreferences.setDemoModeEnabled(enabled) }
    }

    fun setSelectedCity(city: String) {
        viewModelScope.launch { userPreferences.setSelectedCity(city) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setNotificationsEnabled(enabled) }
    }

    fun setLocationEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setLocationEnabled(enabled) }
    }

    fun setExpiryRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setExpiryRemindersEnabled(enabled) }
    }

    fun setAnalyticsPrivacyEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setAnalyticsPrivacyEnabled(enabled) }
    }

    fun setRememberSession(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setRememberSession(enabled) }
    }

    fun toggleSavedLocation(locationId: Int) {
        viewModelScope.launch { userPreferences.toggleSavedLocation(locationId) }
    }

    fun recordRecentLocation(locationId: Int) {
        viewModelScope.launch { userPreferences.recordRecentLocation(locationId) }
    }

    fun addRecentSearch(query: String) {
        viewModelScope.launch { userPreferences.addRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { userPreferences.clearRecentSearches() }
    }

    fun saveVehiclePin(pin: SavedVehiclePin) {
        viewModelScope.launch { userPreferences.saveVehiclePinJson(gson.toJson(pin)) }
    }

    fun setAutoRefreshMapEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setAutoRefreshMapEnabled(enabled) }
    }

    fun setDefaultMapStyleKey(styleKey: String) {
        viewModelScope.launch { userPreferences.setDefaultMapStyleKey(styleKey) }
    }

    fun setSelectedMapCategoryKey(categoryKey: String) {
        viewModelScope.launch { userPreferences.setSelectedMapCategoryKey(categoryKey) }
    }

    fun setShowAccessibilityZoomButtons(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setShowAccessibilityZoomButtons(enabled) }
    }

    fun setDefaultMapRadiusKm(radiusKm: Float) {
        viewModelScope.launch { userPreferences.setDefaultMapRadiusKm(radiusKm) }
    }

    fun setShowEvLayerDefault(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setShowEvLayerDefault(enabled) }
    }

    fun setShowFuelLayerDefault(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setShowFuelLayerDefault(enabled) }
    }

    fun setShowServiceLayerDefault(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setShowServiceLayerDefault(enabled) }
    }

    fun setVehicleFuelType(fuelType: VehicleFuelType) {
        viewModelScope.launch { userPreferences.setVehicleFuelType(fuelType.key) }
    }

    fun setVehicleConnectorType(connector: EvConnectorPreference) {
        viewModelScope.launch { userPreferences.setVehicleConnectorType(connector.key) }
    }

    fun setManualRecommendationOverride(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setManualRecommendationOverride(enabled) }
    }

    fun toggleSavedStation(station: MapStation) {
        viewModelScope.launch {
            val current = _uiState.value.savedStations.toMutableList()
            val existingIdx = current.indexOfFirst { it.id == station.id }
            if (existingIdx >= 0) current.removeAt(existingIdx) else current.add(0, station)
            userPreferences.saveStationsJson(gson.toJson(current))
        }
    }

    fun removeSavedStation(stationId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.savedStations.filterNot { it.id == stationId }
            userPreferences.saveStationsJson(gson.toJson(updated))
        }
    }
}
