package com.rojasdev.apprecconproject

import android.app.Application
import com.rojasdev.apprecconproject.notification.createNotificationChannel
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RecconApp : Application() {
    // MobileAds is initialised by AppActivity once the UMP consent allows ads.
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel(this)
    }
}
