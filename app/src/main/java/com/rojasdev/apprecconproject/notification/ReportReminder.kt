package com.rojasdev.apprecconproject.notification

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.rojasdev.apprecconproject.AppActivity
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.Routes
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

internal const val REMINDER_REQUEST_CODE = 8
internal const val REMINDER_NOTIFICATION_ID = 8

object ReportReminder {
    /**
     * Saturday 8:00 reminder to generate the report. A reminder needs no exact time, so an inexact
     * alarm is used: no SCHEDULE_EXACT_ALARM permission and no trip to the system settings. A fixed
     * request code replaces the pending alarm instead of adding one per call.
     */
    fun schedule(context: Context) {
        val app = context.applicationContext
        val pendingIntent = PendingIntent.getBroadcast(
            app,
            REMINDER_REQUEST_CODE,
            Intent(app, ReportReminderReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val alarmManager = app.getSystemService(AlarmManager::class.java)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSaturdayAt8(ZonedDateTime.now()), pendingIntent)
    }
}

/** Shows the weekly reminder and arms the next one. */
class ReportReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Opens Informes > Crear informe.
        val open = Intent(context, AppActivity::class.java).apply {
            putExtra(AppActivity.EXTRA_ROUTE, Routes.REPORTS_CALENDAR)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, REMINDER_REQUEST_CODE, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val text = context.getString(R.string.notification_reminder_text)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.reccon_notification))
            .setContentTitle(context.getString(R.string.notification_reminder_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        // Without the notification permission this is a silent no-op, like the legacy reminder.
        context.getSystemService(NotificationManager::class.java).notify(REMINDER_NOTIFICATION_ID, notification)
        ReportReminder.schedule(context)
    }
}

/** Alarms are lost on reboot: arm the reminder again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) ReportReminder.schedule(context)
    }
}

/** Next Saturday at 8:00 strictly after [now] (a Saturday after 8:00 moves to the next week). */
internal fun nextSaturdayAt8(now: ZonedDateTime): Long {
    val saturday = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
    var alarm = saturday.atTime(8, 0).atZone(now.zone)
    if (!alarm.isAfter(now)) alarm = saturday.plusWeeks(1).atTime(8, 0).atZone(now.zone)
    return alarm.toInstant().toEpochMilli()
}
