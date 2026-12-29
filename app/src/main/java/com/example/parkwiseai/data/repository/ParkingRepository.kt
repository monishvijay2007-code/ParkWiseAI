package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.data.model.ParkingSlot
import com.example.parkwiseai.data.remote.ApiService

class ParkingRepository(
    private val api: ApiService,
    private val database: AppDatabase
) {
    suspend fun getLocations(
        query: String? = null,
        vehicleType: String? = null,
        availableOnly: Boolean? = null
    ): Result<List<ParkingLocation>> {
        return try {
            val response = api.getParkingLocations(query, vehicleType, availableOnly)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val list = body.data ?: emptyList()
                if (query.isNullOrBlank() && vehicleType == null && availableOnly != true) {
                    database.cacheLocations(list)
                }
                Result.success(list)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load parking locations"))
            }
        } catch (e: Exception) {
            val cached = database.getCachedLocations()
            if (cached.isNotEmpty()) Result.success(cached)
            else Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun getLocationById(locationId: Int): Result<ParkingLocation> {
        return try {
            val response = api.getParkingLocationById(locationId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Location not found"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun getSlots(locationId: Int, floor: String? = null): Result<List<ParkingSlot>> {
        return try {
            val response = api.getParkingSlots(locationId, floor)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.failure(Exception(body?.message ?: "Unable to fetch parking slots"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }
}
