package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "outbox",
    indices = [
        Index("entityType"),
        Index("createdAt"),
        Index("retryCount")
    ]
)
data class OutboxEntity(
    @PrimaryKey val id: String,
    val entityType: String,                  // "UserCrop" | "ActivityLog" | "Sale" | "ScheduledTask"
    val entityLocalId: String,
    val operation: String,                   // "INSERT" | "UPDATE" | "DELETE"
    val payloadJson: String,                 // serialized entity
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val lastError: String? = null
)