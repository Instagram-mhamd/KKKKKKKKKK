package com.abdulrahmandawood.quran.core.util

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppNotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val receivedAtMillis: Long,
    val isRead: Boolean = false
)

object NotificationInboxStore {
    private const val PREFS_NAME = "quran_notifications_inbox"
    private const val KEY_ITEMS = "items_json"
    private const val KEY_DELETED_IDS = "deleted_ids_json"
    private const val MAX_ITEMS = 120
    private const val MAX_DELETED_IDS = 200

    private val _items = MutableStateFlow<List<AppNotificationItem>>(emptyList())
    val items: StateFlow<List<AppNotificationItem>> = _items.asStateFlow()

    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        val appCtx = context.applicationContext
        if (!loaded) {
            _items.value = readFromPrefs(appCtx)
            loaded = true
        }
        syncFromActiveTray(appCtx)
    }

    @Synchronized
    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        _items.value = readFromPrefs(appCtx)
        loaded = true
        syncFromActiveTray(appCtx)
    }

    @Synchronized
    fun saveIncoming(
        context: Context,
        title: String,
        body: String,
        messageId: String? = null,
        receivedAtMillis: Long = System.currentTimeMillis(),
        commitSync: Boolean = false
    ): Boolean {
        val cleanTitle = title.trim().ifBlank { "القرآن الكريم" }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return false

        val appCtx = context.applicationContext
        val current = readFromPrefs(appCtx).toMutableList()
        val deletedIds = readDeletedIds(appCtx)

        val id = messageId?.takeIf { it.isNotBlank() }
            ?: "local_${(cleanTitle + "|" + cleanBody).hashCode()}_${receivedAtMillis / 60_000L}"

        if (id in deletedIds) {
            _items.value = current
            loaded = true
            return false
        }

        // Deduplicate by message id or identical content within 2 minutes
        val alreadyExists = current.any { existing ->
            existing.id == id || (
                existing.title == cleanTitle &&
                    existing.body == cleanBody &&
                    kotlin.math.abs(existing.receivedAtMillis - receivedAtMillis) < 120_000L
                )
        }
        if (alreadyExists) {
            _items.value = current
            loaded = true
            return false
        }

        current.add(
            0,
            AppNotificationItem(
                id = id,
                title = cleanTitle,
                body = cleanBody,
                receivedAtMillis = receivedAtMillis,
                isRead = false
            )
        )

        val trimmed = current.sortedByDescending { it.receivedAtMillis }.take(MAX_ITEMS)
        writeToPrefs(appCtx, trimmed, commitSync = commitSync)
        _items.value = trimmed
        loaded = true
        return true
    }

    /**
     * Reads this app's own currently visible notifications in the Android notification tray.
     * No special permissions are required on API 23+. This catches Firebase Console messages
     * posted by Google Play Services while the app was in the background or closed.
     */
    @Synchronized
    fun syncFromActiveTray(context: Context): Int {
        val appCtx = context.applicationContext
        val manager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return 0
        val active = runCatching { manager.activeNotifications }.getOrNull() ?: return 0
        var addedCount = 0

        for (sbn in active) {
            val notification = sbn.notification ?: continue
            val extras = notification.extras ?: continue
            val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                notification.channelId
            } else {
                null
            }
            val isAnnouncementChannel = channelId == QuranFirebaseMessagingService.CHANNEL_ID
            val isFcmTag = sbn.tag?.contains("FCM", ignoreCase = true) == true
            val isOtherLocalChannel = channelId == AdhanAlarmReceiver.CHANNEL_ID ||
                channelId == KhatmahReminderWorker.CHANNEL_ID

            if (isOtherLocalChannel) continue
            if (!isAnnouncementChannel && !isFcmTag && !channelId.isNullOrBlank()) continue

            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
                ?: "القرآن الكريم"
            val body = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?: continue
            if (body.isBlank()) continue

            val stableId = if (!sbn.tag.isNullOrBlank()) {
                "tray_${sbn.tag}_${sbn.id}"
            } else {
                "tray_${sbn.id}_${sbn.postTime / 60_000L}"
            }
            val saved = saveIncoming(
                context = appCtx,
                title = title,
                body = body,
                messageId = stableId,
                receivedAtMillis = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
            if (saved) addedCount++
        }
        return addedCount
    }

    fun captureFromIntent(context: Context, intent: Intent?): Boolean {
        val extras = intent?.extras ?: return false
        val body = extras.getString("gcm.notification.body")
            ?: extras.getString("gcm.n.body")
            ?: extras.getString("body")
            ?: extras.getString("message")
            ?: extras.getString("alert")
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: return false
        if (body.isBlank()) return false

        val title = extras.getString("gcm.notification.title")
            ?: extras.getString("gcm.n.title")
            ?: extras.getString("title")
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: "القرآن الكريم"
        val messageId = extras.getString("google.message_id")
            ?: extras.getString("message_id")
            ?: extras.getString("gcm.message_id")

        val rawSentTime = extras.get("google.sent_time")
        val sentTime = when (rawSentTime) {
            is Long -> rawSentTime
            is Int -> rawSentTime.toLong()
            is String -> rawSentTime.toLongOrNull() ?: 0L
            else -> 0L
        }.takeIf { it > 0L } ?: System.currentTimeMillis()

        saveIncoming(
            context = context,
            title = title,
            body = body,
            messageId = messageId,
            receivedAtMillis = sentTime,
            commitSync = true
        )
        return true
    }

    @Synchronized
    fun markRead(context: Context, id: String) {
        val appCtx = context.applicationContext
        val updated = readFromPrefs(appCtx).map { item ->
            if (item.id == id) item.copy(isRead = true) else item
        }
        writeToPrefs(appCtx, updated)
        _items.value = updated
        loaded = true
    }

    @Synchronized
    fun markAllRead(context: Context) {
        val appCtx = context.applicationContext
        val current = readFromPrefs(appCtx)
        if (current.none { !it.isRead }) return
        val updated = current.map { it.copy(isRead = true) }
        writeToPrefs(appCtx, updated)
        _items.value = updated
        loaded = true
    }

    @Synchronized
    fun deleteById(context: Context, id: String) {
        val appCtx = context.applicationContext
        val current = readFromPrefs(appCtx)
        val removed = current.firstOrNull { it.id == id }
        val updated = current.filterNot { it.id == id }
        writeToPrefs(appCtx, updated)
        recordDeletedIds(appCtx, listOf(id))
        if (removed != null) {
            cancelMatchingTrayNotifications(appCtx, removed.title, removed.body)
        }
        _items.value = updated
        loaded = true
    }

    @Synchronized
    fun clearAll(context: Context) {
        val appCtx = context.applicationContext
        val currentIds = readFromPrefs(appCtx).map { it.id }
        val trayIds = collectActiveAnnouncementIds(appCtx)
        writeToPrefs(appCtx, emptyList())
        recordDeletedIds(appCtx, currentIds + trayIds)
        cancelAllAnnouncementTrayNotifications(appCtx)
        _items.value = emptyList()
        loaded = true
    }

    private fun collectActiveAnnouncementIds(context: Context): List<String> {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return emptyList()
        val active = runCatching { manager.activeNotifications }.getOrNull() ?: return emptyList()
        return active.mapNotNull { sbn ->
            val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) sbn.notification?.channelId else null
            if (channelId == AdhanAlarmReceiver.CHANNEL_ID || channelId == KhatmahReminderWorker.CHANNEL_ID) {
                return@mapNotNull null
            }
            if (!sbn.tag.isNullOrBlank()) "tray_${sbn.tag}_${sbn.id}" else "tray_${sbn.id}_${sbn.postTime / 60_000L}"
        }
    }

    private fun cancelMatchingTrayNotifications(context: Context, title: String, body: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val active = runCatching { manager.activeNotifications }.getOrNull() ?: return
        for (sbn in active) {
            val extras = sbn.notification?.extras ?: continue
            val t = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val b = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
            if (t == title.trim() && b == body.trim()) {
                runCatching {
                    if (!sbn.tag.isNullOrBlank()) manager.cancel(sbn.tag, sbn.id) else manager.cancel(sbn.id)
                }
            }
        }
    }

    private fun cancelAllAnnouncementTrayNotifications(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val active = runCatching { manager.activeNotifications }.getOrNull() ?: return
        for (sbn in active) {
            val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) sbn.notification?.channelId else null
            if (channelId == AdhanAlarmReceiver.CHANNEL_ID || channelId == KhatmahReminderWorker.CHANNEL_ID) continue
            runCatching {
                if (!sbn.tag.isNullOrBlank()) manager.cancel(sbn.tag, sbn.id) else manager.cancel(sbn.id)
            }
        }
    }

    private fun readDeletedIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DELETED_IDS, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet(arr.length()) {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun recordDeletedIds(context: Context, ids: List<String>) {
        if (ids.isEmpty()) return
        val merged = (ids.filter { it.isNotBlank() } + readDeletedIds(context))
            .distinct()
            .take(MAX_DELETED_IDS)
        val arr = JSONArray()
        merged.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DELETED_IDS, arr.toString())
            .apply()
    }

    private fun readFromPrefs(context: Context): List<AppNotificationItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val body = obj.optString("body")
                    if (id.isBlank() || body.isBlank()) continue
                    add(
                        AppNotificationItem(
                            id = id,
                            title = obj.optString("title", "القرآن الكريم"),
                            body = body,
                            receivedAtMillis = obj.optLong("receivedAt", System.currentTimeMillis()),
                            isRead = obj.optBoolean("isRead", false)
                        )
                    )
                }
            }.sortedByDescending { it.receivedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun writeToPrefs(
        context: Context,
        items: List<AppNotificationItem>,
        commitSync: Boolean = false
    ) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("body", item.body)
                    put("receivedAt", item.receivedAtMillis)
                    put("isRead", item.isRead)
                }
            )
        }
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, arr.toString())
        if (commitSync) editor.commit() else editor.apply()
    }

    fun formatTimestampAr(millis: Long): String {
        val diff = System.currentTimeMillis() - millis
        val minutes = diff / 60_000L
        val hours = diff / 3_600_000L
        return when {
            minutes < 1L -> "الآن"
            minutes < 60L -> "منذ ${ArabicNormalizer.toArabicDigits(minutes.toInt())} د"
            hours < 24L -> "منذ ${ArabicNormalizer.toArabicDigits(hours.toInt())} س"
            else -> {
                val fmt = SimpleDateFormat("d MMMM · hh:mm a", Locale("ar"))
                fmt.format(Date(millis))
            }
        }
    }
}
