package com.rojasdev.apprecconproject.legacy.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.rojasdev.apprecconproject.R

class AlarmNotifications : android.content.BroadcastReceiver() {

    override fun onReceive(context: Context, p1: Intent?) {
        createSimpleNotification(context)
    }

    private fun createSimpleNotification(context: Context) {
        // Opens the reports calendar of the Compose app (the legacy ActivityInformes is no longer used).
        val intent = Intent(context, com.rojasdev.apprecconproject.AppActivity::class.java).apply {
            putExtra(com.rojasdev.apprecconproject.AppActivity.EXTRA_ROUTE, com.rojasdev.apprecconproject.ui.Routes.REPORTS_CALENDAR)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val flag =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent: PendingIntent = PendingIntent.getActivity(context, 0, intent, flag)

        val notification = NotificationCompat.Builder(context, com.rojasdev.apprecconproject.legacy.controller.recconApp.Companion.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Recuerda generear tu infome de recolecion")
            .setContentText("NO pierdad tus datos y genera un hisorial de recoleciones")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Genera tu informe al teminar la recoleccion para no perder tus datos y generear un historial de tus gastos")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(com.rojasdev.apprecconproject.legacy.controller.recconApp.Companion.NOTIFICATION_ID.nextInt(), notification)

    }

}