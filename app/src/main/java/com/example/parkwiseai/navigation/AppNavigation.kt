package com.example.parkwiseai.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.parkwiseai.data.remote.SessionEvents
import com.example.parkwiseai.ui.components.ConfirmationDialog
import com.example.parkwiseai.ui.components.LocalNavigateHome
import com.example.parkwiseai.ui.components.OfflineBanner
import com.example.parkwiseai.ui.components.navigateToHome
import com.example.parkwiseai.ui.motion.AnimationPreference
import com.example.parkwiseai.ui.motion.LocalAnimatedVisibilityScope
import com.example.parkwiseai.ui.motion.LocalAnimationPreference
import com.example.parkwiseai.ui.motion.LocalSharedTransitionScope
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.screens.*
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import com.example.parkwiseai.utils.NetworkUtils
import com.example.parkwiseai.viewmodel.*

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavigation(
    settingsViewModel: AppSettingsViewModel,
    authViewModel: AuthViewModel,
    vehicleViewModel: VehicleViewModel,
    parkingViewModel: ParkingViewModel,
    mapViewModel: MapViewModel,
    bookingViewModel: BookingViewModel,
    permitViewModel: PermitViewModel,
    aiViewModel: AIViewModel,
    securityViewModel: SecurityViewModel,
    splashViewModel: SplashViewModel = remember { SplashViewModel() }
) {
    val colors = ParkWiseTheme.colors
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isOnline by remember(context) { NetworkUtils.observeOnlineStatus(context) }.collectAsState(initial = true)
    var showSessionExpiredDialog by remember { mutableStateOf(false) }
    var homeScrollToTopTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        SessionEvents.sessionExpired.collect {
            if (!settingsState.demoModeEnabled) {
                showSessionExpiredDialog = true
            }
        }
    }

    val driverTabRoutes = setOf(
        Screen.Home.route,
        Screen.FindParking.route,
        Screen.QRPermit.route,
        Screen.MyPermits.route,
        Screen.MyBookings.route,
        Screen.Profile.route
    )

    fun driverTabOrder(route: String?): Int = when (route) {
        Screen.Home.route -> 0
        Screen.FindParking.route -> 1
        Screen.QRPermit.route, Screen.MyPermits.route -> 2
        Screen.MyBookings.route -> 3
        Screen.Profile.route -> 4
        else -> -1
    }

    fun refreshAfterCancellation() {
        permitViewModel.loadPermits()
        parkingViewModel.loadLocations()
        mapViewModel.refreshNearbyParking(silent = true)
    }

    // Note: Camera Scanner (Screen.ScanPermit) intentionally hides bottom navigation per design spec
    val officerTabRoutes = setOf(
        Screen.GateDashboard.route,
        Screen.ReviewAlert.route,
        Screen.OfficerAccount.route
    )

    // Section 8: Routes where QuickHomeButton MUST NOT appear (Home itself, Splash, Onboarding, Auth, Officer-only)
    val routesWithoutHomeShortcut = setOf(
        Screen.Home.route,
        Screen.Splash.route,
        Screen.Onboarding1.route,
        Screen.Onboarding2.route,
        Screen.Onboarding3.route,
        Screen.Welcome.route,
        Screen.Login.route,
        Screen.Register.route,
        Screen.ForgotPassword.route,
        Screen.OtpVerification.route,
        Screen.ResetPassword.route,
        Screen.LocationPermission.route,
        Screen.OfficerLogin.route,
        Screen.GateDashboard.route,
        Screen.ScanPermit.route,
        Screen.Verified.route,
        Screen.ReviewAlert.route,
        Screen.OfficerAccount.route
    )

    val homeShortcutAction: (() -> Unit)? = remember(currentRoute, navController) {
        if (currentRoute != null && currentRoute !in routesWithoutHomeShortcut) {
            { navigateToHome(navController) }
        } else {
            null
        }
    }

    fun navigateSingleTop(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    fun navigateClearingBackStack(destination: String) {
        navController.navigate(destination) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    CompositionLocalProvider(LocalNavigateHome provides homeShortcutAction) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (currentRoute in driverTabRoutes) {
                    DriverBottomNavigationBar(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            if (route != currentRoute) {
                                navController.navigate(route) {
                                    popUpTo(Screen.Home.route) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        onHomeReselected = {
                            homeScrollToTopTrigger++
                        }
                    )
                } else if (currentRoute in officerTabRoutes) {
                    SecurityBottomNavigationBar(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            if (route != currentRoute) {
                                navController.navigate(route) {
                                    popUpTo(Screen.GateDashboard.route) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            val tabBottomClearance = 16.dp
            val animPref = LocalAnimationPreference.current
            val isAnimOff = animPref == AnimationPreference.ANIMATIONS_OFF
            val isReduced = animPref == AnimationPreference.REDUCED_MOTION
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavHost(
                    navController = navController,
                    startDestination = Screen.Splash.route,
                    enterTransition = {
                        if (isAnimOff) {
                            EnterTransition.None
                        } else if (isReduced) {
                            fadeIn(tween(150))
                        } else {
                            val fromIdx = driverTabOrder(initialState.destination.route)
                            val toIdx = driverTabOrder(targetState.destination.route)
                            if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                val dir = if (toIdx > fromIdx) 1 else -1
                                fadeIn(tween(ParkWiseMotion.NAVIGATION_MS)) +
                                    slideInHorizontally(tween(ParkWiseMotion.NAVIGATION_MS)) { dir * (it / 22) }
                            } else {
                                fadeIn(tween(ParkWiseMotion.NAVIGATION_MS)) +
                                    slideInHorizontally(tween(ParkWiseMotion.NAVIGATION_MS)) { it / 16 }
                            }
                        }
                    },
                    exitTransition = {
                        if (isAnimOff) {
                            ExitTransition.None
                        } else if (isReduced) {
                            fadeOut(tween(120))
                        } else {
                            val fromIdx = driverTabOrder(initialState.destination.route)
                            val toIdx = driverTabOrder(targetState.destination.route)
                            if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                val dir = if (toIdx > fromIdx) -1 else 1
                                fadeOut(tween(200)) + slideOutHorizontally(tween(220)) { dir * (it / 28) }
                            } else {
                                fadeOut(tween(ParkWiseMotion.BUTTON_MS))
                            }
                        }
                    },
                    popEnterTransition = {
                        if (isAnimOff) {
                            EnterTransition.None
                        } else if (isReduced) {
                            fadeIn(tween(140))
                        } else {
                            fadeIn(tween(ParkWiseMotion.NAVIGATION_MS)) +
                                slideInHorizontally(tween(ParkWiseMotion.NAVIGATION_MS)) { -it / 16 }
                        }
                    },
                    popExitTransition = {
                        if (isAnimOff) {
                            ExitTransition.None
                        } else if (isReduced) {
                            fadeOut(tween(120))
                        } else {
                            fadeOut(tween(ParkWiseMotion.BUTTON_MS)) +
                                slideOutHorizontally(tween(ParkWiseMotion.BUTTON_MS)) { it / 16 }
                        }
                    }
                ) {
            // ==================== MODULE 1: SPLASH & ONBOARDING (01 - 05) ====================

            // 01 Splash Screen (Cinematic Automotive Splash V4.0)
            composable(
                route = Screen.Splash.route,
                enterTransition = { fadeIn(tween(120)) },
                exitTransition = { fadeOut(tween(240)) }
            ) {
                val splashState by splashViewModel.uiState.collectAsState()

                LaunchedEffect(settingsState.isReady, authState.isAuthenticated, authState.role, settingsState.onboardingCompleted) {
                    splashViewModel.coordinateStartup(
                        settingsReady = settingsState.isReady,
                        isAuthenticated = authState.isAuthenticated,
                        role = authState.role,
                        onboardingCompleted = settingsState.onboardingCompleted,
                        onPrefetchDriverData = {
                            vehicleViewModel.loadVehicles()
                            bookingViewModel.loadBookings()
                        }
                    )
                }

                ParkWiseSplashScreen(
                    isReady = splashState.isStartupReady,
                    statusMessage = splashState.statusMessage,
                    onSplashFinished = {
                        splashViewModel.markSplashCompleted()
                        val dest = resolvePostSplashDestination(
                            isAuthenticated = authState.isAuthenticated,
                            role = authState.role,
                            onboardingCompleted = settingsState.onboardingCompleted
                        )
                        navController.navigate(dest) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // 02 Onboarding 1: Find Parking Easily
            composable(Screen.Onboarding1.route) {
                OnboardingPageScreen(
                    pageIndex = 0,
                    onNext = { navigateSingleTop(Screen.Onboarding2.route) },
                    onSkip = {
                        settingsViewModel.completeOnboarding()
                        navigateClearingBackStack(Screen.Welcome.route)
                    },
                    onGetStarted = {}
                )
            }

            // 03 Onboarding 2: Let AI Guide You
            composable(Screen.Onboarding2.route) {
                OnboardingPageScreen(
                    pageIndex = 1,
                    onNext = { navigateSingleTop(Screen.Onboarding3.route) },
                    onSkip = {
                        settingsViewModel.completeOnboarding()
                        navigateClearingBackStack(Screen.Welcome.route)
                    },
                    onGetStarted = {}
                )
            }

            // 04 Onboarding 3: Scan. Park. Go.
            composable(Screen.Onboarding3.route) {
                OnboardingPageScreen(
                    pageIndex = 2,
                    onNext = {},
                    onSkip = {
                        settingsViewModel.completeOnboarding()
                        navigateClearingBackStack(Screen.Welcome.route)
                    },
                    onGetStarted = {
                        settingsViewModel.completeOnboarding()
                        navigateClearingBackStack(Screen.Welcome.route)
                    }
                )
            }

            // 05 Welcome Screen
            composable(Screen.Welcome.route) {
                WelcomeScreen(
                    onSignIn = { navigateSingleTop(Screen.Login.route) },
                    onCreateAccount = { navigateSingleTop(Screen.Register.route) },
                    onOfficerSignIn = { navigateSingleTop(Screen.OfficerLogin.route) },
                    demoModeEnabled = settingsState.demoModeEnabled,
                    onToggleDemoMode = { settingsViewModel.setDemoMode(it) }
                )
            }

            // ==================== MODULE 2: AUTHENTICATION (06 - 11) ====================

            // 06 Login
            composable(Screen.Login.route) {
                LoginScreen(
                    authViewModel = authViewModel,
                    rememberSession = settingsState.rememberSession,
                    onRememberSessionChange = { settingsViewModel.setRememberSession(it) },
                    demoModeEnabled = settingsState.demoModeEnabled,
                    onToggleDemoMode = { settingsViewModel.setDemoMode(it) },
                    onLoginSuccess = { navigateClearingBackStack(Screen.Home.route) },
                    onNavigateToRegister = { navigateSingleTop(Screen.Register.route) },
                    onForgotPassword = { navigateSingleTop(Screen.ForgotPassword.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 07 Register
            composable(Screen.Register.route) {
                RegisterScreen(
                    authViewModel = authViewModel,
                    onRegisterSuccess = { navigateClearingBackStack(Screen.LocationPermission.route) },
                    onNavigateToLogin = { navController.popBackStack() }
                )
            }

            // 08 Forgot Password
            composable(Screen.ForgotPassword.route) {
                ForgotPasswordScreen(
                    authViewModel = authViewModel,
                    onOtpSent = { navigateSingleTop(Screen.OtpVerification.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 09 OTP Verification
            composable(Screen.OtpVerification.route) {
                OtpVerificationScreen(
                    authViewModel = authViewModel,
                    onOtpVerified = { navigateSingleTop(Screen.ResetPassword.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 10 Reset Password
            composable(Screen.ResetPassword.route) {
                ResetPasswordScreen(
                    authViewModel = authViewModel,
                    onResetComplete = { navigateClearingBackStack(Screen.Login.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 11 Location Permission
            composable(Screen.LocationPermission.route) {
                LocationPermissionScreen(
                    selectedCity = settingsState.selectedCity,
                    onCitySelected = { area ->
                        settingsViewModel.setSelectedCity(area)
                        val coords = when {
                            area.contains("Velachery", ignoreCase = true) -> 12.9815 to 80.2180
                            area.contains("Anna Nagar", ignoreCase = true) -> 13.0850 to 80.2101
                            area.contains("T. Nagar", ignoreCase = true) || area.contains("T Nagar", ignoreCase = true) -> 13.0418 to 80.2341
                            area.contains("Marina", ignoreCase = true) -> 13.0500 to 80.2824
                            area.contains("Saveetha", ignoreCase = true) -> 13.0273 to 80.0165
                            else -> 13.0827 to 80.2707
                        }
                        mapViewModel.setManualLocation(area, coords.first, coords.second)
                    },
                    onPermissionResult = { granted ->
                        settingsViewModel.setLocationEnabled(granted)
                        mapViewModel.refreshPermissionAndGpsStatus()
                    },
                    onContinue = { navigateClearingBackStack(Screen.AddVehicle.route) }
                )
            }

            // ==================== MODULE 3: VEHICLE MANAGEMENT (12 - 13) ====================

            // 12 Add Vehicle
            composable(Screen.AddVehicle.route) {
                AddVehicleScreen(
                    vehicleViewModel = vehicleViewModel,
                    onVehicleSaved = { navigateSingleTop(Screen.MyVehicles.route) },
                    onBack = {
                        if (!navController.popBackStack()) navigateClearingBackStack(Screen.Home.route)
                    }
                )
            }

            // 13 My Vehicles (Digital Garage)
            composable(Screen.MyVehicles.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                val hasHomeInBackStack = remember(navController) {
                    runCatching { navController.getBackStackEntry(Screen.Home.route); true }.getOrDefault(false)
                }
                MyVehiclesScreen(
                    vehicleViewModel = vehicleViewModel,
                    bookingViewModel = bookingViewModel,
                    showOnboardingContinue = !hasHomeInBackStack,
                    onAddVehicle = { navigateSingleTop(Screen.AddVehicle.route) },
                    onContinueToHome = { navigateClearingBackStack(Screen.Home.route) },
                    onFindParking = { navigateSingleTop(Screen.FindParking.route) },
                    onFindEvCharging = { navigateSingleTop(Screen.NearbyEvStations.route) },
                    onFindFuelStations = { navigateSingleTop(Screen.NearbyFuelStations.route) },
                    onOpenQrPermit = { navigateSingleTop(Screen.QRPermit.route) },
                    onOpenHistory = { navigateSingleTop(Screen.MyBookings.route) },
                    onOpenActiveSession = { navigateSingleTop(Screen.ParkingSession.route) },
                    onFindMyVehicle = { navigateSingleTop(Screen.FindMyVehicle.route) },
                    onBack = {
                        if (!navController.popBackStack()) navigateClearingBackStack(Screen.Home.route)
                    }
                )
                }
            }

            // ==================== MODULE 4: HOME & DISCOVERY (14 - 19) ====================

            // 14 Home Dashboard
            composable(Screen.Home.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                HomeScreen(
                    authViewModel = authViewModel,
                    parkingViewModel = parkingViewModel,
                    mapViewModel = mapViewModel,
                    bookingViewModel = bookingViewModel,
                    settingsViewModel = settingsViewModel,
                    onFindParking = { navigateSingleTop(Screen.FindParking.route) },
                    onOpenLiveMap = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onMyVehicles = { navigateSingleTop(Screen.MyVehicles.route) },
                    onOpenQrPass = { navigateSingleTop(Screen.QRPermit.route) },
                    onMyBookings = { navigateSingleTop(Screen.MyBookings.route) },
                    onOpenForecast = { navigateSingleTop(Screen.DemandForecast.route) },
                    onOpenAssistant = { navigateSingleTop(Screen.ParkingAssistant.route) },
                    onOpenBestMatches = { navigateSingleTop(Screen.BestMatches.route) },
                    onOpenNotifications = { navigateSingleTop(Screen.Notifications.route) },
                    onOpenSavedParking = { navigateSingleTop(Screen.SavedParking.route) },
                    onOpenLocationDetails = { navigateSingleTop(Screen.ParkingLocation.route) },
                    onOpenActiveSession = { navigateSingleTop(Screen.ParkingSession.route) },
                    onOpenProfile = { navigateSingleTop(Screen.Profile.route) },
                    scrollToTopTrigger = homeScrollToTopTrigger,
                    bottomNavClearance = tabBottomClearance
                )
                }
            }

            // 15 Find Parking
            composable(Screen.FindParking.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                FindParkingScreen(
                    parkingViewModel = parkingViewModel,
                    mapViewModel = mapViewModel,
                    vehicleViewModel = vehicleViewModel,
                    bookingViewModel = bookingViewModel,
                    settingsViewModel = settingsViewModel,
                    onLocationSelected = { navigateSingleTop(Screen.ParkingLocation.route) },
                    onOpenLiveMap = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onOpenFilters = { navigateSingleTop(Screen.AdvancedFilters.route) },
                    onOpenBestMatches = { navigateSingleTop(Screen.BestMatches.route) },
                    onOpenWaitingQueue = { navigateSingleTop(Screen.WaitingQueue.route) },
                    bottomNavClearance = tabBottomClearance
                )
                }
            }

            // 16 Live Parking Map
            composable(Screen.LiveParkingMap.route) {
                LiveParkingMapScreen(
                    mapViewModel = mapViewModel,
                    parkingViewModel = parkingViewModel,
                    settingsViewModel = settingsViewModel,
                    onOpenDetails = { navigateSingleTop(Screen.ParkingLocation.route) },
                    onReserveNow = { navigateSingleTop(Screen.Schedule.route) },
                    onOpenDirections = { navigateSingleTop(Screen.ParkingNavigation.route) },
                    onOpenFilters = { navigateSingleTop(Screen.AdvancedFilters.route) },
                    onOpenEvList = { navigateSingleTop(Screen.NearbyEvStations.route) },
                    onOpenFuelList = { navigateSingleTop(Screen.NearbyFuelStations.route) },
                    onOpenStationDetails = { station ->
                        mapViewModel.selectStation(station)
                        val dest = if (station.category == "ev_charging") Screen.EvStationDetails.route
                        else Screen.FuelStationDetails.route
                        navigateSingleTop(dest)
                    },
                    onOpenQrPass = { navigateSingleTop(Screen.QRPermit.route) },
                    onOpenFindVehicle = { navigateSingleTop(Screen.FindMyVehicle.route) },
                    onOpenAssistant = { navigateSingleTop(Screen.ParkingAssistant.route) },
                    onOpenMapPreferences = { navigateSingleTop(Screen.AdvancedMapPreferences.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 17 Advanced Filters
            composable(Screen.AdvancedFilters.route) {
                AdvancedFiltersScreen(
                    parkingViewModel = parkingViewModel,
                    onApplyAndBack = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            // 18 Parking Location Details
            composable(Screen.ParkingLocation.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                ParkingLocationScreen(
                    parkingViewModel = parkingViewModel,
                    settingsViewModel = settingsViewModel,
                    onSelectTime = { navigateSingleTop(Screen.Schedule.route) },
                    onViewForecast = { navigateSingleTop(Screen.DemandForecast.route) },
                    onOpenDirections = { navigateSingleTop(Screen.ParkingNavigation.route) },
                    onOpenReviews = { navigateSingleTop(Screen.RatingsReviews.route) },
                    onBack = { navController.popBackStack() }
                )
                }
            }

            // 19 Saved Parking
            composable(Screen.SavedParking.route) {
                SavedParkingScreen(
                    parkingViewModel = parkingViewModel,
                    settingsViewModel = settingsViewModel,
                    onSelectLocation = { navigateSingleTop(Screen.ParkingLocation.route) },
                    onExploreParking = { navigateSingleTop(Screen.FindParking.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // ==================== MODULE 5: AI FEATURES (20 - 22) ====================

            // 20 AI Demand Forecast
            composable(Screen.DemandForecast.route) {
                DemandForecastScreen(
                    aiViewModel = aiViewModel,
                    parkingViewModel = parkingViewModel,
                    onCompareSpaces = { navigateSingleTop(Screen.BestMatches.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 21 AI Smart Recommendations
            composable(Screen.BestMatches.route) {
                BestMatchesScreen(
                    aiViewModel = aiViewModel,
                    parkingViewModel = parkingViewModel,
                    vehicleViewModel = vehicleViewModel,
                    onSelectRecommendation = { navigateSingleTop(Screen.ParkingLocation.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 22 AI Parking Assistant
            composable(Screen.ParkingAssistant.route) {
                ParkingAssistantScreen(
                    aiViewModel = aiViewModel,
                    mapViewModel = mapViewModel,
                    parkingViewModel = parkingViewModel,
                    bookingViewModel = bookingViewModel,
                    onOpenFindParking = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onOpenQrPass = { navigateSingleTop(Screen.QRPermit.route) },
                    onOpenBookings = { navigateSingleTop(Screen.MyBookings.route) },
                    onOpenEvCharging = { navigateSingleTop(Screen.NearbyEvStations.route) },
                    onOpenFuelStations = { navigateSingleTop(Screen.NearbyFuelStations.route) },
                    onOpenFindVehicle = { navigateSingleTop(Screen.FindMyVehicle.route) },
                    onOpenLiveMap = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // ==================== MODULE 6: PARKING BOOKING (23 - 30) ====================

            // 23 Plan Your Visit
            composable(Screen.Schedule.route) {
                ScheduleScreen(
                    parkingViewModel = parkingViewModel,
                    vehicleViewModel = vehicleViewModel,
                    bookingViewModel = bookingViewModel,
                    onChooseSpace = { navigateSingleTop(Screen.ParkingLayout.route) },
                    onAddVehicle = { navigateSingleTop(Screen.AddVehicle.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 24 Interactive Parking Slot Selection
            composable(Screen.ParkingLayout.route) {
                ParkingLayoutScreen(
                    parkingViewModel = parkingViewModel,
                    bookingViewModel = bookingViewModel,
                    onReserveSlot = { navigateSingleTop(Screen.ReviewBooking.route) },
                    onChangeTime = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            // 25 Booking Review
            composable(Screen.ReviewBooking.route) {
                ReviewBookingScreen(
                    parkingViewModel = parkingViewModel,
                    vehicleViewModel = vehicleViewModel,
                    bookingViewModel = bookingViewModel,
                    onProceedToPayment = { navigateSingleTop(Screen.PaymentMethods.route) },
                    onChangeSlot = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            // 26 Payment Methods
            composable(Screen.PaymentMethods.route) {
                PaymentMethodsScreen(
                    parkingViewModel = parkingViewModel,
                    vehicleViewModel = vehicleViewModel,
                    bookingViewModel = bookingViewModel,
                    onPaymentSuccess = { navigateSingleTop(Screen.PaymentSuccess.route) },
                    onPaymentFailed = { navigateSingleTop(Screen.PaymentFailed.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 27 Payment Success
            composable(Screen.PaymentSuccess.route) {
                PaymentSuccessScreen(
                    bookingViewModel = bookingViewModel,
                    onContinueToConfirmed = {
                        mapViewModel.refreshNearbyParking(silent = true)
                        navController.navigate(Screen.BookingConfirmed.route) {
                            popUpTo(Screen.FindParking.route)
                            launchSingleTop = true
                        }
                    }
                )
            }

            // 28 Payment Failed
            composable(Screen.PaymentFailed.route) {
                PaymentFailedScreen(
                    bookingViewModel = bookingViewModel,
                    onRetryPayment = { navController.popBackStack() },
                    onChangeMethod = { navController.popBackStack() },
                    onReturnToBooking = {
                        navController.popBackStack(Screen.ReviewBooking.route, inclusive = false)
                    }
                )
            }

            // 29 Booking Confirmed
            composable(Screen.BookingConfirmed.route) {
                BookingConfirmedScreen(
                    bookingViewModel = bookingViewModel,
                    onGetDigitalPermit = { navigateSingleTop(Screen.ApplyPermit.route) },
                    onStartNavigation = { navigateSingleTop(Screen.ParkingNavigation.route) },
                    onViewBookings = { navigateSingleTop(Screen.MyBookings.route) },
                    onFindAnotherParking = { navigateSingleTop(Screen.FindParking.route) },
                    onReturnHome = { navigateSingleTop(Screen.Home.route) },
                    onBookingCancelled = { refreshAfterCancellation() }
                )
            }

            // 30 Cancel Booking
            composable(Screen.CancelBooking.route) {
                CancelBookingScreen(
                    bookingViewModel = bookingViewModel,
                    onFindAnotherParking = { navigateSingleTop(Screen.FindParking.route) },
                    onViewBookingHistory = { navigateSingleTop(Screen.MyBookings.route) },
                    onReturnHome = { navigateSingleTop(Screen.Home.route) },
                    onBookingCancelled = { refreshAfterCancellation() },
                    onBack = { navController.popBackStack() }
                )
            }

            // ==================== MODULE 7: DIGITAL PERMITS (31 - 34) ====================

            // 31 Apply for Permit
            composable(Screen.ApplyPermit.route) {
                ApplyPermitScreen(
                    parkingViewModel = parkingViewModel,
                    vehicleViewModel = vehicleViewModel,
                    bookingViewModel = bookingViewModel,
                    permitViewModel = permitViewModel,
                    onPermitIssued = { navigateSingleTop(Screen.QRPermit.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 32 Digital Permit Wallet
            composable(Screen.MyPermits.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                MyPermitsScreen(
                    permitViewModel = permitViewModel,
                    onShowQr = { navigateSingleTop(Screen.QRPermit.route) },
                    onOpenDetails = { navigateSingleTop(Screen.PermitDetails.route) },
                    onApplyPermit = { navigateSingleTop(Screen.ApplyPermit.route) },
                    bottomNavClearance = tabBottomClearance
                )
                }
            }

            // 33 QR Entry Pass
            composable(Screen.QRPermit.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                QRPermitScreen(
                    permitViewModel = permitViewModel,
                    onViewSession = { navigateSingleTop(Screen.ParkingSession.route) },
                    onPermitDetails = { navigateSingleTop(Screen.PermitDetails.route) },
                    onOpenWallet = { navigateSingleTop(Screen.MyPermits.route) },
                    onFindParking = { navigateSingleTop(Screen.FindParking.route) },
                    onBack = {
                        if (!navController.popBackStack()) navigateToHome(navController)
                    },
                    bottomNavClearance = tabBottomClearance
                )
                }
            }

            // 34 Permit Details
            composable(Screen.PermitDetails.route) {
                PermitDetailsScreen(
                    permitViewModel = permitViewModel,
                    onOpenQr = { navigateSingleTop(Screen.QRPermit.route) },
                    onReportIssue = { navigateSingleTop(Screen.ReportIssue.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // ==================== MODULE 8: ACTIVE PARKING (35 - 40) ====================

            // 35 My Bookings
            composable(Screen.MyBookings.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                MyBookingsScreen(
                    bookingViewModel = bookingViewModel,
                    onViewSession = { navigateSingleTop(Screen.ParkingSession.route) },
                    onFindParking = { navigateSingleTop(Screen.FindParking.route) },
                    onReturnHome = { navigateToHome(navController) },
                    onBookingCancelled = { refreshAfterCancellation() },
                    onWriteReview = { booking ->
                        parkingViewModel.loadLocationById(booking.locationId)
                        navigateSingleTop(Screen.RatingsReviews.route)
                    },
                    bottomNavClearance = tabBottomClearance
                )
                }
            }

            // 36 Parking Navigation
            composable(Screen.ParkingNavigation.route) {
                ParkingNavigationScreen(
                    mapViewModel = mapViewModel,
                    parkingViewModel = parkingViewModel,
                    onArrivedOpenPass = { navigateSingleTop(Screen.QRPermit.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 37 Active Parking Session
            composable(Screen.ParkingSession.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                ParkingSessionScreen(
                    bookingViewModel = bookingViewModel,
                    settingsViewModel = settingsViewModel,
                    onExtendParking = { navigateSingleTop(Screen.ExtendParking.route) },
                    onFindMyVehicle = { navigateSingleTop(Screen.FindMyVehicle.route) },
                    onShowExitPass = { navigateSingleTop(Screen.QRPermit.route) },
                    onReportIssue = { navigateSingleTop(Screen.ReportIssue.route) },
                    onRateExperience = { navigateSingleTop(Screen.RatingsReviews.route) },
                    onFindAnotherParking = { navigateSingleTop(Screen.FindParking.route) },
                    onViewBookingHistory = { navigateSingleTop(Screen.MyBookings.route) },
                    onReturnHome = { navigateSingleTop(Screen.Home.route) },
                    onBookingCancelled = { refreshAfterCancellation() },
                    onBack = { navController.popBackStack() }
                )
                }
            }

            // 38 Find My Vehicle
            composable(Screen.FindMyVehicle.route) {
                FindMyVehicleScreen(
                    mapViewModel = mapViewModel,
                    parkingViewModel = parkingViewModel,
                    bookingViewModel = bookingViewModel,
                    settingsViewModel = settingsViewModel,
                    onOpenNavigation = { navigateSingleTop(Screen.ParkingNavigation.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 39 Extend Parking
            composable(Screen.ExtendParking.route) {
                ExtendParkingScreen(
                    bookingViewModel = bookingViewModel,
                    onExtended = {
                        mapViewModel.refreshNearbyParking(silent = true)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // 40 Smart Waiting List
            composable(Screen.WaitingQueue.route) {
                WaitingQueueScreen(
                    bookingViewModel = bookingViewModel,
                    parkingViewModel = parkingViewModel,
                    vehicleViewModel = vehicleViewModel,
                    onOfferAccepted = { navigateSingleTop(Screen.BookingConfirmed.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // ==================== MODULE 9: USER MANAGEMENT (41 - 45) ====================

            // 41 Notifications
            composable(Screen.Notifications.route) {
                NotificationsScreen(
                    bookingViewModel = bookingViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // 42 Report an Issue
            composable(Screen.ReportIssue.route) {
                ReportIssueScreen(
                    parkingViewModel = parkingViewModel,
                    bookingViewModel = bookingViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // 43 Ratings and Reviews
            composable(Screen.RatingsReviews.route) {
                RatingsReviewsScreen(
                    parkingViewModel = parkingViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // 44 User Profile
            composable(Screen.Profile.route) {
                ProfileScreen(
                    authViewModel = authViewModel,
                    onOpenVehicles = { navigateSingleTop(Screen.MyVehicles.route) },
                    onOpenPermits = { navigateSingleTop(Screen.MyPermits.route) },
                    onOpenBookings = { navigateSingleTop(Screen.MyBookings.route) },
                    onOpenSavedParking = { navigateSingleTop(Screen.SavedMapLocations.route) },
                    onOpenEvStations = { navigateSingleTop(Screen.NearbyEvStations.route) },
                    onOpenFuelStations = { navigateSingleTop(Screen.NearbyFuelStations.route) },
                    onOpenServiceCentres = { navigateSingleTop(Screen.VehicleServiceCentres.route) },
                    onOpenMapPreferences = { navigateSingleTop(Screen.AdvancedMapPreferences.route) },
                    onOpenVehicleFuelPrefs = { navigateSingleTop(Screen.VehicleFuelPreferences.route) },
                    onOpenNotifications = { navigateSingleTop(Screen.Notifications.route) },
                    onOpenAssistant = { navigateSingleTop(Screen.ParkingAssistant.route) },
                    onOpenSettings = { navigateSingleTop(Screen.AppSettings.route) },
                    onSwitchToOfficer = { navigateSingleTop(Screen.OfficerLogin.route) },
                    onLoggedOut = { navigateClearingBackStack(Screen.Welcome.route) },
                    bottomNavClearance = tabBottomClearance
                )
            }

            // 45 App Settings
            composable(Screen.AppSettings.route) {
                AppSettingsScreen(
                    settingsViewModel = settingsViewModel,
                    authViewModel = authViewModel,
                    onOpenMapPreferences = { navigateSingleTop(Screen.AdvancedMapPreferences.route) },
                    onOpenVehicleFuelPreferences = { navigateSingleTop(Screen.VehicleFuelPreferences.route) },
                    onAccountDeleted = { navigateClearingBackStack(Screen.Welcome.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // ==================== MODULE 10: OFFICER APPLICATION (46 - 50) ====================

            // 46 Officer Login
            composable(Screen.OfficerLogin.route) {
                OfficerLoginScreen(
                    authViewModel = authViewModel,
                    demoModeEnabled = settingsState.demoModeEnabled,
                    onToggleDemoMode = { settingsViewModel.setDemoMode(it) },
                    onOfficerSignedIn = { navigateClearingBackStack(Screen.GateDashboard.route) },
                    onSwitchToDriver = { navigateSingleTop(Screen.Login.route) }
                )
            }

            // 47 Officer Dashboard
            composable(Screen.GateDashboard.route) {
                GateDashboardScreen(
                    securityViewModel = securityViewModel,
                    onScanPermit = { navigateSingleTop(Screen.ScanPermit.route) },
                    onReviewAlerts = { navigateSingleTop(Screen.ReviewAlert.route) }
                )
            }

            // 48 QR and Number Plate Scanner (Bottom bar hidden)
            composable(Screen.ScanPermit.route) {
                ScanPermitScreen(
                    securityViewModel = securityViewModel,
                    onVerified = { navigateSingleTop(Screen.Verified.route) },
                    onManualReviewAlert = { navigateSingleTop(Screen.ReviewAlert.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 49 Permit Verified
            composable(Screen.Verified.route) {
                VerifiedScreen(
                    securityViewModel = securityViewModel,
                    onScanNext = {
                        navController.navigate(Screen.ScanPermit.route) {
                            popUpTo(Screen.GateDashboard.route)
                            launchSingleTop = true
                        }
                    },
                    onBackToDashboard = { navigateClearingBackStack(Screen.GateDashboard.route) }
                )
            }

            // 50 Permit Mismatch Alert
            composable(Screen.ReviewAlert.route) {
                ReviewAlertScreen(
                    securityViewModel = securityViewModel,
                    onRescanPlate = { navigateSingleTop(Screen.ScanPermit.route) },
                    onBackToDashboard = { navigateClearingBackStack(Screen.GateDashboard.route) }
                )
            }

            // Officer Account Tab
            composable(Screen.OfficerAccount.route) {
                OfficerAccountScreen(
                    authViewModel = authViewModel,
                    securityViewModel = securityViewModel,
                    settingsViewModel = settingsViewModel,
                    onOpenSettings = { navigateSingleTop(Screen.AppSettings.route) },
                    onSwitchToDriver = { navigateClearingBackStack(Screen.Login.route) },
                    onLoggedOut = { navigateClearingBackStack(Screen.Welcome.route) }
                )
            }

            // ==================== MODULE 19: PARKWISE AI 3.0 MOBILITY SCREENS (51 - 58) ====================

            // 51 Nearby EV Charging Stations
            composable(Screen.NearbyEvStations.route) {
                NearbyEvStationsScreen(
                    mapViewModel = mapViewModel,
                    settingsViewModel = settingsViewModel,
                    onOpenDetails = { navigateSingleTop(Screen.EvStationDetails.route) },
                    onOpenOnMap = {
                        mapViewModel.selectCategory(com.example.parkwiseai.data.model.MapPlaceCategory.EV_CHARGING)
                        navigateSingleTop(Screen.LiveParkingMap.route)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // 52 EV Charging Station Details
            composable(Screen.EvStationDetails.route) {
                EvStationDetailsScreen(
                    mapViewModel = mapViewModel,
                    settingsViewModel = settingsViewModel,
                    onFindNearbyParking = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onViewOnMap = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 53 Nearby Fuel Stations
            composable(Screen.NearbyFuelStations.route) {
                NearbyFuelStationsScreen(
                    mapViewModel = mapViewModel,
                    settingsViewModel = settingsViewModel,
                    onOpenDetails = { navigateSingleTop(Screen.FuelStationDetails.route) },
                    onOpenOnMap = {
                        mapViewModel.selectCategory(com.example.parkwiseai.data.model.MapPlaceCategory.PETROL)
                        navigateSingleTop(Screen.LiveParkingMap.route)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // 54 Fuel Station Details
            composable(Screen.FuelStationDetails.route) {
                FuelStationDetailsScreen(
                    mapViewModel = mapViewModel,
                    settingsViewModel = settingsViewModel,
                    onViewOnMap = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 55 Vehicle Service Centres
            composable(Screen.VehicleServiceCentres.route) {
                VehicleServiceCentresScreen(
                    mapViewModel = mapViewModel,
                    settingsViewModel = settingsViewModel,
                    onOpenOnMap = {
                        mapViewModel.selectCategory(com.example.parkwiseai.data.model.MapPlaceCategory.SERVICE)
                        navigateSingleTop(Screen.LiveParkingMap.route)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            // 56 Saved Map Locations
            composable(Screen.SavedMapLocations.route) {
                SavedMapLocationsScreen(
                    parkingViewModel = parkingViewModel,
                    mapViewModel = mapViewModel,
                    settingsViewModel = settingsViewModel,
                    onSelectParking = { navigateSingleTop(Screen.ParkingLocation.route) },
                    onSelectStation = { st ->
                        val dest = if (st.category == "ev_charging") Screen.EvStationDetails.route
                        else Screen.FuelStationDetails.route
                        navigateSingleTop(dest)
                    },
                    onExploreMap = { navigateSingleTop(Screen.LiveParkingMap.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            // 57 Advanced Map Preferences
            composable(Screen.AdvancedMapPreferences.route) {
                AdvancedMapPreferencesScreen(
                    settingsViewModel = settingsViewModel,
                    mapViewModel = mapViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // 58 Vehicle Fuel & Connector Preferences
            composable(Screen.VehicleFuelPreferences.route) {
                VehicleFuelPreferencesScreen(
                    settingsViewModel = settingsViewModel,
                    mapViewModel = mapViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
                    }
                }

                // Global Offline Indicator Banner when connectivity drops (non-demo mode)
                if (!isOnline && !settingsState.demoModeEnabled && currentRoute != Screen.Splash.route) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        OfflineBanner("No internet connection — cached permits remain accessible")
                    }
                }

                if (showSessionExpiredDialog) {
                    ConfirmationDialog(
                        title = "Session Expired",
                        message = "Your authentication token expired. Please sign in again to continue syncing live parking data.",
                        confirmText = "Sign In Again",
                        dismissText = "Stay Offline",
                        onConfirm = {
                            showSessionExpiredDialog = false
                            authViewModel.logout {
                                navigateClearingBackStack(Screen.Login.route)
                            }
                        },
                        onDismiss = { showSessionExpiredDialog = false }
                    )
                }
            }
        }
    }
}
