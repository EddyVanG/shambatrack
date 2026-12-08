package com.example.agriapp.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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
    val county: String = "",
    val constituency: String = "",
    val ward: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val isSubmitting: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    private val userSession: UserSession
) : ViewModel() {

    private val _loginState = MutableStateFlow(AuthFormState())
    val loginState: StateFlow<AuthFormState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(AuthFormState())
    val registerState: StateFlow<AuthFormState> = _registerState.asStateFlow()

    fun onLoginEmailChanged(value: String) {
        _loginState.value = _loginState.value.copy(email = value, error = null)
    }

    fun onLoginPasswordChanged(value: String) {
        _loginState.value = _loginState.value.copy(password = value, error = null)
    }

    fun submitLogin(
        onSuccess: () -> Unit,
        onLocationRequired: () -> Unit
    ) {
        val state = _loginState.value

        if (state.email.isBlank() || !state.email.contains("@")) {
            _loginState.value = state.copy(error = "Enter a valid email")
            return
        }
        if (state.password.length < 6) {
            _loginState.value = state.copy(error = "Password must be at least 6 characters")
            return
        }

        viewModelScope.launch {
            _loginState.value = state.copy(isSubmitting = true, error = null)
            try {
                authRepo.signIn(state.email.trim(), state.password)
                    .onSuccess {
                        _loginState.value = _loginState.value.copy(
                            isSubmitting = false,
                            error = null
                        )
                        if (userSession.currentRegion().hasValidCoordinates) {
                            onSuccess()
                        } else {
                            onLocationRequired()
                        }
                    }
                    .onFailure { exception ->
                        _loginState.value = _loginState.value.copy(
                            isSubmitting = false,
                            error = exception.message ?: "Login failed"
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _loginState.value = _loginState.value.copy(
                    isSubmitting = false,
                    error = e.message ?: "An unexpected login error occurred"
                )
            }
        }
    }

    /**
     * The same Location Setup screen serves both account holders and guests.
     * Authenticated users save coordinates to Supabase and local session;
     * guests save them only to guest preferences.
     */
    fun saveFarmLocation(
        address: String,
        lat: Double,
        lon: Double,
        onSuccess: (isAuthenticatedUser: Boolean) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                require(address.isNotBlank()) { "Enter a name for your farm location." }

                val isAuthenticated = userSession.currentUserId() != UserSession.LOCAL_USER_ID
                if (isAuthenticated) {
                    authRepo.updateAuthenticatedLocation(address, lat, lon)
                        .getOrElse { throw it }

                    userSession.updateAuthenticatedLocation(
                        address = address,
                        lat = lat,
                        lon = lon
                    )
                } else {
                    userSession.saveGuestLocation(
                        address = address,
                        lat = lat,
                        lon = lon
                    )
                }

                onSuccess(isAuthenticated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e.message ?: "Unable to save your location")
            }
        }
    }

    fun onRegisterEmailChanged(value: String) {
        _registerState.value = _registerState.value.copy(email = value, error = null)
    }

    fun onRegisterPasswordChanged(value: String) {
        _registerState.value = _registerState.value.copy(password = value, error = null)
    }

    fun onRegisterConfirmChanged(value: String) {
        _registerState.value = _registerState.value.copy(confirmPassword = value, error = null)
    }

    fun onRegisterNameChanged(value: String) {
        _registerState.value = _registerState.value.copy(displayName = value, error = null)
    }

    fun onRegisterLocationChanged(
        county: String,
        constituency: String,
        ward: String,
        lat: Double,
        lon: Double
    ) {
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
            _registerState.value = state.copy(error = "Password must be at least 6 characters")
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
            try {
                authRepo.signUp(
                    email = state.email.trim(),
                    password = state.password,
                    displayName = state.displayName.trim(),
                    county = state.county,
                    constituency = state.constituency,
                    ward = state.ward,
                    lat = state.latitude,
                    lon = state.longitude
                ).onSuccess {
                    _registerState.value = _registerState.value.copy(
                        isSubmitting = false,
                        error = null
                    )
                    onSuccess()
                }.onFailure { exception ->
                    _registerState.value = _registerState.value.copy(
                        isSubmitting = false,
                        error = exception.message ?: "Registration failed"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _registerState.value = _registerState.value.copy(
                    isSubmitting = false,
                    error = e.message ?: "An unexpected registration error occurred"
                )
            }
        }
    }
}
