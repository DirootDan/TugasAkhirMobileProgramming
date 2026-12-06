package com.restoran.pesanan.data.remote

import com.restoran.pesanan.data.auth.AuthStore
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiClientFactory(private val authStore: AuthStore) {

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedService: RestoranApiService? = null

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val currentConfig = authStore.config.value
            val builder = chain.request().newBuilder()
                .header("Accept", "application/json")
            if (currentConfig.isLoggedIn) {
                builder.header("Authorization", currentConfig.basicAuthHeader())
            }
            chain.proceed(builder.build())
        }
        .build()

    fun getService(): RestoranApiService {
        val baseUrl = authStore.config.value.normalizedBaseUrl()
        val existing = cachedService
        if (existing != null && cachedBaseUrl == baseUrl) {
            return existing
        }
        synchronized(this) {
            val recheck = cachedService
            if (recheck != null && cachedBaseUrl == baseUrl) {
                return recheck
            }
            val retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            val service = retrofit.create(RestoranApiService::class.java)
            cachedBaseUrl = baseUrl
            cachedService = service
            return service
        }
    }
}
