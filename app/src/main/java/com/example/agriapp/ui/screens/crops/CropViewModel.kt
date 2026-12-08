package com.example.agriapp.ui.screens.crops

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.repository.CropRepository
import com.example.agriapp.data.repository.UserCropRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CropFormState(
    val userCropId: String? = null,
    val selectedCropId: String? = null,
    val displayName: String = "",
    val startDate: Long = System.currentTimeMillis(),
    val notes: String = "",
    val isSaving: Boolean = false,
    val isEditing: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class CropViewModel @Inject constructor(
    private val cropRepo: CropRepository,
    private val userCropRepo: UserCropRepository,
    private val userSession: UserSession // <-- Injected to trigger updates if user changes
) : ViewModel() {

    val syncState: StateFlow<UserSession.SyncStatus> = userSession.syncState

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _listError = MutableStateFlow<String?>(null)
    val listError: StateFlow<String?> = _listError.asStateFlow()

    // Use flatMapLatest to re-query if the User ID changes (e.g., guest logs in)
    val allUserCrops: StateFlow<List<UserCropEntity>> = userSession.userId
        .flatMapLatest { _ ->
            userCropRepo.getUserCrops()
                .onEach {
                    _isLoading.value = false
                    _listError.value = null
                }
                .catch { throwable ->
                    _isLoading.value = false
                    _listError.value = throwable.message ?: "Unable to load your crops."
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val masterCrops: StateFlow<List<CropEntity>> = cropRepo.getAllCrops()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val masterCropsById: StateFlow<Map<String, CropEntity>> = masterCrops
        .map { crops -> crops.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _formState = MutableStateFlow(CropFormState())
    val formState: StateFlow<CropFormState> = _formState.asStateFlow()

    private val _detailCrop = MutableStateFlow<UserCropEntity?>(null)
    val detailCrop: StateFlow<UserCropEntity?> = _detailCrop.asStateFlow()

    private val _detailCropMaster = MutableStateFlow<CropEntity?>(null)
    val detailCropMaster: StateFlow<CropEntity?> = _detailCropMaster.asStateFlow()

    fun loadForEdit(userCropId: String?) {
        if (userCropId.isNullOrBlank()) {
            _formState.value = CropFormState(isEditing = false)
            return
        }
        viewModelScope.launch {
            val existing = userCropRepo.getUserCrop(userCropId)
            _formState.value = if (existing != null) {
                CropFormState(
                    userCropId = existing.id,
                    selectedCropId = existing.cropId,
                    displayName = existing.displayName,
                    startDate = existing.startDate,
                    notes = existing.notes.orEmpty(),
                    isEditing = true
                )
            } else {
                CropFormState(isEditing = false)
            }
        }
    }

    fun onCropSelected(cropId: String) {
        val current = _formState.value
        val suggestedName = if (current.displayName.isBlank()) {
            masterCrops.value.find { it.id == cropId }?.name ?: ""
        } else current.displayName

        _formState.value = current.copy(
            selectedCropId = cropId,
            displayName = suggestedName,
            error = null
        )
    }

    fun onNameChanged(name: String) {
        _formState.value = _formState.value.copy(displayName = name, error = null)
    }

    fun onDateChanged(dateMillis: Long) {
        _formState.value = _formState.value.copy(startDate = dateMillis, error = null)
    }

    fun onNotesChanged(notes: String) {
        _formState.value = _formState.value.copy(notes = notes)
    }

    fun save(onSuccess: () -> Unit) {
        val state = _formState.value
        if (state.selectedCropId.isNullOrBlank()) {
            _formState.value = state.copy(error = "Please select a crop")
            return
        }
        if (state.displayName.isBlank()) {
            _formState.value = state.copy(error = "Please enter a name")
            return
        }

        viewModelScope.launch {
            _formState.value = state.copy(isSaving = true, error = null)
            try {
                if (state.isEditing && state.userCropId != null) {
                    val existing = userCropRepo.getUserCrop(state.userCropId)
                    if (existing != null) {
                        userCropRepo.updateUserCrop(
                            existing.copy(
                                displayName = state.displayName.trim(),
                                startDate = state.startDate,
                                notes = state.notes.ifBlank { null }
                            )
                        )
                    }
                } else {
                    userCropRepo.createUserCrop(
                        cropId = state.selectedCropId!!,
                        displayName = state.displayName.trim(),
                        startDate = state.startDate,
                        notes = state.notes.ifBlank { null }
                    )
                }
                _formState.value = _formState.value.copy(isSaving = false)
                onSuccess()
            } catch (t: Throwable) {
                _formState.value = _formState.value.copy(
                    isSaving = false,
                    error = t.message ?: "Failed to save"
                )
            }
        }
    }

    fun clearError() {
        _formState.value = _formState.value.copy(error = null)
    }

    fun loadDetail(userCropId: String) {
        viewModelScope.launch {
            val userCrop = userCropRepo.getUserCrop(userCropId)
            _detailCrop.value = userCrop
            if (userCrop != null) {
                _detailCropMaster.value = cropRepo.getCrop(userCrop.cropId)
            }
        }
    }

    fun deleteUserCrop(id: String) {
        viewModelScope.launch {
            try {
                userCropRepo.deleteUserCrop(id)
            } catch (t: Throwable) {
                _listError.value = t.message ?: "Failed to delete crop."
            }
        }
    }

    fun clearListError() {
        _listError.value = null
    }
}