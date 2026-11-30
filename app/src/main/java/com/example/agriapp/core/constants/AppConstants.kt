package com.example.agriapp.core.constants

object AppConstants {
    // Database
    const val DATABASE_NAME = "agriapp.db"
    const val DATABASE_VERSION = 1

    // Preferences
    const val PREFS_NAME = "agriapp_prefs"
    const val SECURE_PREFS_NAME = "agriapp_secure"

    // Sync
    const val SYNC_INTERVAL_HOURS = 6L
    const val SYNC_BATCH_SIZE = 50
    const val OUTBOX_MAX_RETRIES = 5

    // Weather cache
    const val WEATHER_CACHE_TTL_HOURS = 3L
    const val WEATHER_FORECAST_DAYS = 7

    // AI cache
    const val AI_CACHE_TTL_HOURS = 24L

    // Notifications
    const val CHANNEL_ID_TASKS = "agriapp_tasks"
    const val CHANNEL_ID_WEATHER = "agriapp_weather"
    const val CHANNEL_ID_SYNC = "agriapp_sync"

    // WorkManager tags
    const val WORK_SYNC = "work_sync"
    const val WORK_TASK_REMINDER = "work_task_reminder"
    const val WORK_WEATHER = "work_weather"

    // Intent extras
    const val EXTRA_CROP_ID = "extra_crop_id"
    const val EXTRA_TASK_ID = "extra_task_id"

    // Currency
    const val CURRENCY_CODE = "KES"
}