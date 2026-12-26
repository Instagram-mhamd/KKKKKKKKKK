package com.abdulrahmandawood.quran.data.remote

import com.abdulrahmandawood.quran.domain.model.PrayerTimings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class PrayerApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchByCoordinates(
        latitude: Double,
        longitude: Double,
        method: Int,
        locationLabel: String
    ): Result<PrayerTimings> = withContext(Dispatchers.IO) {
        val url = "https://api.aladhan.com/v1/timings?latitude=$latitude&longitude=$longitude&method=$method"
        executeAndParse(url, locationLabel)
    }

    suspend fun fetchByCity(
        cityQuery: String,
        countryQuery: String,
        method: Int,
        locationLabel: String
    ): Result<PrayerTimings> = withContext(Dispatchers.IO) {
        val city = URLEncoder.encode(cityQuery, "UTF-8")
        val country = URLEncoder.encode(countryQuery, "UTF-8")
        val url = "https://api.aladhan.com/v1/timingsByCity?city=$city&country=$country&method=$method"
        executeAndParse(url, locationLabel)
    }

    private fun executeAndParse(url: String, locationLabel: String): Result<PrayerTimings> =
        runCatching {
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                require(resp.isSuccessful) { "HTTP ${resp.code}" }
                val body = resp.body?.string().orEmpty()
                val data = JSONObject(body).getJSONObject("data")
                val timings = data.getJSONObject("timings")
                val dateObj = data.getJSONObject("date")
                val hijri = dateObj.getJSONObject("hijri")
                val gregorian = dateObj.getJSONObject("gregorian")
                val hMonthObj = hijri.getJSONObject("month")
                val hWeekdayObj = hijri.optJSONObject("weekday")

                fun cleanTime(key: String) = timings.optString(key, "05:00").substringBefore(" ")

                PrayerTimings(
                    fajr = cleanTime("Fajr"),
                    sunrise = cleanTime("Sunrise"),
                    dhuhr = cleanTime("Dhuhr"),
                    asr = cleanTime("Asr"),
                    maghrib = cleanTime("Maghrib"),
                    isha = cleanTime("Isha"),
                    hijriDay = hijri.optString("day", "1").toIntOrNull() ?: 1,
                    hijriMonth = hMonthObj.optInt("number", 1),
                    hijriMonthAr = hMonthObj.optString("ar", "محرم"),
                    hijriYear = hijri.optString("year", "1448").toIntOrNull() ?: 1448,
                    hijriWeekdayAr = hWeekdayObj?.optString("ar").orEmpty(),
                    gregorianDate = gregorian.optString("date", ""),
                    locationLabel = locationLabel,
                    fetchedAtMillis = System.currentTimeMillis()
                )
            }
        }
}
