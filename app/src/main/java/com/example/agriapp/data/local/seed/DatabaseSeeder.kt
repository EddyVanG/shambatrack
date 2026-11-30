package com.example.agriapp.data.local.seed

import android.content.Context
import com.example.agriapp.data.local.AgriDatabase
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.GrowingStepEntity
import com.example.agriapp.data.local.entity.MarketPriceEntity
import com.example.agriapp.data.local.entity.SyncStateEntity
import com.example.agriapp.data.local.entity.SyncStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseSeeder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AgriDatabase
) {

    private val parser = AssetJsonParser(context)

    /**
     * Idempotent — safe to call on every app launch.
     * Only seeds if the crops table is empty.
     */
    suspend fun seedIfNeeded() {
        val existing = database.cropDao().count()
        if (existing > 0) {
            Timber.d("Database already seeded (%d crops). Skipping.", existing)
            return
        }

        Timber.i("First launch — seeding database")

        seedCrops()
        seedGrowingSteps()
        seedMarketPrices()
        seedSyncState()

        Timber.i("Database seeded successfully")
    }

    private suspend fun seedCrops() {
        val now = System.currentTimeMillis()
        val crops = parser.parseCrops().map { s ->
            CropEntity(
                id = s.id,
                name = s.name,
                type = s.type,
                growingDays = s.growingDays,
                idealTempMin = s.idealTempMin,
                idealTempMax = s.idealTempMax,
                idealRainfallMin = s.idealRainfallMin,
                idealRainfallMax = s.idealRainfallMax,
                soilPhMin = s.soilPhMin,
                soilPhMax = s.soilPhMax,
                spacing = s.spacing,
                seedRate = s.seedRate,
                imageResName = s.imageResName,
                updatedAt = now,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false
            )
        }
        database.cropDao().upsertAll(crops)
        Timber.d("Seeded %d crops", crops.size)
    }

    private suspend fun seedGrowingSteps() {
        val now = System.currentTimeMillis()
        val steps = parser.parseGrowingSteps().map { s ->
            GrowingStepEntity(
                id = s.id,
                cropId = s.cropId,
                weekNumber = s.weekNumber,
                stepName = s.stepName,
                description = s.description,
                inputRequired = s.inputRequired,
                inputQuantity = s.inputQuantity,
                sortOrder = s.sortOrder,
                updatedAt = now,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false
            )
        }
        database.growingStepDao().upsertAll(steps)
        Timber.d("Seeded %d growing steps", steps.size)
    }

    private suspend fun seedMarketPrices() {
        val now = System.currentTimeMillis()
        val prices = parser.parseMarketPrices().map { s ->
            MarketPriceEntity(
                id = s.id,
                cropId = s.cropId,
                year = s.year,
                month = s.month,
                averagePrice = s.averagePrice,
                region = s.region,
                source = s.source,
                updatedAt = now,
                syncStatus = SyncStatus.SYNCED.name,
                isDeleted = false
            )
        }
        database.marketPriceDao().upsertAll(prices)
        Timber.d("Seeded %d market prices", prices.size)
    }

    private suspend fun seedSyncState() {
        val tables = listOf(
            "user_crops", "activity_logs", "sales",
            "scheduled_tasks", "location_data"
        )
        tables.forEach { table ->
            database.syncStateDao().upsert(
                SyncStateEntity(tableName = table, lastSyncAt = 0L)
            )
        }
    }
}