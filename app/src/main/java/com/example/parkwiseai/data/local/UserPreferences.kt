package com.example.parkwiseai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.parkwiseai.utils.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "parkwise_preferences")

class UserPreferences(private val context: Context) {

    val baseUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_BASE_URL] ?: Constants.defaultBaseUrl()
    }

    val selectedCity: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_CITY] ?: "Chennai"
    }

    val recommendationPriority: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_RECOMMEND_PRIORITY] ?: "BALANCED"
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_DONE] ?: false
    }

    val themeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_THEME_MODE] ?: "DARK"
    }

    val animationPreference: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ANIMATION_PREFERENCE] ?: "SYSTEM"
    }

    val languageCode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_LANGUAGE] ?: "en"
    }

    val demoModeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEMO_MODE] ?: false
    }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_NOTIFICATIONS_ENABLED] ?: true
    }

    val locationEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCATION_ENABLED] ?: true
    }

    val expiryRemindersEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_EXPIRY_REMINDERS] ?: true
    }

    val analyticsPrivacyEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PRIVACY_ANALYTICS] ?: true
    }

    val rememberSession: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_REMEMBER_SESSION] ?: true
    }

    val savedLocationIds: Flow<Set<Int>> = context.dataStore.data.map { prefs ->
        (prefs[KEY_SAVED_LOCATIONS] ?: "")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
    }

    val recentLocationIds: Flow<List<Int>> = context.dataStore.data.map { prefs ->
        (prefs[KEY_RECENT_LOCATIONS] ?: "")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
    }

    val recentSearches: Flow<List<String>> = context.dataStore.data.map { prefs ->
        (prefs[KEY_RECENT_SEARCHES] ?: "")
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    val savedVehiclePinJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SAVED_VEHICLE_PIN] ?: ""
    }

    // ParkWise AI 3.0 Map, Fuel, EV Connector & Saved Stations Preferences
    val autoRefreshMapEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_REFRESH_MAP] ?: true
    }

    val defaultMapStyleKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_MAP_STYLE] ?: "DARK"
    }

    val selectedMapCategoryKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_MAP_CATEGORY] ?: "parking"
    }

    val showAccessibilityZoomButtons: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACCESSIBILITY_ZOOM_BTNS] ?: false
    }

    val defaultMapRadiusKm: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_MAP_RADIUS] ?: 10f
    }

    val showEvLayerDefault: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SHOW_EV_LAYER] ?: true
    }

    val showFuelLayerDefault: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SHOW_FUEL_LAYER] ?: true
    }

    val showServiceLayerDefault: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SHOW_SERVICE_LAYER] ?: false
    }

    val vehicleFuelType: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_VEHICLE_FUEL_TYPE] ?: "PETROL"
    }

    val vehicleConnectorType: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_VEHICLE_CONNECTOR_TYPE] ?: "ANY"
    }

    val manualRecommendationOverride: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_MANUAL_REC_OVERRIDE] ?: false
    }

    val savedStationsJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SAVED_STATIONS_JSON] ?: "[]"
    }

    val vehicleExtrasJson: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_VEHICLE_EXTRAS_JSON] ?: "{}"
    }

    suspend fun setBaseUrl(url: String) {
        val sanitized = Constants.normalizeBaseUrl(url)
        context.dataStore.edit { it[KEY_BASE_URL] = sanitized }
    }

    suspend fun resetBaseUrl() {
        context.dataStore.edit { it.remove(KEY_BASE_URL) }
    }

    suspend fun setSelectedCity(city: String) {
        context.dataStore.edit { it[KEY_CITY] = city }
    }

    suspend fun setRecommendationPriority(priority: String) {
        context.dataStore.edit { it[KEY_RECOMMEND_PRIORITY] = priority }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setAnimationPreference(prefKey: String) {
        context.dataStore.edit { it[KEY_ANIMATION_PREFERENCE] = prefKey }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = code }
    }

    suspend fun setDemoModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DEMO_MODE] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setLocationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_LOCATION_ENABLED] = enabled }
    }

    suspend fun setExpiryRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_EXPIRY_REMINDERS] = enabled }
    }

    suspend fun setAnalyticsPrivacyEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PRIVACY_ANALYTICS] = enabled }
    }

    suspend fun setRememberSession(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REMEMBER_SESSION] = enabled }
    }

    suspend fun toggleSavedLocation(locationId: Int): Set<Int> {
        var updated: Set<Int> = emptySet()
        context.dataStore.edit { prefs ->
            val current = (prefs[KEY_SAVED_LOCATIONS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableSet()
            if (!current.add(locationId)) current.remove(locationId)
            updated = current.toSet()
            prefs[KEY_SAVED_LOCATIONS] = current.joinToString(",")
        }
        return updated
    }

    suspend fun recordRecentLocation(locationId: Int) {
        context.dataStore.edit { prefs ->
            val current = (prefs[KEY_RECENT_LOCATIONS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableList()
            current.remove(locationId)
            current.add(0, locationId)
            prefs[KEY_RECENT_LOCATIONS] = current.take(6).joinToString(",")
        }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.dataStore.edit { prefs ->
            val current = (prefs[KEY_RECENT_SEARCHES] ?: "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
                .toMutableList()
            current.add(0, clean)
            prefs[KEY_RECENT_SEARCHES] = current.take(6).joinToString("|")
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { it.remove(KEY_RECENT_SEARCHES) }
    }

    suspend fun saveVehiclePinJson(json: String) {
        context.dataStore.edit { it[KEY_SAVED_VEHICLE_PIN] = json }
    }

    suspend fun setAutoRefreshMapEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_REFRESH_MAP] = enabled }
    }

    suspend fun setDefaultMapStyleKey(styleKey: String) {
        context.dataStore.edit { it[KEY_DEFAULT_MAP_STYLE] = styleKey }
    }

    suspend fun setSelectedMapCategoryKey(categoryKey: String) {
        context.dataStore.edit { it[KEY_SELECTED_MAP_CATEGORY] = categoryKey }
    }

    suspend fun setShowAccessibilityZoomButtons(enabled: Boolean) {
        context.dataStore.edit { it[KEY_ACCESSIBILITY_ZOOM_BTNS] = enabled }
    }

    suspend fun setDefaultMapRadiusKm(radiusKm: Float) {
        context.dataStore.edit { it[KEY_DEFAULT_MAP_RADIUS] = radiusKm.coerceIn(0.5f, 30f) }
    }

    suspend fun setShowEvLayerDefault(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_EV_LAYER] = enabled }
    }

    suspend fun setShowFuelLayerDefault(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_FUEL_LAYER] = enabled }
    }

    suspend fun setShowServiceLayerDefault(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_SERVICE_LAYER] = enabled }
    }

    suspend fun setVehicleFuelType(fuelType: String) {
        context.dataStore.edit { it[KEY_VEHICLE_FUEL_TYPE] = fuelType }
    }

    suspend fun setVehicleConnectorType(connectorType: String) {
        context.dataStore.edit { it[KEY_VEHICLE_CONNECTOR_TYPE] = connectorType }
    }

    suspend fun setManualRecommendationOverride(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MANUAL_REC_OVERRIDE] = enabled }
    }

    suspend fun saveStationsJson(json: String) {
        context.dataStore.edit { it[KEY_SAVED_STATIONS_JSON] = json }
    }

    suspend fun saveVehicleExtrasJson(json: String) {
        context.dataStore.edit { it[KEY_VEHICLE_EXTRAS_JSON] = json }
    }

    companion object {
        private val KEY_BASE_URL = stringPreferencesKey("api_base_url")
        private val KEY_CITY = stringPreferencesKey("selected_city")
        private val KEY_RECOMMEND_PRIORITY = stringPreferencesKey("recommendation_priority")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ANIMATION_PREFERENCE = stringPreferencesKey("animation_preference")
        private val KEY_LANGUAGE = stringPreferencesKey("language_code")
        private val KEY_DEMO_MODE = booleanPreferencesKey("demo_mode_enabled")
        private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        private val KEY_LOCATION_ENABLED = booleanPreferencesKey("location_enabled")
        private val KEY_EXPIRY_REMINDERS = booleanPreferencesKey("expiry_reminders_enabled")
        private val KEY_PRIVACY_ANALYTICS = booleanPreferencesKey("privacy_analytics_enabled")
        private val KEY_REMEMBER_SESSION = booleanPreferencesKey("remember_session")
        private val KEY_SAVED_LOCATIONS = stringPreferencesKey("saved_location_ids")
        private val KEY_RECENT_LOCATIONS = stringPreferencesKey("recent_location_ids")
        private val KEY_RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        private val KEY_SAVED_VEHICLE_PIN = stringPreferencesKey("saved_vehicle_pin")
        private val KEY_AUTO_REFRESH_MAP = booleanPreferencesKey("auto_refresh_map")
        private val KEY_DEFAULT_MAP_STYLE = stringPreferencesKey("default_map_style")
        private val KEY_SELECTED_MAP_CATEGORY = stringPreferencesKey("selected_map_category")
        private val KEY_ACCESSIBILITY_ZOOM_BTNS = booleanPreferencesKey("show_accessibility_zoom_btns")
        private val KEY_DEFAULT_MAP_RADIUS = floatPreferencesKey("default_map_radius_km")
        private val KEY_SHOW_EV_LAYER = booleanPreferencesKey("show_ev_layer_default")
        private val KEY_SHOW_FUEL_LAYER = booleanPreferencesKey("show_fuel_layer_default")
        private val KEY_SHOW_SERVICE_LAYER = booleanPreferencesKey("show_service_layer_default")
        private val KEY_VEHICLE_FUEL_TYPE = stringPreferencesKey("vehicle_fuel_type")
        private val KEY_VEHICLE_CONNECTOR_TYPE = stringPreferencesKey("vehicle_connector_type")
        private val KEY_MANUAL_REC_OVERRIDE = booleanPreferencesKey("manual_rec_override")
        private val KEY_SAVED_STATIONS_JSON = stringPreferencesKey("saved_stations_json")
        private val KEY_VEHICLE_EXTRAS_JSON = stringPreferencesKey("vehicle_extras_json")
    }
}
