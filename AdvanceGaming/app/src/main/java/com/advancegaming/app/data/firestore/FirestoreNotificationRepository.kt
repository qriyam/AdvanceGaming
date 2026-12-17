package com.advancegaming.app.data.firestore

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
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.advancegaming.app.MainActivity
import com.advancegaming.app.R
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.domain.model.AppNotification
import com.advancegaming.app.domain.model.NotificationType
import com.advancegaming.app.domain.repository.NotificationRepository
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreNotificationRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val auth: AuthRepository,
) : NotificationRepository {

    private val firestore get() = FirebaseFirestore.getInstance()
    private val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)

    // Store read notification IDs in SharedPreferences
    private val readIdsFlow = MutableStateFlow(getReadIds())

    private val channelId = "game_notifications_v2"

    init {
        createNotificationChannel()
        initializePushedState()
        syncCurrentUserCreationTime()
        startGlobalNotificationListener()
    }

    private fun syncCurrentUserCreationTime() {
        val authUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser ?: return
        if (!prefs.contains("user_created_time_${authUser.uid}")) {
            firestore.collection("users").document(authUser.uid).get().addOnSuccessListener { d ->
                val created = d.getLong("createdAt") ?: authUser.metadata?.creationTimestamp ?: System.currentTimeMillis()
                prefs.edit().putLong("user_created_time_${authUser.uid}", created).apply()
            }
        }
    }

    private fun getReadIds(): Set<String> {
        return prefs.getStringSet("read_notification_ids", emptySet()) ?: emptySet()
    }

    private fun saveReadId(id: String) {
        val current = getReadIds().toMutableSet()
        current.add(id)
        prefs.edit().putStringSet("read_notification_ids", current).apply()
        readIdsFlow.value = current
    }

    private fun saveAllReadIds(ids: List<String>) {
        val current = getReadIds().toMutableSet()
        current.addAll(ids)
        prefs.edit().putStringSet("read_notification_ids", current).apply()
        readIdsFlow.value = current
    }

    private fun getPushedIds(): Set<String> {
        return prefs.getStringSet("pushed_notification_ids", emptySet()) ?: emptySet()
    }

    private fun markAsPushed(id: String, createdAt: Long) {
        val current = getPushedIds().toMutableSet()
        current.add(id)
        val lastPushed = prefs.getLong("last_pushed_time", 0L)
        prefs.edit()
            .putStringSet("pushed_notification_ids", current)
            .putLong("last_pushed_time", maxOf(lastPushed, createdAt))
            .apply()
    }

    private fun initializePushedState() {
        if (!prefs.contains("last_pushed_time")) {
            // First time app launch - set baseline to now minus 10 seconds
            prefs.edit().putLong("last_pushed_time", System.currentTimeMillis() - 10000L).apply()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val channel = NotificationChannel(
                channelId,
                "Advance Gaming Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Game updates and announcement notifications"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                setSound(soundUri, audioAttributes)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun getCircularAppLogoBitmap(): Bitmap? = runCatching {
        val src = BitmapFactory.decodeResource(context.resources, R.drawable.logo_advance_light)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.logo_advance_mark)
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

    private fun showSystemPushNotification(title: String, body: String, notificationId: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_route", "notifications")
            putExtra("notification_id", notificationId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val largeIcon = getCircularAppLogoBitmap()

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setContentIntent(pendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        val notification = builder.build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId.hashCode(), notification)
    }

    /**
     * অ্যাডমিন প্যানেল থেকে যেকোনো নোটিফিকেশন পাঠালে
     * অ্যান্ড্রয়েড সিস্টেম পুশ নোটিফিকেশন ব্যানার প্রদর্শন করবে।
     */
    private fun startGlobalNotificationListener() {
        firestore.collection("notifications")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("NotificationRepo", "Snapshot error: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val lastPushedTime = prefs.getLong("last_pushed_time", 0L)
                    val pushedIds = getPushedIds()

                    val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    for (doc in snapshot.documents) {
                        val id = doc.id
                        val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
                        val targetUserId = doc.getString("targetUserId")
                        val topic = doc.getString("topic")

                        // অ্যাডমিনদের নোটিফিকেশন সাধারণ ব্যবহারকারীদের কাছে যাবে না
                        if (topic == "admin") {
                            continue
                        }

                        // নির্দিষ্ট ইউজারের জন্য নোটিফিকেশন হলে শুধু সেই ইউজারকে দেখাবে
                        if (!targetUserId.isNullOrBlank() && targetUserId != currentUid) {
                            continue
                        }

                        // নতুন কোনো নোটিফিকেশন থাকলে যা এখনও পুশ দেখানো হয়নি
                        if (!pushedIds.contains(id) && createdAt >= lastPushedTime) {
                            val title = doc.getString("title") ?: "Advance Gaming"
                            val body = doc.getString("body") ?: ""
                            showSystemPushNotification(title, body, id)
                            markAsPushed(id, createdAt)
                        }
                    }
                }
            }
    }

    // Real-time Firestore notifications flow
    private val remoteNotifications: Flow<List<AppNotification>> = callbackFlow {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        var userCreatedAt = 0L

        // ইউজারের অ্যাকাউন্ট খোলার সময় বের করি (যাতে নতুন ইউজার পুরাতন নোটিফিকেশন না দেখে)
        if (uid != null) {
            runCatching {
                val userDoc = firestore.collection("users").document(uid).get().let {
                    // asynchronous fetch without blocking
                }
            }
        }

        val listener = firestore.collection("notifications")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                val userCreatedTime = if (currentUid != null) {
                    prefs.getLong("user_created_time_$currentUid", 0L)
                } else 0L

                val broadcastList = snapshot?.documents
                    ?.mapNotNull { doc ->
                        val id = doc.id
                        val title = doc.getString("title") ?: return@mapNotNull null
                        val body = doc.getString("body") ?: ""
                        val createdAtMillis = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis()
                        val route = doc.getString("route")
                        val targetUserId = doc.getString("targetUserId")
                        val topic = doc.getString("topic")

                        // অ্যাডমিন নোটিফিকেশন সাধারণ ইউজারের লিস্টে আসবে না
                        if (topic == "admin") {
                            return@mapNotNull null
                        }

                        // নির্দিষ্ট ইউজারের জন্য নোটিফিকেশন হলে শুধু সেই ইউজারকে দেখাবে
                        if (!targetUserId.isNullOrBlank() && targetUserId != currentUid) {
                            return@mapNotNull null
                        }

                        // নতুন ইউজার জয়েন করার আগের পুরাতন নোটিফিকেশন ফিল্টার আউট
                        if (userCreatedTime > 0L && createdAtMillis < (userCreatedTime - 60000L)) {
                            return@mapNotNull null
                        }

                        AppNotification(
                            id = id,
                            type = NotificationType.Announcement,
                            title = title,
                            body = body,
                            createdAt = Instant.ofEpochMilli(createdAtMillis),
                            isRead = false,
                            route = route,
                            isSample = false,
                        )
                    } ?: emptyList()

                // নতুন ইউজারের জন্য পার্সোনালাইজড ওয়েলকাম ও গাইডলাইন নোটিফিকেশন
                val onboardingBaseTime = if (userCreatedTime > 0L) userCreatedTime else System.currentTimeMillis()
                val onboardingList = listOf(
                    AppNotification(
                        id = "onboarding_welcome",
                        type = NotificationType.Announcement,
                        title = "স্বাগতম Advance Gaming-এ! 🎉",
                        body = "আমাদের গেমিং পরিবারে আপনাকে স্বাগতম! ফ্রি ফায়ার টুর্নামেন্ট খেলুন, স্কিল দেখান এবং নগদ অর্থ ও ডায়মন্ড পুরস্কার জিতুন।",
                        createdAt = Instant.ofEpochMilli(onboardingBaseTime),
                        isRead = false,
                        route = "home",
                        isSample = false,
                    ),
                    AppNotification(
                        id = "onboarding_uid",
                        type = NotificationType.MatchReminder,
                        title = "আপনার Free Fire UID যুক্ত করুন 🎮",
                        body = "টুর্নামেন্টে জয়েন করতে ও রুম আইডি-পাসওয়ার্ড পেতে আপনার প্রোফাইলে ফ্রি ফায়ার ইউআইডি (UID) যুক্ত করুন।",
                        createdAt = Instant.ofEpochMilli(onboardingBaseTime + 1000L),
                        isRead = false,
                        route = "profile/edit",
                        isSample = false,
                    ),
                    AppNotification(
                        id = "onboarding_email",
                        type = NotificationType.Announcement,
                        title = "আপনার ইমেইল ভেরিফাই করুন ✉️",
                        body = "অ্যাকাউন্টের সর্বোচ্চ নিরাপত্তা নিশ্চিত করতে এবং দ্রুত উইথড্র পেতে আপনার ইমেইল ভেরিফাই সম্পন্ন করুন।",
                        createdAt = Instant.ofEpochMilli(onboardingBaseTime + 2000L),
                        isRead = false,
                        route = "verify_email",
                        isSample = false,
                    )
                )

                // ফার্স্ট টাইম ওয়েলকাম পুশ নোটিফিকেশন পাঠানো
                if (currentUid != null && !prefs.getBoolean("welcome_pushed_$currentUid", false)) {
                    prefs.edit().putBoolean("welcome_pushed_$currentUid", true).apply()
                    showSystemPushNotification(
                        "স্বাগতম Advance Gaming-এ! 🎉",
                        "আমাদের গেমিং পরিবারে আপনাকে স্বাগতম! ফ্রি ফায়ার টুর্নামেন্ট খেলে জিতে নিন আকর্ষণীয় পুরস্কার।",
                        "onboarding_welcome"
                    )
                }

                val fullList = (broadcastList + onboardingList)
                    .sortedByDescending { it.createdAt }
                    .take(50)

                trySend(fullList)
            }
        awaitClose { listener.remove() }
    }

    override val notifications: Flow<List<AppNotification>> = combine(
        remoteNotifications,
        readIdsFlow
    ) { items, readIds ->
        items.map { item ->
            if (readIds.contains(item.id)) item.copy(isRead = true) else item
        }
    }

    override val unreadCount: Flow<Int> = notifications.map { list ->
        list.count { !it.isRead }
    }

    override suspend fun markRead(id: String): Result<Unit> = runCatching {
        saveReadId(id)
    }

    override suspend fun markAllRead(): Result<Unit> = runCatching {
        val currentList = remoteNotifications.first()
        saveAllReadIds(currentList.map { it.id })
    }
}
