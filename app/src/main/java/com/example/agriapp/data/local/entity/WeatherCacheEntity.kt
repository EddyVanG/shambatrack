
package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "weather_cache",
    indices = [
        Index(value = ["regionKey"], unique = true)
    ]
)
data class WeatherCacheEntity(
    @PrimaryKey
    val id: String,

    val regionKey: String,

    val latitude: Double,

    val longitude: Double,

    val forecastJson: String,

    val fetchedAt: Long = System.currentTimeMillis(),

    val expiresAt: Long
)
