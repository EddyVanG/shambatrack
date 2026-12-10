package com.example.agriapp.data.remote.api

import com.example.agriapp.data.remote.dto.OpenMeteoResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherApi @Inject constructor(
    private val client: HttpClient
) {
    suspend fun getForecast(
        latitude: Double,
        longitude: Double
    ): OpenMeteoResponse {
        return client.get("https://api.open-meteo.com/v1/forecast") {
            parameter("latitude", latitude)
            parameter("longitude", longitude)
            parameter(
                "daily",
                listOf(
                    "temperature_2m_max",
                    "temperature_2m_min",
                    "precipitation_sum",
                    "precipitation_probability_max",
                    "windspeed_10m_max",
                    "uv_index_max",
                    "weather_code",
                    "relative_humidity_2m_mean",
                    "et0_fao_evapotranspiration"
                ).joinToString(",")
            )
            parameter(
                "current",
                listOf(
                    "temperature_2m",
                    "relative_humidity_2m",
                    "wind_speed_10m",
                    "weather_code"
                ).joinToString(",")
            )
            parameter("timezone", "Africa/Nairobi")
            parameter("forecast_days", 7)
        }.body()
    }
}
