package com.example.parkwiseai.data.remote

import com.example.parkwiseai.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @GET("api/health")
    suspend fun checkHealth(): Response<ApiResponse<Map<String, Any>>>

    // Authentication
    @POST("api/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<AuthResponse>>

    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthResponse>>

    @POST("api/logout")
    suspend fun logout(): Response<ApiResponse<Map<String, Any>>>

    @POST("api/refresh")
    suspend fun refreshToken(): Response<ApiResponse<AuthResponse>>

    @GET("api/profile")
    suspend fun getProfile(): Response<ApiResponse<User>>

    @PUT("api/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<ApiResponse<User>>

    @POST("api/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<ApiResponse<Map<String, Any>>>

    @POST("api/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ApiResponse<ForgotPasswordResponse>>

    @POST("api/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<ApiResponse<VerifyOtpResponse>>

    @POST("api/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ApiResponse<Map<String, Any>>>

    @DELETE("api/account")
    suspend fun deleteAccount(): Response<ApiResponse<Map<String, Any>>>

    // Vehicles
    @POST("api/vehicles")
    suspend fun addVehicle(@Body request: VehicleRequest): Response<ApiResponse<Vehicle>>

    @GET("api/vehicles")
    suspend fun getVehicles(): Response<ApiResponse<List<Vehicle>>>

    @PUT("api/vehicles/{id}")
    suspend fun updateVehicle(@Path("id") id: Int, @Body request: VehicleRequest): Response<ApiResponse<Vehicle>>

    @DELETE("api/vehicles/{id}")
    suspend fun deleteVehicle(@Path("id") id: Int): Response<ApiResponse<Map<String, Any>>>

    // Parking
    @GET("api/parking-locations")
    suspend fun getParkingLocations(
        @Query("query") query: String? = null,
        @Query("vehicle_type") vehicleType: String? = null,
        @Query("available_only") availableOnly: Boolean? = null
    ): Response<ApiResponse<List<ParkingLocation>>>

    @GET("api/parking-locations/{id}")
    suspend fun getParkingLocationById(@Path("id") id: Int): Response<ApiResponse<ParkingLocation>>

    @GET("api/parking-slots/{locationId}")
    suspend fun getParkingSlots(
        @Path("locationId") locationId: Int,
        @Query("floor") floor: String? = null
    ): Response<ApiResponse<List<ParkingSlot>>>

    @GET("api/parking-availability")
    suspend fun getParkingAvailability(): Response<ApiResponse<Map<String, Any>>>

    // Geospatial & Live Map Endpoints
    @GET("api/parking/nearby")
    suspend fun getNearbyParking(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius") radiusKm: Double = 10.0,
        @Query("sort") sort: String = "NEAREST",
        @Query("vehicle_type") vehicleType: String? = null,
        @Query("ev_only") evOnly: Boolean? = null
    ): Response<ApiResponse<List<ParkingLocation>>>

    @GET("api/parking/{id}/availability")
    suspend fun getParkingLiveAvailability(@Path("id") id: Int): Response<ApiResponse<LiveAvailabilitySnapshot>>

    @GET("api/parking/recommendations")
    suspend fun getMapRecommendations(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("vehicle_type") vehicleType: String = "Car",
        @Query("preference") preference: String = "BALANCED"
    ): Response<ApiResponse<List<ParkingLocation>>>

    @GET("api/maps/geocode")
    suspend fun geocodeLocation(@Query("q") query: String): Response<ApiResponse<List<GeocodingResult>>>

    @GET("api/maps/reverse-geocode")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): Response<ApiResponse<GeocodingResult>>

    @GET("api/maps/route")
    suspend fun getMapRoute(
        @Query("from_lat") fromLat: Double,
        @Query("from_lng") fromLng: Double,
        @Query("to_lat") toLat: Double,
        @Query("to_lng") toLng: Double,
        @Query("profile") profile: String = "driving"
    ): Response<ApiResponse<RoutePreview>>

    // ParkWise AI 3.0 — Overpass EV Charging, Fuel & Vehicle Service Stations
    @GET("api/map/nearby")
    suspend fun getMapNearbyStations(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius") radiusMetres: Int = 5000,
        @Query("category") category: String? = null,
        @Query("fuel_type") fuelType: String? = null,
        @Query("connector_type") connectorType: String? = null
    ): Response<ApiResponse<NearbyStationsResponse>>

    @GET("api/map/ev-charging")
    suspend fun getMapEvCharging(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius") radiusMetres: Int = 5000,
        @Query("connector_type") connectorType: String? = null
    ): Response<ApiResponse<NearbyStationsResponse>>

    @GET("api/map/fuel-stations")
    suspend fun getMapFuelStations(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius") radiusMetres: Int = 5000,
        @Query("fuel_type") fuelType: String? = null
    ): Response<ApiResponse<NearbyStationsResponse>>

    @GET("api/map/service-centres")
    suspend fun getMapServiceCentres(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radius") radiusMetres: Int = 5000
    ): Response<ApiResponse<NearbyStationsResponse>>

    @GET("api/map/place-details")
    suspend fun getMapPlaceDetails(
        @Query("id") id: String
    ): Response<ApiResponse<MapStation>>

    // Bookings
    @POST("api/bookings")
    suspend fun createBooking(@Body request: CreateBookingRequest): Response<ApiResponse<Booking>>

    @GET("api/bookings")
    suspend fun getBookings(@Query("status") status: String? = null): Response<ApiResponse<List<Booking>>>

    @GET("api/bookings/{id}")
    suspend fun getBookingById(@Path("id") id: Int): Response<ApiResponse<Booking>>

    @POST("api/bookings/{id}/cancel")
    suspend fun cancelBooking(
        @Path("id") id: Int,
        @Body request: CancelBookingRequest? = null
    ): Response<ApiResponse<Booking>>

    @POST("api/bookings/{id}/extend")
    suspend fun extendBooking(
        @Path("id") id: Int,
        @Body request: ExtendBookingRequest
    ): Response<ApiResponse<Booking>>

    // Favourites & Reviews
    @GET("api/favorites")
    suspend fun getFavorites(): Response<ApiResponse<List<Int>>>

    @POST("api/favorites/{locationId}")
    suspend fun addFavorite(@Path("locationId") locationId: Int): Response<ApiResponse<Map<String, Any>>>

    @DELETE("api/favorites/{locationId}")
    suspend fun removeFavorite(@Path("locationId") locationId: Int): Response<ApiResponse<Map<String, Any>>>

    @GET("api/reviews")
    suspend fun getReviews(@Query("location_id") locationId: Int? = null): Response<ApiResponse<List<ParkingReview>>>

    @POST("api/reviews")
    suspend fun submitReview(@Body request: SubmitReviewRequest): Response<ApiResponse<ParkingReview>>

    // Permits
    @POST("api/permits/apply")
    suspend fun applyPermit(@Body request: ApplyPermitRequest): Response<ApiResponse<Permit>>

    @GET("api/permits")
    suspend fun getPermits(): Response<ApiResponse<List<Permit>>>

    @GET("api/permits/{id}")
    suspend fun getPermitById(@Path("id") id: Int): Response<ApiResponse<Permit>>

    @GET("api/permits/{id}/qr")
    suspend fun getPermitQr(@Path("id") id: Int): Response<ApiResponse<Permit>>

    @POST("api/permits/verify")
    suspend fun verifyPermit(@Body request: VerifyPermitRequest): Response<ApiResponse<VerificationResult>>

    @POST("api/permits/{id}/renew")
    suspend fun renewPermit(@Path("id") id: Int): Response<ApiResponse<Permit>>

    // AI Features
    @POST("api/ai/recognize-plate")
    suspend fun recognizePlate(@Body request: PlateRecognitionRequest): Response<ApiResponse<PlateRecognitionResponse>>

    @POST("api/ai/predict-demand")
    suspend fun predictDemand(@Body request: DemandForecastRequest): Response<ApiResponse<DemandForecastResponse>>

    @POST("api/ai/recommend-parking")
    suspend fun recommendParking(@Body request: RecommendRequest): Response<ApiResponse<List<RecommendedSlot>>>

    @POST("api/ai/chatbot")
    suspend fun askChatbot(@Body request: ChatbotRequest): Response<ApiResponse<ChatbotResponse>>

    // Security Officer
    @POST("api/security/login")
    suspend fun officerLogin(@Body request: OfficerLoginRequest): Response<ApiResponse<AuthResponse>>

    @GET("api/security/dashboard")
    suspend fun getGateDashboard(): Response<ApiResponse<GateDashboardSummary>>

    @POST("api/security/verify")
    suspend fun securityVerify(@Body request: VerifyPermitRequest): Response<ApiResponse<VerificationResult>>

    @POST("api/security/entry")
    suspend fun recordEntry(@Body request: GateActionRequest): Response<ApiResponse<Map<String, Any>>>

    @POST("api/security/exit")
    suspend fun recordExit(@Body request: GateActionRequest): Response<ApiResponse<Map<String, Any>>>

    @GET("api/security/alerts")
    suspend fun getSecurityAlerts(): Response<ApiResponse<List<FraudAlert>>>

    @POST("api/security/manual-review")
    suspend fun submitManualReview(@Body request: ManualReviewRequest): Response<ApiResponse<FraudAlert>>

    // Queue
    @POST("api/queue/join")
    suspend fun joinQueue(@Body request: JoinQueueRequest): Response<ApiResponse<QueueStatus>>

    @GET("api/queue/status")
    suspend fun getQueueStatus(): Response<ApiResponse<QueueStatus>>

    @POST("api/queue/leave")
    suspend fun leaveQueue(): Response<ApiResponse<Map<String, Any>>>

    @POST("api/queue/accept")
    suspend fun acceptQueueOffer(@Body request: AcceptOfferRequest): Response<ApiResponse<Booking>>

    // Notifications & Reports
    @GET("api/notifications")
    suspend fun getNotifications(): Response<ApiResponse<List<AppNotification>>>

    @PUT("api/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Int): Response<ApiResponse<AppNotification>>

    @PUT("api/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<ApiResponse<Map<String, Any>>>

    @POST("api/security/incident")
    suspend fun recordIncident(@Body request: RecordIncidentRequest): Response<ApiResponse<FraudAlert>>

    @POST("api/report-issue")
    suspend fun reportIssue(@Body request: IssueReportRequest): Response<ApiResponse<IssueReportResponse>>

    @GET("api/parking-history")
    suspend fun getParkingHistory(): Response<ApiResponse<List<Booking>>>
}
