package com.example.agriapp.ui.screens.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.data.repository.AiRepository
import com.example.agriapp.domain.ai.AdviceItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AiUiState(
    val isLoading: Boolean = false,
    val adviceList: List<AdviceItem> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class AiViewModel @Inject constructor(
    private val aiRepo: AiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun fetchAdvice(userCropId: String) {
        viewModelScope.launch {
            _uiState.value = AiUiState(isLoading = true)
            try {
                val advice = aiRepo.getCombinedAdvice(userCropId)
                _uiState.value = AiUiState(isLoading = false, adviceList = advice)
            } catch (e: Exception) {
                _uiState.value = AiUiState(isLoading = false, error = e.message ?: "Failed to load advice")
            }
        }
    }
}