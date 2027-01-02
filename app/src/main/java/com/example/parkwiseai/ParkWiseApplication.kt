package com.example.parkwiseai

import android.app.Application
import android.content.ComponentCallbacks2
import android.util.Log
import com.example.parkwiseai.ui.vehicle.VehiclePaintRecolorEngine
import org.maplibre.android.MapLibre

/**
 * Application entry point initializing MapLibre Native Android SDK once before any
 * Activity or MapView is constructed, and releasing cached vehicle bitmaps under memory pressure.
 */
class ParkWiseApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            MapLibre.getInstance(applicationContext)
            Log.d("ParkWiseMap", "MapLibre initialized in ParkWiseApplication")
        } catch (e: Exception) {
            Log.e("ParkWiseMap", "MapLibre initialization failed: ${e.message}", e)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            VehiclePaintRecolorEngine.clearCache()
        }
    }
}
