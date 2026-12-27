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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.domain.model.KhatmahHistoryItem
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.domain.model.QuranTheme
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.domain.model.UserProgressStats
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun ProgressAndMoreScreen(
    stats: UserProgressStats,
    settings: ReaderSettings,
    cachedPageCount: Int,
    khatmahPlan: KhatmahPlan,
    khatmahHistory: List<KhatmahHistoryItem>,
    onUpdateKhatmah: (totalDays: Int, currentPage: Int, reminderEnabled: Boolean, reminderHour: Int, reminderMinute: Int) -> Unit,
    onCompleteTodayWird: () -> Unit,
    onDeleteKhatmahHistory: (Long) -> Unit,
    onOpenPage: (Int) -> Unit,
    onSetTheme: (QuranTheme) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onStartOfflineDownload: () -> Unit,
    onOpenSadaqahDialog: () -> Unit,
    systemNotificationsAllowed: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
    initialTab: Int = 0
) {
    val palette = LocalQuranPalette.current
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("إنجازاتي", "الختمة", "الإعدادات").forEachIndexed { idx, label ->
                val active = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) palette.surface else Color.Transparent)
                        .clickable { tab = idx }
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

        when (tab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.accent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFE9C96E))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "ملخص إنجازاتك المباركة",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "قرأت اليوم ${ArabicNormalizer.toArabicDigits(stats.pagesReadToday)} صفحة · حافظت على أذكار الصباح لـ ${ArabicNormalizer.toArabicDigits(stats.morningAdhkarStreak)} أيام متتالية",
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFE9C96E))
                            )
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("إجمالي الصفحات", ArabicNormalizer.toArabicDigits(stats.totalPagesRead), Modifier.weight(1f))
                        StatCard("سلسلة القراءة", "${ArabicNormalizer.toArabicDigits(stats.readingStreakDays)} يوم", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("أذكار المساء", "${ArabicNormalizer.toArabicDigits(stats.eveningAdhkarStreak)} يوم", Modifier.weight(1f))
                        StatCard("إجمالي التسبيحات", ArabicNormalizer.toArabicDigits(stats.totalTasbeehAllTime), Modifier.weight(1f))
                    }
                }

                item {
                    Text(
                        text = "أوسمة المواظبة",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                items(stats.badges, key = { it.id }) { badge ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        border = BorderStroke(
                            1.dp,
                            if (badge.unlocked) palette.gold else palette.divider
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (badge.unlocked) palette.goldSoft else palette.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (badge.unlocked) Icons.Default.CheckCircle else Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (badge.unlocked) palette.gold else palette.textMuted
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = badge.titleAr,
                                        fontWeight = FontWeight.Bold,
                                        color = if (badge.unlocked) palette.accent else palette.textPrimary
                                    )
                                    Text(
                                        text = badge.descriptionAr,
                                        style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                    )
                                }
                            }
                            Text(
                                text = if (badge.unlocked) "مكتسب" else badge.progressLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (badge.unlocked) palette.gold else palette.textMuted,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }

            1 -> KhatmahOnlySection(
                khatmahPlan = khatmahPlan,
                khatmahHistory = khatmahHistory,
                onUpdateKhatmah = onUpdateKhatmah,
                onCompleteTodayWird = onCompleteTodayWird,
                onDeleteKhatmahHistory = onDeleteKhatmahHistory,
                onOpenPage = onOpenPage
            )

            2 -> SettingsScreen(
                settings = settings,
                cachedPageCount = cachedPageCount,
                systemNotificationsAllowed = systemNotificationsAllowed,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onSetPushNotificationsEnabled = onSetPushNotificationsEnabled,
                onSetTheme = onSetTheme,
                onSetKeepScreenOn = onSetKeepScreenOn,
                onSelectReciter = onSelectReciter,
                onStartOfflineDownload = onStartOfflineDownload,
                onOpenSadaqahDialog = onOpenSadaqahDialog
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalQuranPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun KhatmahOnlySection(
    khatmahPlan: KhatmahPlan,
    khatmahHistory: List<KhatmahHistoryItem>,
    onUpdateKhatmah: (totalDays: Int, currentPage: Int, reminderEnabled: Boolean, reminderHour: Int, reminderMinute: Int) -> Unit,
    onCompleteTodayWird: () -> Unit,
    onDeleteKhatmahHistory: (Long) -> Unit,
    onOpenPage: (Int) -> Unit
) {
    // Reuse the existing Khatmah UI in ToolsScreen by calling ToolsScreen with initialTab = 0 and hidden sub-tab?
    // Even cleaner: render direct compact cards right here.
    val palette = LocalQuranPalette.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ورد اليوم: صفحة ${ArabicNormalizer.toArabicDigits(khatmahPlan.todayStartPage)} إلى ${ArabicNormalizer.toArabicDigits(khatmahPlan.todayEndPage)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = palette.accent)
                    )
                    Text(
                        text = "المتبقي لإتمام الختمة: ${ArabicNormalizer.toArabicDigits(khatmahPlan.remainingPages)} صفحة · خطة ${ArabicNormalizer.toArabicDigits(khatmahPlan.totalDays)} يوماً",
                        style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.Button(
                            onClick = { onOpenPage(khatmahPlan.todayStartPage) },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("قراءة الورد")
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = onCompleteTodayWird,
                            border = BorderStroke(1.dp, palette.gold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تم الإتمام", color = palette.textPrimary)
                        }
                    }
                    Text("تغيير مدة الختمة:", style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 60, 90).forEach { days ->
                            val selected = khatmahPlan.totalDays == days
                            Surface(
                                onClick = {
                                    onUpdateKhatmah(days, khatmahPlan.currentPage, khatmahPlan.reminderEnabled, khatmahPlan.reminderHour, khatmahPlan.reminderMinute)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accent else palette.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${ArabicNormalizer.toArabicDigits(days)} ي",
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    color = if (selected) Color.White else palette.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = "الختمات المكتملة (${ArabicNormalizer.toArabicDigits(khatmahHistory.size)})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        items(khatmahHistory, key = { it.id }) { item ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ختمة كاملة (خطة ${ArabicNormalizer.toArabicDigits(item.totalDaysPlanned)} يوماً)", fontWeight = FontWeight.Bold)
                    androidx.compose.material3.TextButton(onClick = { onDeleteKhatmahHistory(item.id) }) {
                        Text("حذف", color = palette.textMuted)
                    }
                }
            }
        }
    }
}
