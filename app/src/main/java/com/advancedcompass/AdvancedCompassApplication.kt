package com.advancedcompass

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Main Application class for Hilt dependency injection.
 * Must be declared in AndroidManifest.xml as android:name=".AdvancedCompassApplication"
 */
@HiltAndroidApp
class AdvancedCompassApplication : Application() {...}