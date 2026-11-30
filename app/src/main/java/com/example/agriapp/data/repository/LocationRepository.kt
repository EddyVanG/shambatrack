package com.example.agriapp.data.repository

import com.example.agriapp.core.util.UserSession
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.dao.LocationDataDao
import com.example.agriapp.data.local.entity.LocationDataEntity
import com.example.agriapp.data.local.entity.SyncStatus
import com.example.agriapp.data.sync.OutboxWriter
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRepository @Inject constructor(
    private val locationDao: LocationDataDao,
    private val userSession: UserSession,
    private val outboxWriter: OutboxWriter
) {

    fun getLocationFlow(): Flow<LocationDataEntity?> =
        locationDao.getLocationFlow(userSession.currentUserId())

    suspend fun getCurrentLocation(): LocationDataEntity? =
        locationDao.getLocationForUser(userSession.currentUserId())

    suspend fun saveLocation(
        latitude: Double,
        longitude: Double,
        regionName: String,
        county: String?,
        isManual: Boolean
    ) {
        val now = System.currentTimeMillis()
        val entity = LocationDataEntity(
            id = UuidProvider.newId(),
            userId = userSession.currentUserId(),
            latitude = latitude,
            longitude = longitude,
            regionName = regionName,
            county = county,
            lastUpdated = now,
            isManual = isManual,
            syncStatus = SyncStatus.PENDING.name,
            isDeleted = false
        )
        locationDao.upsert(entity)
        outboxWriter.enqueue("LocationData", entity.id, OutboxWriter.Operation.INSERT, entity)
    }
}