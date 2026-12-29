package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class ParkingSlot(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("location_id") val locationId: Int = 0,
    @SerializedName("floor_name") val floorName: String = "Level 1",
    @SerializedName("slot_code") val slotCode: String = "",
    @SerializedName("slot_type") val slotType: String = "CAR", // CAR, TWO_WHEELER, EV, PRIORITY
    @SerializedName("physical_status") val physicalStatus: String = "AVAILABLE", // AVAILABLE, OCCUPIED
    @SerializedName("reservation_status") val reservationStatus: String = "OPEN", // OPEN, RESERVED
    @SerializedName("hourly_rate") val hourlyRate: Double = 40.0,
    @SerializedName("walking_distance_m") val walkingDistanceMeters: Int = 35,
    @SerializedName("is_priority") val isPriority: Boolean = false
) {
    val displayStatus: String
        get() = when {
            physicalStatus.equals("OCCUPIED", ignoreCase = true) -> "OCCUPIED"
            reservationStatus.equals("RESERVED", ignoreCase = true) -> "RESERVED"
            isPriority || slotType.equals("PRIORITY", ignoreCase = true) -> "PRIORITY"
            else -> "AVAILABLE"
        }

    val isSelectable: Boolean
        get() = !physicalStatus.equals("OCCUPIED", ignoreCase = true) &&
            !reservationStatus.equals("RESERVED", ignoreCase = true)
}
