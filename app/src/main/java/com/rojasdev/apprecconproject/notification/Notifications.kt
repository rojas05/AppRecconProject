package com.rojasdev.apprecconproject.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.rojasdev.apprecconproject.R

/** Same id as the legacy channel, so users keep the settings they chose for it. */
const val CHANNEL_ID = "FCM_CHANNEL_ID"

fun createNotificationChannel(context: Context) {
    val channel = NotificationChannel(
        CHANNEL_ID,
        context.getString(R.string.notification_channel_name),
        NotificationManager.IMPORTANCE_HIGH
    ).apply { description = context.getString(R.string.notification_channel_description) }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}
