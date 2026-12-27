# Room & Kotlin Coroutines
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class **_Impl { *; }
-dontwarn androidx.room.paging.**
-dontwarn kotlinx.coroutines.**
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable

# WorkManager (daily Khatmah reminder notifications)
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.abdulrahmandawood.quran.core.util.KhatmahReminderWorker { *; }
-keep class com.abdulrahmandawood.quran.core.util.AdhanAlarmReceiver { *; }
-keep class com.abdulrahmandawood.quran.core.util.QuranFirebaseMessagingService { *; }
-keep class com.abdulrahmandawood.quran.core.util.NotificationInboxStore { *; }
-keep class com.abdulrahmandawood.quran.core.util.AppNotificationItem { *; }
-keep public class com.google.firebase.provider.FirebaseInitProvider { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# DataStore
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# App entry points, models, entities & remote layer
-keep class com.abdulrahmandawood.quran.QuranApplication { *; }
-keep class com.abdulrahmandawood.quran.MainActivity { *; }
-keep class com.abdulrahmandawood.quran.domain.model.** { *; }
-keep class com.abdulrahmandawood.quran.data.local.entity.** { *; }
-keep class com.abdulrahmandawood.quran.data.remote.** { *; }
-keep class com.abdulrahmandawood.quran.core.util.QuranConstants { *; }

