package com.example.agriapp.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.agriapp.core.constants.AppConstants
import com.example.agriapp.data.local.AgriDatabase
import com.example.agriapp.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            var hasPriceType = false
            db.query("PRAGMA table_info(market_prices)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex >= 0 && cursor.getString(nameIndex) == "priceType") {
                        hasPriceType = true
                        break
                    }
                }
            }
            if (!hasPriceType) {
                db.execSQL(
                    "ALTER TABLE market_prices ADD COLUMN priceType TEXT NOT NULL DEFAULT 'HISTORICAL'"
                )
            }
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AgriDatabase =
        Room.databaseBuilder(
            context,
            AgriDatabase::class.java,
            AppConstants.DATABASE_NAME
        )
            .addMigrations(MIGRATION_1_2)
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides fun provideCropDao(db: AgriDatabase): CropDao = db.cropDao()
    @Provides fun provideUserCropDao(db: AgriDatabase): UserCropDao = db.userCropDao()
    @Provides fun provideGrowingStepDao(db: AgriDatabase): GrowingStepDao = db.growingStepDao()
    @Provides fun provideActivityLogDao(db: AgriDatabase): ActivityLogDao = db.activityLogDao()
    @Provides fun provideSaleDao(db: AgriDatabase): SaleDao = db.saleDao()
    @Provides fun provideScheduledTaskDao(db: AgriDatabase): ScheduledTaskDao = db.scheduledTaskDao()
    @Provides fun provideMarketPriceDao(db: AgriDatabase): MarketPriceDao = db.marketPriceDao()
    @Provides fun providePriceForecastDao(db: AgriDatabase): PriceForecastDao = db.priceForecastDao()
    @Provides fun provideLocationDataDao(db: AgriDatabase): LocationDataDao = db.locationDataDao()
    @Provides fun provideWeatherCacheDao(db: AgriDatabase): WeatherCacheDao = db.weatherCacheDao()
    @Provides fun provideAiAdviceCacheDao(db: AgriDatabase): AiAdviceCacheDao = db.aiAdviceCacheDao()
    @Provides fun provideOutboxDao(db: AgriDatabase): OutboxDao = db.outboxDao()
    @Provides fun provideSyncStateDao(db: AgriDatabase): SyncStateDao = db.syncStateDao()
}