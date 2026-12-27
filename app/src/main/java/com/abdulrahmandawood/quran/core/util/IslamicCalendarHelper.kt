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
        // Syria — All 14 governorates & major cities/towns
        PrayerCityPreset("دمشق", "Damascus", "Syria", 33.5138, 36.2765, 3),
        PrayerCityPreset("دوما (ريف دمشق)", "Douma", "Syria", 33.5718, 36.4027, 3),
        PrayerCityPreset("جرمانا (ريف دمشق)", "Jaramana", "Syria", 33.4855, 36.3489, 3),
        PrayerCityPreset("داريا (ريف دمشق)", "Darayya", "Syria", 33.4584, 36.2367, 3),
        PrayerCityPreset("حرستا (ريف دمشق)", "Harasta", "Syria", 33.5586, 36.3653, 3),
        PrayerCityPreset("الزبداني (ريف دمشق)", "Zabadani", "Syria", 33.7249, 36.1004, 3),
        PrayerCityPreset("قطنا (ريف دمشق)", "Qatana", "Syria", 33.4375, 36.0792, 3),
        PrayerCityPreset("يبرود (ريف دمشق)", "Yabroud", "Syria", 33.9692, 36.6572, 3),
        PrayerCityPreset("النبك (ريف دمشق)", "An-Nabk", "Syria", 34.0247, 36.7289, 3),
        PrayerCityPreset("التل (ريف دمشق)", "Al-Tall", "Syria", 33.6104, 36.3106, 3),
        PrayerCityPreset("حلب", "Aleppo", "Syria", 36.2021, 37.1343, 3),
        PrayerCityPreset("الباب (حلب)", "Al-Bab", "Syria", 36.3705, 37.5157, 3),
        PrayerCityPreset("منبج (حلب)", "Manbij", "Syria", 36.5282, 37.9549, 3),
        PrayerCityPreset("عفرين (حلب)", "Afrin", "Syria", 36.5119, 36.8695, 3),
        PrayerCityPreset("أعزاز (حلب)", "Azaz", "Syria", 36.5866, 37.0463, 3),
        PrayerCityPreset("جرابلس (حلب)", "Jarabulus", "Syria", 36.8175, 38.0111, 3),
        PrayerCityPreset("السفيرة (حلب)", "Al-Safira", "Syria", 36.0772, 37.3728, 3),
        PrayerCityPreset("عين العرب (حلب)", "Kobani", "Syria", 36.8909, 38.3535, 3),
        PrayerCityPreset("حمص", "Homs", "Syria", 34.7324, 36.7137, 3),
        PrayerCityPreset("تدمر (حمص)", "Palmyra", "Syria", 34.5608, 38.2683, 3),
        PrayerCityPreset("القصير (حمص)", "Al-Qusayr", "Syria", 34.5092, 36.5789, 3),
        PrayerCityPreset("تلكلخ (حمص)", "Talkalakh", "Syria", 34.6681, 36.2561, 3),
        PrayerCityPreset("الرستن (حمص)", "Al-Rastan", "Syria", 34.9258, 36.7336, 3),
        PrayerCityPreset("حماة", "Hama", "Syria", 35.1318, 36.7578, 3),
        PrayerCityPreset("سلمية (حماة)", "Salamiyah", "Syria", 35.0113, 37.0532, 3),
        PrayerCityPreset("مصياف (حماة)", "Masyaf", "Syria", 35.0653, 36.3406, 3),
        PrayerCityPreset("محردة (حماة)", "Mahardah", "Syria", 35.2494, 36.5789, 3),
        PrayerCityPreset("السقيلبية (حماة)", "Al-Suqaylabiyah", "Syria", 35.3669, 36.3928, 3),
        PrayerCityPreset("اللاذقية", "Latakia", "Syria", 35.5317, 35.7918, 3),
        PrayerCityPreset("جبلة (اللاذقية)", "Jableh", "Syria", 35.3619, 35.9256, 3),
        PrayerCityPreset("القرداحة (اللاذقية)", "Qardaha", "Syria", 35.4581, 36.0589, 3),
        PrayerCityPreset("طرطوس", "Tartus", "Syria", 34.8959, 35.8867, 3),
        PrayerCityPreset("بانياس (طرطوس)", "Baniyas", "Syria", 35.1819, 35.9486, 3),
        PrayerCityPreset("صافيتا (طرطوس)", "Safita", "Syria", 34.8206, 36.1156, 3),
        PrayerCityPreset("دريكيش (طرطوس)", "Duraykish", "Syria", 34.8953, 36.1439, 3),
        PrayerCityPreset("إدلب", "Idlib", "Syria", 35.9306, 36.6339, 3),
        PrayerCityPreset("معرة النعمان (إدلب)", "Maarrat al-Numan", "Syria", 35.6476, 36.6745, 3),
        PrayerCityPreset("أريحا (إدلب)", "Ariha", "Syria", 35.8139, 36.6097, 3),
        PrayerCityPreset("جسر الشغور (إدلب)", "Jisr al-Shughur", "Syria", 35.8142, 36.3192, 3),
        PrayerCityPreset("سراقب (إدلب)", "Saraqib", "Syria", 35.8639, 36.8011, 3),
        PrayerCityPreset("الدانا (إدلب)", "Dana", "Syria", 36.2122, 36.7694, 3),
        PrayerCityPreset("سرمدا (إدلب)", "Sarmada", "Syria", 36.1836, 36.7317, 3),
        PrayerCityPreset("درعا", "Daraa", "Syria", 32.6189, 36.1021, 3),
        PrayerCityPreset("إزرع (درعا)", "Izra", "Syria", 32.8706, 36.2561, 3),
        PrayerCityPreset("نوى (درعا)", "Nawa", "Syria", 32.8903, 36.0406, 3),
        PrayerCityPreset("الصنمين (درعا)", "Al-Sanamayn", "Syria", 33.0717, 36.1836, 3),
        PrayerCityPreset("بصرى الشام (درعا)", "Bosra", "Syria", 32.5175, 36.4819, 3),
        PrayerCityPreset("السويداء", "As-Suwayda", "Syria", 32.7090, 36.5695, 3),
        PrayerCityPreset("شهبا (السويداء)", "Shahba", "Syria", 32.8553, 36.6286, 3),
        PrayerCityPreset("صلخد (السويداء)", "Salkhad", "Syria", 32.4919, 36.7106, 3),
        PrayerCityPreset("القنيطرة", "Quneitra", "Syria", 33.1258, 35.8244, 3),
        PrayerCityPreset("خان أرنبة (القنيطرة)", "Khan Arnabah", "Syria", 33.1844, 35.8819, 3),
        PrayerCityPreset("دير الزور", "Deir ez-Zor", "Syria", 35.3359, 40.1408, 3),
        PrayerCityPreset("الميادين (دير الزور)", "Mayadin", "Syria", 35.0189, 40.4539, 3),
        PrayerCityPreset("البوكمال (دير الزور)", "Abu Kamal", "Syria", 34.4525, 40.9197, 3),
        PrayerCityPreset("الرقة", "Raqqa", "Syria", 35.9506, 39.0079, 3),
        PrayerCityPreset("الطبقة (الرقة)", "Al-Tabqah", "Syria", 35.8389, 38.5458, 3),
        PrayerCityPreset("تل أبيض (الرقة)", "Tell Abyad", "Syria", 36.6975, 38.9539, 3),
        PrayerCityPreset("الحسكة", "Al-Hasakah", "Syria", 36.5024, 40.7477, 3),
        PrayerCityPreset("القامشلي (الحسكة)", "Qamishli", "Syria", 37.0522, 41.2314, 3),
        PrayerCityPreset("رأس العين (الحسكة)", "Ras al-Ayn", "Syria", 36.8511, 40.0706, 3),
        PrayerCityPreset("المالكية (الحسكة)", "Al-Malikiyah", "Syria", 37.1769, 42.1408, 3),
        // Saudi Arabia
        PrayerCityPreset("مكة المكرمة", "Makkah", "Saudi Arabia", 21.4225, 39.8262, 4),
        PrayerCityPreset("المدينة المنورة", "Madinah", "Saudi Arabia", 24.4672, 39.6111, 4),
        PrayerCityPreset("الرياض", "Riyadh", "Saudi Arabia", 24.7136, 46.6753, 4),
        PrayerCityPreset("جدة", "Jeddah", "Saudi Arabia", 21.4858, 39.1925, 4),
        PrayerCityPreset("الدمام", "Dammam", "Saudi Arabia", 26.4207, 50.0888, 4),
        PrayerCityPreset("الطائف", "Taif", "Saudi Arabia", 21.2703, 40.4158, 4),
        PrayerCityPreset("أبها", "Abha", "Saudi Arabia", 18.2164, 42.5053, 4),
        PrayerCityPreset("تبوك", "Tabuk", "Saudi Arabia", 28.3835, 36.5662, 4),
        // Egypt
        PrayerCityPreset("القاهرة", "Cairo", "Egypt", 30.0444, 31.2357, 5),
        PrayerCityPreset("الإسكندرية", "Alexandria", "Egypt", 31.2001, 29.9187, 5),
        PrayerCityPreset("الجيزة", "Giza", "Egypt", 30.0131, 31.2089, 5),
        PrayerCityPreset("المنصورة", "Mansoura", "Egypt", 31.0409, 31.3785, 5),
        PrayerCityPreset("أسيوط", "Asyut", "Egypt", 27.1809, 31.1837, 5),
        PrayerCityPreset("الأقصر", "Luxor", "Egypt", 25.6872, 32.6396, 5),
        PrayerCityPreset("أسوان", "Aswan", "Egypt", 24.0889, 32.8998, 5),
        // Levant & Iraq
        PrayerCityPreset("القدس الشريف", "Jerusalem", "Palestine", 31.7683, 35.2137, 3),
        PrayerCityPreset("غزة", "Gaza", "Palestine", 31.5017, 34.4668, 3),
        PrayerCityPreset("رام الله", "Ramallah", "Palestine", 31.9038, 35.2034, 3),
        PrayerCityPreset("نابلس", "Nablus", "Palestine", 32.2211, 35.2544, 3),
        PrayerCityPreset("الخليل", "Hebron", "Palestine", 31.5326, 35.0998, 3),
        PrayerCityPreset("عمّان", "Amman", "Jordan", 31.9454, 35.9284, 3),
        PrayerCityPreset("إربد", "Irbid", "Jordan", 32.5556, 35.8500, 3),
        PrayerCityPreset("الزرقاء", "Zarqa", "Jordan", 32.0728, 36.0880, 3),
        PrayerCityPreset("العقبة", "Aqaba", "Jordan", 29.5321, 35.0063, 3),
        PrayerCityPreset("بيروت", "Beirut", "Lebanon", 33.8938, 35.5018, 3),
        PrayerCityPreset("طرابلس (لبنان)", "Tripoli", "Lebanon", 34.4367, 35.8497, 3),
        PrayerCityPreset("صيدا", "Sidon", "Lebanon", 33.5631, 35.3689, 3),
        PrayerCityPreset("بغداد", "Baghdad", "Iraq", 33.3152, 44.3661, 3),
        PrayerCityPreset("الموصل", "Mosul", "Iraq", 36.3350, 43.1189, 3),
        PrayerCityPreset("البصرة", "Basra", "Iraq", 30.5085, 47.7804, 3),
        PrayerCityPreset("أربيل", "Erbil", "Iraq", 36.1911, 44.0092, 3),
        PrayerCityPreset("كركوك", "Kirkuk", "Iraq", 35.4681, 44.3922, 3),
        // Gulf
        PrayerCityPreset("دبي", "Dubai", "United Arab Emirates", 25.2048, 55.2708, 16),
        PrayerCityPreset("أبوظبي", "Abu Dhabi", "United Arab Emirates", 24.4539, 54.3773, 16),
        PrayerCityPreset("الشارقة", "Sharjah", "United Arab Emirates", 25.3463, 55.4209, 16),
        PrayerCityPreset("الكويت", "Kuwait City", "Kuwait", 29.3759, 47.9774, 9),
        PrayerCityPreset("الدوحة", "Doha", "Qatar", 25.2854, 51.5310, 10),
        PrayerCityPreset("المنامة", "Manama", "Bahrain", 26.2285, 50.5860, 8),
        PrayerCityPreset("مسقط", "Muscat", "Oman", 23.5880, 58.3829, 8),
        PrayerCityPreset("صلالة", "Salalah", "Oman", 17.0151, 54.0924, 8),
        PrayerCityPreset("صنعاء", "Sanaa", "Yemen", 15.3694, 44.1910, 4),
        PrayerCityPreset("عدن", "Aden", "Yemen", 12.7855, 45.0187, 4),
        PrayerCityPreset("تعز", "Taiz", "Yemen", 13.5795, 44.0209, 4),
        // Africa & Maghreb
        PrayerCityPreset("الخرطوم", "Khartoum", "Sudan", 15.5007, 32.5599, 5),
        PrayerCityPreset("أم درمان", "Omdurman", "Sudan", 15.6445, 32.4777, 5),
        PrayerCityPreset("طرابلس (ليبيا)", "Tripoli", "Libya", 32.8872, 13.1913, 5),
        PrayerCityPreset("بنغازي", "Benghazi", "Libya", 32.1194, 20.0868, 5),
        PrayerCityPreset("تونس", "Tunis", "Tunisia", 36.8065, 10.1815, 18),
        PrayerCityPreset("صفاقس", "Sfax", "Tunisia", 34.7406, 10.7603, 18),
        PrayerCityPreset("الجزائر", "Algiers", "Algeria", 36.7538, 3.0588, 19),
        PrayerCityPreset("وهران", "Oran", "Algeria", 35.6971, -0.6308, 19),
        PrayerCityPreset("قسنطينة", "Constantine", "Algeria", 36.3650, 6.6147, 19),
        PrayerCityPreset("الرباط", "Rabat", "Morocco", 34.0209, -6.8416, 21),
        PrayerCityPreset("الدار البيضاء", "Casablanca", "Morocco", 33.5731, -7.5898, 21),
        PrayerCityPreset("مراكش", "Marrakech", "Morocco", 31.6295, -7.9811, 21),
        PrayerCityPreset("فاس", "Fes", "Morocco", 34.0181, -5.0078, 21),
        PrayerCityPreset("نواكشوط", "Nouakchott", "Mauritania", 18.0735, -15.9582, 3),
        PrayerCityPreset("مقديشو", "Mogadishu", "Somalia", 2.0469, 45.3182, 3),
        PrayerCityPreset("جيبوتي", "Djibouti", "Djibouti", 11.5721, 43.1456, 3),
        PrayerCityPreset("موروني", "Moroni", "Comoros", -11.7172, 43.2473, 3),
        // Popular global diaspora cities
        PrayerCityPreset("إسطنبول", "Istanbul", "Turkey", 41.0082, 28.9784, 13),
        PrayerCityPreset("غازي عنتاب", "Gaziantep", "Turkey", 37.0662, 37.3833, 13),
        PrayerCityPreset("لندن", "London", "United Kingdom", 51.5074, -0.1278, 2),
        PrayerCityPreset("باريس", "Paris", "France", 48.8566, 2.3522, 12),
        PrayerCityPreset("برلين", "Berlin", "Germany", 52.5200, 13.4050, 3)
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

    fun formatTo12HourAr(raw: String): String {
        val clean = raw.trim().substringBefore(" ")
        val parts = clean.split(":")
        if (parts.size < 2) return raw
        val h24 = parts[0].toIntOrNull() ?: return raw
        val m = parts[1].toIntOrNull() ?: return raw
        val period = if (h24 < 12) "ص" else "م"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        val mm = m.toString().padStart(2, '0')
        return "$h12:$mm $period"
    }
}
