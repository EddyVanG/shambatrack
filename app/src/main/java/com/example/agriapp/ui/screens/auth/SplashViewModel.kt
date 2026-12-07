package com.example.agriapp.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.UserSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val userSession: UserSession
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _hasValidLocation = MutableStateFlow(false)
    val hasValidLocation: StateFlow<Boolean> = _hasValidLocation.asStateFlow()

    init {
        viewModelScope.launch {
            userSession.loadSession()
            _isLoggedIn.value =
                userSession.currentUserId() != UserSession.LOCAL_USER_ID
            _hasValidLocation.value =
                userSession.currentRegion().hasValidCoordinates
            _isReady.value = true
        }
    }
}
