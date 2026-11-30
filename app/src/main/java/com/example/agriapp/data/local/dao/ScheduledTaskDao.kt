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

    @Query("""
        SELECT * FROM scheduled_tasks
        WHERE userCropId = :userCropId AND isDeleted = 0
        ORDER BY isCompleted ASC, dueDate ASC
    """)
    fun getTasksForCrop(userCropId: String): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT st.* FROM scheduled_tasks st
        INNER JOIN user_crops uc ON st.userCropId = uc.id
        WHERE uc.userId = :userId AND st.isDeleted = 0 AND st.isCompleted = 0
        ORDER BY st.dueDate ASC
    """)
    fun getUpcomingTasks(userId: String): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT st.* FROM scheduled_tasks st
        INNER JOIN user_crops uc ON st.userCropId = uc.id
        WHERE uc.userId = :userId
          AND st.isDeleted = 0
          AND st.isCompleted = 0
          AND st.dueDate <= :endOfDay
        ORDER BY st.dueDate ASC
    """)
    suspend fun getTasksDueBy(userId: String, endOfDay: Long): List<ScheduledTaskEntity>

    @Query("""
        SELECT st.* FROM scheduled_tasks st
        INNER JOIN user_crops uc ON st.userCropId = uc.id
        WHERE uc.userId = :userId
          AND st.isDeleted = 0
          AND st.isCompleted = 0
          AND st.dueDate >= :startOfDay AND st.dueDate < :endOfDay
        ORDER BY st.dueDate ASC
    """)
    fun getTasksDueToday(
        userId: String,
        startOfDay: Long,
        endOfDay: Long
    ): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT * FROM scheduled_tasks
        WHERE syncStatus IN ('PENDING', 'CONFLICT', 'DELETED')
    """)
    suspend fun getPendingSync(): List<ScheduledTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ScheduledTaskEntity)

    @Update
    suspend fun update(task: ScheduledTaskEntity)

    @Query("""
        UPDATE scheduled_tasks
        SET isCompleted = 1, completedAt = :now,
            syncStatus = 'PENDING', updatedAt = :now
        WHERE id = :id
    """)
    suspend fun markCompleted(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE scheduled_tasks SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE scheduled_tasks SET syncStatus = :status, remoteId = :remoteId WHERE id = :id")
    suspend fun markSynced(id: String, status: String = "SYNCED", remoteId: String?)

    @Query("DELETE FROM scheduled_tasks WHERE id = :id")
    suspend fun hardDelete(id: String)
    @Query("SELECT * FROM scheduled_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): ScheduledTaskEntity?

    @Query("""
        SELECT * FROM scheduled_tasks
        WHERE isCompleted = 0 AND isDeleted = 0
          AND dueDate >= :fromMillis
        ORDER BY dueDate ASC
    """)
    suspend fun getFutureTasks(fromMillis: Long): List<ScheduledTaskEntity>
}