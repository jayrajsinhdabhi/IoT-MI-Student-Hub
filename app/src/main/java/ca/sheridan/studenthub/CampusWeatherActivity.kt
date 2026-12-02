package ca.sheridan.studenthub

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import ca.sheridan.studenthub.databinding.ActivityCampusWeatherBinding
import com.bumptech.glide.Glide
import com.squareup.moshi.JsonDataException
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException

class CampusWeatherActivity : ComponentActivity() {
    private lateinit var ui: ActivityCampusWeatherBinding
    private var request: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityCampusWeatherBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.campuses.check(savedInstanceState?.getInt("campus") ?: R.id.davis)
        ui.campuses.setOnCheckedChangeListener { _, _ -> refresh() }
        ui.refresh.setOnClickListener { refresh() }
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("campus", ui.campuses.checkedRadioButtonId)
        super.onSaveInstanceState(outState)
    }

    private fun refresh() {
        request?.cancel()
        Glide.with(this).clear(ui.icon)
        ui.details.visibility = View.GONE
        ui.status.visibility = View.VISIBLE
        if (BuildConfig.OPENWEATHER_API_KEY.isBlank()) {
            ui.status.text = "Add OPENWEATHER_API_KEY to your user Gradle properties and rebuild."
            return
        }
        val (lat, lon) = when (ui.campuses.checkedRadioButtonId) {
            R.id.trafalgar -> 43.4692 to -79.6990
            R.id.hmc -> 43.5913 to -79.6486
            else -> 43.6560 to -79.7390
        }
        ui.status.text = "Loading current weather…"
        request = lifecycleScope.launch {
            try {
                val forecast = WeatherAPIAccess.current(lat, lon, BuildConfig.OPENWEATHER_API_KEY)
                val condition = forecast.weather.firstOrNull()
                ui.temperature.text = String.format(Locale.CANADA, "%.1f °C", forecast.main.temp)
                ui.feelsLike.text = String.format(Locale.CANADA, "Feels like %.1f °C", forecast.main.feelsLike)
                ui.description.text = condition?.description ?: "Conditions unavailable"
                if (condition != null) {
                    Glide.with(this@CampusWeatherActivity)
                        .load("https://openweathermap.org/img/wn/${condition.icon}@2x.png")
                        .into(ui.icon)
                }
                ui.details.visibility = View.VISIBLE
                ui.status.visibility = View.GONE
            } catch (error: HttpException) {
                ui.status.text = when (error.code()) {
                    401, 403 -> "OpenWeather rejected the key. Check that it is active for current weather."
                    429 -> "OpenWeather request limit reached. Try again later."
                    else -> "Weather service unavailable. Try refreshing."
                }
            } catch (error: IOException) {
                ui.status.text = "Could not load weather. Check your connection and refresh."
            } catch (error: JsonDataException) {
                ui.status.text = "Weather data was incomplete. Try refreshing."
            }
        }
    }
}
