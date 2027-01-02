package com.example.parkwiseai.navigation

/**
 * Complete 50-Screen Route Graph for ParkWise AI.
 */
sealed class Screen(val route: String) {
    // Module 1: Splash and Onboarding (01 - 05)
    data object Splash : Screen("splash")                      // 01
    data object Onboarding1 : Screen("onboarding_1")           // 02
    data object Onboarding2 : Screen("onboarding_2")           // 03
    data object Onboarding3 : Screen("onboarding_3")           // 04
    data object Welcome : Screen("welcome")                    // 05

    // Module 2: Authentication (06 - 11)
    data object Login : Screen("login")                        // 06
    data object Register : Screen("register")                  // 07
    data object ForgotPassword : Screen("forgot_password")     // 08
    data object OtpVerification : Screen("otp_verification")   // 09
    data object ResetPassword : Screen("reset_password")       // 10
    data object LocationPermission : Screen("location_permission") // 11

    // Module 3: Vehicle Management (12 - 13)
    data object AddVehicle : Screen("add_vehicle")             // 12
    data object MyVehicles : Screen("my_vehicles")             // 13

    // Module 4: Home and Discovery (14 - 19)
    data object Home : Screen("home")                          // 14
    data object FindParking : Screen("find_parking")           // 15
    data object LiveParkingMap : Screen("live_parking_map")    // 16
    data object AdvancedFilters : Screen("advanced_filters")   // 17
    data object ParkingLocation : Screen("parking_location")   // 18
    data object SavedParking : Screen("saved_parking")         // 19

    // Module 5: AI Features (20 - 22)
    data object DemandForecast : Screen("demand_forecast")     // 20
    data object BestMatches : Screen("best_matches")           // 21
    data object ParkingAssistant : Screen("parking_assistant") // 22

    // Module 6: Parking Booking (23 - 30)
    data object Schedule : Screen("schedule")                  // 23
    data object ParkingLayout : Screen("parking_layout")       // 24
    data object ReviewBooking : Screen("review_booking")       // 25
    data object PaymentMethods : Screen("payment_methods")     // 26
    data object PaymentSuccess : Screen("payment_success")     // 27
    data object PaymentFailed : Screen("payment_failed")       // 28
    data object BookingConfirmed : Screen("booking_confirmed") // 29
    data object CancelBooking : Screen("cancel_booking")       // 30

    // Module 7: Digital Permits (31 - 34)
    data object ApplyPermit : Screen("apply_permit")           // 31
    data object MyPermits : Screen("my_permits")               // 32
    data object QRPermit : Screen("qr_permit")                 // 33
    data object PermitDetails : Screen("permit_details")       // 34

    // Module 8: Active Parking (35 - 40)
    data object MyBookings : Screen("my_bookings")             // 35
    data object ParkingNavigation : Screen("parking_navigation") // 36
    data object ParkingSession : Screen("parking_session")     // 37
    data object FindMyVehicle : Screen("find_my_vehicle")      // 38
    data object ExtendParking : Screen("extend_parking")       // 39
    data object WaitingQueue : Screen("waiting_queue")         // 40

    // Module 9: User Management (41 - 45)
    data object Notifications : Screen("notifications")        // 41
    data object ReportIssue : Screen("report_issue")           // 42
    data object RatingsReviews : Screen("ratings_reviews")     // 43
    data object Profile : Screen("profile")                    // 44
    data object AppSettings : Screen("app_settings")           // 45

    // Module 10: Officer Application (46 - 50)
    data object OfficerLogin : Screen("officer_login")         // 46
    data object GateDashboard : Screen("gate_dashboard")       // 47
    data object ScanPermit : Screen("scan_permit")             // 48
    data object Verified : Screen("verified")                  // 49
    data object ReviewAlert : Screen("review_alert")           // 50
    data object OfficerAccount : Screen("officer_account")     // Officer 4th tab

    // Module 19: ParkWise AI 3.0 Mobility & Map Screens (51 - 58)
    data object NearbyEvStations : Screen("nearby_ev_stations")                 // 51
    data object EvStationDetails : Screen("ev_station_details")                 // 52
    data object NearbyFuelStations : Screen("nearby_fuel_stations")             // 53
    data object FuelStationDetails : Screen("fuel_station_details")             // 54
    data object VehicleServiceCentres : Screen("vehicle_service_centres")       // 55
    data object SavedMapLocations : Screen("saved_map_locations")               // 56
    data object AdvancedMapPreferences : Screen("advanced_map_preferences")     // 57
    data object VehicleFuelPreferences : Screen("vehicle_fuel_preferences")     // 58
}
