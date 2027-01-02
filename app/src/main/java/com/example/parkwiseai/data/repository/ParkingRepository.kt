package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.maps.GeoMath
import com.example.parkwiseai.data.model.LiveAvailabilitySnapshot
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.data.model.ParkingReview
import com.example.parkwiseai.data.model.ParkingSlot
import com.example.parkwiseai.data.model.SubmitReviewRequest
import com.example.parkwiseai.data.remote.ApiService
import com.example.parkwiseai.utils.ErrorContext
import com.example.parkwiseai.utils.ErrorMessageFormatter

class ParkingRepository(
    private val api: ApiService,
    private val database: AppDatabase
) {
    suspend fun getLocations(
        query: String? = null,
        vehicleType: String? = null,
        availableOnly: Boolean? = null
    ): Result<Pair<List<ParkingLocation>, Boolean>> {
        if (DemoParkingDataSource.isEnabled) {
            var list = DemoParkingDataSource.getLocations(query)
            if (vehicleType == "Two-Wheeler") list = list.filter { it.supportsTwoWheeler }
            if (vehicleType == "EV") list = list.filter { it.supportsEv }
            if (availableOnly == true) list = list.filter { it.availableSpaces > 0 }
            return Result.success(Pair(list, false))
        }
        return try {
            val response = api.getParkingLocations(query, vehicleType, availableOnly)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val list = body.data ?: emptyList()
                if (query.isNullOrBlank() && vehicleType == null && availableOnly != true) {
                    database.cacheLocations(list)
                }
                Result.success(Pair(list, false))
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load parking locations"))
            }
        } catch (e: Exception) {
            val cached = database.getCachedLocations()
            if (cached.isNotEmpty()) Result.success(Pair(cached, true))
            else Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.NEARBY_PARKING)))
        }
    }

    suspend fun getLocationById(locationId: Int): Result<ParkingLocation> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.getLocationById(locationId))
        }
        return try {
            val response = api.getParkingLocationById(locationId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Location not found"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.NEARBY_PARKING)))
        }
    }

    suspend fun getSlots(locationId: Int, floor: String? = null): Result<List<ParkingSlot>> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.getSlots(locationId, floor ?: "B1"))
        }
        return try {
            val response = api.getParkingSlots(locationId, floor)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.failure(Exception(body?.message ?: "Unable to fetch parking slots"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.NEARBY_PARKING)))
        }
    }

    suspend fun getReviews(locationId: Int? = null): Result<List<ParkingReview>> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.getReviews(locationId))
        }
        return try {
            val response = api.getReviews(locationId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.success(emptyList())
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun submitReview(request: SubmitReviewRequest): Result<ParkingReview> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.submitReview(request))
        }
        return try {
            val response = api.submitReview(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.error ?: body?.message ?: "Failed to submit review"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.NEARBY_PARKING)))
        }
    }

    suspend fun syncFavorite(locationId: Int, isFavorite: Boolean) {
        if (DemoParkingDataSource.isEnabled) return
        try {
            if (isFavorite) api.addFavorite(locationId) else api.removeFavorite(locationId)
        } catch (_: Exception) {
        }
    }

    suspend fun getNearbyLocations(
        lat: Double,
        lng: Double,
        radiusKm: Double = 15.0,
        sort: String = "NEAREST",
        vehicleType: String = "Car",
        evOnly: Boolean = false
    ): Result<Pair<List<ParkingLocation>, Boolean>> {
        if (DemoParkingDataSource.isEnabled) {
            val raw = DemoParkingDataSource.getLocations()
            val ranked = GeoMath.rankLocationsWithAI(raw, lat, lng, vehicleType)
            val filtered = ranked.filter { loc ->
                loc.distanceKm <= radiusKm && (!evOnly || loc.supportsEv)
            }
            return Result.success(Pair(sortLocations(filtered, sort), false))
        }
        return try {
            val response = api.getNearbyParking(
                lat = lat,
                lng = lng,
                radiusKm = radiusKm,
                sort = sort,
                vehicleType = if (vehicleType == "All") null else vehicleType,
                evOnly = if (evOnly) true else null
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val list = body.data ?: emptyList()
                if (list.isNotEmpty()) database.cacheLocations(list)
                Result.success(Pair(list, false))
            } else {
                // Fallback to general locations + local Haversine scoring
                val fallback = getLocations()
                fallback.map { (locs, off) ->
                    val ranked = GeoMath.rankLocationsWithAI(locs, lat, lng, vehicleType)
                        .filter { it.distanceKm <= radiusKm && (!evOnly || it.supportsEv) }
                    Pair(sortLocations(ranked, sort), off)
                }
            }
        } catch (e: Exception) {
            val cached = database.getCachedLocations()
            if (cached.isNotEmpty()) {
                val ranked = GeoMath.rankLocationsWithAI(cached, lat, lng, vehicleType)
                    .filter { it.distanceKm <= radiusKm && (!evOnly || it.supportsEv) }
                Result.success(Pair(sortLocations(ranked, sort), true))
            } else {
                Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
            }
        }
    }

    suspend fun revalidateAvailability(locationId: Int): Result<LiveAvailabilitySnapshot> {
        if (DemoParkingDataSource.isEnabled) {
            val loc = DemoParkingDataSource.getLocationById(locationId)
            return Result.success(
                LiveAvailabilitySnapshot(
                    parkingId = loc.id,
                    parkingName = loc.name,
                    totalSlots = loc.totalCapacity,
                    availableSlots = loc.availableSpaces,
                    occupiedSlots = loc.occupiedSlots,
                    reservedSlots = loc.reservedSlots,
                    occupancyPct = loc.occupancyPct.toDouble(),
                    status = loc.status,
                    lastUpdated = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"))
                )
            )
        }
        return try {
            val resp = api.getParkingLiveAvailability(locationId)
            val body = resp.body()
            if (resp.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.error ?: "Could not verify live availability"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.NEARBY_PARKING)))
        }
    }

    private fun sortLocations(list: List<ParkingLocation>, sort: String): List<ParkingLocation> = when (sort.uppercase()) {
        "LOWEST_PRICE" -> list.sortedBy { it.hourlyRate }
        "HIGHEST_AVAILABILITY" -> list.sortedByDescending { it.availableSpaces }
        "HIGHEST_RATING" -> list.sortedByDescending { it.rating }
        "EV_CHARGING" -> list.sortedWith(compareBy<ParkingLocation> { !it.supportsEv }.thenBy { it.distanceKm })
        "AI_RECOMMENDED" -> list.sortedWith(compareBy<ParkingLocation> { !it.isAiRecommended }.thenBy { it.distanceKm })
        else -> list.sortedBy { it.distanceKm }
    }
}
