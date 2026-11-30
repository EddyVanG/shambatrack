package com.example.agriapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "growing_steps",
    foreignKeys = [
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["cropId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cropId")]
)
data class GrowingStepEntity(
    @PrimaryKey val id: String,
    val cropId: String,
    val weekNumber: Int,
    val stepName: String,
    val description: String,
    val inputRequired: String? = null,
    val inputQuantity: String? = null,
    val sortOrder: Int = 0,

    // Sync (admin-owned → always SYNCED)
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.SYNCED.name,
    val isDeleted: Boolean = false
)