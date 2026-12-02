package ca.sheridan.studenthub

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class CurrentWeather(val main: Temperatures, val weather: List<WeatherCondition>)
data class Temperatures(val temp: Double, @Json(name = "feels_like") val feelsLike: Double)
data class WeatherCondition(val description: String, val icon: String)

interface CampusWeatherApi {
    @GET("data/2.5/weather")
    suspend fun current(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("appid") key: String,
        @Query("units") units: String = "metric"
    ): CurrentWeather
}

object WeatherAPIAccess {
    suspend fun current(latitude: Double, longitude: Double, key: String) = api.current(latitude, longitude, key)

    private val api: CampusWeatherApi by lazy {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        Retrofit.Builder().baseUrl("https://api.openweathermap.org/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build().create(CampusWeatherApi::class.java)
    }
}
