package com.example.agriapp.data.repository

import com.example.agriapp.core.util.UserSession
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthState {
    data object Unknown : AuthState
    data object NotLoggedIn : AuthState
    data class LoggedIn(val userId: String, val email: String?, val isAdmin: Boolean) : AuthState
}

@Serializable
data class UserProfile(
    val id: String,
    val email: String?,
    val role: String?,
    val county: String? = null,
    val constituency: String? = null,
    val ward: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Singleton
class AuthRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val userSession: UserSession,
    private val startupSyncManager: StartupSyncManager
) {
    fun isLoggedIn(): Boolean = supabase.auth.currentSessionOrNull() != null

    suspend fun signIn(email: String, password: String): Result<String> = runCatching {
        supabase.auth.signInWith(Email) {
            this.email = email.trim().lowercase()
            this.password = password
        }
        val user = supabase.auth.currentUserOrNull() ?: error("No user returned")

        val profile = supabase.from("profiles")
            .select { filter { eq("id", user.id) } }
            .decodeSingleOrNull<UserProfile>()

        val isAdmin = profile?.role == "admin"

        // Combine Ward, Constituency, County into a single string for the session
        val fullAddress = listOfNotNull(profile?.ward, profile?.constituency, profile?.county)
            .joinToString(", ")
            .ifEmpty { "Nairobi" }

        userSession.setUser(
            id = user.id,
            email = user.email,
            isAdmin = isAdmin,
            fullAddress = fullAddress,
            exactLat = profile?.latitude,
            exactLon = profile?.longitude
        )

        startupSyncManager.claimLocalData()
        user.id
    }

    suspend fun signUp(
        email: String,
        password: String,
        displayName: String,
        county: String,
        constituency: String,
        ward: String,
        lat: Double,
        lon: Double
    ): Result<String> = runCatching {
        supabase.auth.signUpWith(Email) {
            this.email = email.trim().lowercase()
            this.password = password
            this.data = buildJsonObject {
                put("display_name", JsonPrimitive(displayName))
                put("county", JsonPrimitive(county))
                put("constituency", JsonPrimitive(constituency))
                put("ward", JsonPrimitive(ward))
                put("latitude", JsonPrimitive(lat))
                put("longitude", JsonPrimitive(lon))
            }
        }
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            val fullAddress = listOfNotNull(ward.ifBlank { null }, constituency.ifBlank { null }, county)
                .joinToString(", ")

            userSession.setUser(
                id = user.id,
                email = user.email,
                isAdmin = false,
                fullAddress = fullAddress,
                exactLat = lat,
                exactLon = lon
            )
            startupSyncManager.claimLocalData()
        }
        user?.id ?: ""
    }

    suspend fun signOut() {
        try {
            supabase.auth.signOut()
        } catch (t: Throwable) {
            Timber.e(t, "Sign-out failed")
        } finally {
            userSession.clear()
        }
    }
}