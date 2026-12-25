package com.splitcheck.app.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

interface RatesApi {
    @GET("v6/latest/USD")
    suspend fun latestUsd(): Response<RatesResponseDto>

    companion object {
        const val BASE_URL = "https://open.er-api.com/"
        const val SOURCE_URL = "https://www.exchangerate-api.com"

        private val json = Json { ignoreUnknownKeys = true }

        fun defaultClient(debugLogging: Boolean = false): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .apply {
                if (debugLogging) {
                    addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
                }
            }
            .build()

        fun create(baseUrl: String = BASE_URL, client: OkHttpClient = defaultClient()): RatesApi =
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create()
    }
}
