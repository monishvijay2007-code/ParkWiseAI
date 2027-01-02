package com.example.parkwiseai.data.model

import com.google.gson.annotations.SerializedName

data class HourlyDemandPoint(
    @SerializedName("hour") val hour: Int = 9,
    @SerializedName("label") val label: String = "09:00",
    @SerializedName("predicted_occupancy_pct") val predictedOccupancyPct: Int = 60,
    @SerializedName("expected_available_spaces") val expectedAvailableSpaces: Int = 16
)

data class DemandForecastResponse(
    @SerializedName("location_id") val locationId: Int = 1,
    @SerializedName("location_name") val locationName: String = "City Mall",
    @SerializedName("date") val date: String = "",
    @SerializedName("expected_available_spaces") val expectedAvailableSpaces: Int = 18,
    @SerializedName("peak_hours") val peakHours: String = "05:00 PM - 08:00 PM",
    @SerializedName("recommended_arrival") val recommendedArrival: String = "10:30 AM",
    @SerializedName("model_label") val modelLabel: String = "Estimated using Random Forest Regression",
    @SerializedName("hourly_forecast") val hourlyForecast: List<HourlyDemandPoint> = emptyList()
)

data class DemandForecastRequest(
    @SerializedName("location_id") val locationId: Int,
    @SerializedName("date") val date: String,
    @SerializedName("hour") val hour: Int = 10
)

data class RecommendedSlot(
    @SerializedName("slot_id") val slotId: Int = 0,
    @SerializedName("slot_code") val slotCode: String = "",
    @SerializedName("location_id") val locationId: Int = 0,
    @SerializedName("location_name") val locationName: String = "",
    @SerializedName("floor_name") val floorName: String = "Level 1",
    @SerializedName("walking_distance_m") val walkingDistanceMeters: Int = 35,
    @SerializedName("hourly_rate") val hourlyRate: Double = 40.0,
    @SerializedName("available_spaces") val availableSpaces: Int = 12,
    @SerializedName("score") val score: Double = 0.91,
    @SerializedName("reason") val reason: String = ""
)

data class RecommendRequest(
    @SerializedName("vehicle_type") val vehicleType: String = "Car",
    @SerializedName("priority") val priority: String = "BALANCED", // BALANCED, LOWER_PRICE, SHORTER_WALK
    @SerializedName("location_id") val locationId: Int? = null
)

data class AssistantPlaceCard(
    val id: String,
    val title: String,
    val category: String, // PARKING | EV | PETROL | DIESEL | CNG | SERVICE
    val distanceKm: Double,
    val infoLine: String,
    val latitude: Double,
    val longitude: Double,
    val parkingId: Int? = null,
    val station: MapStation? = null
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: String = "",
    val intent: String? = null,
    val placeCards: List<AssistantPlaceCard> = emptyList()
)

data class ChatbotRequest(
    @SerializedName("message") val message: String
)

data class ChatbotResponse(
    @SerializedName("reply") val reply: String = "",
    @SerializedName("intent") val intent: String = "",
    @SerializedName("confidence") val confidence: Double = 0.0,
    @SerializedName("suggestions") val suggestions: List<String> = emptyList()
)

data class PlateRecognitionRequest(
    @SerializedName("image_base64") val imageBase64: String? = null,
    @SerializedName("manual_plate") val manualPlate: String? = null
)

data class PlateRecognitionResponse(
    @SerializedName("plate_number") val plateNumber: String = "",
    @SerializedName("confidence") val confidence: Double = 0.0,
    @SerializedName("method") val method: String = "OCR",
    @SerializedName("matched_permit") val matchedPermit: String? = null
)
