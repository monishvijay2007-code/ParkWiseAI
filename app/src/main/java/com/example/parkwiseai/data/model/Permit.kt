package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class Permit(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("permit_code") val permitCode: String = "",
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("booking_id") val bookingId: Int? = null,
    @SerializedName("booking_reference") val bookingReference: String? = null,
    @SerializedName("vehicle_id") val vehicleId: Int = 0,
    @SerializedName("vehicle_registration") val vehicleRegistration: String = "",
    @SerializedName("vehicle_name") val vehicleName: String = "",
    @SerializedName("location_id") val locationId: Int = 0,
    @SerializedName("location_name") val locationName: String = "",
    @SerializedName("slot_code") val slotCode: String = "A02",
    @SerializedName("floor_name") val floorName: String = "Level 1",
    @SerializedName("gate_number") val gateNumber: String = "Gate A",
    @SerializedName("permit_type") val permitType: String = "Single Visit",
    @SerializedName("valid_from") val validFrom: String = "",
    @SerializedName("valid_until") val validUntil: String = "",
    @SerializedName("status") val status: String = "ACTIVE", // ACTIVE, PENDING, EXPIRED, CANCELLED
    @SerializedName("qr_payload") val qrPayload: String = "",
    @SerializedName("signature") val signature: String = "",
    @SerializedName("synced_at") val syncedAt: String = ""
)

data class ApplyPermitRequest(
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("vehicle_id") val vehicleId: Int,
    @SerializedName("permit_type") val permitType: String,
    @SerializedName("validity_days") val validityDays: Int = 1,
    @SerializedName("booking_reference") val bookingReference: String? = null
)

data class VerifyPermitRequest(
    @SerializedName("qr_payload") val qrPayload: String? = null,
    @SerializedName("permit_code") val permitCode: String? = null,
    @SerializedName("detected_plate") val detectedPlate: String,
    @SerializedName("ocr_confidence") val ocrConfidence: Double = 0.92,
    @SerializedName("gate_number") val gateNumber: String = "Gate A"
)

data class VerificationResult(
    @SerializedName("verified") val verified: Boolean = false,
    @SerializedName("permit_id") val permitId: Int = 0,
    @SerializedName("permit_code") val permitCode: String = "",
    @SerializedName("registered_plate") val registeredPlate: String = "",
    @SerializedName("detected_plate") val detectedPlate: String = "",
    @SerializedName("plate_match") val plateMatch: Boolean = false,
    @SerializedName("ocr_confidence") val ocrConfidence: Double = 0.0,
    @SerializedName("assigned_slot") val assignedSlot: String = "",
    @SerializedName("location_name") val locationName: String = "",
    @SerializedName("permit_status") val permitStatus: String = "ACTIVE",
    @SerializedName("mismatch_reason") val mismatchReason: String? = null,
    @SerializedName("fraud_alert_id") val fraudAlertId: Int? = null,
    @SerializedName("risk_category") val riskCategory: String = "LOW",
    @SerializedName("requires_manual_review") val requiresManualReview: Boolean = false,
    @SerializedName("stale_data_warning") val staleDataWarning: Boolean = false
)

data class GateActionRequest(
    @SerializedName("permit_id") val permitId: Int,
    @SerializedName("vehicle_registration") val vehicleRegistration: String,
    @SerializedName("gate_number") val gateNumber: String = "Gate A",
    @SerializedName("notes") val notes: String? = null
)

data class FraudAlert(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("alert_code") val alertCode: String = "",
    @SerializedName("permit_id") val permitId: Int? = null,
    @SerializedName("permit_code") val permitCode: String = "",
    @SerializedName("registered_plate") val registeredPlate: String = "",
    @SerializedName("detected_plate") val detectedPlate: String = "",
    @SerializedName("risk_category") val riskCategory: String = "MEDIUM",
    @SerializedName("reason") val reason: String = "",
    @SerializedName("ocr_confidence") val ocrConfidence: Double = 0.0,
    @SerializedName("created_at") val createdAt: String = "",
    @SerializedName("review_status") val reviewStatus: String = "PENDING"
)

data class ManualReviewRequest(
    @SerializedName("alert_id") val alertId: Int,
    @SerializedName("decision") val decision: String, // APPROVED, REJECTED, RESCAN
    @SerializedName("officer_notes") val officerNotes: String = ""
)

data class GateDashboardSummary(
    @SerializedName("gate_number") val gateNumber: String = "Gate A - North Entrance",
    @SerializedName("location_name") val locationName: String = "City Mall",
    @SerializedName("total_spaces") val totalSpaces: Int = 40,
    @SerializedName("occupied_spaces") val occupiedSpaces: Int = 22,
    @SerializedName("available_spaces") val availableSpaces: Int = 18,
    @SerializedName("latest_vehicle_entry") val latestVehicleEntry: String = "",
    @SerializedName("pending_alerts") val pendingAlerts: Int = 2,
    @SerializedName("shift_status") val shiftStatus: String = "ON_DUTY",
    @SerializedName("entries_today") val entriesToday: Int = 0,
    @SerializedName("exits_today") val exitsToday: Int = 0,
    @SerializedName("recent_activity") val recentActivity: List<OfficerActivityItem> = emptyList()
)
