package com.abdulrahmandawood.quran.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.AudioCacheManager
import com.abdulrahmandawood.quran.core.util.CachedAudioProgress
import com.abdulrahmandawood.quran.core.util.IslamicCalendarHelper
import com.abdulrahmandawood.quran.domain.model.AdhanVoice
import com.abdulrahmandawood.quran.domain.model.PrayerCityPreset
import com.abdulrahmandawood.quran.domain.model.PrayerTimings
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun PrayerScreen(
    settings: ReaderSettings,
    timings: PrayerTimings,
    isLoading: Boolean,
    errorText: String?,
    previewingAdhanId: String?,
    adhanDownloadStates: Map<String, CachedAudioProgress> = emptyMap(),
    initialSubTab: Int = 0,
    onRefresh: () -> Unit,
    onSelectCity: (PrayerCityPreset) -> Unit,
    onUpdateGps: (Double, Double) -> Unit,
    onUpdateAdhanPrefs: (enabled: Boolean, preMinutes: Int, voiceId: String) -> Unit,
    onPreviewAdhan: (AdhanVoice) -> Unit,
    onDownloadAdhan: (AdhanVoice) -> Unit = {},
    onDeleteAdhan: (AdhanVoice) -> Unit = {},
    onUpdateOccasionAlerts: (whiteDays: Boolean, monThu: Boolean, dhulHijjah: Boolean, ramadan: Boolean) -> Unit
) {
    val palette = LocalQuranPalette.current
    val context = LocalContext.current
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var showCityPicker by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            fetchLastKnownLocation(context)?.let { (lat, lon) ->
                onUpdateGps(lat, lon)
            }
        }
    }

    val requestGps: () -> Unit = {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            val loc = fetchLastKnownLocation(context)
            if (loc != null) {
                onUpdateGps(loc.first, loc.second)
            }
        } else {
            locationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Segmented sub-tabs: Prayer Times | Qibla | Hijri Calendar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("المواقيت", "القبلة", "التقويم الهجري").forEachIndexed { idx, label ->
                val active = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) palette.surface else Color.Transparent)
                        .clickable { subTab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.accent else palette.textMuted
                        )
                    )
                }
            }
        }

        when (subTab) {
            0 -> PrayerTimingsTab(
                settings = settings,
                timings = timings,
                isLoading = isLoading,
                errorText = errorText,
                previewingAdhanId = previewingAdhanId,
                adhanDownloadStates = adhanDownloadStates,
                showCityPicker = showCityPicker,
                onToggleCityPicker = { showCityPicker = !showCityPicker },
                onRefresh = onRefresh,
                onRequestGps = requestGps,
                onSelectCity = {
                    onSelectCity(it)
                    showCityPicker = false
                },
                onUpdateAdhanPrefs = onUpdateAdhanPrefs,
                onPreviewAdhan = onPreviewAdhan,
                onDownloadAdhan = onDownloadAdhan,
                onDeleteAdhan = onDeleteAdhan
            )

            1 -> QiblaCompassTab(
                settings = settings,
                onRequestGps = requestGps,
                onSelectCity = onSelectCity
            )

            2 -> HijriCalendarTab(
                settings = settings,
                timings = timings,
                onUpdateOccasionAlerts = onUpdateOccasionAlerts
            )
        }
    }
}

