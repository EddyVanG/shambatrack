package com.example.agriapp.data.repository

// Note the corrected imports!
import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.AgriDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StartupSyncManager @Inject constructor(
    private val db: AgriDatabase, // Changed from AppDatabase
    private val userSession: UserSession // Changed from data.local.UserSession
) {
    suspend fun claimLocalData() = withContext(Dispatchers.IO) {
        val newUserId = userSession.currentUserId()

        if (newUserId != "local_user" && newUserId.isNotBlank()) {
            // Update the userId for any offline data to the new cloud UUID
            db.openHelper.writableDatabase.execSQL(
                "UPDATE user_crops SET userId = ?, syncStatus = 'PENDING' WHERE userId = 'local_user'",
                arrayOf(newUserId)
            )

            // TODO: When you add sync to tasks, costs, and sales later,
            // add the same SQL UPDATE queries for those tables here.
        }
    }
}