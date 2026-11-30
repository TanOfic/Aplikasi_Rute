package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class DirectionsResponse(
    val status: String = "",
    val routes: List<RouteDto> = emptyList(),
    @Json(name = "error_message") val errorMessage: String? = null
)

@JsonClass(generateAdapter = true)
data class RouteDto(
    @Json(name = "overview_polyline") val overviewPolyline: OverviewPolylineDto? = null,
    val legs: List<LegDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OverviewPolylineDto(
    val points: String = ""
)

@JsonClass(generateAdapter = true)
data class LegDto(
    val distance: ValueTextDto? = null,
    val duration: ValueTextDto? = null
)

@JsonClass(generateAdapter = true)
data class ValueTextDto(
    val value: Long = 0L,
    val text: String = ""
)

interface DirectionsApiService {
    @GET("directions/json")
    suspend fun getDirections(
        @Query("origin") origin: String,
        @Query("destination") destination: String,
        @Query("mode") mode: String = "driving",
        @Query("language") language: String = "id",
        @Query("key") apiKey: String
    ): DirectionsResponse

    companion object {
        private const val BASE_URL = "https://maps.googleapis.com/maps/api/"

        fun create(): DirectionsApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(DirectionsApiService::class.java)
        }
    }
}
