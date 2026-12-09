package com.example.agriapp.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.AppTheme
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val userSession: UserSession
) : ViewModel() {

    val isAdmin = userSession.isAdmin
    val email = userSession.email
    val themePreference = userSession.themePreference

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            userSession.updateTheme(theme)
        }
    }

    fun signOut(onSuccess: () -> Unit) {
        viewModelScope.launch {
            authRepo.signOut()
            onSuccess()
        }
    }
}
