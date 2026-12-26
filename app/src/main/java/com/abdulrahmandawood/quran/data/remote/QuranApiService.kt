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

class QuranApiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val baseCdn = "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1"

    suspend fun fetchUthmaniPage(pageNo: Int): List<RemoteVerseItem> {
        val minUrl = "$baseCdn/editions/ara-quranuthmanihaf/pages/$pageNo.min.json"
        val fullUrl = "$baseCdn/editions/ara-quranuthmanihaf/pages/$pageNo.json"
        val body = fetchWithFallback(minUrl, fullUrl)
        return parseVerses(body)
    }

    suspend fun fetchTafsirMuyassarPage(pageNo: Int): Map<String, String> {
        val minUrl = "$baseCdn/editions/ara-quranalmuyassar/pages/$pageNo.min.json"
        val fullUrl = "$baseCdn/editions/ara-quranalmuyassar/pages/$pageNo.json"
        return runCatching {
            val body = fetchWithFallback(minUrl, fullUrl)
            parseVerses(body).associate { "${it.chapter}:${it.verse}" to it.text }
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchInfoMetadata(): RemoteInfoMetadata? = withContext(Dispatchers.IO) {
        runCatching {
            val body = fetchWithFallback("$baseCdn/info.min.json", "$baseCdn/info.json")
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

    private fun parseVerses(jsonString: String): List<RemoteVerseItem> {
        val root = JSONObject(jsonString)
        val array = root.optJSONArray("quran") ?: return emptyList()
        val items = ArrayList<RemoteVerseItem>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val chapter = obj.optInt("chapter", 0)
            val verse = obj.optInt("verse", 0)
            val text = obj.optString("text", "").trim()
            if (chapter > 0 && verse > 0 && text.isNotEmpty()) {
                items.add(RemoteVerseItem(chapter, verse, text))
            }
        }
        return items
    }
}
