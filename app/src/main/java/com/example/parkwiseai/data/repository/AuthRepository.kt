package com.example.parkwiseai.data.repository

import com.example.parkwiseai.data.demo.DemoParkingDataSource
import com.example.parkwiseai.data.local.AppDatabase
import com.example.parkwiseai.data.local.TokenManager
import com.example.parkwiseai.data.model.*
import com.example.parkwiseai.data.remote.ApiService
import com.example.parkwiseai.data.remote.RetrofitClient
import com.example.parkwiseai.utils.ErrorContext
import com.example.parkwiseai.utils.ErrorMessageFormatter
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
        return Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.AUTH))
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
        if (DemoParkingDataSource.isEnabled) {
            val auth = DemoParkingDataSource.demoDriverAuth(email = email)
            tokenManager.saveSession(auth.accessToken, auth.refreshToken, "DRIVER", auth.user?.email ?: email)
            return Result.success(auth)
        }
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

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        phone: String? = null,
        city: String = "Chennai"
    ): Result<AuthResponse> {
        if (DemoParkingDataSource.isEnabled) {
            val auth = DemoParkingDataSource.demoDriverAuth(name = fullName, email = email)
            DemoParkingDataSource.updateUser(fullName, phone, city, null)
            tokenManager.saveSession(auth.accessToken, auth.refreshToken, "DRIVER", email)
            return Result.success(auth.copy(user = DemoParkingDataSource.getUser()))
        }
        return try {
            val response = api.register(RegisterRequest(fullName.trim(), email.trim(), password, phone = phone?.trim(), city = city))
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
        if (DemoParkingDataSource.isEnabled) {
            val auth = DemoParkingDataSource.demoOfficerAuth(orgName, officerCode)
            tokenManager.saveSession(auth.accessToken, auth.refreshToken, "OFFICER", auth.officer?.officerCode ?: officerCode)
            return Result.success(auth)
        }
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

    suspend fun forgotPassword(identifier: String): Result<ForgotPasswordResponse> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(
                ForgotPasswordResponse(
                    identifier = identifier,
                    deliveryChannel = if (identifier.contains("@")) "email" else "SMS",
                    expiresInSeconds = 300,
                    demoOtpHint = "482910"
                )
            )
        }
        return try {
            val response = api.forgotPassword(ForgotPasswordRequest(identifier.trim()))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Unable to send recovery code")))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun verifyOtp(identifier: String, otp: String): Result<VerifyOtpResponse> {
        if (DemoParkingDataSource.isEnabled) {
            return if (otp.length == 6 && otp.all { it.isDigit() }) {
                Result.success(VerifyOtpResponse(resetToken = "demo-reset-token", verified = true))
            } else {
                Result.failure(Exception("Please enter the 6-digit verification code (Demo OTP: 482910)."))
            }
        }
        return try {
            val response = api.verifyOtp(VerifyOtpRequest(identifier.trim(), otp.trim()))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Invalid or expired OTP code")))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun resetPassword(identifier: String, resetToken: String, newPassword: String): Result<String> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success("Password reset successfully (Demo Mode).")
        }
        return try {
            val response = api.resetPassword(ResetPasswordRequest(identifier.trim(), resetToken, newPassword))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.message.ifBlank { "Password reset successfully." })
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Unable to reset password")))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun getProfile(): Result<User> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.getUser())
        }
        return try {
            val response = api.getProfile()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to load profile")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.AUTH)))
        }
    }

    suspend fun updateProfile(fullName: String, phone: String?, city: String?, preference: String?): Result<User> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success(DemoParkingDataSource.updateUser(fullName, phone, city, preference))
        }
        return try {
            val response = api.updateProfile(UpdateProfileRequest(fullName, phone, city, preference))
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                Result.success(body.data)
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to update profile")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.AUTH)))
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> {
        if (DemoParkingDataSource.isEnabled) {
            return Result.success("Password updated (Demo Mode).")
        }
        return try {
            val response = api.changePassword(ChangePasswordRequest(currentPassword, newPassword))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                Result.success(body.message.ifBlank { "Password updated" })
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to change password")))
            }
        } catch (e: Exception) {
            Result.failure(Exception(ErrorMessageFormatter.fromThrowable(e, ErrorContext.AUTH)))
        }
    }

    suspend fun deleteAccount(): Result<String> {
        if (DemoParkingDataSource.isEnabled) {
            tokenManager.clearSession()
            database.clearAll()
            return Result.success("Demo account cleared.")
        }
        return try {
            val response = api.deleteAccount()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                tokenManager.clearSession()
                database.clearAll()
                Result.success(body.message.ifBlank { "Account deactivated." })
            } else {
                Result.failure(Exception(extractError(response.errorBody()?.string(), "Failed to delete account")))
            }
        } catch (e: Exception) {
            Result.failure(connectionError(e))
        }
    }

    suspend fun logout() {
        try {
            if (!DemoParkingDataSource.isEnabled) api.logout()
        } catch (_: Exception) {
        } finally {
            tokenManager.clearSession()
            database.clearAll()
        }
    }

    fun isLoggedIn(): Boolean = tokenManager.isLoggedIn()
    fun currentRole(): String? = tokenManager.getUserRole()
}
