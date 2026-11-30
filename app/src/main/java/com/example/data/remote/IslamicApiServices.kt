package com.example.data.remote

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

// --- Al-Quran Cloud API (Uthmani Arabic + Sahih English + Muhiuddin Khan Bangla + Mishary Audio) ---
interface AlQuranCloudApiService {
    @GET("v1/surah/{number}/editions/quran-uthmani,en.sahih,bn.bengali,ar.alafasy")
    suspend fun getSurahEditions(
        @Path("number") surahNumber: Int
    ): QuranEditionsResponseDto
}

@JsonClass(generateAdapter = true)
data class QuranEditionsResponseDto(
    val code: Int = 0,
    val data: List<QuranEditionSurahDto>? = null
)

@JsonClass(generateAdapter = true)
data class QuranEditionSurahDto(
    val number: Int = 1,
    val name: String = "",
    val englishName: String = "",
    val englishNameTranslation: String = "",
    val revelationType: String = "",
    val edition: QuranEditionMetaDto? = null,
    val ayahs: List<QuranAyahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class QuranEditionMetaDto(
    val identifier: String = ""
)

@JsonClass(generateAdapter = true)
data class QuranAyahDto(
    val number: Int = 1,
    val text: String = "",
    val audio: String? = null,
    val numberInSurah: Int = 1,
    val juz: Int = 1,
    val page: Int = 1
)

// --- Open-Meteo Geocoding API ---
interface GeocodingApiService {
    @GET("v1/search")
    suspend fun searchCities(
        @Query("name") query: String,
        @Query("count") count: Int = 12,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponseDto
}

@JsonClass(generateAdapter = true)
data class GeocodingResponseDto(
    val results: List<GeocodingCityDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingCityDto(
    val name: String = "",
    val country: String? = null,
    val admin1: String? = null,
    val admin2: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val elevation: Double? = null,
    val timezone: String? = null
)

object NetworkModule {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    val quranApi: AlQuranCloudApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlQuranCloudApiService::class.java)
    }

    val geocodingApi: GeocodingApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeocodingApiService::class.java)
    }
}
