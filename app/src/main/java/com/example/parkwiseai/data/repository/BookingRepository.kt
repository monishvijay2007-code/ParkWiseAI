package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.remote.ApiService
import com.example.parkwiseai.utils.ErrorContext
import com.example.parkwiseai.utils.ErrorMessageFormatter
import com.google.gson.Gson
import java.io.IOException
import java.util.UUID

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
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.createBooking(request))
        }
        return try {
            val response = api.createBooking(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Booking failed")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun getBookings(status: String? = null): Result<List<Booking>> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.getBookings(status))
        }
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
            else Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun cancelBooking(bookingId: Int, reason: String = "Change of plans"): Result<Booking> {
        // Keep demo cancellation strictly separated from live backend reservations
        if (DemoParkingDataSource.isEnabled) {
            return runCatching { DemoParkingDataSource.cancelBooking(bookingId, reason) }
        }
        return try {
            val response = api.cancelBooking(bookingId, CancelBookingRequest(reason = reason, confirmed = true))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Failed to cancel booking")))
            }
        } catch (e: IOException) {
            // Reconcile booking status with server after timeout/connection drop before reporting failure
            try {
                val statusCheck = api.getBookingById(bookingId)
                val latest = statusCheck.body()?.data
                if (statusCheck.isSuccessful && latest != null && latest.status.equals("CANCELLED", ignoreCase = true)) {
                    return Result.success(latest)
                }
            } catch (_: Exception) {
                // Status check also failed; surface original connectivity error
            }
            Result.failure(Exception("Network error while cancelling booking. Please check your connection and try again."))
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun extendBooking(bookingId: Int, additionalMinutes: Int, paymentMethod: String): Result<Booking> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.extendBooking(bookingId, additionalMinutes))
        }
        return try {
            val response = api.extendBooking(bookingId, ExtendBookingRequest(additionalMinutes, paymentMethod))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Unable to extend parking session")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun joinQueue(locationId: Int, vehicleId: Int): Result<QueueStatus> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.joinQueue(locationId, vehicleId))
        }
        return try {
            val response = api.joinQueue(JoinQueueRequest(locationId, vehicleId))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Unable to join queue")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun getQueueStatus(): Result<QueueStatus> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.getQueueStatus())
        }
        return try {
            val response = api.getQueueStatus()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Unable to fetch queue status"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun leaveQueue(): Result<Unit> {
        if (DemoParkingDataSource.isEnabled) {
            DemoParkingDataSource.leaveQueue()
            return Result.success(Unit)
        }
        return try {
            val response = api.leaveQueue()
            if (response.isSuccessful && response.body()?.success == true) Result.success(Unit)
            else Result.failure(Exception("Failed to leave queue"))
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun acceptQueueOffer(offerId: Int): Result<Booking> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.acceptOffer())
        }
        return try {
            val response = api.acceptQueueOffer(AcceptOfferRequest(offerId))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Offer expired or unavailable")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun getNotifications(): Result<List<AppNotification>> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.getNotifications())
        }
        return try {
            val response = api.getNotifications()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load notifications"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun markNotificationRead(id: Int): Result<AppNotification> {
        if (DemoParkingDataSource.isEnabled) {
            DemoParkingDataSource.markNotificationRead(id)
            return Result.success(AppNotification(id = id, isRead = true))
        }
        return try {
            val response = api.markNotificationRead(id)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception("Failed to update notification"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun markAllNotificationsRead(): Result<Unit> {
        if (DemoParkingDataSource.isEnabled) {
            DemoParkingDataSource.markAllNotificationsRead()
            return Result.success(Unit)
        }
        return try {
            api.markAllNotificationsRead()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }

    suspend fun reportIssue(request: IssueReportRequest): Result<IssueReportResponse> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(
                IssueReportResponse(
                    id = 1,
                    ticketCode = "ISS-DEMO-${UUID.randomUUID().toString().take(5).uppercase()}",
                    status = "OPEN"
                )
            )
        }
        return try {
            val response = api.reportIssue(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to submit report")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.BOOKING)))
        }
    }
}
