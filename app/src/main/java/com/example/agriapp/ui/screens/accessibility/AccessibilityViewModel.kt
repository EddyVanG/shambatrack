package com.example.agriapp.ui.screens.accessibility

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.AccessibilitySettings
import com.example.agriapp.core.util.UserSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AccessibilityViewModel @Inject constructor(
    private val userSession: UserSession
) : ViewModel() {

    val settings: StateFlow<AccessibilitySettings> = userSession.accessibilitySettings

    fun setLargeText(enabled: Boolean) {
        viewModelScope.launch {
            userSession.updateAccessibility(largeText = enabled)
        }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch {
            userSession.updateAccessibility(highContrast = enabled)
        }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            userSession.updateAccessibility(hapticFeedback = enabled)
        }
    }
}
