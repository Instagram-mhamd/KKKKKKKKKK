package com.abdulrahmandawood.quran.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.IslamicCalendarHelper
import com.abdulrahmandawood.quran.domain.model.PrayerTimings
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.domain.model.UserProgressStats
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahButton
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun DashboardScreen(
    settings: ReaderSettings,
    timings: PrayerTimings,
    stats: UserProgressStats,
    onContinueReading: (Int) -> Unit,
    onOpenQuranTab: () -> Unit,
    onOpenPrayerTab: (subTab: Int) -> Unit,
    onOpenAdhkarTab: (subTab: Int) -> Unit,
    onOpenProgressTab: () -> Unit,
    onOpenSadaqahDialog: () -> Unit,
    systemNotificationsAllowed: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {}
) {
    val palette = LocalQuranPalette.current
    val nextPrayer = remember(timings) { IslamicCalendarHelper.nextPrayerInfo(timings.orderedPrayers) }
    val upcomingOcc = remember(
        settings.occasionWhiteDays,
        settings.occasionMonThu,
        settings.occasionDhulHijjah,
        settings.occasionRamadan
    ) {
        IslamicCalendarHelper.upcomingOccasions(
            settings.occasionWhiteDays,
            settings.occasionMonThu,
            settings.occasionDhulHijjah,
            settings.occasionRamadan
        ).firstOrNull()
    }

    val savedPage = if (settings.lastSavedAtMillis > 0L) settings.lastSavedPage else settings.lastReadPage
    val savedProgress = (savedPage / 604f).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting + Hijri date + Next Prayer banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(palette.accent, palette.accentDeep)))
                    .clickable { onOpenPrayerTab(0) }
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${ArabicNormalizer.toArabicDigits(timings.hijriDay)} ${timings.hijriMonthAr} ${ArabicNormalizer.toArabicDigits(timings.hijriYear)} هـ",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color(0xFFE9C96E),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = settings.cityName,
                            style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.8f))
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "الصلاة القادمة: ${nextPrayer.first}",
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.9f))
                            )
                            Text(
                                text = IslamicCalendarHelper.formatTo12HourAr(nextPrayer.second),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 30.sp
                                )
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = nextPrayer.third,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color(0xFFE9C96E),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        if (!systemNotificationsAllowed) {
            item {
                Surface(
                    onClick = onRequestNotificationPermission,
                    shape = RoundedCornerShape(18.dp),
                    color = palette.goldSoft,
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.gold)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "فعّل الإشعارات والتنبيهات",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                )
                                Text(
                                    text = "لتصلك تنبيهات الأذان والتحديثات الجديدة",
                                    style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestNotificationPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("تفعيل", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Continue Reading Saved Progress Card
        item {
            Surface(
                onClick = { onContinueReading(savedPage) },
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = palette.gold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تابع القراءة من حيث توقفت",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = palette.accent)
                            )
                        }
                        Text(
                            text = "${ArabicNormalizer.toArabicDigits((savedProgress * 100).toInt())}٪",
                            style = MaterialTheme.typography.labelLarge.copy(color = palette.gold, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "سورة ${settings.lastSavedSurahName} · صفحة ${ArabicNormalizer.toArabicDigits(savedPage)} من ٦٠٤",
                        style = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { savedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = palette.accent,
                        trackColor = palette.surfaceVariant
                    )
                }
            }
        }

        // Daily calm motivation strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "قرأت اليوم",
                    value = "${ArabicNormalizer.toArabicDigits(stats.pagesReadToday)} ص",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenProgressTab
                )
                MetricTile(
                    label = "سلسلة القراءة",
                    value = "${ArabicNormalizer.toArabicDigits(stats.readingStreakDays)} أيام",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenProgressTab
                )
                MetricTile(
                    label = "أذكار الصباح",
                    value = "${ArabicNormalizer.toArabicDigits(stats.morningAdhkarStreak)} أيام",
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenAdhkarTab(0) }
                )
            }
        }

        // Upcoming occasion banner
        if (upcomingOcc != null) {
            item {
                Surface(
                    onClick = { onOpenPrayerTab(2) },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.goldSoft,
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = palette.gold)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = upcomingOcc.titleAr,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                )
                                Text(
                                    text = upcomingOcc.dateLabelAr,
                                    style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                )
                            }
                        }
                        Text(
                            text = when (upcomingOcc.daysAway) {
                                0 -> "اليوم"
                                1 -> "غداً"
                                else -> "بعد ${ArabicNormalizer.toArabicDigits(upcomingOcc.daysAway)} ي"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(color = palette.accent, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Organized Quick Access Grid
        item {
            Text(
                text = "وصول سريع",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickGridCard("المصحف الشريف", Icons.Default.MenuBook, Modifier.weight(1f), onOpenQuranTab)
                QuickGridCard("اتجاه القبلة", Icons.Default.Explore, Modifier.weight(1f)) { onOpenPrayerTab(1) }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickGridCard("أذكار صوتية", Icons.Default.Headphones, Modifier.weight(1f)) { onOpenAdhkarTab(0) }
                QuickGridCard("المسبحة الرقمية", Icons.Default.TouchApp, Modifier.weight(1f)) { onOpenAdhkarTab(3) }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickGridCard("مواقيت الصلاة", Icons.Default.Mosque, Modifier.weight(1f)) { onOpenPrayerTab(0) }
                QuickGridCard("إنجازاتي والختمة", Icons.Default.EmojiEvents, Modifier.weight(1f), onOpenProgressTab)
            }
        }

        // Mandatory Sadaqah Jariyah button
        item {
            Spacer(modifier = Modifier.height(6.dp))
            SadaqahJariyahButton(onClick = onOpenSadaqahDialog)
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalQuranPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickGridCard(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalQuranPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                ),
                maxLines = 1
            )
        }
    }
}
