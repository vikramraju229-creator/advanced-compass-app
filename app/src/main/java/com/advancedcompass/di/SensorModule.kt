package com.advancedcompass.di

import android.content.Context
import android.hardware.SensorManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ApplicationComponent
import javax.inject.Singleton

/**
 * Hilt module to provide SensorManager as a singleton.
 */
@Module
@InstallIn(ApplicationComponent::class)
object SensorModule {

    @Provides
    @Singleton
    fun provideSensorManager(context: Context): SensorManager {
        return context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
}