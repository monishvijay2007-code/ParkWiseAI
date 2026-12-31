package com.example.parkwiseai.navigation

sealed class Screen(val route: String) {
    // Launch, Onboarding & Auth
    data object Splash : Screen("splash")
    data object Welcome : Screen("welcome")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object AddVehicle : Screen("add_vehicle")
    data object MyVehicles : Screen("my_vehicles")

    // Driver Main & Parking Flow
    data object Home : Screen("home")
    data object FindParking : Screen("find_parking")
    data object ParkingLocation : Screen("parking_location")
    data object DemandForecast : Screen("demand_forecast")
    data object BestMatches : Screen("best_matches")
    data object Schedule : Screen("schedule")
    data object ParkingLayout : Screen("parking_layout")
    data object ReviewBooking : Screen("review_booking")
    data object BookingConfirmed : Screen("booking_confirmed")

    // Permits & Bookings
    data object ApplyPermit : Screen("apply_permit")
    data object MyPermits : Screen("my_permits")
    data object QRPermit : Screen("qr_permit")
    data object PermitDetails : Screen("permit_details")
    data object MyBookings : Screen("my_bookings")
    data object ParkingSession : Screen("parking_session")
    data object WaitingQueue : Screen("waiting_queue")

    // Utility & AI Assistant
    data object Notifications : Screen("notifications")
    data object ReportIssue : Screen("report_issue")
    data object Profile : Screen("profile")
    data object ParkingAssistant : Screen("parking_assistant")

    // Security Officer Module
    data object OfficerLogin : Screen("officer_login")
    data object GateDashboard : Screen("gate_dashboard")
    data object ScanPermit : Screen("scan_permit")
    data object Verified : Screen("verified")
    data object ReviewAlert : Screen("review_alert")
}
