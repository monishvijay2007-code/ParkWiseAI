package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class ParkingLocation(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("organization_id") val organizationId: Int = 1,
    @SerializedName("organization_name") val organizationName: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("address") val address: String = "",
    @SerializedName("city") val city: String = "Chennai",
    @SerializedName("operating_hours") val operatingHours: String = "06:00 AM - 11:30 PM",
    @SerializedName("opening_time") val openingTime: String = "06:00",
    @SerializedName("closing_time") val closingTime: String = "23:30",
    @SerializedName("hourly_rate") val hourlyRate: Double = 40.0,
    @SerializedName("two_wheeler_rate") val twoWheelerRate: Double = 15.0,
    @SerializedName("total_capacity") val totalCapacity: Int = 40,
    @SerializedName("available_spaces") val availableSpaces: Int = 18,
    @SerializedName("occupied_slots") val occupiedSlots: Int = 16,
    @SerializedName("reserved_slots") val reservedSlots: Int = 6,
    @SerializedName("distance_km") val distanceKm: Double = 1.2,
    @SerializedName("straight_line_distance_km") val straightLineDistanceKm: Double? = null,
    @SerializedName("nearest_entrance") val nearestEntrance: String = "Gate A - Main Lobby",
    @SerializedName("best_slot_code") val bestSlotCode: String = "B1-02",
    @SerializedName("vehicle_type") val vehicleType: String = "Car,Two-Wheeler,EV",
    @SerializedName("supports_two_wheeler") val supportsTwoWheeler: Boolean = true,
    @SerializedName("supports_ev") val supportsEv: Boolean = true,
    @SerializedName("floors") val floors: List<String> = listOf("B2", "B1", "G", "L1", "L2"),
    @SerializedName("latitude") val latitude: Double = 13.0827,
    @SerializedName("longitude") val longitude: Double = 80.2707,
    @SerializedName("entrance_latitude") val entranceLatitude: Double? = null,
    @SerializedName("entrance_longitude") val entranceLongitude: Double? = null,
    @SerializedName("rating") val rating: Double = 4.6,
    @SerializedName("review_count") val reviewCount: Int = 42,
    @SerializedName("is_covered") val isCovered: Boolean = true,
    @SerializedName("is_24_hours") val is24Hours: Boolean = false,
    @SerializedName("has_accessible") val hasAccessible: Boolean = true,
    @SerializedName("has_security") val hasSecurity: Boolean = true,
    @SerializedName("image_url") val imageUrl: String = "",
    @SerializedName("status") val status: String = "OPEN",
    @SerializedName("last_updated") val lastUpdated: String = "",
    @SerializedName("is_ai_recommended") val isAiRecommended: Boolean = false,
    @SerializedName("ai_reason") val aiReason: String = "",
    @SerializedName("facilities") val facilities: List<String> = listOf("CCTV 24/7", "EV Charging", "Covered", "Wheelchair Access", "ANPR Gate"),
    @SerializedName("is_simulated") val isSimulated: Boolean = false
) {
    val effectiveEntranceLat: Double
        get() = entranceLatitude ?: latitude

    val effectiveEntranceLng: Double
        get() = entranceLongitude ?: longitude

    val occupancyPct: Int
        get() = if (totalCapacity <= 0) 0 else (((totalCapacity - availableSpaces).coerceAtLeast(0) * 100) / totalCapacity).coerceIn(0, 100)

    val effectiveStraightLineKm: Double
        get() = straightLineDistanceKm ?: distanceKm
}
