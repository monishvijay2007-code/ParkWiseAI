package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class ParkingFilters(
    val minPrice: Float = 0f,
    val maxPrice: Float = 150f,
    val maxDistanceKm: Float = 25f,
    val vehicleType: String = "All",
    val availableOnly: Boolean = false,
    val coveredOnly: Boolean = false,
    val evChargingOnly: Boolean = false,
    val accessibleOnly: Boolean = false,
    val securityOnly: Boolean = false,
    val open24HoursOnly: Boolean = false,
    val sortBy: String = "DISTANCE" // DISTANCE, PRICE_LOW, AVAILABILITY, RATING
) {
    val activeFilterCount: Int
        get() {
            var c = 0
            if (maxPrice < 150f || minPrice > 0f) c++
            if (maxDistanceKm < 25f) c++
            if (vehicleType != "All") c++
            if (availableOnly) c++
            if (coveredOnly) c++
            if (evChargingOnly) c++
            if (accessibleOnly) c++
            if (securityOnly) c++
            if (open24HoursOnly) c++
            return c
        }
}

data class ParkingReview(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("location_id") val locationId: Int = 0,
    @SerializedName("location_name") val locationName: String = "",
    @SerializedName("user_name") val userName: String = "ParkWise Driver",
    @SerializedName("overall_rating") val overallRating: Int = 5,
    @SerializedName("cleanliness") val cleanliness: Int = 5,
    @SerializedName("safety") val safety: Int = 5,
    @SerializedName("accessibility") val accessibility: Int = 4,
    @SerializedName("value_for_money") val valueForMoney: Int = 5,
    @SerializedName("comment") val comment: String = "",
    @SerializedName("created_at") val createdAt: String = ""
)

data class SubmitReviewRequest(
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("booking_id") val bookingId: Int? = null,
    @SerializedName("overall_rating") val overallRating: Int,
    @SerializedName("cleanliness") val cleanliness: Int,
    @SerializedName("safety") val safety: Int,
    @SerializedName("accessibility") val accessibility: Int,
    @SerializedName("value_for_money") val valueForMoney: Int,
    @SerializedName("comment") val comment: String
)

data class ForgotPasswordRequest(
    @SerializedName("identifier") val identifier: String
)

data class ForgotPasswordResponse(
    @SerializedName("identifier") val identifier: String = "",
    @SerializedName("delivery_channel") val deliveryChannel: String = "email",
    @SerializedName("expires_in_seconds") val expiresInSeconds: Int = 300,
    @SerializedName("demo_otp_hint") val demoOtpHint: String? = null
)

data class VerifyOtpRequest(
    @SerializedName("identifier") val identifier: String,
    @SerializedName("otp") val otp: String
)

data class VerifyOtpResponse(
    @SerializedName("reset_token") val resetToken: String = "",
    @SerializedName("verified") val verified: Boolean = false
)

data class ResetPasswordRequest(
    @SerializedName("identifier") val identifier: String,
    @SerializedName("reset_token") val resetToken: String,
    @SerializedName("new_password") val newPassword: String
)

data class ExtendBookingRequest(
    @SerializedName("additional_minutes") val additionalMinutes: Int,
    @SerializedName("payment_method") val paymentMethod: String = "UPI (Demo)"
)

data class CancelBookingRequest(
    @SerializedName("reason") val reason: String,
    @SerializedName("confirmed") val confirmed: Boolean = true
)

data class SavedVehiclePin(
    val locationId: Int = 0,
    val locationName: String = "",
    val floorName: String = "B1",
    val slotCode: String = "A05",
    val gateNumber: String = "Gate A - North Lobby",
    val vehiclePlate: String = "",
    val note: String = "",
    val photoNote: String = "",
    val latitude: Double = 13.0604,
    val longitude: Double = 80.2496,
    val savedAtIso: String = ""
)

data class OfficerActivityItem(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("vehicle_registration") val vehicleRegistration: String = "",
    @SerializedName("action_type") val actionType: String = "ENTRY",
    @SerializedName("gate_number") val gateNumber: String = "Gate A",
    @SerializedName("slot_code") val slotCode: String = "",
    @SerializedName("logged_at") val loggedAt: String = "",
    @SerializedName("notes") val notes: String? = null
)

data class PaymentOutcome(
    val success: Boolean = false,
    val transactionRef: String = "",
    val amount: Double = 0.0,
    val method: String = "UPI (Demo)",
    val booking: Booking? = null,
    val failureReason: String? = null,
    val isDemo: Boolean = true
)

data class RecordIncidentRequest(
    @SerializedName("permit_code") val permitCode: String? = null,
    @SerializedName("registered_plate") val registeredPlate: String,
    @SerializedName("detected_plate") val detectedPlate: String,
    @SerializedName("reason") val reason: String,
    @SerializedName("notes") val notes: String
)
