package com.example.parkwiseai.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.parkwiseai.ui.screens.*
import com.example.parkwiseai.ui.theme.PrimaryNavy
import com.example.parkwiseai.viewmodel.*

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    vehicleViewModel: VehicleViewModel,
    parkingViewModel: ParkingViewModel,
    bookingViewModel: BookingViewModel,
    permitViewModel: PermitViewModel,
    aiViewModel: AIViewModel,
    securityViewModel: SecurityViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val driverTabRoutes = setOf(
        Screen.Home.route,
        Screen.FindParking.route,
        Screen.MyPermits.route,
        Screen.MyBookings.route,
        Screen.Profile.route
    )

    val securityTabRoutes = setOf(
        Screen.GateDashboard.route,
        Screen.ScanPermit.route,
        Screen.ReviewAlert.route
    )

    val authState by authViewModel.uiState.collectAsState()
    val isSplashRoute = currentRoute == null || currentRoute == Screen.Splash.route

    fun navigateClearingBackStack(destination: String) {
        navController.navigate(destination) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = if (isSplashRoute || currentRoute == Screen.Welcome.route) {
            PrimaryNavy
        } else {
            MaterialTheme.colorScheme.background
        },
        bottomBar = {
            when {
                currentRoute in driverTabRoutes -> {
                    DriverBottomNavigationBar(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                currentRoute in securityTabRoutes -> {
                    SecurityBottomNavigationBar(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        },
                        onExitOfficer = {
                            authViewModel.logout {
                                navigateClearingBackStack(Screen.Welcome.route)
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isSplashRoute) Modifier else Modifier.padding(innerPadding))
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Splash.route
            ) {
                // 00 Splash Screen
                composable(
                    route = Screen.Splash.route,
                    exitTransition = { fadeOut(animationSpec = tween(320)) }
                ) {
                    SplashScreen(
                        onSplashFinished = {
                            val destination = resolvePostSplashDestination(
                                isAuthenticated = authState.isAuthenticated,
                                role = authState.role
                            )
                            navController.navigate(destination) {
                                popUpTo(Screen.Splash.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // 01 Welcome
                composable(
                    route = Screen.Welcome.route,
                    enterTransition = { fadeIn(animationSpec = tween(320)) }
                ) {
                    WelcomeScreen(
                        onGetStarted = { navController.navigate(Screen.Login.route) },
                        onOfficerSignIn = { navController.navigate(Screen.OfficerLogin.route) }
                    )
                }

                // 02 Login
                composable(Screen.Login.route) {
                    LoginScreen(
                        authViewModel = authViewModel,
                        onLoginSuccess = { navigateClearingBackStack(Screen.Home.route) },
                        onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 03 Register
                composable(Screen.Register.route) {
                    RegisterScreen(
                        authViewModel = authViewModel,
                        onRegisterSuccess = {
                            navController.navigate(Screen.AddVehicle.route) {
                                popUpTo(Screen.Welcome.route) { inclusive = true }
                            }
                        },
                        onNavigateToLogin = { navController.popBackStack() }
                    )
                }

                // 04 Add Vehicle
                composable(Screen.AddVehicle.route) {
                    AddVehicleScreen(
                        vehicleViewModel = vehicleViewModel,
                        onVehicleSaved = { navController.navigate(Screen.MyVehicles.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 05 My Vehicles
                composable(Screen.MyVehicles.route) {
                    MyVehiclesScreen(
                        vehicleViewModel = vehicleViewModel,
                        onAddVehicle = { navController.navigate(Screen.AddVehicle.route) },
                        onContinueToHome = { navigateClearingBackStack(Screen.Home.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 06 Home Dashboard
                composable(Screen.Home.route) {
                    HomeScreen(
                        authViewModel = authViewModel,
                        parkingViewModel = parkingViewModel,
                        bookingViewModel = bookingViewModel,
                        onFindParking = { navController.navigate(Screen.FindParking.route) },
                        onMyBookings = { navController.navigate(Screen.MyBookings.route) },
                        onOpenForecast = { navController.navigate(Screen.DemandForecast.route) },
                        onOpenAssistant = { navController.navigate(Screen.ParkingAssistant.route) },
                        onOpenBestMatches = { navController.navigate(Screen.BestMatches.route) },
                        onOpenNotifications = { navController.navigate(Screen.Notifications.route) },
                        onOpenLocationDetails = { navController.navigate(Screen.ParkingLocation.route) },
                        onOpenActiveSession = { navController.navigate(Screen.ParkingSession.route) }
                    )
                }

                // 07 Find Parking
                composable(Screen.FindParking.route) {
                    FindParkingScreen(
                        parkingViewModel = parkingViewModel,
                        vehicleViewModel = vehicleViewModel,
                        bookingViewModel = bookingViewModel,
                        onLocationSelected = { navController.navigate(Screen.ParkingLocation.route) },
                        onOpenBestMatches = { navController.navigate(Screen.BestMatches.route) },
                        onOpenWaitingQueue = { navController.navigate(Screen.WaitingQueue.route) }
                    )
                }

                // 08 Parking Location Details
                composable(Screen.ParkingLocation.route) {
                    ParkingLocationScreen(
                        parkingViewModel = parkingViewModel,
                        onSelectTime = { navController.navigate(Screen.Schedule.route) },
                        onViewForecast = { navController.navigate(Screen.DemandForecast.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 09 AI Demand Forecast
                composable(Screen.DemandForecast.route) {
                    DemandForecastScreen(
                        aiViewModel = aiViewModel,
                        parkingViewModel = parkingViewModel,
                        onCompareSpaces = { navController.navigate(Screen.BestMatches.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 10 Best Matches
                composable(Screen.BestMatches.route) {
                    BestMatchesScreen(
                        aiViewModel = aiViewModel,
                        parkingViewModel = parkingViewModel,
                        vehicleViewModel = vehicleViewModel,
                        onSelectRecommendation = { navController.navigate(Screen.ParkingLocation.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 11 Schedule / Plan Your Visit
                composable(Screen.Schedule.route) {
                    ScheduleScreen(
                        parkingViewModel = parkingViewModel,
                        vehicleViewModel = vehicleViewModel,
                        bookingViewModel = bookingViewModel,
                        onChooseSpace = { navController.navigate(Screen.ParkingLayout.route) },
                        onAddVehicle = { navController.navigate(Screen.AddVehicle.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 12 Parking Layout / Slot Selection
                composable(Screen.ParkingLayout.route) {
                    ParkingLayoutScreen(
                        parkingViewModel = parkingViewModel,
                        onReserveSlot = { navController.navigate(Screen.ReviewBooking.route) },
                        onChangeTime = { navController.popBackStack() },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 13 Review Booking
                composable(Screen.ReviewBooking.route) {
                    ReviewBookingScreen(
                        parkingViewModel = parkingViewModel,
                        vehicleViewModel = vehicleViewModel,
                        bookingViewModel = bookingViewModel,
                        onBookingConfirmed = {
                            navController.navigate(Screen.BookingConfirmed.route) {
                                popUpTo(Screen.FindParking.route)
                            }
                        },
                        onChangeSlot = { navController.popBackStack() },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 14 Booking Confirmed
                composable(Screen.BookingConfirmed.route) {
                    BookingConfirmedScreen(
                        bookingViewModel = bookingViewModel,
                        onGetDigitalPermit = { navController.navigate(Screen.ApplyPermit.route) },
                        onViewBookings = { navController.navigate(Screen.MyBookings.route) }
                    )
                }

                // 15 Apply Permit
                composable(Screen.ApplyPermit.route) {
                    ApplyPermitScreen(
                        parkingViewModel = parkingViewModel,
                        vehicleViewModel = vehicleViewModel,
                        bookingViewModel = bookingViewModel,
                        permitViewModel = permitViewModel,
                        onPermitIssued = { navController.navigate(Screen.QRPermit.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 16 My Permits
                composable(Screen.MyPermits.route) {
                    MyPermitsScreen(
                        permitViewModel = permitViewModel,
                        onShowQr = { navController.navigate(Screen.QRPermit.route) },
                        onOpenDetails = { navController.navigate(Screen.PermitDetails.route) },
                        onApplyPermit = { navController.navigate(Screen.ApplyPermit.route) }
                    )
                }

                // 17 QR Entry Permit
                composable(Screen.QRPermit.route) {
                    QRPermitScreen(
                        permitViewModel = permitViewModel,
                        onViewSession = { navController.navigate(Screen.ParkingSession.route) },
                        onPermitDetails = { navController.navigate(Screen.PermitDetails.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 18 Permit Details
                composable(Screen.PermitDetails.route) {
                    PermitDetailsScreen(
                        permitViewModel = permitViewModel,
                        onOpenQr = { navController.navigate(Screen.QRPermit.route) },
                        onReportIssue = { navController.navigate(Screen.ReportIssue.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 19 My Bookings
                composable(Screen.MyBookings.route) {
                    MyBookingsScreen(
                        bookingViewModel = bookingViewModel,
                        onViewSession = { navController.navigate(Screen.ParkingSession.route) },
                        onFindParking = { navController.navigate(Screen.FindParking.route) }
                    )
                }

                // 20 Active Parking Session
                composable(Screen.ParkingSession.route) {
                    ParkingSessionScreen(
                        bookingViewModel = bookingViewModel,
                        onShowExitPass = { navController.navigate(Screen.QRPermit.route) },
                        onReportIssue = { navController.navigate(Screen.ReportIssue.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 21 Virtual Waiting Queue
                composable(Screen.WaitingQueue.route) {
                    WaitingQueueScreen(
                        bookingViewModel = bookingViewModel,
                        parkingViewModel = parkingViewModel,
                        vehicleViewModel = vehicleViewModel,
                        onOfferAccepted = { navController.navigate(Screen.BookingConfirmed.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 22 Notifications
                composable(Screen.Notifications.route) {
                    NotificationsScreen(
                        bookingViewModel = bookingViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 23 Report an Issue
                composable(Screen.ReportIssue.route) {
                    ReportIssueScreen(
                        parkingViewModel = parkingViewModel,
                        bookingViewModel = bookingViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 24 My Profile
                composable(Screen.Profile.route) {
                    ProfileScreen(
                        authViewModel = authViewModel,
                        onOpenVehicles = { navController.navigate(Screen.MyVehicles.route) },
                        onOpenNotifications = { navController.navigate(Screen.Notifications.route) },
                        onSwitchToOfficer = { navController.navigate(Screen.OfficerLogin.route) },
                        onLoggedOut = { navigateClearingBackStack(Screen.Welcome.route) }
                    )
                }

                // 25 AI Parking Assistant
                composable(Screen.ParkingAssistant.route) {
                    ParkingAssistantScreen(
                        aiViewModel = aiViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                // 26 Security Officer Login
                composable(Screen.OfficerLogin.route) {
                    OfficerLoginScreen(
                        authViewModel = authViewModel,
                        onOfficerSignedIn = { navigateClearingBackStack(Screen.GateDashboard.route) },
                        onSwitchToDriver = { navController.navigate(Screen.Login.route) }
                    )
                }

                // 27 Security Gate Dashboard
                composable(Screen.GateDashboard.route) {
                    GateDashboardScreen(
                        securityViewModel = securityViewModel,
                        onScanPermit = { navController.navigate(Screen.ScanPermit.route) },
                        onReviewAlerts = { navController.navigate(Screen.ReviewAlert.route) }
                    )
                }

                // 28 Scan Permit
                composable(Screen.ScanPermit.route) {
                    ScanPermitScreen(
                        securityViewModel = securityViewModel,
                        onVerified = { navController.navigate(Screen.Verified.route) },
                        onManualReviewAlert = { navController.navigate(Screen.ReviewAlert.route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 29 Permit Verified
                composable(Screen.Verified.route) {
                    VerifiedScreen(
                        securityViewModel = securityViewModel,
                        onScanNext = {
                            navController.navigate(Screen.ScanPermit.route) {
                                popUpTo(Screen.GateDashboard.route)
                            }
                        },
                        onBackToDashboard = {
                            navController.navigate(Screen.GateDashboard.route) {
                                popUpTo(Screen.GateDashboard.route) { inclusive = true }
                            }
                        }
                    )
                }

                // 30 Manual Review Alert
                composable(Screen.ReviewAlert.route) {
                    ReviewAlertScreen(
                        securityViewModel = securityViewModel,
                        onRescanPlate = { navController.navigate(Screen.ScanPermit.route) },
                        onBackToDashboard = {
                            navController.navigate(Screen.GateDashboard.route) {
                                popUpTo(Screen.GateDashboard.route) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }
}
