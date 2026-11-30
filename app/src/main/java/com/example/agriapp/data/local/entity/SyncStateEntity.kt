package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val tableName: String,
    val lastSyncAt: Long = 0L,               // epoch millis
    val lastServerVersion: String? = null,   // optional
    val deviceId: String? = null
)