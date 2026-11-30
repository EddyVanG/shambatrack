package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ai_advice_cache",
    indices = [Index(value = ["cacheKey"], unique = true)]
)
data class AiAdviceCacheEntity(
    @PrimaryKey val id: String,
    val cacheKey: String,                    // hash of (cropId, stage, weatherHash, region)
    val userCropId: String,
    val prompt: String,
    val response: String,
    val generatedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long
)