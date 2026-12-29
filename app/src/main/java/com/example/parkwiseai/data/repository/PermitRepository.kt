package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.remote.ApiService
import com.google.gson.Gson

class PermitRepository(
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

    suspend fun getPermits(): Result<Pair<List<Permit>, Boolean>> {
        return try {
            val response = api.getPermits()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val list = body.data ?: emptyList()
                database.cachePermits(list)
                Result.success(Pair(list, false))
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load permits"))
            }
        } catch (e: Exception) {
            val (cached, _) = database.getCachedPermits()
            if (cached.isNotEmpty()) Result.success(Pair(cached, true))
            else Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun applyPermit(request: ApplyPermitRequest): Result<Permit> {
        return try {
            val response = api.applyPermit(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Permit application failed")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun renewPermit(permitId: Int): Result<Permit> {
        return try {
            val response = api.renewPermit(permitId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Permit renewal failed")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun getGateDashboard(): Result<GateDashboardSummary> {
        return try {
            val response = api.getGateDashboard()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(body?.message ?: "Unable to fetch gate dashboard"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun securityVerify(request: VerifyPermitRequest): Result<VerificationResult> {
        return try {
            val response = api.securityVerify(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Verification failed")))
            }
        } catch (e: Exception) {
            // Limited offline verification against cached signed permits with stale-data warning
            val (cachedPermits, updatedAt) = database.getCachedPermits()
            val matched = cachedPermits.firstOrNull {
                it.permitCode.equals(request.permitCode, ignoreCase = true) ||
                    it.qrPayload == request.qrPayload
            }
            if (matched != null) {
                val normalizedRegistered = matched.vehicleRegistration.uppercase().replace(" ", "")
                val normalizedDetected = request.detectedPlate.uppercase().replace(" ", "")
                val isMatch = normalizedRegistered == normalizedDetected
                val isStale = (System.currentTimeMillis() - updatedAt) > 10 * 60 * 1000L
                Result.success(
                    VerificationResult(
                        verified = isMatch && matched.status == "ACTIVE",
                        permitId = matched.id,
                        permitCode = matched.permitCode,
                        registeredPlate = matched.vehicleRegistration,
                        detectedPlate = request.detectedPlate,
                        plateMatch = isMatch,
                        ocrConfidence = request.ocrConfidence,
                        assignedSlot = matched.slotCode,
                        locationName = matched.locationName,
                        permitStatus = matched.status,
                        mismatchReason = if (!isMatch) "Plate mismatch (offline check)" else null,
                        requiresManualReview = !isMatch,
                        staleDataWarning = true || isStale
                    )
                )
            } else {
                Result.failure(Exception("Offline & permit not in local cache: ${e.localizedMessage}"))
            }
        }
    }

    suspend fun recordEntry(request: GateActionRequest): Result<String> {
        return try {
            val response = api.recordEntry(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.message.ifBlank { "Vehicle entry recorded" })
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to record entry")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun recordExit(request: GateActionRequest): Result<String> {
        return try {
            val response = api.recordExit(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.message.ifBlank { "Vehicle exit recorded and slot released" })
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to record exit")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun getSecurityAlerts(): Result<List<FraudAlert>> {
        return try {
            val response = api.getSecurityAlerts()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.data ?: emptyList())
            } else {
                Result.failure(Exception(body?.message ?: "Failed to load alerts"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }

    suspend fun submitManualReview(request: ManualReviewRequest): Result<FraudAlert> {
        return try {
            val response = api.submitManualReview(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to submit review")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach server: ${e.localizedMessage}"))
        }
    }
}
