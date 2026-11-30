package com.example.agriapp.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthFormState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val displayName: String = "",
    // Location Fields
    val county: String = "",
    val constituency: String = "",
    val ward: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    // UI State
    val isSubmitting: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepo: AuthRepository
) : ViewModel() {

    private val _loginState = MutableStateFlow(AuthFormState())
    val loginState: StateFlow<AuthFormState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(AuthFormState())
    val registerState: StateFlow<AuthFormState> = _registerState.asStateFlow()

    fun onLoginEmailChanged(v: String) { _loginState.value = _loginState.value.copy(email = v, error = null) }
    fun onLoginPasswordChanged(v: String) { _loginState.value = _loginState.value.copy(password = v, error = null) }

    fun submitLogin(onSuccess: () -> Unit) {
        val state = _loginState.value
        if (state.email.isBlank() || !state.email.contains("@")) {
            _loginState.value = state.copy(error = "Enter a valid email")
            return
        }
        if (state.password.length < 6) {
            _loginState.value = state.copy(error = "Password must be at least 6 chars")
            return
        }

        viewModelScope.launch {
            _loginState.value = state.copy(isSubmitting = true, error = null)
            authRepo.signIn(state.email, state.password)
                .onSuccess {
                    _loginState.value = _loginState.value.copy(isSubmitting = false)
                    onSuccess()
                }
                .onFailure {
                    _loginState.value = _loginState.value.copy(isSubmitting = false, error = it.message ?: "Login failed")
                }
        }
    }

    fun onRegisterEmailChanged(v: String) { _registerState.value = _registerState.value.copy(email = v, error = null) }
    fun onRegisterPasswordChanged(v: String) { _registerState.value = _registerState.value.copy(password = v, error = null) }
    fun onRegisterConfirmChanged(v: String) { _registerState.value = _registerState.value.copy(confirmPassword = v, error = null) }
    fun onRegisterNameChanged(v: String) { _registerState.value = _registerState.value.copy(displayName = v, error = null) }

    // UPDATED: Now accepts the cascaded location data and exact coordinates
    fun onRegisterLocationChanged(county: String, constituency: String, ward: String, lat: Double, lon: Double) {
        _registerState.value = _registerState.value.copy(
            county = county,
            constituency = constituency,
            ward = ward,
            latitude = lat,
            longitude = lon,
            error = null
        )
    }

    fun submitRegister(onSuccess: () -> Unit) {
        val state = _registerState.value
        if (state.displayName.isBlank()) {
            _registerState.value = state.copy(error = "Enter your name")
            return
        }
        if (state.email.isBlank() || !state.email.contains("@")) {
            _registerState.value = state.copy(error = "Enter a valid email")
            return
        }
        if (state.password.length < 6) {
            _registerState.value = state.copy(error = "Password must be at least 6 chars")
            return
        }
        if (state.password != state.confirmPassword) {
            _registerState.value = state.copy(error = "Passwords do not match")
            return
        }
        if (state.county.isBlank()) {
            _registerState.value = state.copy(error = "Please select your location")
            return
        }

        viewModelScope.launch {
            _registerState.value = state.copy(isSubmitting = true, error = null)

            authRepo.signUp(
                email = state.email,
                password = state.password,
                displayName = state.displayName,
                county = state.county,
                constituency = state.constituency,
                ward = state.ward,
                lat = state.latitude,
                lon = state.longitude
            ).onSuccess {
                _registerState.value = _registerState.value.copy(isSubmitting = false)
                onSuccess()
            }.onFailure {
                _registerState.value = _registerState.value.copy(isSubmitting = false, error = it.message ?: "Registration failed")
            }
        }
    }
}