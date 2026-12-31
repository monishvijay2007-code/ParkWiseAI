package com.example.parkwiseai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.local.TokenManager
import com.example.parkwiseai.data.local.UserPreferences
import com.example.parkwiseai.data.remote.RetrofitClient
import com.example.parkwiseai.data.repository.*
import com.example.parkwiseai.navigation.AppNavigation
import com.example.parkwiseai.ui.theme.ParkWiseAITheme
import com.example.parkwiseai.viewmodel.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        val tokenManager = TokenManager(applicationContext)
        val userPreferences = UserPreferences(applicationContext)
        val database = AppDatabase(applicationContext)
        val apiService = RetrofitClient.getApiService(tokenManager)

        val authRepo = AuthRepository(apiService, tokenManager, database)
        val vehicleRepo = VehicleRepository(apiService, database)
        val parkingRepo = ParkingRepository(apiService, database)
        val bookingRepo = BookingRepository(apiService, database)
        val permitRepo = PermitRepository(apiService, database)
        val aiRepo = AIRepository(apiService)

        setContent {
            ParkWiseAITheme {
                val authViewModel = remember { AuthViewModel(authRepo, userPreferences) }
                val vehicleViewModel = remember { VehicleViewModel(vehicleRepo) }
                val parkingViewModel = remember { ParkingViewModel(parkingRepo) }
                val bookingViewModel = remember { BookingViewModel(bookingRepo) }
                val permitViewModel = remember { PermitViewModel(permitRepo) }
                val aiViewModel = remember { AIViewModel(aiRepo) }
                val securityViewModel = remember { SecurityViewModel(permitRepo, aiRepo) }

                AppNavigation(
                    authViewModel = authViewModel,
                    vehicleViewModel = vehicleViewModel,
                    parkingViewModel = parkingViewModel,
                    bookingViewModel = bookingViewModel,
                    permitViewModel = permitViewModel,
                    aiViewModel = aiViewModel,
                    securityViewModel = securityViewModel
                )
            }
        }
    }
}
