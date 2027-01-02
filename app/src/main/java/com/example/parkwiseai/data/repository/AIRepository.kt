package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.remote.ApiService
import com.example.parkwiseai.utils.ErrorContext
import com.example.parkwiseai.utils.ErrorMessageFormatter

class AIRepository(private val api: ApiService) {

    suspend fun predictDemand(locationId: Int, date: String, hour: Int): Result<DemandForecastResponse> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.predictDemand(locationId, date))
        }
        return try {
            val response = api.predictDemand(DemandForecastRequest(locationId, date, hour))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Prediction failed"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.AI_ASSISTANT)))
        }
    }

    suspend fun recommendParking(
        vehicleType: String,
        priority: String,
        locationId: Int? = null
    ): Result<List<RecommendedSlot>> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.recommendParking(vehicleType, priority))
        }
        return try {
            val response = api.recommendParking(RecommendRequest(vehicleType, priority, locationId))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.failure(Exception(body?.message ?: "Recommendations unavailable"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.AI_ASSISTANT)))
        }
    }

    suspend fun askChatbot(message: String): Result<ChatbotResponse> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(ruleBasedFallbackReply(message, isDemo = true))
        }
        return try {
            val response = api.askChatbot(ChatbotRequest(message))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.success(ruleBasedFallbackReply(message, isDemo = false))
            }
        } catch (_: Exception) {
            // Transparent rule-based assistant clearly labelled as non-generative local fallback
            Result.success(ruleBasedFallbackReply(message, isDemo = false))
        }
    }

    private fun ruleBasedFallbackReply(message: String, isDemo: Boolean): ChatbotResponse {
        val lower = message.lowercase()
        val sourceTag = if (isDemo) "[Rule-Based Demo Assistant]" else "[Offline Rule-Based Assistant — Backend AI Unavailable]"
        val (intent, body) = when {
            listOf("price", "charge", "cheap", "rate", "cost").any { it in lower } ->
                "parking_charges" to "Standard Chennai parking rates range from ₹20/hr (Saveetha University) and ₹25/hr (Velachery) up to ₹50/hr (Phoenix Marketcity). Two-wheeler bays start at ₹10/hr."
            listOf("permit", "qr", "pass", "gate").any { it in lower } ->
                "permit_status" to "Open the center QR Pass button in the bottom navigation to view your digital permit wallet, boost screen brightness at the gate, or apply for a Daily/Monthly pass."
            listOf("where", "slot", "car", "vehicle", "find my").any { it in lower } ->
                "my_parking_space" to "Check your Active Parking Session or tap 'Find My Vehicle' to view your saved floor, bay number, gate entrance, and walking instructions."
            listOf("extend", "expire", "time", "more").any { it in lower } ->
                "session_expiry" to "From your Active Parking Session card, tap 'Extend Parking' to add +30m, +1h, +2h, or +3h with instant updated expiry."
            listOf("queue", "wait", "full").any { it in lower } ->
                "queue_position" to "When a site is at capacity, tap 'Join Smart Waiting List' to receive a 5-minute priority reservation offer as soon as a vehicle exits."
            listOf("direction", "navigate", "route", "map").any { it in lower } ->
                "directions" to "Open Live Parking Map or Parking Details and tap 'Directions' to launch in-app routing or your external navigation app."
            else ->
                "available_slots" to "I can assist with nearby parking availability, hourly INR rates, QR permits, extending active sessions, finding your vehicle, and directions. Choose a quick action below!"
        }
        return ChatbotResponse(
            reply = "$sourceTag\n$body",
            intent = intent,
            confidence = 0.0,
            suggestions = listOf(
                "Compare cheapest parking nearby",
                "Open my QR Entry Pass",
                "How do I extend my parking?",
                "Where is my parked vehicle?"
            )
        )
    }

    suspend fun recognizePlate(imageBase64: String? = null, manualPlate: String? = null): Result<PlateRecognitionResponse> {
        if (DemoParkingDataSource.isEnabled) {
            val clean = (manualPlate ?: "TN01AB1234").uppercase().replace(" ", "")
            return Result.success(
                PlateRecognitionResponse(
                    plateNumber = clean,
                    confidence = 0.96,
                    method = "ML Kit / Demo OCR",
                    matchedPermit = "PERM-DEMO-2026-01"
                )
            )
        }
        return try {
            val response = api.recognizePlate(PlateRecognitionRequest(imageBase64, manualPlate))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Plate recognition failed"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.AI_ASSISTANT)))
        }
    }
}
