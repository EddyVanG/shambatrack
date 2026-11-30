package com.example.agriapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.agriapp.data.local.entity.CropEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CropDao {

    @Query("SELECT * FROM crops WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllCrops(): Flow<List<CropEntity>>

    @Query("SELECT * FROM crops WHERE id = :id AND isDeleted = 0 LIMIT 1")
    suspend fun getCropById(id: String): CropEntity?

    @Query("SELECT COUNT(*) FROM crops WHERE isDeleted = 0")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(crop: CropEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(crops: List<CropEntity>)

    @Update
    suspend fun update(crop: CropEntity)

    @Query("DELETE FROM crops")
    suspend fun deleteAll()
}