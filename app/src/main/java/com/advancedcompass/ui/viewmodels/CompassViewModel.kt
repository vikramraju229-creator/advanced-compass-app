package com.advancedcompass.ui.viewmodels

import android.content.Context
import android.location.LocationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancedcompass.sensors.CompassSensorManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * ViewModel for the Advanced Compass.
 * Manages sensor state and provides live angle updates to UI.
 */
@HiltViewModel
class CompassViewModel @Inject constructor(
    context: Context,
    private val sensorManager: android.hardware.SensorManager
) : ViewModel() {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val compassSensorManager = CompassSensorManager(sensorManager, locationManager)

    val compassAngle: Flow<Float> = flow {
        compassSensorManager.startListening()
        while (isInactive()) {
            delay(50) // Poll every 50ms for smooth UI
        }
        compassSensorManager.cleanup()
    }.map {
        it // Pass through angle
    }

    private fun isInactive(): Boolean {
        return !isCleared
    }

    private var isCleared = false

    override fun onCleared() {
        super.onCleared()
        isCleared = true
        compassSensorManager.cleanup()
    }
}