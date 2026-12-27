package com.abdulrahmandawood.quran.core.util

import android.content.Context
import android.content.Intent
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
    private const val MAX_ITEMS = 120

    private val _items = MutableStateFlow<List<AppNotificationItem>>(emptyList())
    val items: StateFlow<List<AppNotificationItem>> = _items.asStateFlow()

    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (!loaded) {
            _items.value = readFromPrefs(context.applicationContext)
            loaded = true
        }
    }

    @Synchronized
    fun refresh(context: Context) {
        _items.value = readFromPrefs(context.applicationContext)
        loaded = true
    }

    @Synchronized
    fun saveIncoming(
        context: Context,
        title: String,
        body: String,
        messageId: String? = null,
        receivedAtMillis: Long = System.currentTimeMillis()
    ) {
        val cleanTitle = title.trim().ifBlank { "القرآن الكريم" }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return

        val appCtx = context.applicationContext
        val current = readFromPrefs(appCtx).toMutableList()

        val id = messageId?.takeIf { it.isNotBlank() }
            ?: "local_${(cleanTitle + cleanBody).hashCode()}_${receivedAtMillis / 60_000L}"

        // Deduplicate by message id or identical content within 60 seconds
        val alreadyExists = current.any { existing ->
            existing.id == id || (
                existing.title == cleanTitle &&
                    existing.body == cleanBody &&
                    kotlin.math.abs(existing.receivedAtMillis - receivedAtMillis) < 60_000L
                )
        }
        if (alreadyExists) {
            _items.value = current
            loaded = true
            return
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

        val trimmed = current.take(MAX_ITEMS)
        writeToPrefs(appCtx, trimmed)
        _items.value = trimmed
        loaded = true
    }

    fun captureFromIntent(context: Context, intent: Intent?): Boolean {
        val extras = intent?.extras ?: return false
        val body = extras.getString("gcm.notification.body")
            ?: extras.getString("body")
            ?: extras.getString("message")
            ?: return false
        val title = extras.getString("gcm.notification.title")
            ?: extras.getString("title")
            ?: "القرآن الكريم"
        val messageId = extras.getString("google.message_id")
            ?: extras.getString("message_id")
        val sentTime = extras.getLong("google.sent_time", 0L)
            .takeIf { it > 0L } ?: System.currentTimeMillis()

        saveIncoming(
            context = context,
            title = title,
            body = body,
            messageId = messageId,
            receivedAtMillis = sentTime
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
        val updated = readFromPrefs(appCtx).filterNot { it.id == id }
        writeToPrefs(appCtx, updated)
        _items.value = updated
        loaded = true
    }

    @Synchronized
    fun clearAll(context: Context) {
        val appCtx = context.applicationContext
        writeToPrefs(appCtx, emptyList())
        _items.value = emptyList()
        loaded = true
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

    private fun writeToPrefs(context: Context, items: List<AppNotificationItem>) {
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
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, arr.toString())
            .apply()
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
