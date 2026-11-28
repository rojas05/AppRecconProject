package com.rojasdev.apprecconproject.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Native review advisory R3-reminder-coverage: the weekly reminder posts its notification and re-arms itself. */
@RunWith(AndroidJUnit4::class)
class ReportReminderTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notifications = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        createNotificationChannel(context)
        cancelAlarm()
        notifications.cancel(REMINDER_NOTIFICATION_ID)
    }

    @After
    fun tearDown() {
        notifications.cancel(REMINDER_NOTIFICATION_ID)
        ReportReminder.schedule(context) // leave the app's real reminder armed
    }

    @Test
    fun theReceiverPostsTheReminderAndArmsTheNextOne() {
        assertNull(pendingAlarm())

        ReportReminderReceiver().onReceive(context, Intent())

        // NotificationManager enqueues the post: give it a moment to show up.
        var posted = notifications.activeNotifications.singleOrNull { it.id == REMINDER_NOTIFICATION_ID }
        val until = System.currentTimeMillis() + 5_000
        while (posted == null && System.currentTimeMillis() < until) {
            Thread.sleep(100)
            posted = notifications.activeNotifications.singleOrNull { it.id == REMINDER_NOTIFICATION_ID }
        }
        assertNotNull("reminder notification posted", posted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) assertEquals(CHANNEL_ID, posted!!.notification.channelId)
        assertNotNull("next Saturday armed", pendingAlarm())
    }

    @Test
    fun aRebootArmsTheReminderAgain() {
        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))

        assertNotNull(pendingAlarm())
    }

    @Test
    fun otherBroadcastsDoNotArmIt() {
        BootReceiver().onReceive(context, Intent(Intent.ACTION_TIME_CHANGED))

        assertNull(pendingAlarm())
    }

    /** The reminder's PendingIntent, or null when no alarm holds it (FLAG_NO_CREATE never creates one). */
    private fun pendingAlarm(): PendingIntent? = PendingIntent.getBroadcast(
        context, REMINDER_REQUEST_CODE, Intent(context, ReportReminderReceiver::class.java),
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    )

    private fun cancelAlarm() {
        pendingAlarm()?.let {
            context.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }
}
