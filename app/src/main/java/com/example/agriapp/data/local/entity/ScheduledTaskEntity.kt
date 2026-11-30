package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
@Entity(
    tableName = "scheduled_tasks",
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
        Index("dueDate"),
        Index("isCompleted"),
        Index("syncStatus")
    ]
)
@Serializable
data class ScheduledTaskEntity(
    @PrimaryKey val id: String,
    val userCropId: String,
    val taskName: String,
    val description: String? = null,
    val dueDate: Long,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),

    // Sync
    val remoteId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false,
    val deviceId: String? = null
)