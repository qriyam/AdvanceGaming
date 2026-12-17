package com.advancegaming.app.core.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.advancegaming.app.MainActivity
import com.advancegaming.app.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class AppFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM registration token: $token")
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "From: ${remoteMessage.from}")

        // অ্যাডমিন নোটিফিকেশন নরমাল ইউজারের কাছে পুশ না দেখানো
        val topic = remoteMessage.data["topic"] ?: remoteMessage.from
        if (topic != null && topic.contains("admin")) {
            return
        }

        val title = remoteMessage.notification?.title 
            ?: remoteMessage.data["title"] 
            ?: "Advance Gaming"
        val body = remoteMessage.notification?.body 
            ?: remoteMessage.data["body"] 
            ?: ""

        showNotification(title, body)
    }

    private fun getCircularAppLogoBitmap(): Bitmap? = runCatching {
        val src = BitmapFactory.decodeResource(resources, R.drawable.logo_advance_light)
            ?: BitmapFactory.decodeResource(resources, R.drawable.logo_advance_mark)
            ?: return@runCatching null

        val size = minOf(src.width, src.height)
        val zoomFactor = 1.15f
        val zoomedSize = (size / zoomFactor).toInt()
        val xOffset = (src.width - zoomedSize) / 2
        val yOffset = (src.height - zoomedSize) / 2

        val cropped = Bitmap.createBitmap(src, xOffset, yOffset, zoomedSize, zoomedSize)
        val output = Bitmap.createBitmap(zoomedSize, zoomedSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val shader = BitmapShader(cropped, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        paint.shader = shader
        val radius = zoomedSize / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        output
    }.getOrNull()

    private fun showNotification(title: String, message: String) {
        val channelId = "game_notifications"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Advance Gaming Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Game updates and announcement notifications"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = getCircularAppLogoBitmap()

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .apply {
                if (largeIcon != null) {
                    setLargeIcon(largeIcon)
                }
            }
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    companion object {
        private const val TAG = "AppFCMService"
    }
}
