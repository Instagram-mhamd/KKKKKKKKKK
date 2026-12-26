package com.abdulrahmandawood.quran.core.util

import android.os.Build
import com.abdulrahmandawood.quran.domain.model.HijriOccasion
import com.abdulrahmandawood.quran.domain.model.PrayerCityPreset
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object IslamicCalendarHelper {

    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206

    val CITY_PRESETS = listOf(
        PrayerCityPreset("مكة المكرمة", "Makkah", "Saudi Arabia", 21.4225, 39.8262, 4),
        PrayerCityPreset("المدينة المنورة", "Madinah", "Saudi Arabia", 24.4672, 39.6111, 4),
        PrayerCityPreset("الرياض", "Riyadh", "Saudi Arabia", 24.7136, 46.6753, 4),
        PrayerCityPreset("جدة", "Jeddah", "Saudi Arabia", 21.4858, 39.1925, 4),
        PrayerCityPreset("القدس الشريف", "Jerusalem", "Palestine", 31.7683, 35.2137, 3),
        PrayerCityPreset("القاهرة", "Cairo", "Egypt", 30.0444, 31.2357, 5),
        PrayerCityPreset("دمشق", "Damascus", "Syria", 33.5138, 36.2765, 3),
        PrayerCityPreset("عمّان", "Amman", "Jordan", 31.9454, 35.9284, 3),
        PrayerCityPreset("بغداد", "Baghdad", "Iraq", 33.3152, 44.3661, 3),
        PrayerCityPreset("دبي", "Dubai", "United Arab Emirates", 25.2048, 55.2708, 16),
        PrayerCityPreset("الكويت", "Kuwait City", "Kuwait", 29.3759, 47.9774, 9),
        PrayerCityPreset("الدوحة", "Doha", "Qatar", 25.2854, 51.5310, 10),
        PrayerCityPreset("إسطنبول", "Istanbul", "Turkey", 41.0082, 28.9784, 13),
        PrayerCityPreset("الدار البيضاء", "Casablanca", "Morocco", 33.5731, -7.5898, 21),
        PrayerCityPreset("الجزائر", "Algiers", "Algeria", 36.7538, 3.0588, 19),
        PrayerCityPreset("تونس", "Tunis", "Tunisia", 36.8065, 10.1815, 18),
        PrayerCityPreset("لندن", "London", "United Kingdom", 51.5074, -0.1278, 2),
        PrayerCityPreset("باريس", "Paris", "France", 48.8566, 2.3522, 12)
    )

    private val HIJRI_MONTHS_AR = listOf(
        "",
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    fun hijriMonthName(month: Int): String = HIJRI_MONTHS_AR.getOrElse(month.coerceIn(1, 12)) { "محرم" }

    fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun gregorianDateLabelAr(): String {
        val sdf = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
        return sdf.format(Date())
    }

    fun qiblaBearingDegrees(lat: Double, lon: Double): Double {
        val phi1 = Math.toRadians(lat)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LON - lon)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun distanceToKaabaKm(lat: Double, lon: Double): Int {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - lat)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2).pow(2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return (r * c).toInt()
    }

    fun currentHijriTuple(): Triple<Int, Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val h = HijrahDate.now()
            Triple(
                h.get(ChronoField.DAY_OF_MONTH),
                h.get(ChronoField.MONTH_OF_YEAR),
                h.get(ChronoField.YEAR)
            )
        } else {
            Triple(1, 1, 1448)
        }
    }

    fun upcomingOccasions(
        enableWhiteDays: Boolean = true,
        enableMonThu: Boolean = true,
        enableDhulHijjah: Boolean = true,
        enableRamadan: Boolean = true
    ): List<HijriOccasion> {
        val list = mutableListOf<HijriOccasion>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val today = LocalDate.now()
            var nextMonThuAdded = false
            var nextWhiteDayAdded = false
            var ramadanAdded = false
            var dhulHijjahAdded = false
            var arafahAdded = false
            var ashuraAdded = false

            for (offset in 0..365) {
                val g = today.plusDays(offset.toLong())
                val h = HijrahDate.from(g)
                val hDay = h.get(ChronoField.DAY_OF_MONTH)
                val hMonth = h.get(ChronoField.MONTH_OF_YEAR)
                val dow = g.dayOfWeek.value // 1=Mon, 4=Thu

                if (enableMonThu && !nextMonThuAdded && (dow == 1 || dow == 4)) {
                    val dayName = if (dow == 1) "الاثنين" else "الخميس"
                    list += HijriOccasion(
                        id = "fast_$dayName",
                        titleAr = "صيام يوم $dayName",
                        descriptionAr = "سُنة نبوية مباركة تُرفع فيها الأعمال إلى الله تعالى.",
                        dateLabelAr = "$hDay ${hijriMonthName(hMonth)}",
                        daysAway = offset,
                        category = "fasting"
                    )
                    nextMonThuAdded = true
                }

                if (enableWhiteDays && !nextWhiteDayAdded && hDay in 13..15 && hMonth != 9) {
                    list += HijriOccasion(
                        id = "white_days",
                        titleAr = "الأيام البيض (١٣، ١٤، ١٥)",
                        descriptionAr = "صيام ثلاثة أيام من كل شهر هجري يعدل صيام الدهر.",
                        dateLabelAr = "$hDay ${hijriMonthName(hMonth)}",
                        daysAway = offset,
                        category = "white_days"
                    )
                    nextWhiteDayAdded = true
                }

                if (enableRamadan && !ramadanAdded && hMonth == 9 && (hDay == 1 || offset == 0)) {
                    list += HijriOccasion(
                        id = "ramadan",
                        titleAr = if (offset == 0) "نحن في شهر رمضان المبارك" else "دخول شهر رمضان المبارك",
                        descriptionAr = "شهر الصيام والقيام والقرآن، فيه ليلة خير من ألف شهر.",
                        dateLabelAr = "$hDay رمضان",
                        daysAway = offset,
                        category = "ramadan"
                    )
                    ramadanAdded = true
                }

                if (enableDhulHijjah && !dhulHijjahAdded && hMonth == 12 && (hDay == 1 || (offset == 0 && hDay <= 10))) {
                    list += HijriOccasion(
                        id = "dhul_hijjah",
                        titleAr = if (offset == 0) "عشر ذي الحجة المباركة" else "دخول عشر ذي الحجة",
                        descriptionAr = "أحب أيام العمل الصالح إلى الله تعالى — التكبير والذكر والصيام.",
                        dateLabelAr = "$hDay ذو الحجة",
                        daysAway = offset,
                        category = "dhul_hijjah"
                    )
                    dhulHijjahAdded = true
                }

                if (enableDhulHijjah && !arafahAdded && hMonth == 12 && hDay == 9) {
                    list += HijriOccasion(
                        id = "arafah",
                        titleAr = "يوم عرفة",
                        descriptionAr = "صيامه يكفّر السنة الماضية والباقية لغير الحاج.",
                        dateLabelAr = "9 ذو الحجة",
                        daysAway = offset,
                        category = "dhul_hijjah"
                    )
                    arafahAdded = true
                }

                if (!ashuraAdded && hMonth == 1 && hDay == 10) {
                    list += HijriOccasion(
                        id = "ashura",
                        titleAr = "يوم عاشوراء",
                        descriptionAr = "صيامه يكفّر ذنوب السنة الماضية ويُستحب صيام تاسوعاء معه.",
                        dateLabelAr = "10 محرم",
                        daysAway = offset,
                        category = "season"
                    )
                    ashuraAdded = true
                }

                if (list.size >= 6) break
            }
        } else {
            val cal = Calendar.getInstance()
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val isMonThu = dow == Calendar.MONDAY || dow == Calendar.THURSDAY
            if (enableMonThu) {
                list += HijriOccasion(
                    id = "mon_thu_fallback",
                    titleAr = "صيام الاثنين والخميس",
                    descriptionAr = "سُنة نبوية مباركة تُرفع فيها الأعمال إلى الله.",
                    dateLabelAr = if (isMonThu) "اليوم" else "قريبًا",
                    daysAway = if (isMonThu) 0 else 2,
                    category = "fasting"
                )
            }
            if (enableWhiteDays) {
                list += HijriOccasion(
                    id = "white_days_fallback",
                    titleAr = "الأيام البيض (١٣، ١٤، ١٥)",
                    descriptionAr = "صيام ثلاثة أيام من منتصف كل شهر هجري.",
                    dateLabelAr = "منتصف الشهر الهجري",
                    daysAway = 7,
                    category = "white_days"
                )
            }
        }
        return list.sortedBy { it.daysAway }
    }

    fun nextPrayerInfo(orderedPrayers: List<Pair<String, String>>): Triple<String, String, String> {
        val now = Calendar.getInstance()
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val selectable = orderedPrayers.filter { it.first != "الشروق" }

        for ((name, hhmm) in selectable) {
            val pMin = parseTimeMinutes(hhmm) ?: continue
            if (pMin > nowMinutes) {
                val diff = pMin - nowMinutes
                val h = diff / 60
                val m = diff % 60
                val remain = if (h > 0) "بعد $h س و $m د" else "بعد $m دقيقة"
                return Triple(name, hhmm, remain)
            }
        }
        val first = selectable.firstOrNull() ?: ("الفجر" to "05:00")
        val pMin = (parseTimeMinutes(first.second) ?: 300) + 1440
        val diff = pMin - nowMinutes
        val h = diff / 60
        val m = diff % 60
        return Triple(first.first, first.second, "بعد $h س و $m د")
    }

    fun parseTimeMinutes(raw: String): Int? {
        val clean = raw.trim().substringBefore(" ")
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }
}
