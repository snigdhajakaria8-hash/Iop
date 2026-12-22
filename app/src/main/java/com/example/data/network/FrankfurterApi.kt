package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class LatestRatesResponse(
    val amount: Double,
    val base: String,
    val date: String,
    val rates: Map<String, Double>
)

@JsonClass(generateAdapter = true)
data class TimeSeriesResponse(
    val amount: Double,
    val base: String,
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String,
    val rates: Map<String, Map<String, Double>>
)

@JsonClass(generateAdapter = true)
data class OpenErLatestResponse(
    val result: String,
    @Json(name = "base_code") val baseCode: String,
    @Json(name = "time_last_update_utc") val timeLastUpdateUtc: String? = null,
    val rates: Map<String, Double>
)

interface FrankfurterApi {
    @GET("latest")
    suspend fun getLatestRates(@Query("from") base: String): LatestRatesResponse

    @GET("{range}")
    suspend fun getTimeSeries(
        @Path("range") dateRange: String,
        @Query("from") base: String,
        @Query("to") target: String
    ): TimeSeriesResponse

    @GET("currencies")
    suspend fun getCurrencies(): Map<String, String>
}

interface OpenErApi {
    @GET("v6/latest/{base}")
    suspend fun getLatestRates(@Path("base") base: String): OpenErLatestResponse
}

object NetworkModule {
    private const val FRANKFURTER_URL = "https://api.frankfurter.app/"
    private const val OPEN_ER_URL = "https://open.er-api.com/"

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    val frankfurterApi: FrankfurterApi by lazy {
        Retrofit.Builder()
            .baseUrl(FRANKFURTER_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FrankfurterApi::class.java)
    }

    val openErApi: OpenErApi by lazy {
        Retrofit.Builder()
            .baseUrl(OPEN_ER_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenErApi::class.java)
    }
}
