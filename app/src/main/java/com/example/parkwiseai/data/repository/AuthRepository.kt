package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.local.TokenManager
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.remote.ApiService
import com.example.parkwiseai.data.remote.RetrofitClient
import com.google.gson.Gson

class AuthRepository(
    private val api: ApiService,
    private val tokenManager: TokenManager,
    private val database: AppDatabase
) {
    private val gson = Gson()

    private fun extractError(rawError: String?, fallback: String): String {
        if (rawError.isNullOrBlank()) return fallback
        return try {
            val parsed = gson.fromJson(rawError, ApiResponse::class.java)
            parsed.error ?: parsed.message.ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun connectionError(e: Exception): Exception {
        val activeUrl = RetrofitClient.getCurrentBaseUrl()
        val detail = e.localizedMessage ?: "Network error"
        return Exception(
            "Cannot reach ParkWise server at $activeUrl ($detail). " +
                "Ensure the Flask backend is running on port 5000, or tap Server URL to configure."
        )
    }

    suspend fun checkServerHealth(): Result<String> {
        return try {
            val response = api.checkHealth()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.message.ifBlank { "Connected to ParkWise server" })
            } else {
                Result.failure(Exception("Server responded with HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun login(email: String, password: String): Result<AuthResponse> {
        return try {
            val response = api.login(LoginRequest(email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                val auth = body.data
                tokenManager.saveSession(
                    accessToken = auth.accessToken,
                    refreshToken = auth.refreshToken,
                    role = auth.user?.role ?: "DRIVER",
                    userEmail = auth.user?.email ?: email
                )
                Result.success(auth)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Login failed")))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun register(fullName: String, email: String, password: String, city: String = "Chennai"): Result<AuthResponse> {
        return try {
            val response = api.register(RegisterRequest(fullName.trim(), email.trim(), password, city = city))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                val auth = body.data
                tokenManager.saveSession(
                    accessToken = auth.accessToken,
                    refreshToken = auth.refreshToken,
                    role = auth.user?.role ?: "DRIVER",
                    userEmail = auth.user?.email ?: email
                )
                Result.success(auth)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Registration failed")))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun officerLogin(orgName: String, officerCode: String, password: String): Result<AuthResponse> {
        return try {
            val response = api.officerLogin(OfficerLoginRequest(orgName.trim(), officerCode.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                val auth = body.data
                tokenManager.saveSession(
                    accessToken = auth.accessToken,
                    refreshToken = auth.refreshToken,
                    role = "OFFICER",
                    userEmail = auth.officer?.officerCode ?: officerCode
                )
                Result.success(auth)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), body?.message ?: "Officer sign-in failed")))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun getProfile(): Result<User> {
        return try {
            val response = api.getProfile()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to load profile")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage}"))
        }
    }

    suspend fun updateProfile(fullName: String, phone: String?, city: String?, preference: String?): Result<User> {
        return try {
            val response = api.updateProfile(UpdateProfileRequest(fullName, phone, city, preference))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to update profile")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage}"))
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> {
        return try {
            val response = api.changePassword(ChangePasswordRequest(currentPassword, newPassword))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.message.ifBlank { "Password updated" })
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to change password")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage}"))
        }
    }

    suspend fun logout() {
        try {
            api.logout()
        } catch (_: Exception) {
        } finally {
            tokenManager.clearSession()
            database.clearAll()
        }
    }

    fun isLoggedIn(): Boolean = tokenManager.isLoggedIn()
    fun currentRole(): String? = tokenManager.getUserRole()
}
