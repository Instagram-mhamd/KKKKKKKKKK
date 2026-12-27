package com.abdulrahmandawood.quran.core.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class CachedAudioProgress(
    val loadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val isDownloading: Boolean = false,
    val isCached: Boolean = false,
    val errorText: String? = null
) {
    val fraction: Float?
        get() = if (totalBytes > 0L) (loadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null

    val percent: Int
        get() = fraction?.times(100f)?.toInt() ?: -1
}

object AudioCacheManager {
    private const val DIR_NAME = "audio_cache"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun cacheDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun hashKey(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        return digest.joinToString("") { "%02x".format(it) } + ".mp3"
    }

    fun getFile(context: Context, url: String): File = File(cacheDir(context), hashKey(url))

    fun getCachedFile(context: Context, url: String): File? {
        val file = getFile(context, url)
        return if (file.exists() && file.length() > 1024L) file else null
    }

    fun isCached(context: Context, url: String): Boolean = getCachedFile(context, url) != null

    fun deleteCached(context: Context, url: String): Boolean {
        val file = getFile(context, url)
        return if (file.exists()) file.delete() else false
    }

    suspend fun downloadWithProgress(
        context: Context,
        url: String,
        onProgress: (CachedAudioProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val existing = getCachedFile(context, url)
        if (existing != null) {
            onProgress(
                CachedAudioProgress(
                    loadedBytes = existing.length(),
                    totalBytes = existing.length(),
                    isDownloading = false,
                    isCached = true
                )
            )
            return@withContext Result.success(existing)
        }

        val target = getFile(context, url)
        val temp = File(cacheDir(context), "${hashKey(url)}.part")

        runCatching {
            onProgress(CachedAudioProgress(isDownloading = true, totalBytes = 0L, loadedBytes = 0L))
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body ?: error("Empty response")
                val total = body.contentLength().coerceAtLeast(0L)

                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var loaded = 0L
                        var lastEmit = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            loaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (total > 0L && loaded == total)) {
                                lastEmit = now
                                onProgress(
                                    CachedAudioProgress(
                                        loadedBytes = loaded,
                                        totalBytes = total,
                                        isDownloading = true
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }

            onProgress(
                CachedAudioProgress(
                    loadedBytes = target.length(),
                    totalBytes = target.length(),
                    isDownloading = false,
                    isCached = true
                )
            )
            target
        }.onFailure { err ->
            if (temp.exists()) temp.delete()
            onProgress(
                CachedAudioProgress(
                    isDownloading = false,
                    isCached = false,
                    errorText = err.localizedMessage ?: "تعذر تحميل الصوت"
                )
            )
        }
    }

    fun formatBytesAr(bytes: Long): String {
        if (bytes <= 0L) return "0 ك.ب"
        return if (bytes < 1024L * 1024L) {
            "${bytes / 1024L} ك.ب"
        } else {
            String.format("%.1f م.ب", bytes / (1024.0 * 1024.0))
        }
    }
}
