package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class Booking(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("booking_reference") val bookingReference: String = "",
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("vehicle_id") val vehicleId: Int = 0,
    @SerializedName("vehicle_registration") val vehicleRegistration: String = "",
    @SerializedName("vehicle_name") val vehicleName: String = "",
    @SerializedName("location_id") val locationId: Int = 0,
    @SerializedName("location_name") val locationName: String = "",
    @SerializedName("slot_id") val slotId: Int = 0,
    @SerializedName("slot_code") val slotCode: String = "",
    @SerializedName("floor_name") val floorName: String = "Level 1",
    @SerializedName("booking_date") val bookingDate: String = "",
    @SerializedName("start_time") val startTime: String = "",
    @SerializedName("end_time") val endTime: String = "",
    @SerializedName("duration_hours") val durationHours: Int = 2,
    @SerializedName("total_amount") val totalAmount: Double = 0.0,
    @SerializedName("payment_method") val paymentMethod: String = "UPI (Simulated)",
    @SerializedName("status") val status: String = "UPCOMING", // UPCOMING, ACTIVE, COMPLETED, CANCELLED, EXPIRED
    @SerializedName("grace_period_minutes") val gracePeriodMinutes: Int = 15,
    @SerializedName("session_entry_time") val sessionEntryTime: String? = null,
    @SerializedName("session_end_time") val sessionEndTime: String? = null
)

data class CreateBookingRequest(
    @SerializedName("vehicle_id") val vehicleId: Int,
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("slot_id") val slotId: Int,
    @SerializedName("booking_date") val bookingDate: String,
    @SerializedName("start_time") val startTime: String,
    @SerializedName("end_time") val endTime: String,
    @SerializedName("duration_hours") val durationHours: Int,
    @SerializedName("payment_method") val paymentMethod: String
)

data class QueueStatus(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("in_queue") val inQueue: Boolean = false,
    @SerializedName("location_id") val locationId: Int = 0,
    @SerializedName("location_name") val locationName: String = "",
    @SerializedName("vehicle_id") val vehicleId: Int = 0,
    @SerializedName("vehicle_registration") val vehicleRegistration: String = "",
    @SerializedName("position") val position: Int = 0,
    @SerializedName("estimated_wait_minutes") val estimatedWaitMinutes: Int = 0,
    @SerializedName("status") val status: String = "WAITING", // WAITING, OFFERED, ACCEPTED, EXPIRED
    @SerializedName("offer_id") val offerId: Int? = null,
    @SerializedName("offered_slot_code") val offeredSlotCode: String? = null,
    @SerializedName("offer_expires_at") val offerExpiresAt: String? = null
)

data class JoinQueueRequest(
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("vehicle_id") val vehicleId: Int
)

data class AcceptOfferRequest(
    @SerializedName("offer_id") val offerId: Int
)
