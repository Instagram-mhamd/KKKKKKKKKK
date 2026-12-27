package com.abdulrahmandawood.quran.core.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.abdulrahmandawood.quran.MainActivity
import com.abdulrahmandawood.quran.R
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class QuranFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        subscribeToGeneralTopic(applicationContext)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: getString(R.string.app_name)
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: return

        if (body.isBlank()) return
        val sentTime = remoteMessage.sentTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        NotificationInboxStore.saveIncoming(
            context = applicationContext,
            title = title,
            body = body,
            messageId = remoteMessage.messageId,
            receivedAtMillis = sentTime,
            commitSync = true
        )
        showNotification(applicationContext, title, body, remoteMessage.messageId, sentTime)
    }

    companion object {
        const val CHANNEL_ID = "general_announcements"
        const val TOPIC_ALL_USERS = "all_users"
        const val EXTRA_OPEN_NOTIFICATIONS = "open_notifications"

        fun showNotification(
            context: Context,
            title: String,
            body: String,
            messageId: String? = null,
            sentTime: Long = System.currentTimeMillis()
        ): Boolean {
            if (!hasNotificationPermission(context)) return false

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ensureChannel(context, manager)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_NOTIFICATIONS, true)
                putExtra("title", title)
                putExtra("body", body)
                if (!messageId.isNullOrBlank()) putExtra("message_id", messageId)
                putExtra("google.sent_time", sentTime)
            }
            val requestCode = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
            val pendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_quran)
                .setColor(ContextCompat.getColor(context, R.color.emerald_primary))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            return runCatching {
                manager.notify(requestCode, notification)
                true
            }.getOrDefault(false)
        }

        fun sendLocalTestNotification(context: Context): Boolean {
            return showNotification(
                context,
                "اختبار الإشعارات — القرآن الكريم",
                "ممتاز! إشعارات التطبيق تعمل بنجاح على جهازك."
            )
        }

        fun ensureChannel(context: Context, manager: NotificationManager? = null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = manager
                    ?: context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_announcements),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_announcements_desc)
                }
                nm.createNotificationChannel(channel)
            }
        }

        fun diagnoseFirebaseReason(context: Context): String? {
            val resId = context.resources.getIdentifier("google_app_id", "string", context.packageName)
            if (resId == 0) {
                return "إعدادات google-services.json مفقودة من نسخة التطبيق"
            }
            return try {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    val app = FirebaseApp.initializeApp(context)
                    if (app == null) return "تعذر تهيئة FirebaseApp رغم وجود الإعدادات"
                }
                if (FirebaseApp.getApps(context).isNotEmpty()) null else "تعذر تهيئة Firebase"
            } catch (e: Throwable) {
                e.localizedMessage ?: "خطأ أثناء تهيئة Firebase"
            }
        }

        fun isFirebaseInitialized(context: Context): Boolean = diagnoseFirebaseReason(context) == null

        fun hasNotificationPermission(context: Context): Boolean {
            val runtimeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            val systemEnabled = runCatching {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }.getOrDefault(true)
            return runtimeOk && systemEnabled
        }

        fun openNotificationSettings(context: Context) {
            runCatching {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(intent)
            }.onFailure {
                runCatching {
                    val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                }
            }
        }

        fun fetchFcmToken(context: Context, onResult: (String?) -> Unit) {
            if (!isFirebaseInitialized(context)) {
                onResult(null)
                return
            }
            runCatching {
                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        onResult(task.result)
                    } else {
                        onResult(null)
                    }
                }
            }.onFailure {
                onResult(null)
            }
        }

        fun setGeneralTopicSubscription(
            context: Context,
            enabled: Boolean,
            onResult: ((Boolean, String?) -> Unit)? = null
        ) {
            if (!isFirebaseInitialized(context)) {
                onResult?.invoke(false, "Firebase غير مفعّل في هذه النسخة")
                return
            }
            runCatching {
                val messaging = FirebaseMessaging.getInstance()
                val task = if (enabled) {
                    messaging.subscribeToTopic(TOPIC_ALL_USERS)
                } else {
                    messaging.unsubscribeFromTopic(TOPIC_ALL_USERS)
                }
                task.addOnCompleteListener { result ->
                    if (result.isSuccessful) {
                        onResult?.invoke(true, null)
                    } else {
                        onResult?.invoke(false, result.exception?.localizedMessage ?: "تعذر الاتصال بخدمة Firebase")
                    }
                }
            }.onFailure { err ->
                onResult?.invoke(false, err.localizedMessage ?: "تعذر الاتصال بخدمة Firebase")
            }
        }

        fun subscribeToGeneralTopic(context: Context) {
            setGeneralTopicSubscription(context, true)
        }
    }
}
