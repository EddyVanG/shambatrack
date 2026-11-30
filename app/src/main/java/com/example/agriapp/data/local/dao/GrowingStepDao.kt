package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.agriapp.data.local.entity.GrowingStepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GrowingStepDao {

    @Query("""
        SELECT * FROM growing_steps
        WHERE cropId = :cropId AND isDeleted = 0
        ORDER BY weekNumber ASC, sortOrder ASC
    """)
    fun getStepsForCrop(cropId: String): Flow<List<GrowingStepEntity>>

    @Query("""
        SELECT * FROM growing_steps
        WHERE cropId = :cropId AND weekNumber = :week AND isDeleted = 0
        ORDER BY sortOrder ASC
    """)
    suspend fun getStepsForWeek(cropId: String, week: Int): List<GrowingStepEntity>

    @Query("SELECT COUNT(*) FROM growing_steps WHERE cropId = :cropId")
    suspend fun countForCrop(cropId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(steps: List<GrowingStepEntity>)

    @Query("DELETE FROM growing_steps")
    suspend fun deleteAll()
}