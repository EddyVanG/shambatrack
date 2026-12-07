
package com.example.agriapp.data.repository

import com.example.agriapp.core.constants.AppConstants
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.dao.WeatherCacheDao
import com.example.agriapp.data.local.entity.WeatherCacheEntity
import com.example.agriapp.data.remote.api.WeatherApi
import com.example.agriapp.data.remote.dto.OpenMeteoResponse
import com.example.agriapp.domain.model.WeatherDay
import com.example.agriapp.domain.model.WeatherSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val weatherApi: WeatherApi,
    private val weatherCacheDao: WeatherCacheDao,
    private val json: Json
) {

    fun getCachedWeatherFlow(
        regionKey: String
    ): Flow<WeatherSnapshot?> =
        weatherCacheDao.getCacheFlow(regionKey)
            .map { it?.toSnapshot() }

    suspend fun getCachedWeather(
        regionKey: String
    ): WeatherSnapshot? {
        return weatherCacheDao.getCache(regionKey)
            ?.toSnapshot()
    }

    suspend fun getLatestCachedWeather(
        regionKey: String
    ): WeatherSnapshot? {
        return getCachedWeather(regionKey)
    }

    suspend fun fetchWeather(
        regionKey: String,
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false
    ): WeatherSnapshot? {

        val cached = weatherCacheDao.getCache(regionKey)

        val now = System.currentTimeMillis()

        // Return valid cached weather unless forced to refresh.
        if (
            !forceRefresh &&
            cached != null &&
            cached.expiresAt > now
        ) {
            Timber.d("Weather cache hit for $regionKey")
            return cached.toSnapshot()
        }

        return try {

            val response = weatherApi.getForecast(
                latitude = latitude,
                longitude = longitude
            )

            val snapshot = response.toSnapshot(regionKey)

            val entity = snapshot.toEntity()

            weatherCacheDao.upsert(entity)

            Timber.d("Weather fetched and cached for $regionKey")

            snapshot

        } catch (e: CancellationException) {

            // Never swallow coroutine cancellation.
            throw e

        } catch (e: Exception) {

            Timber.e(
                e,
                "Weather fetch failed for $regionKey"
            )

            // Use cached weather when the network is unavailable.
            cached?.toSnapshot()
        }
    }

    suspend fun clearExpired() {
        weatherCacheDao.deleteExpired()
    }

    private fun OpenMeteoResponse.toSnapshot(
        regionKey: String
    ): WeatherSnapshot {

        val now = System.currentTimeMillis()

        val days = buildList {

            val dailyData = daily ?: return@buildList

            dailyData.time.forEachIndexed { index, iso ->

                add(
                    WeatherDay(
                        dateIso = iso,

                        tempMin = dailyData.temperatureMin
                            .getOrElse(index) { 0.0 },

                        tempMax = dailyData.temperatureMax
                            .getOrElse(index) { 0.0 },

                        rainfallMm = dailyData.precipitationSum
                            .getOrElse(index) { 0.0 },

                        rainProbability = dailyData.precipitationProbabilityMax
                            .getOrElse(index) { 0 },

                        windSpeedKmh = dailyData.windspeedMax
                            .getOrElse(index) { 0.0 },

                        uvIndex = dailyData.uvIndexMax
                            .getOrElse(index) { 0.0 },

                        humidity = dailyData.humidityMean
                            .getOrElse(index) { 0 },

                        weatherCode = dailyData.weatherCode
                            .getOrElse(index) { 0 }
                    )
                )
            }
        }

        return WeatherSnapshot(
            regionKey = regionKey,

            latitude = latitude,

            longitude = longitude,

            currentTemp = current?.temperature,

            currentHumidity = current?.humidity,

            currentWind = current?.windSpeed,

            currentCode = current?.weatherCode,

            days = days,

            fetchedAt = now,

            expiresAt = now +
                    AppConstants.WEATHER_CACHE_TTL_HOURS * 3_600_000L
        )
    }

    private fun WeatherSnapshot.toEntity(): WeatherCacheEntity {

        return WeatherCacheEntity(
            id = UuidProvider.newId(),

            regionKey = regionKey,

            latitude = latitude,

            longitude = longitude,

            forecastJson = json.encodeToString(this),

            fetchedAt = fetchedAt,

            expiresAt = expiresAt
        )
    }

    private fun WeatherCacheEntity.toSnapshot(): WeatherSnapshot? {

        return try {

            json.decodeFromString<WeatherSnapshot>(
                forecastJson
            )

        } catch (e: Exception) {

            Timber.e(
                e,
                "Corrupt weather cache for $regionKey"
            )

            null
        }
    }
}