@Composable
private fun PrayerTimingsTab(
    settings: ReaderSettings,
    timings: PrayerTimings,
    isLoading: Boolean,
    errorText: String?,
    previewingAdhanId: String?,
    adhanDownloadStates: Map<String, CachedAudioProgress>,
    showCityPicker: Boolean,
    onToggleCityPicker: () -> Unit,
    onRefresh: () -> Unit,
    onRequestGps: () -> Unit,
    onSelectCity: (PrayerCityPreset) -> Unit,
    onUpdateAdhanPrefs: (Boolean, Int, String) -> Unit,
    onPreviewAdhan: (AdhanVoice) -> Unit,
    onDownloadAdhan: (AdhanVoice) -> Unit,
    onDeleteAdhan: (AdhanVoice) -> Unit
) {
    val palette = LocalQuranPalette.current
    val nextPrayer = remember(timings) { IslamicCalendarHelper.nextPrayerInfo(timings.orderedPrayers) }
    val preOptions = listOf(0, 5, 10, 15, 20, 30)
    var citySearchQuery by remember { mutableStateOf("") }
    var onlySyriaFilter by remember { mutableStateOf(true) }
    val filteredCities = remember(citySearchQuery, onlySyriaFilter) {
        val q = ArabicNormalizer.normalize(citySearchQuery.trim())
        IslamicCalendarHelper.CITY_PRESETS.filter { city ->
            if (q.isNotEmpty()) {
                val hay = ArabicNormalizer.normalize("${city.nameAr} ${city.cityQuery} ${city.countryQuery}")
                hay.contains(q)
            } else if (onlySyriaFilter) {
                city.countryQuery == "Syria"
            } else {
                true
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Next prayer hero card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(palette.accent, palette.accentDeep)))
                    .padding(18.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFE9C96E), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = settings.cityName,
                                style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFFE9C96E))
                            )
                        }
                        IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "الصلاة القادمة: ${nextPrayer.first}",
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White.copy(alpha = 0.85f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = IslamicCalendarHelper.formatTo12HourAr(nextPrayer.second),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp
                            )
                        )
                        Text(
                            text = nextPrayer.third,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color(0xFFE9C96E),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${timings.hijriDay} ${timings.hijriMonthAr} ${timings.hijriYear} هـ",
                        style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.8f))
                    )
                }
            }
        }

        // Location controls
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRequestGps,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("موقعي الحالي", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onToggleCityPicker,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اختر المدينة", color = palette.textPrimary, maxLines = 1)
                }
            }
        }

        if (showCityPicker) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("اختر مدينتك (سوريا والدول العربية):", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = citySearchQuery,
                            onValueChange = { citySearchQuery = it },
                            placeholder = { Text("ابحث عن مدينة (مثل: إدلب، دوما، القامشلي...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { onlySyriaFilter = true },
                                shape = RoundedCornerShape(8.dp),
                                color = if (onlySyriaFilter) palette.accent else palette.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "مدن سوريا",
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (onlySyriaFilter) Color.White else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Surface(
                                onClick = { onlySyriaFilter = false },
                                shape = RoundedCornerShape(8.dp),
                                color = if (!onlySyriaFilter) palette.accent else palette.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "جميع الدول العربية",
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (!onlySyriaFilter) Color.White else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        filteredCities.take(60).chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { city ->
                                    val selected = settings.cityName == city.nameAr && !settings.useGpsLocation
                                    Surface(
                                        onClick = { onSelectCity(city) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) palette.accent else palette.surfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = city.nameAr,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (selected) Color.White else palette.textPrimary,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                    }
                                }
                                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (errorText != null) {
            item {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.error)
                )
            }
        }

        // Daily timings table
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    timings.orderedPrayers.forEachIndexed { idx, (name, time) ->
                        val isNext = name == nextPrayer.first
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isNext) palette.accent.copy(alpha = 0.09f) else Color.Transparent)
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isNext) palette.accent else palette.textPrimary
                                )
                            )
                            Text(
                                text = IslamicCalendarHelper.formatTo12HourAr(time),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isNext) palette.gold else palette.textPrimary
                                )
                            )
                        }
                        if (idx < timings.orderedPrayers.lastIndex) {
                            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        // Adhan & pre-Adhan reminder preferences
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.gold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("تذكير الصلاة والأذان", fontWeight = FontWeight.Bold)
                                Text(
                                    "يعمل تلقائياً عند كل صلاة",
                                    style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted)
                                )
                            }
                        }
                        Switch(
                            checked = settings.adhanEnabled,
                            onCheckedChange = { onUpdateAdhanPrefs(it, settings.preAdhanMinutes, settings.adhanVoiceId) }
                        )
                    }

                    Text("موعد التنبيه:", style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        preOptions.forEach { min ->
                            val selected = settings.preAdhanMinutes == min
                            Surface(
                                onClick = { onUpdateAdhanPrefs(true, min, settings.adhanVoiceId) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accent else palette.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (min == 0) "الأذان" else "${min}د",
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else palette.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    Text("اختر صوت الأذان (يُحفظ محلياً ليعمل بدون إنترنت):", style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted))
                    AdhanVoice.entries.forEach { voice ->
                        val selected = settings.adhanVoiceId == voice.id
                        val isPreviewing = previewingAdhanId == voice.id
                        val dl = adhanDownloadStates[voice.id] ?: CachedAudioProgress()
                        Surface(
                            onClick = { onUpdateAdhanPrefs(settings.adhanEnabled, settings.preAdhanMinutes, voice.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.accent.copy(alpha = 0.08f) else palette.surfaceVariant,
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = voice.titleAr,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) palette.accent else palette.textPrimary
                                            )
                                            if (dl.isCached) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "محفوظ محلياً",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (dl.isCached) "${voice.subtitleAr} · محفوظ (${AudioCacheManager.formatBytesAr(dl.totalBytes)})" else voice.subtitleAr,
                                            style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (dl.isCached) {
                                            IconButton(onClick = { onDeleteAdhan(voice) }) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "حذف المحفوظ",
                                                    tint = palette.textMuted
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { onDownloadAdhan(voice) },
                                                enabled = !dl.isDownloading
                                            ) {
                                                if (dl.isDownloading) {
                                                    CircularProgressIndicator(
                                                        color = palette.accent,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Download,
                                                        contentDescription = "تحميل وحفظ",
                                                        tint = palette.gold
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onPreviewAdhan(voice) }) {
                                            Icon(
                                                imageVector = if (isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                contentDescription = if (isPreviewing) "إيقاف" else "استماع",
                                                tint = if (isPreviewing) palette.gold else palette.accent
                                            )
                                        }
                                    }
                                }
                                if (dl.isDownloading) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val frac = dl.fraction
                                    if (frac != null) {
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = palette.accent
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = palette.accent
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (dl.totalBytes > 0L) {
                                            "جاري التحميل: ${dl.percent}% (${AudioCacheManager.formatBytesAr(dl.loadedBytes)} / ${AudioCacheManager.formatBytesAr(dl.totalBytes)})"
                                        } else {
                                            "جاري التحميل: ${AudioCacheManager.formatBytesAr(dl.loadedBytes)}..."
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun QiblaCompassTab(
    settings: ReaderSettings,
    onRequestGps: () -> Unit,
    onSelectCity: (PrayerCityPreset) -> Unit
) {
    val palette = LocalQuranPalette.current
    val context = LocalContext.current
    var azimuth by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    val qiblaAngle = remember(settings.latitude, settings.longitude) {
        IslamicCalendarHelper.qiblaBearingDegrees(settings.latitude, settings.longitude).toFloat()
    }
    val distanceKm = remember(settings.latitude, settings.longitude) {
        IslamicCalendarHelper.distanceToKaabaKm(settings.latitude, settings.longitude)
    }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (accel == null || magnet == null) {
            hasSensor = false
            return@DisposableEffect onDispose {}
        }

        val gData = FloatArray(3)
        val mData = FloatArray(3)
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> System.arraycopy(event.values, 0, gData, 0, 3)
                    Sensor.TYPE_MAGNETIC_FIELD -> System.arraycopy(event.values, 0, mData, 0, 3)
                }
                if (SensorManager.getRotationMatrix(rotMatrix, null, gData, mData)) {
                    SensorManager.getOrientation(rotMatrix, orientation)
                    val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                    azimuth = deg
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        sm.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val needleRotation = if (hasSensor) (qiblaAngle - azimuth) else qiblaAngle

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Explore, contentDescription = null, tint = palette.gold, modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "اتجاه القبلة الشريفة",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                )
                Text(
                    text = "${settings.cityName} · زاوية ${ArabicNormalizer.toArabicDigits(qiblaAngle.toInt())}° · تبعد ${ArabicNormalizer.toArabicDigits(distanceKm)} كم",
                    style = MaterialTheme.typography.labelLarge.copy(color = palette.textMuted),
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            Box(
                modifier = Modifier.size(270.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(color = palette.surface, radius = r - 6f)
                    drawCircle(
                        color = palette.gold.copy(alpha = 0.65f),
                        radius = r - 6f,
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.25f),
                        radius = r - 28f,
                        style = Stroke(width = 2f)
                    )

                    // Cardinal tick marks
                    for (deg in 0 until 360 step 15) {
                        val isMajor = deg % 90 == 0
                        rotate(deg.toFloat() - if (hasSensor) azimuth else 0f, pivot = center) {
                            drawLine(
                                color = if (isMajor) palette.accent else palette.textMuted.copy(alpha = 0.4f),
                                start = Offset(center.x, 18f),
                                end = Offset(center.x, if (isMajor) 44f else 30f),
                                strokeWidth = if (isMajor) 4f else 2f
                            )
                        }
                    }

                    // Rotating Qibla Pointer Arrow
                    rotate(needleRotation, pivot = center) {
                        val arrowPath = Path().apply {
                            moveTo(center.x, 38f)
                            lineTo(center.x + 22f, center.y)
                            lineTo(center.x, center.y - 16f)
                            lineTo(center.x - 22f, center.y)
                            close()
                        }
                        drawPath(arrowPath, color = palette.accent)

                        // Kaaba square emblem near tip
                        drawRect(
                            color = Color(0xFF141816),
                            topLeft = Offset(center.x - 14f, 54f),
                            size = androidx.compose.ui.geometry.Size(28f, 28f)
                        )
                        drawLine(
                            color = Color(0xFFE9C96E),
                            start = Offset(center.x - 14f, 62f),
                            end = Offset(center.x + 14f, 62f),
                            strokeWidth = 4f
                        )
                    }

                    drawCircle(color = palette.gold, radius = 10f)
                }
            }
        }

        item {
            Text(
                text = if (hasSensor) {
                    "حرّك هاتفك أفقياً بشكل هادئ حتى يشير السهم إلى الكعبة المشرفة مباشرة."
                } else {
                    "جهازك لا يحتوي على مستشعر بوصلة — اتبع الزاوية الموضحة أعلاه نسبةً للشمال."
                },
                style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted),
                textAlign = TextAlign.Center
            )
        }

        item {
            Button(
                onClick = onRequestGps,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تحديث اتجاه القبلة من موقعي الحالي")
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أو اختر مدينتك:", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    IslamicCalendarHelper.CITY_PRESETS.take(6).chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { city ->
                                Surface(
                                    onClick = { onSelectCity(city) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (settings.cityName == city.nameAr) palette.accent else palette.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = city.nameAr,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (settings.cityName == city.nameAr) Color.White else palette.textPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HijriCalendarTab(
    settings: ReaderSettings,
    timings: PrayerTimings,
    onUpdateOccasionAlerts: (Boolean, Boolean, Boolean, Boolean) -> Unit
) {
    val palette = LocalQuranPalette.current
    val occasions = remember(
        settings.occasionWhiteDays,
        settings.occasionMonThu,
        settings.occasionDhulHijjah,
        settings.occasionRamadan
    ) {
        IslamicCalendarHelper.upcomingOccasions(
            enableWhiteDays = settings.occasionWhiteDays,
            enableMonThu = settings.occasionMonThu,
            enableDhulHijjah = settings.occasionDhulHijjah,
            enableRamadan = settings.occasionRamadan
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.accent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color(0xFFE9C96E), modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${ArabicNormalizer.toArabicDigits(timings.hijriDay)} ${timings.hijriMonthAr} ${ArabicNormalizer.toArabicDigits(timings.hijriYear)} هـ",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Serif,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = IslamicCalendarHelper.gregorianDateLabelAr(),
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.85f))
                    )
                }
            }
        }

        item {
            Text(
                text = "المناسبات وأيام الصيام القادمة",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        items(occasions, key = { it.id }) { occ ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, if (occ.daysAway == 0) palette.gold else palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = occ.titleAr,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        )
                        Text(
                            text = occ.descriptionAr,
                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = occ.dateLabelAr,
                            style = MaterialTheme.typography.labelSmall.copy(color = palette.gold, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (occ.daysAway == 0) palette.goldSoft else palette.surfaceVariant
                    ) {
                        Text(
                            text = when (occ.daysAway) {
                                0 -> "اليوم"
                                1 -> "غداً"
                                else -> "بعد ${ArabicNormalizer.toArabicDigits(occ.daysAway)} ي"
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (occ.daysAway == 0) palette.gold else palette.accent
                            )
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تخصيص تنبيهات المناسبات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    OccasionSwitchRow("الأيام البيض (١٣، ١٤، ١٥)", settings.occasionWhiteDays) {
                        onUpdateOccasionAlerts(it, settings.occasionMonThu, settings.occasionDhulHijjah, settings.occasionRamadan)
                    }
                    OccasionSwitchRow("صيام الاثنين والخميس", settings.occasionMonThu) {
                        onUpdateOccasionAlerts(settings.occasionWhiteDays, it, settings.occasionDhulHijjah, settings.occasionRamadan)
                    }
                    OccasionSwitchRow("عشر ذي الحجة ويوم عرفة", settings.occasionDhulHijjah) {
                        onUpdateOccasionAlerts(settings.occasionWhiteDays, settings.occasionMonThu, it, settings.occasionRamadan)
                    }
                    OccasionSwitchRow("شهر رمضان المبارك", settings.occasionRamadan) {
                        onUpdateOccasionAlerts(settings.occasionWhiteDays, settings.occasionMonThu, settings.occasionDhulHijjah, it)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun OccasionSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@SuppressLint("MissingPermission")
private fun fetchLastKnownLocation(context: Context): Pair<Double, Double>? {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        val best = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        best?.let { it.latitude to it.longitude }
    }.getOrNull()
}
