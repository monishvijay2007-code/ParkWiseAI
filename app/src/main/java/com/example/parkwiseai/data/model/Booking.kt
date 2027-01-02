package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName
import kotlin.math.roundToInt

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
    @SerializedName("session_end_time") val sessionEndTime: String? = null,
    @SerializedName("gate_number") val gateNumber: String = "Gate A - Main Lobby",
    @SerializedName("transaction_ref") val transactionRef: String? = null,
    @SerializedName("cancellation_reason") val cancellationReason: String? = null,
    @SerializedName("refund_amount") val refundAmount: Double = 0.0,
    @SerializedName("cancellation_fee") val cancellationFee: Double = 0.0,
    @SerializedName("cancelled_at") val cancelledAt: String? = null,
    @SerializedName("cancellation_policy_summary") val cancellationPolicySummary: String? = null,
    @SerializedName("already_cancelled") val alreadyCancelled: Boolean = false
) {
    /**
     * Eligibility strictly matches backend `POST /api/bookings/{id}/cancel` policy:
     * Only UPCOMING and policy-supported ACTIVE bookings are eligible for cancellation.
     * COMPLETED, CANCELLED, and EXPIRED bookings cannot be cancelled.
     */
    val isCancellable: Boolean
        get() = status.equals("UPCOMING", ignoreCase = true) ||
            status.equals("ACTIVE", ignoreCase = true)

    /**
     * Policy-backed cancellation fee (matches backend calculation: 0% for UPCOMING, 50% for ACTIVE).
     * Never fabricates a refund for non-cancellable bookings.
     */
    fun policyCancellationFee(): Double {
        if (status.equals("CANCELLED", ignoreCase = true)) {
            return if (cancellationFee > 0.0) cancellationFee
            else (totalAmount - refundAmount).coerceAtLeast(0.0)
        }
        return when {
            status.equals("UPCOMING", ignoreCase = true) -> 0.0
            status.equals("ACTIVE", ignoreCase = true) -> ((totalAmount * 0.5) * 100.0).roundToInt() / 100.0
            else -> totalAmount
        }
    }

    /**
     * Policy-backed estimated refund (matches backend calculation: 100% for UPCOMING, 50% for ACTIVE).
     */
    fun policyEstimatedRefund(): Double {
        if (status.equals("CANCELLED", ignoreCase = true)) {
            return refundAmount.coerceAtLeast(0.0)
        }
        return when {
            status.equals("UPCOMING", ignoreCase = true) -> totalAmount.coerceAtLeast(0.0)
            status.equals("ACTIVE", ignoreCase = true) -> ((totalAmount * 0.5) * 100.0).roundToInt() / 100.0
            else -> 0.0
        }
    }
}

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
