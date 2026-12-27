package com.abdulrahmandawood.quran.core.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import androidx.core.app.NotificationCompat
import com.abdulrahmandawood.quran.MainActivity
import com.abdulrahmandawood.quran.R
import com.abdulrahmandawood.quran.domain.model.AdhanVoice
import com.abdulrahmandawood.quran.domain.model.PrayerTimings
import java.util.Calendar

class AdhanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
        val isPreReminder = intent.getBooleanExtra(EXTRA_IS_PRE, false)
        val preMinutes = intent.getIntExtra(EXTRA_PRE_MINUTES, 0)
        val voiceId = intent.getStringExtra(EXTRA_VOICE_ID) ?: AdhanVoice.MAKKAH.id

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(context, manager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            prayerName.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isPreReminder && preMinutes > 0) {
            "اقترب وقت صلاة $prayerName"
        } else {
            "حان الآن وقت صلاة $prayerName"
        }
        val body = if (isPreReminder && preMinutes > 0) {
            "يتبقى $preMinutes دقيقة على أذان $prayerName — استعد للصلاة بارك الله فيك."
        } else {
            "الله أكبر الله أكبر — حيّ على الصلاة، حيّ على الفلاح."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_quran)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_BASE_ID + prayerName.hashCode(), notification)

        if (!isPreReminder) {
            val pendingResult = goAsync()
            Thread {
                try {
                    val voice = AdhanVoice.fromId(voiceId)
                    val localFile = AudioCacheManager.getCachedFile(context, voice.url)
                    val dataSource = localFile?.absolutePath ?: voice.url
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(dataSource)
                        setOnPreparedListener { it.start() }
                        setOnCompletionListener {
                            it.release()
                            pendingResult.finish()
                        }
                        setOnErrorListener { player, _, _ ->
                            player.release()
                            pendingResult.finish()
                            true
                        }
                        prepareAsync()
                    }
                    // Safety finish timeout after 45s in case stream stalls
                    Thread.sleep(45000)
                    runCatching {
                        if (mp.isPlaying) mp.stop()
                        mp.release()
                    }
                } catch (_: Exception) {
                } finally {
                    runCatching { pendingResult.finish() }
                }
            }.start()
        }
    }

    companion object {
        const val CHANNEL_ID = "prayer_adhan_channel"
        private const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        private const val EXTRA_IS_PRE = "extra_is_pre"
        private const val EXTRA_PRE_MINUTES = "extra_pre_minutes"
        private const val EXTRA_VOICE_ID = "extra_voice_id"
        private const val NOTIFICATION_BASE_ID = 4100

        fun ensureChannel(context: Context, manager: NotificationManager? = null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = manager ?: context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "مواقيت الصلاة والأذان",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "تنبيهات الأذان والتذكير قبل وقت الصلاة"
                }
                nm.createNotificationChannel(channel)
            }
        }

        fun schedulePrayerAlerts(
            context: Context,
            timings: PrayerTimings,
            enabled: Boolean,
            preMinutes: Int,
            voiceId: String
        ) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val prayers = timings.orderedPrayers.filter { it.first != "الشروق" }

            prayers.forEachIndexed { idx, (name, rawTime) ->
                val adhanReqCode = 5000 + idx
                val preReqCode = 6000 + idx
                cancelPending(context, alarmManager, adhanReqCode)
                cancelPending(context, alarmManager, preReqCode)

                if (!enabled) return@forEachIndexed
                val minutes = IslamicCalendarHelper.parseTimeMinutes(rawTime) ?: return@forEachIndexed
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, minutes / 60)
                    set(Calendar.MINUTE, minutes % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }

                scheduleOne(context, alarmManager, adhanReqCode, cal.timeInMillis, name, false, 0, voiceId)

                if (preMinutes > 0) {
                    val preTrigger = cal.timeInMillis - (preMinutes * 60_000L)
                    if (preTrigger > System.currentTimeMillis()) {
                        scheduleOne(context, alarmManager, preReqCode, preTrigger, name, true, preMinutes, voiceId)
                    }
                }
            }
        }

        private fun scheduleOne(
            context: Context,
            alarmManager: AlarmManager,
            reqCode: Int,
            triggerAtMillis: Long,
            prayerName: String,
            isPre: Boolean,
            preMinutes: Int,
            voiceId: String
        ) {
            val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_IS_PRE, isPre)
                putExtra(EXTRA_PRE_MINUTES, preMinutes)
                putExtra(EXTRA_VOICE_ID, voiceId)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }

        private fun cancelPending(context: Context, alarmManager: AlarmManager, reqCode: Int) {
            val intent = Intent(context, AdhanAlarmReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) alarmManager.cancel(pending)
        }
    }
}
