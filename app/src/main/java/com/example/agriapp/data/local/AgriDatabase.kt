package com.example.agriapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.agriapp.data.local.dao.ActivityLogDao
import com.example.agriapp.data.local.dao.AiAdviceCacheDao
import com.example.agriapp.data.local.dao.CropDao
import com.example.agriapp.data.local.dao.GrowingStepDao
import com.example.agriapp.data.local.dao.LocationDataDao
import com.example.agriapp.data.local.dao.MarketPriceDao
import com.example.agriapp.data.local.dao.OutboxDao
import com.example.agriapp.data.local.dao.PriceForecastDao
import com.example.agriapp.data.local.dao.SaleDao
import com.example.agriapp.data.local.dao.ScheduledTaskDao
import com.example.agriapp.data.local.dao.SyncStateDao
import com.example.agriapp.data.local.dao.UserCropDao
import com.example.agriapp.data.local.dao.WeatherCacheDao
import com.example.agriapp.data.local.entity.ActivityLogEntity
import com.example.agriapp.data.local.entity.AiAdviceCacheEntity
import com.example.agriapp.data.local.entity.CropEntity
import com.example.agriapp.data.local.entity.GrowingStepEntity
import com.example.agriapp.data.local.entity.LocationDataEntity
import com.example.agriapp.data.local.entity.MarketPriceEntity
import com.example.agriapp.data.local.entity.OutboxEntity
import com.example.agriapp.data.local.entity.PriceForecastEntity
import com.example.agriapp.data.local.entity.SaleEntity
import com.example.agriapp.data.local.entity.ScheduledTaskEntity
import com.example.agriapp.data.local.entity.SyncStateEntity
import com.example.agriapp.data.local.entity.UserCropEntity
import com.example.agriapp.data.local.entity.WeatherCacheEntity

@Database(
    entities = [
        CropEntity::class,
        UserCropEntity::class,
        GrowingStepEntity::class,
        ActivityLogEntity::class,
        SaleEntity::class,
        ScheduledTaskEntity::class,
        MarketPriceEntity::class,
        PriceForecastEntity::class,
        LocationDataEntity::class,
        WeatherCacheEntity::class,
        AiAdviceCacheEntity::class,
        OutboxEntity::class,
        SyncStateEntity::class
    ],
    version = 2, // <-- CHANGED FROM 1 TO 2
    exportSchema = true
)
abstract class AgriDatabase : RoomDatabase() {
    abstract fun cropDao(): CropDao
    abstract fun userCropDao(): UserCropDao
    abstract fun growingStepDao(): GrowingStepDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun saleDao(): SaleDao
    abstract fun scheduledTaskDao(): ScheduledTaskDao
    abstract fun marketPriceDao(): MarketPriceDao
    abstract fun priceForecastDao(): PriceForecastDao
    abstract fun locationDataDao(): LocationDataDao
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun aiAdviceCacheDao(): AiAdviceCacheDao
    abstract fun outboxDao(): OutboxDao
    abstract fun syncStateDao(): SyncStateDao
}