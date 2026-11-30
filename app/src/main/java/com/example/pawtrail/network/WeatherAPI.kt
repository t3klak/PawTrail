// Reference: GenAI see prompt 14 in report
package com.example.pawtrail.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// Based on ApiService.kt from the Week 9 Networking lab.
// Open-Meteo: free weather API, no key needed. Asks for the current temperature and weather code.
interface WeatherService {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code"
    ): WeatherResponse
}

// The parts of Open-Meteo's JSON reply we use: { "current": { "temperature_2m": 9.8, "weather_code": 3 } }
data class WeatherResponse(val current: CurrentWeather)

data class CurrentWeather(
    @SerializedName("temperature_2m") val temperature: Double, // °C
    @SerializedName("weather_code") val weatherCode: Int       // WMO code, e.g. 0 = clear, 61 = rain
)

// One shared Retrofit client for the whole app.
// (The lab built it inside the screen with remember; an object means it's created once and any ViewModel can use it.)
object WeatherApi {
    val service: WeatherService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherService::class.java)
    }
}

// Weather is stored with a walk as text "temperature,code", e.g. "10.4,3"
fun CurrentWeather.toStoredText(): String = "$temperature,$weatherCode"

// ...and read back from that text (null if the walk has no weather saved)
fun parseStoredWeather(text: String): CurrentWeather? {
    val parts = text.split(",")
    val temperature = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
    val code = parts.getOrNull(1)?.toIntOrNull() ?: return null
    return CurrentWeather(temperature, code)
}