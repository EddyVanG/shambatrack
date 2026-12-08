package com.example.agriapp.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.RegionData
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.ScheduledTaskEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.CropRepository
import com.example.agriapp.data.repository.PriceRepository
import com.example.agriapp.data.repository.ReportRepository
import com.example.agriapp.data.repository.TaskRepository
import com.example.agriapp.data.repository.UserCropRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeMarketPriceItem(
    val cropId: String,
    val cropName: String,
    val averagePrice: Double,
    val unit: String,
    val priceType: String = "ACTUAL",
    val percentChange: Double? = null,
    val isTrendUp: Boolean? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userCropRepo: UserCropRepository,
    private val taskRepo: TaskRepository,
    private val reportRepo: ReportRepository,
    private val cropRepo: CropRepository,
    private val priceRepo: PriceRepository,
    private val userSession: UserSession
) : ViewModel() {

    // --- EXPOSE SYNC STATE TO THE UI ---
    val syncState: StateFlow<UserSession.SyncStatus> = userSession.syncState
    val userEmail: StateFlow<String?> = userSession.email
    val region: StateFlow<RegionData> = userSession.region

    private val _isCropsLoading = MutableStateFlow(false)
    val isCropsLoading: StateFlow<Boolean> = _isCropsLoading.asStateFlow()

    val activeCrops: StateFlow<List<UserCropEntity>> =
        userSession.userId
            .flatMapLatest { _ -> userCropRepo.getActiveUserCrops() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allUserCrops: StateFlow<List<UserCropEntity>> =
        userSession.userId
            .flatMapLatest { _ -> userCropRepo.getUserCrops() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cropNamesById: StateFlow<Map<String, String>> =
        allUserCrops.map { crops -> crops.associate { it.id to it.displayName } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val masterCrops: StateFlow<List<CropEntity>> = cropRepo.getAllCrops()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val masterCropsById: StateFlow<Map<String, CropEntity>> = masterCrops
        .map { crops -> crops.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val upcomingTasks: StateFlow<List<ScheduledTaskEntity>> =
        taskRepo.getUpcomingTasks()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val farmTotals: StateFlow<ReportRepository.FarmTotals> =
        userSession.userId
            .flatMapLatest { _ -> reportRepo.getFarmTotals() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                ReportRepository.FarmTotals(0.0, 0.0, 0.0)
            )

    val marketPriceItems: StateFlow<List<HomeMarketPriceItem>> =
        combine(activeCrops, masterCropsById, userSession.region) { crops, masterMap, _ ->
            crops.mapNotNull { userCrop ->
                val master = masterMap[userCrop.cropId] ?: return@mapNotNull null
                HomeMarketPriceItem(
                    cropId = userCrop.cropId,
                    cropName = userCrop.displayName,
                    averagePrice = 50.0,
                    unit = "kg",
                    priceType = "ACTUAL",
                    percentChange = 0.0,
                    isTrendUp = true
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
