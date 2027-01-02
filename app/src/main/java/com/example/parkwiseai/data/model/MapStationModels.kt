package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

/**
 * Map categories for ParkWise AI 3.0 Smart Map filter bar & search categories.
 */
enum class MapPlaceCategory(val id: String, val label: String) {
    PARKING("parking", "Parking"),
    EV_CHARGING("ev_charging", "EV Charging"),
    PETROL("petrol", "Petrol"),
    DIESEL("diesel", "Diesel"),
    CNG("cng", "CNG"),
    SERVICE("service", "Service"),
    ALL("all", "All"),
    SAVED("saved", "Saved");

    val isFuelGroup: Boolean
        get() = this == PETROL || this == DIESEL || this == CNG

    companion object {
        fun fromId(id: String?): MapPlaceCategory =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PARKING
    }
}

/**
 * Vehicle fuel categories for Module 17 Smart Vehicle-Based Recommendations.
 */
enum class VehicleFuelType(val key: String, val label: String) {
    PETROL("PETROL", "Petrol"),
    DIESEL("DIESEL", "Diesel"),
    ELECTRIC("ELECTRIC", "Electric"),
    CNG("CNG", "CNG"),
    HYBRID("HYBRID", "Hybrid");

    companion object {
        fun fromKey(key: String?): VehicleFuelType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) || it.label.equals(key, ignoreCase = true) }
                ?: PETROL
    }
}

enum class EvConnectorPreference(val key: String, val label: String) {
    ANY("ANY", "Any Connector"),
    TYPE2("TYPE2", "Type 2 (AC)"),
    CCS2("CCS2", "CCS2 (DC Fast)"),
    CHADEMO("CHADEMO", "CHAdeMO");

    companion object {
        fun fromKey(key: String?): EvConnectorPreference =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ANY
    }
}

/**
 * Externally sourced geographic station (EV charging, Fuel station, or Vehicle Service centre)
 * returned from OpenStreetMap Overpass via the ParkWise Python backend.
 * Kept strictly separate from bookable ParkWise parking hubs ([ParkingLocation]).
 * Missing OSM tags remain null/empty and are never fabricated.
 */
data class MapStation(
    @SerializedName("id") val id: String = "",
    @SerializedName("osm_type") val osmType: String = "node",
    @SerializedName("osm_id") val osmId: Long = 0L,
    @SerializedName("name") val name: String = "",
    @SerializedName("category") val category: String = "ev_charging", // ev_charging | fuel | service
    @SerializedName("latitude") val latitude: Double = 0.0,
    @SerializedName("longitude") val longitude: Double = 0.0,
    @SerializedName("distance_km") val distanceKm: Double = 0.0,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("operator") val operatorName: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("opening_hours") val openingHours: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("website") val website: String? = null,
    @SerializedName("capacity") val capacity: String? = null,
    @SerializedName("fee") val fee: String? = null,
    @SerializedName("access") val access: String? = null,
    // EV charging specific (populated only when present in OSM tags)
    @SerializedName("connectors") val connectors: List<String> = emptyList(),
    @SerializedName("power_kw") val powerKw: String? = null,
    @SerializedName("charging_type") val chargingType: String? = null, // AC | DC | AC/DC | null
    // Fuel specific (populated only when explicitly tagged in OSM)
    @SerializedName("fuel_petrol") val fuelPetrol: Boolean? = null,
    @SerializedName("fuel_diesel") val fuelDiesel: Boolean? = null,
    @SerializedName("fuel_cng") val fuelCng: Boolean? = null,
    @SerializedName("fuel_octane_91") val fuelOctane91: Boolean? = null,
    @SerializedName("fuel_octane_95") val fuelOctane95: Boolean? = null,
    @SerializedName("amenities") val amenities: List<String> = emptyList(),
    @SerializedName("source") val source: String = "OpenStreetMap / Overpass",
    @SerializedName("last_updated") val lastUpdated: String = "",
    @SerializedName("is_cached") val isCached: Boolean = false
) {
    val displayTitle: String
        get() = name.ifBlank {
            brand?.ifBlank { null }
                ?: operatorName?.ifBlank { null }
                ?: when (category) {
                    "ev_charging" -> "EV Charging Station"
                    "fuel" -> "Fuel Station"
                    "service" -> "Vehicle Service Centre"
                    else -> "Mobility Station"
                }
        }

    val isCngOnlyOrPrimary: Boolean
        get() = category == "fuel" && fuelCng == true && fuelPetrol != true && fuelDiesel != true

    val supportsType2: Boolean
        get() = connectors.any { it.contains("Type 2", ignoreCase = true) && !it.contains("CCS", ignoreCase = true) }

    val supportsCcs2: Boolean
        get() = connectors.any { it.contains("CCS", ignoreCase = true) || it.contains("Combo", ignoreCase = true) }

    val supportsChademo: Boolean
        get() = connectors.any { it.contains("CHAdeMO", ignoreCase = true) }
}

data class NearbyStationsResponse(
    @SerializedName("stations") val stations: List<MapStation> = emptyList(),
    @SerializedName("count") val count: Int = 0,
    @SerializedName("source") val source: String = "OpenStreetMap / Overpass",
    @SerializedName("cached") val cached: Boolean = false,
    @SerializedName("last_updated") val lastUpdated: String = "",
    @SerializedName("notice") val notice: String? = null
)

data class EvStationFilters(
    val type2Only: Boolean = false,
    val ccs2Only: Boolean = false,
    val chademoOnly: Boolean = false,
    val acOnly: Boolean = false,
    val dcFastOnly: Boolean = false,
    val publicAccessOnly: Boolean = false,
    val maxDistanceKm: Float = 15f
)

data class SavedStationRecord(
    val station: MapStation,
    val savedAtLabel: String = ""
)
