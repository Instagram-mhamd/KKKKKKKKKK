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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

@Immutable
private data class SurahRowUi(
    val number: Int,
    val numberAr: String,
    val title: String,
    val meta: String,
    val pageLabel: String,
    val startPage: Int
)

@Immutable
private data class JuzRowUi(
    val number: Int,
    val numberAr: String,
    val title: String,
    val meta: String,
    val pageLabel: String,
    val startPage: Int
)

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

    // Precompute formatted strings once — zero string allocations during scroll
    val surahRows = remember(surahs) {
        surahs.map { s ->
            SurahRowUi(
                number = s.number,
                numberAr = ArabicNormalizer.toArabicDigits(s.number),
                title = "سورة ${s.nameAr}",
                meta = "${s.revelationTypeAr} · ${ArabicNormalizer.toArabicDigits(s.ayahCount)} آية",
                pageLabel = "ص ${ArabicNormalizer.toArabicDigits(s.startPage)}",
                startPage = s.startPage
            )
        }
    }

    val juzRows = remember(juzs) {
        juzs.map { j ->
            JuzRowUi(
                number = j.number,
                numberAr = ArabicNormalizer.toArabicDigits(j.number),
                title = j.nameAr,
                meta = "من سورة ${j.startSurahName} آية ${ArabicNormalizer.toArabicDigits(j.startAyah)} · الحزب ${ArabicNormalizer.toArabicDigits(j.hizbStart)}",
                pageLabel = "ص ${ArabicNormalizer.toArabicDigits(j.startPage)}",
                startPage = j.startPage
            )
        }
    }

    // Cache TextStyles once per theme change — eliminates Style allocations on every row bind
    val surahTitleStyle = remember(palette.textPrimary) {
        TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
    }
    val juzTitleStyle = remember(palette.textPrimary) {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
    }
    val metaStyle = remember(palette.textMuted) {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp,
            color = palette.textMuted
        )
    }
    val surahNumStyle = remember(palette.accent) {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent
        )
    }
    val juzNumStyle = remember(palette.gold) {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.gold
        )
    }
    val pageStyle = remember(palette.gold) {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.gold
        )
    }
    val chevronStyle = remember(palette.textMuted) {
        TextStyle(
            fontSize = 20.sp,
            color = palette.textMuted.copy(alpha = 0.55f)
        )
    }

    val badgeFillSurah = palette.surfaceVariant
    val badgeFillJuz = palette.goldSoft
    val badgeStroke = palette.gold.copy(alpha = 0.38f)
    val dividerColor = palette.divider

    val resumePage = khatmahBookmark?.page ?: lastReadPage
    val resumeLabel = remember(khatmahBookmark, resumePage) {
        if (khatmahBookmark != null) {
            "متابعة فاصل الختمة · سورة ${khatmahBookmark.surahName} آية ${ArabicNormalizer.toArabicDigits(khatmahBookmark.ayah)}"
        } else {
            "متابعة القراءة · الصفحة ${ArabicNormalizer.toArabicDigits(resumePage)}"
        }
    }

    val heroShape = remember { RoundedCornerShape(20.dp) }
    val heroBrush = remember(palette.accent, palette.accentDeep) {
        Brush.linearGradient(listOf(palette.accent, palette.accentDeep))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Hero resume card
        item(key = "hero", contentType = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(heroBrush)
                    .drawBehind {
                        drawRoundRect(
                            color = palette.gold.copy(alpha = 0.5f),
                            cornerRadius = CornerRadius(20.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    .clickable { onOpenPage(resumePage) }
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "۞  المصحف الشريف",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color(0xFFE9C96E),
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "القرآن الكريم",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Serif,
                                fontSize = 26.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = resumeLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .drawBehind {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.14f),
                                    cornerRadius = CornerRadius(14.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFFE9C96E).copy(alpha = 0.45f),
                                    cornerRadius = CornerRadius(14.dp.toPx()),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (khatmahBookmark != null) Icons.Default.Bookmark else Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFFE9C96E),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Download Quran for offline reading
        item(key = "download_card", contentType = "download") {
            val isFullyCached = cachedPageCount >= QuranConstants.TOTAL_PAGES
            Surface(
                shape = RoundedCornerShape(16.dp),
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
                                text = "حفظ المصحف للقراءة دون إنترنت",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isFullyCached) {
                                    "المصحف كاملاً والتفسير الميسر جاهزان للقراءة دائماً"
                                } else {
                                    "تم حفظ ${ArabicNormalizer.toArabicDigits(cachedPageCount)} من ٦٠٤ صفحة على جهازك"
                                },
                                style = metaStyle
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تحميل المصحف والتفسير كاملاً")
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
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Segmented tab switcher
        item(key = "tabs", contentType = "tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selectedTab == 0) palette.surface else Color.Transparent)
                        .clickable { selectedTab = 0 }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "السور (١١٤)",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTab == 0) palette.accent else palette.textMuted
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selectedTab == 1) palette.surface else Color.Transparent)
                        .clickable { selectedTab = 1 }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "الأجزاء (٣٠)",
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTab == 1) palette.accent else palette.textMuted
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Ultra-lightweight fixed-height rows drawn via drawBehind (no clip layers, no separate divider nodes)
        if (selectedTab == 0) {
            items(
                items = surahRows,
                key = { it.number },
                contentType = { "surah" }
            ) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .drawBehind {
                            drawLine(
                                color = dividerColor,
                                start = Offset(0f, size.height),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1f
                            )
                        }
                        .clickable { onOpenPage(row.startPage) }
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .drawBehind {
                                val r = 10.dp.toPx()
                                drawRoundRect(color = badgeFillSurah, cornerRadius = CornerRadius(r, r))
                                drawRoundRect(
                                    color = badgeStroke,
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = row.numberAr,
                            textAlign = TextAlign.Center,
                            style = surahNumStyle
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = row.title, maxLines = 1, style = surahTitleStyle)
                        Text(text = row.meta, maxLines = 1, style = metaStyle)
                    }
                    Text(text = row.pageLabel, maxLines = 1, style = pageStyle)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "‹", style = chevronStyle)
                }
            }
        } else {
            items(
                items = juzRows,
                key = { "juz_${it.number}" },
                contentType = { "juz" }
            ) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .drawBehind {
                            drawLine(
                                color = dividerColor,
                                start = Offset(0f, size.height),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1f
                            )
                        }
                        .clickable { onOpenPage(row.startPage) }
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .drawBehind {
                                val r = 10.dp.toPx()
                                drawRoundRect(color = badgeFillJuz, cornerRadius = CornerRadius(r, r))
                                drawRoundRect(
                                    color = badgeStroke,
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = row.numberAr,
                            textAlign = TextAlign.Center,
                            style = juzNumStyle
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = row.title, maxLines = 1, style = juzTitleStyle)
                        Text(text = row.meta, maxLines = 1, style = metaStyle)
                    }
                    Text(text = row.pageLabel, maxLines = 1, style = pageStyle)
                }
            }
        }

        // Mandatory Sadaqah Jariyah button
        item(key = "sadaqah", contentType = "sadaqah") {
            Spacer(modifier = Modifier.height(18.dp))
            SadaqahJariyahButton(onClick = onOpenSadaqahDialog)
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
