package com.example.agriapp.data.sync

import com.example.agriapp.core.util.DeviceIdProvider
import com.example.agriapp.core.util.UuidProvider
import com.example.agriapp.data.local.dao.OutboxDao
import com.example.agriapp.data.local.entity.OutboxEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OutboxWriter @Inject constructor(
    private val outboxDao: OutboxDao,
    private val deviceIdProvider: DeviceIdProvider
) {

    @PublishedApi
    internal val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @PublishedApi
    internal val outboxWriterDao = outboxDao

    enum class Operation { INSERT, UPDATE, DELETE }

    suspend inline fun <reified T> enqueue(
        entityType: String,
        entityLocalId: String,
        operation: Operation,
        payload: T
    ) {
        val payloadJson = json.encodeToString(payload)
        outboxWriterDao.insert(
            OutboxEntity(
                id = UuidProvider.newId(),
                entityType = entityType,
                entityLocalId = entityLocalId,
                operation = operation.name,
                payloadJson = payloadJson
            )
        )
    }

    fun currentDeviceId(): String = deviceIdProvider.getOrCreate()
}