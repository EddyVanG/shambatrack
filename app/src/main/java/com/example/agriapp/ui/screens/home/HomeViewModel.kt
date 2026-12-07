package com.example.agriapp.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.UserSession // <-- THIS IMPORT WAS MISSING
import com.example.agriapp.data.local.entity.ScheduledTaskEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.ReportRepository
import com.example.agriapp.data.repository.TaskRepository
import com.example.agriapp.data.repository.UserCropRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    userCropRepo: UserCropRepository,
    taskRepo: TaskRepository,
    reportRepo: ReportRepository,
    userSession: UserSession
) : ViewModel() {

    // --- EXPOSE SYNC STATE TO THE UI ---
    val syncState: StateFlow<UserSession.SyncStatus> = userSession.syncState

    val activeCrops: StateFlow<List<UserCropEntity>> =
        userSession.userId
            .flatMapLatest { _ -> userCropRepo.getActiveUserCrops() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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
}