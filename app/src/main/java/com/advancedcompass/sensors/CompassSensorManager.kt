package com.advancedcompass.sensors

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.advancedcompass.ui.viewmodels.CompassViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Advanced Compass Sensor Manager
 * Combines magnetic field and accelerometer to compute device orientation.
 * Uses magnetic declination for true north alignment (if location is available).
 */
class CompassSensorManager(
    private val sensorManager: SensorManager,
    private val locationManager: LocationManager
) : SensorEventListener, LocationListener {

    private val _compassAngle = MutableLiveData<Float>()
    val compassAngle: LiveData<Float> = _compassAngle

    private var magneticField = floatArrayOf(0f, 0f, 0f)
    private var accelerometer = floatArrayOf(0f, 0f, 0f)
    private var rotationMatrix = FloatArray(9)
    private var inclinationMatrix = FloatArray(9)
    private var orientation = floatArrayOf(0f, 0f, 0f)
    private var magneticDeclination = 0.0
    private var hasLocation = false

    private val coroutineScope = CoroutineScope(Dispatchers.Main)

    private var isListening = false

    init {
        // Initialize with default declination (can be updated via location)
        updateMagneticDeclination(0.0)
    }

    fun startListening() {
        if (isListening) return

        val magnetic = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (magnetic != null && accel != null) {
            sensorManager.registerListener(this, magnetic, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
        }

        // Request location for declination
        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000,
                1f.toFloat(),
                this,
                Looper.getMainLooper()
            )
        } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER,
                1000,
                1f.toFloat(),
                this,
                Looper.getMainLooper()
            )
        }

        isListening = true
    }

    fun stopListening() {
        if (!isListening) return

        sensorManager.unregisterListener(this)
        locationManager.removeUpdates(this)
        isListening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_MAGNETIC_FIELD -> {
                magneticField = event.values.copyOf()
                calculateOrientation()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                accelerometer = event.values.copyOf()
                calculateOrientation()
            }
        }
    }

    private fun calculateOrientation() {
        if (magneticField.isEmpty() || accelerometer.isEmpty()) return

        val success = SensorManager.getRotationMatrix(
            rotationMatrix,
            inclinationMatrix,
            accelerometer,
            magneticField
        )

        if (success) {
            SensorManager.getOrientation(rotationMatrix, orientation)

            // Convert radians to degrees, adjust for magnetic declination
            var angle = Math.toDegrees(orientation[0]).toFloat()
            if (hasLocation) {
                angle += magneticDeclination
            }

            // Normalize to 0-360
            angle = ((angle % 360) + 360) % 360

            _compassAngle.postValue(angle)
        }
    }

    override fun onLocationChanged(location: Location) {
        // Update magnetic declination based on location (using a simple approximation)
        // In production: use a geolocation API like NOAA or USGS for precision
        // For now, we'll use a static value or fallback
        val declination = location.latitude * 0.01f // Simplified approximation
        updateMagneticDeclination(declination)
        hasLocation = true
    }

    private fun updateMagneticDeclination(declination: Float) {
        this.magneticDeclination = declination.toDouble()
    }

    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String?) {}
    override fun onProviderDisabled(provider: String?) {}

    fun cleanup() {
        stopListening()
        coroutineScope.cancel()
    }
}