package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.model.ApiResponse
import com.example.parkwiseai.data.model.Vehicle
import com.example.parkwiseai.data.model.VehicleRequest
import com.example.parkwiseai.data.remote.ApiService
import com.google.gson.Gson

class VehicleRepository(
    private val api: ApiService,
    private val database: AppDatabase
) {
    private val gson = Gson()

    private fun extractError(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        return try {
            val parsed = gson.fromJson(raw, ApiResponse::class.java)
            parsed.error ?: parsed.message.ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }

    suspend fun getVehicles(): Result<List<Vehicle>> {
        return try {
            val response = api.getVehicles()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val list = body.data ?: emptyList()
                database.cacheVehicles(list)
                Result.success(list)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Unable to fetch vehicles")))
            }
        } catch (e: Exception) {
            val cached = database.getCachedVehicles()
            if (cached.isNotEmpty()) Result.success(cached)
            else Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun addVehicle(request: VehicleRequest): Result<Vehicle> {
        return try {
            val response = api.addVehicle(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Failed to add vehicle")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun updateVehicle(id: Int, request: VehicleRequest): Result<Vehicle> {
        return try {
            val response = api.updateVehicle(id, request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to update vehicle")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun deleteVehicle(id: Int): Result<Unit> {
        return try {
            val response = api.deleteVehicle(id)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to delete vehicle")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }
}
