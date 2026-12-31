package com.example.parkwiseai.data.remote

import com.example.parkwiseai.data.local.TokenManager
import com.example.parkwiseai.utils.Constants
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    @Volatile
    private var apiService: ApiService? = null

    @Volatile
    private var currentBaseUrl: String = Constants.defaultBaseUrl()

    @Volatile
    private var activeHttpUrl: HttpUrl? = currentBaseUrl.toHttpUrlOrNull()

    fun getCurrentBaseUrl(): String = currentBaseUrl

    fun updateBaseUrl(baseUrl: String): Boolean {
        val normalized = Constants.normalizeBaseUrl(baseUrl)
        val parsed = normalized.toHttpUrlOrNull() ?: return false
        currentBaseUrl = normalized
        activeHttpUrl = parsed
        return true
    }

    private val dynamicBaseUrlInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val targetBase = activeHttpUrl
        val updatedRequest = if (targetBase != null) {
            val newUrl = originalRequest.url.newBuilder()
                .scheme(targetBase.scheme)
                .host(targetBase.host)
                .port(targetBase.port)
                .build()
            originalRequest.newBuilder().url(newUrl).build()
        } else {
            originalRequest
        }
        chain.proceed(updatedRequest)
    }

    fun getApiService(tokenManager: TokenManager, baseUrl: String = currentBaseUrl): ApiService {
        updateBaseUrl(baseUrl)
        val existing = apiService
        if (existing != null) return existing

        return synchronized(this) {
            apiService ?: run {
                val logging = HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
                val client = OkHttpClient.Builder()
                    .addInterceptor(dynamicBaseUrlInterceptor)
                    .addInterceptor(AuthInterceptor(tokenManager))
                    .addInterceptor(logging)
                    .connectTimeout(12, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .writeTimeout(20, TimeUnit.SECONDS)
                    .build()

                val retrofit = Retrofit.Builder()
                    .baseUrl(currentBaseUrl)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()

                retrofit.create(ApiService::class.java).also { apiService = it }
            }
        }
    }
}
