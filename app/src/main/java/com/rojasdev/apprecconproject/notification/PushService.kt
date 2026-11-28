package com.rojasdev.apprecconproject.notification

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.rojasdev.apprecconproject.AppActivity
import com.rojasdev.apprecconproject.R
import java.net.URL

@SuppressLint("MissingFirebaseInstanceTokenRefresh")
class PushService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        // Unique per message: each PendingIntent keeps its own url extra.
        val id = (System.currentTimeMillis() and 0x7fffffff).toInt()
        val open = Intent(this, AppActivity::class.java).apply {
            putExtra(AppActivity.EXTRA_URL, message.data["url"])
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(getColor(R.color.reccon_notification))
            .setContentTitle(message.notification?.title)
            .setContentText(message.notification?.body)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
        downloadImage(message.data["imageUrl"])?.let {
            builder.setStyle(NotificationCompat.BigPictureStyle().bigPicture(it))
        }
        getSystemService(NotificationManager::class.java).notify(id, builder.build())
    }

    /** The image is optional: any failure just means a plain notification. */
    private fun downloadImage(imageUrl: String?): Bitmap? = try {
        imageUrl?.let {
            val connection = URL(it).openConnection().apply {
                connectTimeout = 5_000
                readTimeout = 5_000
            }
            connection.getInputStream().use(BitmapFactory::decodeStream)
        }
    } catch (e: Exception) {
        null
    }
}
