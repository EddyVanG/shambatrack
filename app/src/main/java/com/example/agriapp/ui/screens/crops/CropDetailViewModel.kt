package com.example.agriapp.ui.screens.crops

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.data.local.entity.ActivityLogEntity
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.SaleEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.ActivityRepository
import com.example.agriapp.data.repository.CropRepository
import com.example.agriapp.data.repository.SaleRepository
import com.example.agriapp.data.repository.UserCropRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CropDetailViewModel @Inject constructor(
    private val userCropRepo: UserCropRepository,
    private val cropRepo: CropRepository,
    private val activityRepo: ActivityRepository,
    private val saleRepo: SaleRepository
) : ViewModel() {

    private val _userCropId = MutableStateFlow<String?>(null)

    /** Re-queries whenever the ID changes. Fixes the "loads forever" bug. */
    val userCrop: StateFlow<UserCropEntity?> = _userCropId
        .filterNotNull()
        .flatMapLatest { id -> userCropRepo.getUserCropFlow(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _masterCrop = MutableStateFlow<CropEntity?>(null)
    val masterCrop: StateFlow<CropEntity?> = _masterCrop

    val activities: StateFlow<List<ActivityLogEntity>> = _userCropId
        .filterNotNull()
        .flatMapLatest { id -> activityRepo.getActivities(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sales: StateFlow<List<SaleEntity>> = _userCropId
        .filterNotNull()
        .flatMapLatest { id -> saleRepo.getSales(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalCost: StateFlow<Double> = _userCropId
        .filterNotNull()
        .flatMapLatest { id -> activityRepo.getTotalCost(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val totalRevenue: StateFlow<Double> = _userCropId
        .filterNotNull()
        .flatMapLatest { id -> saleRepo.getTotalRevenue(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    fun load(userCropId: String) {
        _userCropId.value = userCropId
        viewModelScope.launch {
            val uc = userCropRepo.getUserCrop(userCropId)
            _masterCrop.value = uc?.let { cropRepo.getCrop(it.cropId) }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = _userCropId.value ?: return
        viewModelScope.launch {
            userCropRepo.deleteUserCrop(id)
            onDeleted()
        }
    }
}