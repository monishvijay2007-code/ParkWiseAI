package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class GeoPoint(
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double
)

data class UserLocationState(
    val latitude: Double = DEFAULT_CHENNAI_LAT,
    val longitude: Double = DEFAULT_CHENNAI_LNG,
    val accuracyMeters: Float = 0f,
    val address: String = "Chennai, Tamil Nadu",
    val isGpsLive: Boolean = false,
    val isGpsEnabled: Boolean = true,
    val permissionGranted: Boolean = false,
    val isApproximate: Boolean = false,
    val lastUpdatedLabel: String = ""
) {
    companion object {
        const val DEFAULT_CHENNAI_LAT = 13.0827
        const val DEFAULT_CHENNAI_LNG = 80.2707
        const val DEFAULT_ZOOM = 13.0
    }
}

data class GeocodingResult(
    @SerializedName("display_name") val displayName: String = "",
    @SerializedName("short_name") val shortName: String = "",
    @SerializedName("latitude") val latitude: Double = 13.0827,
    @SerializedName("longitude") val longitude: Double = 80.2707,
    @SerializedName("category") val category: String = "place",
    @SerializedName("source") val source: String = "Nominatim / OpenStreetMap"
)

data class RoutePreview(
    @SerializedName("coordinates") val coordinates: List<GeoPoint> = emptyList(),
    @SerializedName("distance_km") val distanceKm: Double = 0.0,
    @SerializedName("duration_minutes") val durationMinutes: Int = 0,
    @SerializedName("profile") val profile: String = "driving",
    @SerializedName("is_available") val isAvailable: Boolean = false,
    @SerializedName("unavailable_reason") val unavailableReason: String? = null,
    @SerializedName("provider_label") val providerLabel: String = "OSRM / OpenStreetMap",
    val etaLabel: String = ""
)

data class LiveAvailabilitySnapshot(
    @SerializedName("parking_id") val parkingId: Int = 0,
    @SerializedName("parking_name") val parkingName: String = "",
    @SerializedName("total_slots") val totalSlots: Int = 0,
    @SerializedName("available_slots") val availableSlots: Int = 0,
    @SerializedName("occupied_slots") val occupiedSlots: Int = 0,
    @SerializedName("reserved_slots") val reservedSlots: Int = 0,
    @SerializedName("occupancy_pct") val occupancyPct: Double = 0.0,
    @SerializedName("status") val status: String = "OPEN",
    @SerializedName("last_updated") val lastUpdated: String = ""
)

enum class MapStyleOption(val label: String, val styleUrl: String) {
    DARK("Dark", "https://tiles.openfreemap.org/styles/dark"),
    LIGHT("Light", "https://tiles.openfreemap.org/styles/positron"),
    MINIMAL("Minimal", "https://tiles.openfreemap.org/styles/dark"),
    LIBERTY("Liberty", "https://tiles.openfreemap.org/styles/liberty");

    companion object {
        val selectableEntries: List<MapStyleOption> = listOf(DARK, LIGHT, MINIMAL)
        fun fromKey(key: String?): MapStyleOption = when (key?.uppercase()) {
            "LIGHT", "BRIGHT", "POSITRON" -> LIGHT
            "MINIMAL" -> MINIMAL
            "LIBERTY" -> LIBERTY
            else -> DARK
        }
    }
}

enum class MapLoadStatus {
    LOADING,
    READY,
    ERROR
}

enum class MapSortOption(val key: String, val label: String) {
    NEAREST("NEAREST", "Nearest"),
    LOWEST_PRICE("LOWEST_PRICE", "Lowest Price"),
    HIGHEST_AVAILABILITY("HIGHEST_AVAILABILITY", "Most Open"),
    HIGHEST_RATING("HIGHEST_RATING", "Top Rated"),
    AI_RECOMMENDED("AI_RECOMMENDED", "AI Pick"),
    EV_CHARGING("EV_CHARGING", "EV Ready")
}

enum class HeatmapDataMode(val label: String) {
    CURRENT("Live Occupancy"),
    PREDICTED("Predicted Demand")
}
