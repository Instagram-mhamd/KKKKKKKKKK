package com.abdulrahmandawood.quran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.Bookmark
import com.abdulrahmandawood.quran.domain.model.DownloadProgress
import com.abdulrahmandawood.quran.domain.model.JuzInfo
import com.abdulrahmandawood.quran.domain.model.Surah
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahButton
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun HomeScreen(
    surahs: List<Surah>,
    juzs: List<JuzInfo>,
    khatmahBookmark: Bookmark?,
    lastReadPage: Int,
    cachedPageCount: Int,
    downloadProgress: DownloadProgress,
    onOpenPage: (Int) -> Unit,
    onStartOfflineDownload: () -> Unit,
    onOpenSadaqahDialog: () -> Unit
) {
    val palette = LocalQuranPalette.current
    var selectedTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Resume reading / Khatmah bookmark card
        item {
            val resumePage = khatmahBookmark?.page ?: lastReadPage
            val resumeLabel = if (khatmahBookmark != null) {
                "متابعة فاصل الختمة — سورة ${khatmahBookmark.surahName} آية ${ArabicNormalizer.toArabicDigits(khatmahBookmark.ayah)}"
            } else {
                "متابعة القراءة — الصفحة ${ArabicNormalizer.toArabicDigits(resumePage)}"
            }
            Surface(
                onClick = { onOpenPage(resumePage) },
                shape = RoundedCornerShape(16.dp),
                color = palette.accent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "القرآن الكريم",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                color = androidx.compose.ui.graphics.Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = resumeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
                            )
                        )
                    }
                    Icon(
                        imageVector = if (khatmahBookmark != null) Icons.Default.Bookmark else Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color(0xFFE5C15E)
                    )
                }
            }
        }

        // Offline Full Quran Download card
        item {
            val isFullyCached = cachedPageCount >= QuranConstants.TOTAL_PAGES
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تحميل المصحف كاملاً للعمل بدون إنترنت",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isFullyCached) {
                                    "جميع الصفحات الـ 604 والتفسير محفوظة محلياً"
                                } else {
                                    "محفوظ محلياً: $cachedPageCount من ${QuranConstants.TOTAL_PAGES} صفحة"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                            )
                        }
                        if (isFullyCached) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.accent)
                        }
                    }

                    if (downloadProgress.isDownloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.accent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${downloadProgress.statusText} (${downloadProgress.percent}%)",
                            style = MaterialTheme.typography.labelMedium.copy(color = palette.accent)
                        )
                    } else if (!isFullyCached) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onStartOfflineDownload,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("بدء التحميل الآن (النص + التفسير الميسر)")
                        }
                    }

                    if (downloadProgress.errorText != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = downloadProgress.errorText,
                            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.error)
                        )
                    }
                }
            }
        }

        // Tabs for Surahs and Juzs
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = palette.surface,
                contentColor = palette.accent
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("السور (114)", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("الأجزاء (30)", fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        if (selectedTab == 0) {
            items(surahs, key = { it.number }) { surah ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPage(surah.startPage) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.surfaceVariant
                            ) {
                                Text(
                                    text = ArabicNormalizer.toArabicDigits(surah.number),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "سورة ${surah.nameAr}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp)
                                )
                                Text(
                                    text = "${surah.revelationTypeAr} · ${ArabicNormalizer.toArabicDigits(surah.ayahCount)} آية",
                                    style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                )
                            }
                        }
                        Text(
                            text = "ص ${ArabicNormalizer.toArabicDigits(surah.startPage)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.gold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                HorizontalDivider(color = palette.divider)
            }
        } else {
            items(juzs, key = { it.number }) { juz ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPage(juz.startPage) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = juz.nameAr,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp)
                            )
                            Text(
                                text = "يبدأ من سورة ${juz.startSurahName} آية ${ArabicNormalizer.toArabicDigits(juz.startAyah)} · الحزب ${ArabicNormalizer.toArabicDigits(juz.hizbStart)}",
                                style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                            )
                        }
                        Text(
                            text = "ص ${ArabicNormalizer.toArabicDigits(juz.startPage)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.gold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                HorizontalDivider(color = palette.divider)
            }
        }

        // Prominent Sadaqah Jariyah button at the bottom of Home
        item {
            Spacer(modifier = Modifier.height(6.dp))
            SadaqahJariyahButton(onClick = onOpenSadaqahDialog)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
