package com.yourcompany.guimax

import android.app.Application
import android.util.Log
import androidx.startup.AppInitializer
import app.rive.runtime.kotlin.RiveInitializer
import com.cloudinary.android.MediaManager
import com.yourcompany.guimax.utils.ThemeManager

class MyApplication : Application() {

    companion object {
        private const val TAG = "MyApplication"
        private const val CLOUDINARY_CLOUD_NAME = "dtdnqdchl"
    }

    override fun onCreate() {
        super.onCreate()
        ThemeManager.apply(this)

        initializeRive()
        initializeCloudinary()
    }

    private fun initializeRive() {
        try {
            AppInitializer.getInstance(this)
                .initializeComponent(RiveInitializer::class.java)
            Log.d(TAG, "✅ Rive inicializado correctamente")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error inicializando Rive: ${e.message}")
        }
    }

    private fun initializeCloudinary() {
        try {
            // Configuración para uploads UNSIGNED (solo cloud_name)
            val config = hashMapOf(
                "cloud_name" to CLOUDINARY_CLOUD_NAME
            )

            MediaManager.init(this, config)
            Log.d(TAG, "✅ Cloudinary inicializado correctamente")
            Log.d(TAG, "Cloud name: $CLOUDINARY_CLOUD_NAME")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error inicializando Cloudinary: ${e.message}", e)
        }
    }
}