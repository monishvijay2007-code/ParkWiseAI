package com.example.parkwiseai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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

    companion object {
        private val KEY_BASE_URL = stringPreferencesKey("api_base_url")
        private val KEY_CITY = stringPreferencesKey("selected_city")
        private val KEY_RECOMMEND_PRIORITY = stringPreferencesKey("recommendation_priority")
    }
}
