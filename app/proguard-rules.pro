# Room & Kotlin Coroutines
-keep class androidx.room.** { *; }
-dontwarn androidx.room.paging.**
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Media3
-keep class androidx.media3.** { *; }

# Keep domain models
-keep class com.abdulrahmandawood.quran.domain.model.** { *; }
-keep class com.abdulrahmandawood.quran.data.local.entity.** { *; }
