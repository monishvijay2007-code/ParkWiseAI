package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.remote.ApiService
import com.google.gson.Gson

class BookingRepository(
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

    suspend fun createBooking(request: CreateBookingRequest): Result<Booking> {
        return try {
            val response = api.createBooking(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Booking failed")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun getBookings(status: String? = null): Result<List<Booking>> {
        return try {
            val response = api.getBookings(status)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val list = body.data ?: emptyList()
                if (status == null) database.cacheBookings(list)
                Result.success(list)
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load bookings"))
            }
        } catch (e: Exception) {
            val cached = database.getCachedBookings()
            if (cached.isNotEmpty()) Result.success(cached)
            else Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun cancelBooking(bookingId: Int): Result<Booking> {
        return try {
            val response = api.cancelBooking(bookingId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to cancel booking")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun joinQueue(locationId: Int, vehicleId: Int): Result<QueueStatus> {
        return try {
            val response = api.joinQueue(JoinQueueRequest(locationId, vehicleId))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Unable to join queue")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun getQueueStatus(): Result<QueueStatus> {
        return try {
            val response = api.getQueueStatus()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Unable to fetch queue status"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun leaveQueue(): Result<Unit> {
        return try {
            val response = api.leaveQueue()
            if (response.isSuccessful && response.body()?.success == true) Result.success(Unit)
            else Result.failure(Exception("Failed to leave queue"))
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun acceptQueueOffer(offerId: Int): Result<Booking> {
        return try {
            val response = api.acceptQueueOffer(AcceptOfferRequest(offerId))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Offer expired or unavailable")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun getNotifications(): Result<List<AppNotification>> {
        return try {
            val response = api.getNotifications()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load notifications"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun markNotificationRead(id: Int): Result<AppNotification> {
        return try {
            val response = api.markNotificationRead(id)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception("Failed to update notification"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun reportIssue(request: IssueReportRequest): Result<IssueReportResponse> {
        return try {
            val response = api.reportIssue(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to submit report")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }
}
