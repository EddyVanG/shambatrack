package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
@Entity(
    tableName = "activity_logs",
    foreignKeys = [
        ForeignKey(
            entity = UserCropEntity::class,
            parentColumns = ["id"],
            childColumns = ["userCropId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("userCropId"),
        Index("date"),
        Index("category"),
        Index("syncStatus")
    ]
)
@Serializable
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val userCropId: String,
    val activityName: String,                 // free text or preset key
    val activityType: String,                 // CategoryConstants.ACTIVITY_*
    val category: String,                     // CategoryConstants.SEEDS, etc.
    val cost: Double,                         // 0.0 if no cost
    val date: Long,                           // epoch millis
    val notes: String? = null,

    // Sync
    val remoteId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val deviceId: String? = null
)