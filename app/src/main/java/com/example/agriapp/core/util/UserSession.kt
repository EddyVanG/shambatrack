package com.example.agriapp.core.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class RegionData(val name: String, val lat: Double, val lon: Double)

@Singleton
class UserSession @Inject constructor() {
    private val _userId = MutableStateFlow(LOCAL_USER_ID)
    val userId: StateFlow<String> = _userId.asStateFlow()

    private val _email = MutableStateFlow<String?>(null)
    val email: StateFlow<String?> = _email.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    // Stores the full address (e.g., "Kitisuru, Westlands, Nairobi") and exact coords
    private val _region = MutableStateFlow(RegionData("Nairobi", -1.286389, 36.817223))
    val region: StateFlow<RegionData> = _region.asStateFlow()

    fun currentUserId(): String = _userId.value
    fun currentRegion(): RegionData = _region.value

    fun setUser(
        id: String,
        email: String?,
        isAdmin: Boolean = false,
        fullAddress: String = "Nairobi",
        exactLat: Double? = null,
        exactLon: Double? = null
    ) {
        _userId.value = id
        _email.value = email
        _isAdmin.value = isAdmin

        // Extract county for default fallback if exact coords are missing
        val county = fullAddress.split(",").lastOrNull()?.trim() ?: "Nairobi"
        val coords = KenyaLocationData.getDefaultCoords(county)

        _region.value = RegionData(
            name = fullAddress,
            lat = exactLat ?: coords.first,
            lon = exactLon ?: coords.second
        )
    }

    fun clear() {
        _userId.value = LOCAL_USER_ID
        _email.value = null
        _isAdmin.value = false
        _region.value = RegionData("Nairobi", -1.286389, 36.817223)
    }

    companion object {
        const val LOCAL_USER_ID = "local_user"
    }
}