package com.example.agriapp.ui.screens.costs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.constants.CategoryConstants
import com.example.agriapp.data.repository.ActivityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CostFormState(
    val activityName: String = "",
    val activityType: String = CategoryConstants.ACTIVITY_OTHER,
    val category: String = CategoryConstants.OTHER,
    val costText: String = "",
    val date: Long = System.currentTimeMillis(),
    val notes: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val savedSuccessfully: Boolean = false
)

@HiltViewModel
class CostViewModel @Inject constructor(
    private val activityRepo: ActivityRepository
) : ViewModel() {

    private val _form = MutableStateFlow(CostFormState())
    val form: StateFlow<CostFormState> = _form.asStateFlow()

    fun onNameChanged(v: String) = _form.update { it.copy(activityName = v, error = null) }
    fun onActivityTypeChanged(v: String) = _form.update { it.copy(activityType = v, error = null) }
    fun onCategoryChanged(v: String) = _form.update { it.copy(category = v, error = null) }
    fun onCostChanged(v: String) = _form.update { it.copy(costText = v, error = null) }
    fun onDateChanged(v: Long) = _form.update { it.copy(date = v, error = null) }
    fun onNotesChanged(v: String) = _form.update { it.copy(notes = v) }
    fun clearError() = _form.update { it.copy(error = null) }

    fun save(userCropId: String) {
        val state = _form.value
        if (state.activityName.isBlank()) {
            _form.value = state.copy(error = "Please enter what you did")
            return
        }
        val cost = state.costText.toDoubleOrNull()
        if (cost == null || cost < 0) {
            _form.value = state.copy(error = "Please enter a valid amount (0 if free)")
            return
        }

        viewModelScope.launch {
            _form.value = state.copy(isSaving = true, error = null)
            try {
                activityRepo.logActivity(
                    userCropId = userCropId,
                    activityName = state.activityName.trim(),
                    activityType = state.activityType,
                    category = state.category,
                    cost = cost,
                    date = state.date,
                    notes = state.notes.ifBlank { null }
                )
                _form.value = _form.value.copy(
                    isSaving = false,
                    savedSuccessfully = true
                )
            } catch (t: Throwable) {
                _form.value = _form.value.copy(
                    isSaving = false,
                    error = t.message ?: "Failed to save"
                )
            }
        }
    }

    private inline fun MutableStateFlow<CostFormState>.update(block: (CostFormState) -> CostFormState) {
        value = block(value)
    }
}