package com.example.agriapp.di

import com.example.agriapp.data.repository.ActivityRepository
import com.example.agriapp.data.repository.AdviceRepository
import com.example.agriapp.data.repository.AiRepository
import com.example.agriapp.data.repository.AuthRepository
import com.example.agriapp.data.repository.CropRepository
import com.example.agriapp.data.repository.LocationRepository
import com.example.agriapp.data.repository.PriceRepository
import com.example.agriapp.data.repository.ReportRepository
import com.example.agriapp.data.repository.SaleRepository
import com.example.agriapp.data.repository.TaskRepository
import com.example.agriapp.data.repository.UserCropRepository
import com.example.agriapp.data.repository.WeatherRepository
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Repositories are concrete @Singleton classes with @Inject constructors.
 * Hilt can construct them directly — no @Provides needed.
 * This module is a placeholder for future interface bindings.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    // Nothing here yet. Add @Binds methods when repositories get interfaces.
}