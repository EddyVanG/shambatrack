package com.example.agriapp.di

import android.content.Context
import com.example.agriapp.core.util.DeviceIdProvider
import com.example.agriapp.core.util.UserSession // <-- ADDED IMPORT
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDeviceIdProvider(
        @ApplicationContext context: Context
    ): DeviceIdProvider = DeviceIdProvider(context)

    // --- ADDED THIS ---
    @Provides
    @Singleton
    fun provideUserSession(
        @ApplicationContext context: Context
    ): UserSession = UserSession(context)
}