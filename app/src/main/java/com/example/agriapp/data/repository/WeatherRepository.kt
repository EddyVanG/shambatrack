package com.example.agriapp.data.repository

import com.example.agriapp.core.constants.AppConstants
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.dao.WeatherCacheDao
import com.example.agriapp.data.local.entity.WeatherCacheEntity
import com.example.agriapp.data.remote.api.WeatherApi
import com.example.agriapp.data.remote.dto.OpenMeteoResponse
import com.example.agriapp.domain.model.WeatherDay
import com.example.agriapp.domain.model.WeatherSnapshot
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

    fun getCachedWeatherFlow(regionKey: String): Flow<WeatherSnapshot?> =
        weatherCacheDao.getCacheFlow(regionKey).map { it?.toSnapshot() }

    suspend fun getCachedWeather(regionKey: String): WeatherSnapshot? =
        weatherCacheDao.getCache(regionKey)?.toSnapshot()

    // --- NEW: Used by the AI Engine ---
    suspend fun getLatestCachedWeather(regionKey: String): WeatherSnapshot? {
        return weatherCacheDao.getCache(regionKey)?.toSnapshot()
    }

    suspend fun fetchWeather(
        regionKey: String,
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false
    ): WeatherSnapshot? {
        val cached = weatherCacheDao.getCache(regionKey)
        val now = System.currentTimeMillis()

        if (!forceRefresh && cached != null && cached.expiresAt > now) {
            Timber.d("Weather cache hit for $regionKey")
            return cached.toSnapshot()
        }

        return try {
            val response = weatherApi.getForecast(latitude, longitude)
            val snapshot = response.toSnapshot(regionKey)
            val entity = snapshot.toEntity(json)
            weatherCacheDao.upsert(entity)
            Timber.d("Weather fetched and cached for $regionKey")
            snapshot
        } catch (t: Throwable) {
            Timber.e(t, "Weather fetch failed for $regionKey")
            cached?.toSnapshot()
        }
    }

    suspend fun clearExpired() {
        weatherCacheDao.deleteExpired()
    }

    // ---------------------------------------------------------------------
    // Mapping
    // ---------------------------------------------------------------------

    private fun OpenMeteoResponse.toSnapshot(regionKey: String): WeatherSnapshot {
        val now = System.currentTimeMillis()
        val days = buildList {
            val d = daily
            if (d != null) {
                d.time.forEachIndexed { i, iso ->
                    add(
                        WeatherDay(
                            dateIso = iso,
                            tempMin = d.temperatureMin.getOrElse(i) { 0.0 },
                            tempMax = d.temperatureMax.getOrElse(i) { 0.0 },
                            rainfallMm = d.precipitationSum.getOrElse(i) { 0.0 },
                            rainProbability = d.precipitationProbabilityMax.getOrElse(i) { 0 },
                            windSpeedKmh = d.windspeedMax.getOrElse(i) { 0.0 },
                            uvIndex = d.uvIndexMax.getOrElse(i) { 0.0 },
                            humidity = d.humidityMean.getOrElse(i) { 0 }
                        )
                    )
                }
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
            expiresAt = now + AppConstants.WEATHER_CACHE_TTL_HOURS * 3_600_000L
        )
    }

    private fun WeatherSnapshot.toEntity(json: Json): WeatherCacheEntity =
        WeatherCacheEntity(
            id = UuidProvider.newId(),
            regionKey = regionKey,
            latitude = latitude,
            longitude = longitude,
            forecastJson = json.encodeToString(this),
            fetchedAt = fetchedAt,
            expiresAt = expiresAt
        )

    private fun WeatherCacheEntity.toSnapshot(): WeatherSnapshot? = try {
        json.decodeFromString<WeatherSnapshot>(forecastJson)
    } catch (t: Throwable) {
        Timber.e(t, "Corrupt weather cache for $regionKey")
        null
    }
}