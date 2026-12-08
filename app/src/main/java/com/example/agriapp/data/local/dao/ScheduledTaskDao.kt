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
        SELECT st.* FROM scheduled_tasks AS st
        INNER JOIN user_crops AS uc ON uc.id = st.userCropId
        WHERE st.id = :id
          AND uc.userId = :userId
          AND uc.isDeleted = 0
        LIMIT 1
    """)
    suspend fun getTaskByIdForUser(id: String, userId: String): ScheduledTaskEntity?

    @Query("""
        SELECT st.* FROM scheduled_tasks AS st
        INNER JOIN user_crops AS uc ON uc.id = st.userCropId
        WHERE st.userCropId = :userCropId
          AND uc.userId = :userId
          AND uc.isDeleted = 0
          AND st.isDeleted = 0
        ORDER BY st.dueDate ASC
    """)
    fun getTasksForCrop(userCropId: String, userId: String): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT st.* FROM scheduled_tasks AS st
        INNER JOIN user_crops AS uc ON uc.id = st.userCropId
        WHERE uc.userId = :userId
          AND uc.isDeleted = 0
          AND st.isCompleted = 0
          AND st.isDeleted = 0
        ORDER BY st.dueDate ASC
    """)
    fun getUpcomingTasks(userId: String): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT st.* FROM scheduled_tasks AS st
        INNER JOIN user_crops AS uc ON uc.id = st.userCropId
        WHERE uc.userId = :userId
          AND uc.isDeleted = 0
          AND st.isCompleted = 0
          AND st.isDeleted = 0
          AND st.dueDate BETWEEN :startOfDay AND :endOfDay
        ORDER BY st.dueDate ASC
    """)
    fun getTasksDueToday(
        startOfDay: Long,
        endOfDay: Long,
        userId: String
    ): Flow<List<ScheduledTaskEntity>>

    @Query("""
        SELECT st.* FROM scheduled_tasks AS st
        INNER JOIN user_crops AS uc ON uc.id = st.userCropId
        WHERE uc.userId = :userId
          AND uc.isDeleted = 0
          AND st.isCompleted = 0
          AND st.isDeleted = 0
          AND st.dueDate <= :endOfDay
        ORDER BY st.dueDate ASC
    """)
    suspend fun getTasksDueBy(endOfDay: Long, userId: String): List<ScheduledTaskEntity>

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
