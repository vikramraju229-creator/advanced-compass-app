package com.advancedcompass.ui.viewmodels

import android.content.Context
import android.hardware.SensorManager
import android.location.LocationManager
import androidx.lifecycle.ViewModel
import com.advancedcompass.sensors.CompassSensorManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Advanced Compass.
 * Manages sensor state and provides live angle updates to UI.
 */
@HiltViewModel
class CompassViewModel @Inject constructor(
    context: Context,
    private val sensorManager: SensorManager
) : ViewModel() {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val compassSensorManager = CompassSensorManager(sensorManager, locationManager)

    // Internal mutable state flow for angle updates
    private val _compassAngle = MutableStateFlow(0f)
    // Public read‑only StateFlow for UI consumption
    val compassAngle: StateFlow<Float> = _compassAngle.asStateFlow()

    init {
        // Start listening to sensor updates
        viewModelScope.launch {
            compassSensorManager.startListening()
            // Observe LiveData from the sensor manager and emit into the flow
            compassSensorManager.compassAngle.observeForever { angle ->
                _compassAngle.value = angle
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        compassSensorManager.cleanup()
    }
}
