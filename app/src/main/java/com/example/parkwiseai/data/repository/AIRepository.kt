package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.remote.ApiService

class AIRepository(private val api: ApiService) {

    suspend fun predictDemand(locationId: Int, date: String, hour: Int): Result<DemandForecastResponse> {
        return try {
            val response = api.predictDemand(DemandForecastRequest(locationId, date, hour))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Prediction failed"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach AI server: ${e.localizedMessage}"))
        }
    }

    suspend fun recommendParking(
        vehicleType: String,
        priority: String,
        locationId: Int? = null
    ): Result<List<RecommendedSlot>> {
        return try {
            val response = api.recommendParking(RecommendRequest(vehicleType, priority, locationId))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.failure(Exception(body?.message ?: "Recommendations unavailable"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach AI server: ${e.localizedMessage}"))
        }
    }

    suspend fun askChatbot(message: String): Result<ChatbotResponse> {
        return try {
            val response = api.askChatbot(ChatbotRequest(message))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Assistant unavailable"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach AI assistant: ${e.localizedMessage}"))
        }
    }

    suspend fun recognizePlate(imageBase64: String? = null, manualPlate: String? = null): Result<PlateRecognitionResponse> {
        return try {
            val response = api.recognizePlate(PlateRecognitionRequest(imageBase64, manualPlate))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Plate recognition failed"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach ANPR service: ${e.localizedMessage}"))
        }
    }
}
