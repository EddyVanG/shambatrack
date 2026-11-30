package com.example.agriapp.data.repository

import com.example.agriapp.data.local.dao.CropDao
import com.example.agriapp.data.local.dao.GrowingStepDao
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.GrowingStepEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CropRepository @Inject constructor(
    private val cropDao: CropDao,
    private val growingStepDao: GrowingStepDao
) {

    fun getAllCrops(): Flow<List<CropEntity>> = cropDao.getAllCrops()

    suspend fun getCrop(id: String): CropEntity? = cropDao.getCropById(id)

    fun getGrowingSteps(cropId: String): Flow<List<GrowingStepEntity>> =
        growingStepDao.getStepsForCrop(cropId)

    suspend fun getStepsForWeek(cropId: String, week: Int): List<GrowingStepEntity> =
        growingStepDao.getStepsForWeek(cropId, week)
}