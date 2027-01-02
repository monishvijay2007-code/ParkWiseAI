package com.example.parkwiseai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.local.TokenManager
import com.example.parkwiseai.data.local.UserPreferences
import com.example.parkwiseai.data.maps.LocationTracker
import com.example.parkwiseai.data.maps.MapServices
import com.example.parkwiseai.data.maps.OverpassStationService
import com.example.parkwiseai.data.remote.RetrofitClient
import com.example.parkwiseai.data.repository.*
import com.example.parkwiseai.navigation.AppNavigation
import com.example.parkwiseai.ui.theme.ParkWiseAITheme
import com.example.parkwiseai.ui.theme.ThemeMode
import com.example.parkwiseai.viewmodel.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val tokenManager = TokenManager(applicationContext)
        val userPreferences = UserPreferences(applicationContext)
        val database = AppDatabase(applicationContext)
        val apiService = RetrofitClient.getApiService(tokenManager)
        val locationTracker = LocationTracker(applicationContext)
        val mapServices = MapServices(apiService)
        val overpassService = OverpassStationService(apiService)

        val authRepo = AuthRepository(apiService, tokenManager, database)
        val vehicleRepo = VehicleRepository(apiService, database, userPreferences)
        val parkingRepo = ParkingRepository(apiService, database)
        val bookingRepo = BookingRepository(apiService, database)
        val permitRepo = PermitRepository(apiService, database)
        val aiRepo = AIRepository(apiService)

        setContent {
            val settingsViewModel = remember { AppSettingsViewModel(userPreferences) }
            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDark = when (settingsState.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(useDark) {
                val barStyle = if (useDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            ParkWiseAITheme(
                themeMode = settingsState.themeMode,
                languageCode = settingsState.languageCode,
                animationPreference = settingsState.animationPreference
            ) {
                val authViewModel = remember { AuthViewModel(authRepo, userPreferences) }
                val splashViewModel = remember { SplashViewModel() }
                val vehicleViewModel = remember { VehicleViewModel(vehicleRepo) }
                val parkingViewModel = remember { ParkingViewModel(parkingRepo) }
                val mapViewModel = remember { MapViewModel(parkingRepo, locationTracker, mapServices, overpassService) }
                val bookingViewModel = remember { BookingViewModel(bookingRepo) }
                val permitViewModel = remember { PermitViewModel(permitRepo) }
                val aiViewModel = remember { AIViewModel(aiRepo) }
                val securityViewModel = remember { SecurityViewModel(permitRepo, aiRepo) }

                AppNavigation(
                    settingsViewModel = settingsViewModel,
                    authViewModel = authViewModel,
                    vehicleViewModel = vehicleViewModel,
                    parkingViewModel = parkingViewModel,
                    mapViewModel = mapViewModel,
                    bookingViewModel = bookingViewModel,
                    permitViewModel = permitViewModel,
                    aiViewModel = aiViewModel,
                    securityViewModel = securityViewModel,
                    splashViewModel = splashViewModel
                )
            }
        }
    }
}
