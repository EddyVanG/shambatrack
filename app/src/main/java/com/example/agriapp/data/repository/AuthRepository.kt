package com.example.agriapp.data.repository

import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.sync.SyncScheduler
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
    val region: String? = null,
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
    private val startupSyncManager: StartupSyncManager,
    private val syncScheduler: SyncScheduler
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

        val isAdmin = profile?.role.equals("admin", ignoreCase = true)

        // Older profiles may only have the region column populated. Do not
        // replace that county value with a guessed location such as Nairobi.
        val fullAddress = listOfNotNull(
            profile?.ward?.takeIf { it.isNotBlank() },
            profile?.constituency?.takeIf { it.isNotBlank() },
            profile?.county?.takeIf { it.isNotBlank() }
        ).joinToString(", ").ifBlank {
            profile?.region?.takeIf { it.isNotBlank() } ?: "Unknown"
        }

        userSession.setUser(
            id = user.id,
            email = user.email,
            isAdmin = isAdmin,
            fullAddress = fullAddress,
            exactLat = profile?.latitude,
            exactLon = profile?.longitude
        )

        startupSyncManager.claimLocalData()
        syncScheduler.scheduleSync()
        user.id
    }

    /**
     * Saves only the GPS coordinates. The existing region/county fields are
     * deliberately left unchanged.
     */
    suspend fun updateAuthenticatedLocation(lat: Double, lon: Double): Result<Unit> =
        runCatching {
            require(lat in -90.0..90.0) { "Invalid latitude." }
            require(lon in -180.0..180.0) { "Invalid longitude." }
            require(lat != 0.0 || lon != 0.0) { "Location coordinates are missing." }

            val user = supabase.auth.currentUserOrNull()
                ?: error("Your session has expired. Please sign in again.")

            supabase.from("profiles").update(
                {
                    set("latitude", lat)
                    set("longitude", lon)
                }
            ) {
                filter {
                    eq("id", user.id)
                }
            }
            Unit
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
            val fullAddress = listOf(ward, constituency, county)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { county }

            userSession.setUser(
                id = user.id,
                email = user.email,
                isAdmin = false,
                fullAddress = fullAddress,
                exactLat = lat,
                exactLon = lon
            )
            startupSyncManager.claimLocalData()
            syncScheduler.scheduleSync()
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
