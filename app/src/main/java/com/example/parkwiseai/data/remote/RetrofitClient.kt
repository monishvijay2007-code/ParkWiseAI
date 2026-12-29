package com.example.parkwiseai.data.remote

import com.example.parkwiseai.data.local.TokenManager
import com.example.parkwiseai.utils.Constants
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    @Volatile
    private var apiService: ApiService? = null
    private var currentBaseUrl: String = Constants.DEFAULT_BASE_URL

    fun getApiService(tokenManager: TokenManager, baseUrl: String = currentBaseUrl): ApiService {
        val sanitized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        if (apiService == null || sanitized != currentBaseUrl) {
            synchronized(this) {
                currentBaseUrl = sanitized
                val logging = HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
                val client = OkHttpClient.Builder()
                    .addInterceptor(AuthInterceptor(tokenManager))
                    .addInterceptor(logging)
                    .connectTimeout(12, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .writeTimeout(20, TimeUnit.SECONDS)
                    .build()

                val retrofit = Retrofit.Builder()
                    .baseUrl(sanitized)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()

                apiService = retrofit.create(ApiService::class.java)
            }
        }
        return apiService!!
    }
}
