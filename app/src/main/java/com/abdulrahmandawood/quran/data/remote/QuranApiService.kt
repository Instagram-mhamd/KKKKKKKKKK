package com.abdulrahmandawood.quran.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class RemoteVerseItem(
    val chapter: Int,
    val verse: Int,
    val text: String
)

data class RemoteInfoMetadata(
    val chapterStartPages: Map<Int, Int>,
    val sajdaKeys: Set<String>
)

/**
 * Uses 100% free, unlimited global CDNs and open APIs with multi-mirror fallbacks:
 * - Primary Quran Uthmani: jsDelivr CDN (fawazahmed0/quran-api) -> {"pages": [...]}
 * - Fallback 1: jsDelivr unminified .json
 * - Fallback 2: GitHub Raw mirror (fawazahmed0/quran-api)
 * - Fallback 3: api.alquran.cloud/v1/page/{pageNo}/quran-uthmani -> {"data": {"ayahs": [...]}}
 *
 * - Primary Tafsir Muyassar: jsDelivr CDN (spa5k/tafsir_api) cached per surah (unlimited!)
 * - Fallback Tafsir: api.alquran.cloud/v1/page/{pageNo}/ar.muyassar
 */
class QuranApiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val jsDelivrQuranBase = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1"
    private val rawGitHubQuranBase = "https://raw.githubusercontent.com/fawazahmed0/quran-api/1"
    private val jsDelivrTafsirBase = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/ar-tafsir-muyassar"
    private val alQuranCloudBase = "https://api.alquran.cloud/v1/page"

    // In-memory cache of Surah Tafsir maps so flipping pages or bulk downloading stays ultra-fast
    private val surahTafsirCache = ConcurrentHashMap<Int, Map<String, String>>()

    suspend fun fetchUthmaniPage(pageNo: Int): List<RemoteVerseItem> = withContext(Dispatchers.IO) {
        val urls = listOf(
            "$jsDelivrQuranBase/editions/ara-quranuthmanihaf/pages/$pageNo.min.json",
            "$jsDelivrQuranBase/editions/ara-quranuthmanihaf/pages/$pageNo.json",
            "$rawGitHubQuranBase/editions/ara-quranuthmanihaf/pages/$pageNo.min.json",
            "$alQuranCloudBase/$pageNo/quran-uthmani"
        )
        var lastError: Throwable? = null
        for (url in urls) {
            try {
                val body = executeGet(url)
                val parsed = parseVerses(body)
                if (parsed.isNotEmpty()) {
                    return@withContext parsed
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw (lastError ?: IOException("تعذر تحميل الصفحة $pageNo من جميع المصادر"))
    }

    suspend fun fetchTafsirMuyassarPage(
        pageNo: Int,
        surahsOnPage: Set<Int> = emptySet()
    ): Map<String, String> = withContext(Dispatchers.IO) {
        // 1. Primary: jsDelivr CDN (100% free & unlimited requests), cached per surah
        if (surahsOnPage.isNotEmpty()) {
            val combined = mutableMapOf<String, String>()
            var allLoaded = true
            for (surah in surahsOnPage) {
                val cached = surahTafsirCache[surah]
                if (cached != null) {
                    combined.putAll(cached)
                } else {
                    val fetched = fetchTafsirForSurahFromCdn(surah)
                    if (fetched.isNotEmpty()) {
                        surahTafsirCache[surah] = fetched
                        combined.putAll(fetched)
                    } else {
                        allLoaded = false
                    }
                }
            }
            if (combined.isNotEmpty() && allLoaded) {
                return@withContext combined
            }
        }

        // 2. Fallback: api.alquran.cloud page-level Tafsir Muyassar
        runCatching {
            val body = executeGet("$alQuranCloudBase/$pageNo/ar.muyassar")
            parseVerses(body).associate { "${it.chapter}:${it.verse}" to it.text }
        }.getOrDefault(emptyMap())
    }

    private fun fetchTafsirForSurahFromCdn(surahNo: Int): Map<String, String> {
        return runCatching {
            val body = executeGet("$jsDelivrTafsirBase/$surahNo.json")
            val array = JSONArray(body)
            val map = HashMap<String, String>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val s = obj.optInt("surah", surahNo)
                val a = obj.optInt("ayah", 0)
                val text = obj.optString("text", "").trim()
                if (s > 0 && a > 0 && text.isNotEmpty()) {
                    map["$s:$a"] = text
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchInfoMetadata(): RemoteInfoMetadata? = withContext(Dispatchers.IO) {
        runCatching {
            val body = fetchWithFallback("$jsDelivrQuranBase/info.min.json", "$jsDelivrQuranBase/info.json")
            val root = JSONObject(body)
            val chapters = root.optJSONArray("chapters") ?: JSONArray()
            val startPages = mutableMapOf<Int, Int>()
            for (i in 0 until chapters.length()) {
                val obj = chapters.optJSONObject(i) ?: continue
                val num = obj.optInt("chapter", 0)
                val verses = obj.optJSONArray("verses")
                val firstPage = verses?.optJSONObject(0)?.optInt("page", 1) ?: 1
                if (num in 1..114) {
                    startPages[num] = firstPage
                }
            }
            val sajdaSet = mutableSetOf<String>()
            val sajdas = root.optJSONObject("sajdas")?.optJSONArray("references")
            if (sajdas != null) {
                for (i in 0 until sajdas.length()) {
                    val sObj = sajdas.optJSONObject(i) ?: continue
                    val ch = sObj.optInt("chapter", 0)
                    val vs = sObj.optInt("verse", 0)
                    if (ch > 0 && vs > 0) sajdaSet.add("$ch:$vs")
                }
            }
            RemoteInfoMetadata(startPages, sajdaSet)
        }.getOrNull()
    }

    suspend fun downloadBinaryFile(url: String, target: File): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val body = response.body ?: return@use false
                target.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    FileOutputStream(target).use { output ->
                        input.copyTo(output)
                    }
                }
                true
            }
        }.getOrDefault(false)
    }

    private suspend fun fetchWithFallback(primaryUrl: String, fallbackUrl: String): String =
        withContext(Dispatchers.IO) {
            try {
                executeGet(primaryUrl)
            } catch (primaryError: IOException) {
                executeGet(fallbackUrl)
            }
        }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            return response.body?.string() ?: throw IOException("Empty response body for $url")
        }
    }

    /**
     * Parses responses from ALL supported mirrors:
     * 1. fawazahmed0/quran-api pages endpoint: {"pages": [{"chapter":1,"verse":1,"text":"..."}]}
     * 2. fawazahmed0/quran-api edition endpoint: {"quran": [...]}
     * 3. api.alquran.cloud page endpoint: {"data": {"ayahs": [{"surah":{"number":1},"numberInSurah":1,"text":"..."}]}}
     */
    private fun parseVerses(jsonString: String): List<RemoteVerseItem> {
        val root = JSONObject(jsonString)

        // Case 1 & 2: jsDelivr / GitHub Raw fawazahmed0 format
        val directArray = root.optJSONArray("pages")
            ?: root.optJSONArray("quran")
            ?: root.optJSONArray("chapter")
        if (directArray != null && directArray.length() > 0) {
            val items = ArrayList<RemoteVerseItem>(directArray.length())
            for (i in 0 until directArray.length()) {
                val obj = directArray.optJSONObject(i) ?: continue
                val chapter = obj.optInt("chapter", 0)
                val verse = obj.optInt("verse", 0)
                val text = obj.optString("text", "").trim().removePrefix("\uFEFF")
                if (chapter > 0 && verse > 0 && text.isNotEmpty()) {
                    items.add(RemoteVerseItem(chapter, verse, text))
                }
            }
            if (items.isNotEmpty()) return items
        }

        // Case 3: api.alquran.cloud format
        val ayahsArray = root.optJSONObject("data")?.optJSONArray("ayahs")
        if (ayahsArray != null && ayahsArray.length() > 0) {
            val items = ArrayList<RemoteVerseItem>(ayahsArray.length())
            for (i in 0 until ayahsArray.length()) {
                val obj = ayahsArray.optJSONObject(i) ?: continue
                val chapter = obj.optJSONObject("surah")?.optInt("number", 0) ?: 0
                val verse = obj.optInt("numberInSurah", 0)
                val text = obj.optString("text", "").trim().removePrefix("\uFEFF")
                if (chapter > 0 && verse > 0 && text.isNotEmpty()) {
                    items.add(RemoteVerseItem(chapter, verse, text))
                }
            }
            return items
        }

        return emptyList()
    }
}
