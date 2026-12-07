package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.agriapp.data.local.entity.ScheduledTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledTaskDao {

    @Query("SELECT * FROM scheduled_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): ScheduledTaskEntity?

    @Query("""
        SELECT * FROM scheduled_tasks
        WHERE userCropId = :userCropId AND isDeleted = 0
        ORDER BY dueDate ASC
    """)
    fun getTasksForCrop(userCropId: String): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT * FROM scheduled_tasks
        WHERE isCompleted = 0 AND isDeleted = 0
        ORDER BY dueDate ASC
    """)
    fun getUpcomingTasks(): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT * FROM scheduled_tasks
        WHERE isCompleted = 0 AND isDeleted = 0
        AND dueDate BETWEEN :startOfDay AND :endOfDay
        ORDER BY dueDate ASC
    """)
    fun getTasksDueToday(startOfDay: Long, endOfDay: Long): Flow<List<ScheduledTaskEntity>>

    // --- THIS IS THE MISSING FUNCTION ---
    @Query("""
        SELECT * FROM scheduled_tasks
        WHERE isCompleted = 0 AND isDeleted = 0 AND dueDate <= :endOfDay
        ORDER BY dueDate ASC
    """)
    suspend fun getTasksDueBy(endOfDay: Long): List<ScheduledTaskEntity>

    @Query("SELECT * FROM scheduled_tasks WHERE userCropId = :userCropId")
    suspend fun getAllForCropOnce(userCropId: String): List<ScheduledTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ScheduledTaskEntity)

    @Update
    suspend fun update(task: ScheduledTaskEntity)

    @Query("UPDATE scheduled_tasks SET isCompleted = 1, completedAt = :now, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun markCompleted(id: String, now: Long)

    @Query("UPDATE scheduled_tasks SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}