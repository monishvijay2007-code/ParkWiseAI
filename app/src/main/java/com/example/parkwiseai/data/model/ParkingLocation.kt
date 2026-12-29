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
    @SerializedName("hourly_rate") val hourlyRate: Double = 40.0,
    @SerializedName("two_wheeler_rate") val twoWheelerRate: Double = 15.0,
    @SerializedName("total_capacity") val totalCapacity: Int = 40,
    @SerializedName("available_spaces") val availableSpaces: Int = 18,
    @SerializedName("distance_km") val distanceKm: Double = 1.2,
    @SerializedName("nearest_entrance") val nearestEntrance: String = "Gate A - Main Lobby",
    @SerializedName("best_slot_code") val bestSlotCode: String = "A02",
    @SerializedName("supports_two_wheeler") val supportsTwoWheeler: Boolean = true,
    @SerializedName("supports_ev") val supportsEv: Boolean = true,
    @SerializedName("floors") val floors: List<String> = listOf("Level 1", "Level 2")
)
