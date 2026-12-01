package com.example.agriapp.data.repository

import com.example.agriapp.core.util.UserSession
import com.example.agriapp.data.local.AgriDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StartupSyncManager @Inject constructor(
    private val db: AgriDatabase,
    private val userSession: UserSession
) {
    suspend fun claimLocalData() = withContext(Dispatchers.IO) {
        val newUserId = userSession.currentUserId()

        if (newUserId != "local_user" && newUserId.isNotBlank()) {
            // Update the userId for any offline user crops to the new cloud UUID
            db.openHelper.writableDatabase.execSQL(
                "UPDATE user_crops SET userId = ?, syncStatus = 'PENDING' WHERE userId = 'local_user'",
                arrayOf(newUserId)
            )
            // Ensure associated child logs, sales, and tasks are also marked PENDING for sync
            db.openHelper.writableDatabase.execSQL(
                "UPDATE activity_logs SET syncStatus = 'PENDING' WHERE userCropId IN (SELECT id FROM user_crops WHERE userId = ?)",
                arrayOf(newUserId)
            )
            db.openHelper.writableDatabase.execSQL(
                "UPDATE sales SET syncStatus = 'PENDING' WHERE userCropId IN (SELECT id FROM user_crops WHERE userId = ?)",
                arrayOf(newUserId)
            )
            db.openHelper.writableDatabase.execSQL(
                "UPDATE scheduled_tasks SET syncStatus = 'PENDING' WHERE userCropId IN (SELECT id FROM user_crops WHERE userId = ?)",
                arrayOf(newUserId)
            )
        }
    }
}