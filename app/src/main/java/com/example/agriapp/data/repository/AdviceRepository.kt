package com.example.agriapp.data.repository

import com.example.agriapp.data.local.dao.GrowingStepDao
import com.example.agriapp.data.local.entity.GrowingStepEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdviceRepository @Inject constructor(
    private val growingStepDao: GrowingStepDao
) {

    fun getStepsForCrop(cropId: String): Flow<List<GrowingStepEntity>> =
        growingStepDao.getStepsForCrop(cropId)

    suspend fun getStepsForWeek(cropId: String, week: Int): List<GrowingStepEntity> =
        growingStepDao.getStepsForWeek(cropId, week)
}