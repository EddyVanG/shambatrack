package com.example.agriapp.core.util

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore by preferencesDataStore(name = "user_prefs")

enum class AppTheme {
    LIGHT,
    DARK,
    SYSTEM
}

data class RegionData(
    val name: String,
    val lat: Double,
    val lon: Double
) {
    val hasValidCoordinates: Boolean
        get() = lat in -90.0..90.0 &&
                lon in -180.0..180.0 &&
                (lat != 0.0 || lon != 0.0) &&
                name.isNotBlank() &&
                !name.equals("Unknown", ignoreCase = true)
}

data class AccessibilitySettings(
    val largeTextEnabled: Boolean = false,
    val highContrastEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true
)

@Singleton
class UserSession @Inject constructor(
    private val context: Context
) {
    enum class SyncStatus { IDLE, SYNCING, SUCCESS, ERROR, OFFLINE }

    private val _syncState = MutableStateFlow(SyncStatus.IDLE)
    val syncState: StateFlow<SyncStatus> = _syncState.asStateFlow()

    fun updateSyncState(status: SyncStatus) {
        _syncState.value = status
    }

    private val _userId = MutableStateFlow(LOCAL_USER_ID)
    val userId: StateFlow<String> = _userId.asStateFlow()

    private val _email = MutableStateFlow<String?>(null)
    val email: StateFlow<String?> = _email.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _region = MutableStateFlow(RegionData("Unknown", 0.0, 0.0))
    val region: StateFlow<RegionData> = _region.asStateFlow()

    private val _themePreference = MutableStateFlow(AppTheme.SYSTEM)
    val themePreference: StateFlow<AppTheme> = _themePreference.asStateFlow()

    private val _accessibilitySettings = MutableStateFlow(AccessibilitySettings())
    val accessibilitySettings: StateFlow<AccessibilitySettings> = _accessibilitySettings.asStateFlow()

    suspend fun updateTheme(theme: AppTheme) {
        _themePreference.value = theme
        context.dataStore.edit { prefs ->
            prefs[APP_THEME] = theme.name
        }
    }

    suspend fun updateAccessibility(
        largeText: Boolean? = null,
        highContrast: Boolean? = null,
        hapticFeedback: Boolean? = null
    ) {
        val current = _accessibilitySettings.value
        val updated = AccessibilitySettings(
            largeTextEnabled = largeText ?: current.largeTextEnabled,
            highContrastEnabled = highContrast ?: current.highContrastEnabled,
            hapticFeedbackEnabled = hapticFeedback ?: current.hapticFeedbackEnabled
        )
        context.dataStore.edit { prefs ->
            prefs[A11Y_LARGE_TEXT] = updated.largeTextEnabled
            prefs[A11Y_HIGH_CONTRAST] = updated.highContrastEnabled
            prefs[A11Y_HAPTIC_FEEDBACK] = updated.hapticFeedbackEnabled
        }
        _accessibilitySettings.value = updated
    }

    suspend fun setUser(
        id: String,
        email: String?,
        isAdmin: Boolean = false,
        fullAddress: String = "Unknown",
        exactLat: Double? = null,
        exactLon: Double? = null
    ) {
        val latitude = exactLat ?: 0.0
        val longitude = exactLon ?: 0.0

        _userId.value = id
        _email.value = email
        _isAdmin.value = isAdmin

        context.dataStore.edit { prefs ->
            prefs[USER_ID] = id
            prefs[USER_EMAIL] = email ?: ""
            prefs[USER_IS_ADMIN] = isAdmin.toString()
            prefs[USER_ADDRESS] = fullAddress.ifBlank { "Unknown" }
            prefs[USER_LAT] = latitude.toString()
            prefs[USER_LON] = longitude.toString()
        }

        _region.value = RegionData(
            name = fullAddress.ifBlank { "Unknown" },
            lat = latitude,
            lon = longitude
        )

        Log.d(LOCATION_DEBUG, "User session saved: $fullAddress, $latitude, $longitude")
    }

    suspend fun saveGuestLocation(address: String, lat: Double, lon: Double) {
        validateCoordinates(lat, lon)

        context.dataStore.edit { prefs ->
            prefs[GUEST_LOCATION] = address
            prefs[GUEST_LAT] = lat.toString()
            prefs[GUEST_LON] = lon.toString()
        }

        _region.value = RegionData(address, lat, lon)
        Log.d(LOCATION_DEBUG, "Guest location saved: $address, $lat, $lon")
    }

    suspend fun updateAuthenticatedLocation(address: String, lat: Double, lon: Double) {
        validateCoordinates(lat, lon)

        val currentId = _userId.value
        require(currentId != LOCAL_USER_ID) {
            "No authenticated account is available to update."
        }

        context.dataStore.edit { prefs ->
            prefs[USER_ADDRESS] = address
            prefs[USER_LAT] = lat.toString()
            prefs[USER_LON] = lon.toString()
        }

        _region.value = RegionData(address, lat, lon)
        Log.d(LOCATION_DEBUG, "Authenticated location saved locally: $address, $lat, $lon")
    }

    suspend fun loadSession() {
        val prefs = context.dataStore.data.first()
        _accessibilitySettings.value = AccessibilitySettings(
            largeTextEnabled = prefs[A11Y_LARGE_TEXT] ?: false,
            highContrastEnabled = prefs[A11Y_HIGH_CONTRAST] ?: false,
            hapticFeedbackEnabled = prefs[A11Y_HAPTIC_FEEDBACK] ?: true
        )

        val savedThemeName = prefs[APP_THEME]
        _themePreference.value = try {
            if (!savedThemeName.isNullOrBlank()) AppTheme.valueOf(savedThemeName) else AppTheme.SYSTEM
        } catch (e: Exception) {
            AppTheme.SYSTEM
        }

        val savedId = prefs[USER_ID]

        if (!savedId.isNullOrBlank()) {
            _userId.value = savedId
            _email.value = prefs[USER_EMAIL]?.ifBlank { null }
            _isAdmin.value = prefs[USER_IS_ADMIN] == "true"

            val latitude = prefs[USER_LAT]?.toDoubleOrNull() ?: 0.0
            val longitude = prefs[USER_LON]?.toDoubleOrNull() ?: 0.0
            val address = prefs[USER_ADDRESS] ?: "Unknown"

            _region.value = RegionData(address, latitude, longitude)
            Log.d(LOCATION_DEBUG, "Registered session restored: $address, $latitude, $longitude")
        } else {
            _userId.value = LOCAL_USER_ID
            _email.value = null
            _isAdmin.value = false

            val guestAddress = prefs[GUEST_LOCATION]
            if (!guestAddress.isNullOrBlank()) {
                val latitude = prefs[GUEST_LAT]?.toDoubleOrNull() ?: 0.0
                val longitude = prefs[GUEST_LON]?.toDoubleOrNull() ?: 0.0
                _region.value = RegionData(guestAddress, latitude, longitude)
                Log.d(LOCATION_DEBUG, "Guest session restored: $guestAddress, $latitude, $longitude")
            } else {
                _region.value = RegionData("Unknown", 0.0, 0.0)
                Log.d(LOCATION_DEBUG, "No saved location found.")
            }
        }
    }

    fun currentUserId(): String = _userId.value

    fun currentRegion(): RegionData = _region.value

    suspend fun clear() {
        context.dataStore.edit { prefs ->
            prefs.remove(USER_ID)
            prefs.remove(USER_EMAIL)
            prefs.remove(USER_IS_ADMIN)
            prefs.remove(USER_ADDRESS)
            prefs.remove(USER_LAT)
            prefs.remove(USER_LON)
        }

        _userId.value = LOCAL_USER_ID
        _email.value = null
        _isAdmin.value = false

        val prefs = context.dataStore.data.first()
        val guestAddress = prefs[GUEST_LOCATION]
        if (!guestAddress.isNullOrBlank()) {
            _region.value = RegionData(
                guestAddress,
                prefs[GUEST_LAT]?.toDoubleOrNull() ?: 0.0,
                prefs[GUEST_LON]?.toDoubleOrNull() ?: 0.0
            )
        } else {
            _region.value = RegionData("Unknown", 0.0, 0.0)
        }
    }

    private fun validateCoordinates(lat: Double, lon: Double) {
        require(lat in -90.0..90.0) { "Invalid latitude: $lat" }
        require(lon in -180.0..180.0) { "Invalid longitude: $lon" }
        require(lat != 0.0 || lon != 0.0) { "Location coordinates are missing." }
    }

    companion object {
        const val LOCAL_USER_ID = "local_user"
        private const val LOCATION_DEBUG = "LOCATION_DEBUG"

        private val USER_ID = stringPreferencesKey("user_id")
        private val USER_EMAIL = stringPreferencesKey("user_email")
        private val USER_IS_ADMIN = stringPreferencesKey("user_is_admin")
        private val USER_ADDRESS = stringPreferencesKey("user_address")
        private val USER_LAT = stringPreferencesKey("user_lat")
        private val USER_LON = stringPreferencesKey("user_lon")
        private val GUEST_LOCATION = stringPreferencesKey("guest_location")
        private val GUEST_LAT = stringPreferencesKey("guest_lat")
        private val GUEST_LON = stringPreferencesKey("guest_lon")
        private val APP_THEME = stringPreferencesKey("app_theme")
        private val A11Y_LARGE_TEXT = booleanPreferencesKey("a11y_large_text")
        private val A11Y_HIGH_CONTRAST = booleanPreferencesKey("a11y_high_contrast")
        private val A11Y_HAPTIC_FEEDBACK = booleanPreferencesKey("a11y_haptic_feedback")
    }
}
