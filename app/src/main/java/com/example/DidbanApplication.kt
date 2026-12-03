package com.example

import android.app.Application
import android.content.Context
import com.example.service.CameraObjectAnalyzer

class DidbanApplication : Application() {

    override fun attachBaseContext(base: Context) {
        CameraObjectAnalyzer.ensureMlKitAccelerationStorage(base)
        super.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        CameraObjectAnalyzer.ensureMlKitAccelerationStorage(this)
    }
}
