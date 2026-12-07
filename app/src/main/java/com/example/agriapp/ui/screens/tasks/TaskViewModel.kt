package com.example.agriapp.ui.screens.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.entity.ScheduledTaskEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.TaskRepository
import com.example.agriapp.data.repository.UserCropRepository
import com.example.agriapp.notifications.TaskNotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskFormState(
    val taskName: String = "",
    val description: String = "",
    val dueDate: Long = System.currentTimeMillis() + 86_400_000L,
    val userCropId: String? = null,
    val isSaving: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val userCropRepo: UserCropRepository,
    private val scheduler: TaskNotificationScheduler,
    userSession: UserSession
) : ViewModel() {

    val upcomingTasks: StateFlow<List<ScheduledTaskEntity>> =
        taskRepo.getUpcomingTasks()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val userCrops: StateFlow<List<UserCropEntity>> =
        userSession.userId
            .flatMapLatest { _ -> userCropRepo.getUserCrops() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _form = MutableStateFlow(TaskFormState())
    val form: StateFlow<TaskFormState> = _form.asStateFlow()

    private inline fun MutableStateFlow<TaskFormState>.update(
        block: (TaskFormState) -> TaskFormState
    ) {
        value = block(value)
    }

    fun resetForm(prefilledCropId: String? = null) {
        _form.value = TaskFormState(userCropId = prefilledCropId)
    }

    fun onNameChanged(v: String) = _form.update { it.copy(taskName = v, error = null) }
    fun onDescriptionChanged(v: String) = _form.update { it.copy(description = v) }
    fun onDateChanged(v: Long) = _form.update { it.copy(dueDate = v, error = null) }
    fun onCropSelected(id: String) = _form.update { it.copy(userCropId = id, error = null) }

    fun save(onSuccess: () -> Unit) {
        val state = _form.value
        if (state.taskName.isBlank()) {
            _form.value = state.copy(error = "Please enter a task name")
            return
        }
        if (state.userCropId.isNullOrBlank()) {
            _form.value = state.copy(error = "Please select a crop")
            return
        }

        viewModelScope.launch {
            _form.value = state.copy(isSaving = true, error = null)
            try {
                val task = taskRepo.scheduleTask(
                    userCropId = state.userCropId!!,
                    taskName = state.taskName.trim(),
                    description = state.description.ifBlank { null },
                    dueDate = state.dueDate
                )
                scheduler.scheduleForTask(task.id, task.dueDate)
                _form.value = _form.value.copy(isSaving = false)
                onSuccess()
            } catch (t: Throwable) {
                _form.value = _form.value.copy(
                    isSaving = false,
                    error = t.message ?: "Failed to save task"
                )
            }
        }
    }

    fun completeTask(taskId: String) {
        viewModelScope.launch {
            taskRepo.completeTask(taskId)
            scheduler.cancelForTask(taskId)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepo.deleteTask(taskId)
            scheduler.cancelForTask(taskId)
        }
    }
}