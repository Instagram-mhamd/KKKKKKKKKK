package com.abdulrahmandawood.quran.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.domain.model.BookmarkCategory
import com.abdulrahmandawood.quran.domain.model.QuranFontStyle
import com.abdulrahmandawood.quran.domain.model.QuranTheme
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.ui.components.AyahActionSheet
import com.abdulrahmandawood.quran.ui.components.TafsirCardDialog
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette
import com.abdulrahmandawood.quran.ui.viewmodel.PageUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafReaderScreen(
    initialPage: Int,
    loadedPages: Map<Int, PageUiState>,
    settings: ReaderSettings,
    highlightedAyahKey: String?,
    onBack: () -> Unit,
    onPageVisible: (Int) -> Unit,
    onSaveProgress: (page: Int, surahName: String, ayah: Int) -> Unit,
    onRetryPage: (Int) -> Unit,
    onBookmark: (Ayah, BookmarkCategory) -> Unit,
    onLoadNote: suspend (Int, Int) -> String,
    onSaveNote: (Ayah, String) -> Unit,
    onPlayAyah: (Ayah) -> Unit,
    onPlayPage: (List<Ayah>) -> Unit,
    onPlayAyahRange: (surah: Int, startAyah: Int, endAyah: Int, repeatCount: Int) -> Unit,
    onSetTheme: (QuranTheme) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineSpacing: (Float) -> Unit,
    onSetFontStyle: (QuranFontStyle) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalQuranPalette.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = (initialPage - 1).coerceIn(0, QuranConstants.TOTAL_PAGES - 1),
        pageCount = { QuranConstants.TOTAL_PAGES }
    )

    var showChrome by remember { mutableStateOf(true) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showRangeDialog by remember { mutableStateOf(false) }
    var selectedAyah by remember { mutableStateOf<Ayah?>(null) }
    var tafsirAyah by remember { mutableStateOf<Ayah?>(null) }
    var selectedNoteText by remember { mutableStateOf("") }

    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onPageVisible(pagerState.currentPage + 1)
    }

    LaunchedEffect(selectedAyah?.key) {
        selectedNoteText = selectedAyah?.let { onLoadNote(it.surah, it.ayah) }.orEmpty()
    }

    val currentPageNo = pagerState.currentPage + 1
    val currentPageData = loadedPages[currentPageNo]?.page
    val juzNo = currentPageData?.juz ?: QuranConstants.juzForPage(currentPageNo)
    val hizbNo = currentPageData?.hizb ?: QuranConstants.hizbForPage(currentPageNo)
    val surahTitle = currentPageData?.primarySurahName
        ?: QuranConstants.SURAHS.lastOrNull { it.startPage <= currentPageNo }?.nameAr.orEmpty()

    val fontFamily = remember(settings.fontStyle) {
        when (settings.fontStyle) {
            QuranFontStyle.UTHMANI -> FontFamily.Serif
            QuranFontStyle.NASKH -> FontFamily.SansSerif
            QuranFontStyle.BOLD -> FontFamily.Serif
        }
    }
    val fontWeight = if (settings.fontStyle == QuranFontStyle.BOLD) FontWeight.Bold else FontWeight.Normal

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showChrome = !showChrome }
        ) { pageIndex ->
            val pageNo = pageIndex + 1
            val uiState = loadedPages[pageNo]

            when {
                uiState == null || uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = palette.accent)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "جاري تحميل الصفحة ${ArabicNormalizer.toArabicDigits(pageNo)}...",
                                color = palette.textMuted
                            )
                        }
                    }
                }

                uiState.error != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = uiState.error,
                                textAlign = TextAlign.Center,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onRetryPage(pageNo) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }

                uiState.page != null -> {
                    val page = uiState.page
                    val groupedBySurah = remember(page.ayahs) { page.ayahs.groupBy { it.surah } }

                    // Mushaf double-hairline ornamental page frame
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 68.dp)
                            .border(1.2.dp, palette.gold.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
                            .padding(4.dp)
                            .border(0.6.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(11.dp))
                            .background(palette.surface, RoundedCornerShape(11.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 18.dp)
                        ) {
                            groupedBySurah.forEach { (surahNum, ayahs) ->
                                val startsSurah = ayahs.firstOrNull()?.ayah == 1
                                if (startsSurah) {
                                    // Ornate Surah Header Banner
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp)
                                            .background(palette.surfaceVariant, RoundedCornerShape(12.dp))
                                            .border(1.dp, palette.gold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                            .padding(vertical = 10.dp, horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "۞   سورة ${QuranConstants.surahName(surahNum)}   ۞",
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.accent
                                            )
                                        )
                                    }

                                    if (surahNum != 1 && surahNum != 9) {
                                        Text(
                                            text = QuranConstants.BASMALAH,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp, bottom = 12.dp),
                                            textAlign = TextAlign.Center,
                                            style = TextStyle(
                                                fontFamily = FontFamily.Serif,
                                                fontSize = (settings.fontSizeSp * 0.94f).sp,
                                                color = palette.textPrimary
                                            )
                                        )
                                    }
                                }

                                val annotated = remember(
                                    ayahs,
                                    highlightedAyahKey,
                                    selectedAyah?.key,
                                    tafsirAyah?.key,
                                    settings.fontSizeSp,
                                    palette
                                ) {
                                    buildAnnotatedString {
                                        ayahs.forEach { ayah ->
                                            val isHighlighted = ayah.key == highlightedAyahKey ||
                                                ayah.key == selectedAyah?.key ||
                                                ayah.key == tafsirAyah?.key
                                            pushStringAnnotation(tag = "AYAH", annotation = ayah.key)
                                            withStyle(
                                                SpanStyle(
                                                    background = if (isHighlighted) palette.highlightAyah else Color.Transparent,
                                                    color = palette.textPrimary
                                                )
                                            ) {
                                                append(ayah.textUthmani)
                                                append(" ")
                                            }
                                            withStyle(
                                                SpanStyle(
                                                    color = palette.gold,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = (settings.fontSizeSp * 0.78f).sp
                                                )
                                            ) {
                                                if (ayah.isSajda) append("۩ ")
                                                append("﴿${ArabicNormalizer.toArabicDigits(ayah.ayah)}﴾ ")
                                            }
                                            pop()
                                        }
                                    }
                                }

                                @Suppress("DEPRECATION")
                                ClickableText(
                                    text = annotated,
                                    style = TextStyle(
                                        fontFamily = fontFamily,
                                        fontWeight = fontWeight,
                                        fontSize = settings.fontSizeSp.sp,
                                        lineHeight = (settings.fontSizeSp * settings.lineSpacingMultiplier).sp,
                                        textAlign = TextAlign.Justify
                                    ),
                                    onClick = { offset ->
                                        val annotation = annotated
                                            .getStringAnnotations(tag = "AYAH", start = offset, end = offset)
                                            .firstOrNull()
                                        if (annotation != null) {
                                            selectedAyah = ayahs.firstOrNull { it.key == annotation.item }
                                        } else {
                                            showChrome = !showChrome
                                        }
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "۞  ${ArabicNormalizer.toArabicDigits(pageNo)}  ۞",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = palette.gold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        // Toggleable Top Bar
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                border = BorderStroke(0.5.dp, palette.divider),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "سورة $surahTitle",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "الجزء ${ArabicNormalizer.toArabicDigits(juzNo)} · الحزب ${ArabicNormalizer.toArabicDigits(hizbNo)} · ص ${ArabicNormalizer.toArabicDigits(currentPageNo)}",
                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val firstAyah = currentPageData?.ayahs?.firstOrNull()?.ayah ?: 1
                                onSaveProgress(currentPageNo, surahTitle, firstAyah)
                            }
                        ) {
                            Icon(
                                Icons.Default.BookmarkAdd,
                                contentDescription = "حفظ التقدم في القرآن",
                                tint = palette.gold
                            )
                        }
                        IconButton(onClick = { showTypographySheet = true }) {
                            Icon(Icons.Default.FormatSize, contentDescription = "الخط والمظهر", tint = palette.accent)
                        }
                    }
                }
            }
        }

        // Toggleable Bottom Reader Action Bar: Full Page Play + Ayah Range + Instant Tafsir
        AnimatedVisibility(
            visible = showChrome && currentPageData != null && currentPageData.ayahs.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isCurrentSaved = settings.lastSavedPage == currentPageNo
                    OutlinedButton(
                        onClick = {
                            val firstAyah = currentPageData?.ayahs?.firstOrNull()?.ayah ?: 1
                            onSaveProgress(currentPageNo, surahTitle, firstAyah)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isCurrentSaved) palette.accent else palette.gold.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            tint = if (isCurrentSaved) palette.accent else palette.gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCurrentSaved) {
                                "تم حفظ التقدم هنا (ص ${ArabicNormalizer.toArabicDigits(currentPageNo)})"
                            } else {
                                "حفظ التقدم في القرآن (ص ${ArabicNormalizer.toArabicDigits(currentPageNo)})"
                            },
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { currentPageData?.ayahs?.let(onPlayPage) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.weight(1.25f)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تشغيل الصفحة", fontSize = 12.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { showRangeDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = palette.gold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تحديد نطاق", color = palette.textPrimary, fontSize = 12.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                val first = currentPageData?.ayahs?.firstOrNull { it.key == highlightedAyahKey }
                                    ?: currentPageData?.ayahs?.firstOrNull()
                                if (first != null) tafsirAyah = first
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.divider),
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("التفسير", color = palette.textPrimary, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Ayah Action Sheet -> clicking Tafsir opens the dedicated TafsirCardDialog immediately
        val activeAyah = selectedAyah
        if (activeAyah != null) {
            AyahActionSheet(
                ayah = activeAyah,
                surahName = QuranConstants.surahName(activeAyah.surah),
                existingNoteText = selectedNoteText,
                onDismiss = { selectedAyah = null },
                onOpenTafsir = {
                    tafsirAyah = activeAyah
                    selectedAyah = null
                },
                onBookmark = { category ->
                    onBookmark(activeAyah, category)
                    selectedAyah = null
                },
                onSaveNote = { text -> onSaveNote(activeAyah, text) },
                onPlayAyah = { ayah ->
                    onPlayAyah(ayah)
                    selectedAyah = null
                }
            )
        }

        // Instant Tafsir Card Dialog with Arabic Voice Readout
        val activeTafsir = tafsirAyah
        if (activeTafsir != null) {
            val pageAyahs = currentPageData?.ayahs.orEmpty()
            val idx = pageAyahs.indexOfFirst { it.key == activeTafsir.key }
            TafsirCardDialog(
                ayah = activeTafsir,
                surahName = QuranConstants.surahName(activeTafsir.surah),
                canGoPrev = idx > 0,
                canGoNext = idx in 0 until pageAyahs.lastIndex,
                onPrev = {
                    if (idx > 0) tafsirAyah = pageAyahs[idx - 1]
                },
                onNext = {
                    if (idx in 0 until pageAyahs.lastIndex) tafsirAyah = pageAyahs[idx + 1]
                },
                onPlayAyah = { ayah -> onPlayAyah(ayah) },
                onDismiss = { tafsirAyah = null }
            )
        }

        // Custom Ayah Range Playback Dialog
        if (showRangeDialog && currentPageData != null && currentPageData.ayahs.isNotEmpty()) {
            AyahRangePickerDialog(
                pageAyahs = currentPageData.ayahs,
                onDismiss = { showRangeDialog = false },
                onStartRange = { surahNum, fromAyah, toAyah, repeatCount ->
                    onPlayAyahRange(surahNum, fromAyah, toAyah, repeatCount)
                    showRangeDialog = false
                }
            )
        }

        // Typography & Theme Sheet
        if (showTypographySheet) {
            ModalBottomSheet(
                onDismissRequest = { showTypographySheet = false },
                containerColor = palette.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("إعدادات القراءة والخط", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))

                    Text("المظهر", style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuranTheme.entries.forEach { theme ->
                            Surface(
                                onClick = { onSetTheme(theme) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (settings.theme == theme) palette.accent else palette.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = theme.labelAr,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = TextAlign.Center,
                                    color = if (settings.theme == theme) Color.White else palette.textPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    Text("نوع الخط", style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuranFontStyle.entries.forEach { style ->
                            Surface(
                                onClick = { onSetFontStyle(style) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (settings.fontStyle == style) palette.accent else palette.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = style.labelAr,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = TextAlign.Center,
                                    color = if (settings.fontStyle == style) Color.White else palette.textPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    Text("حجم الخط: ${ArabicNormalizer.toArabicDigits(settings.fontSizeSp.toInt())}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.fontSizeSp,
                        onValueChange = onSetFontSize,
                        valueRange = 18f..38f,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )

                    Text("تباعد الأسطر: ${"%.1f".format(settings.lineSpacingMultiplier)}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.lineSpacingMultiplier,
                        onValueChange = onSetLineSpacing,
                        valueRange = 1.4f..2.6f,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("إبقاء الشاشة مضاءة أثناء القراءة")
                        Switch(checked = settings.keepScreenOn, onCheckedChange = onSetKeepScreenOn)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage((currentPageNo).coerceAtMost(603)) }
                            showTypographySheet = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text("إغلاق وتطبيق")
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahRangePickerDialog(
    pageAyahs: List<Ayah>,
    onDismiss: () -> Unit,
    onStartRange: (surah: Int, startAyah: Int, endAyah: Int, repeatCount: Int) -> Unit
) {
    val palette = LocalQuranPalette.current
    val surahNumbers = remember(pageAyahs) { pageAyahs.map { it.surah }.distinct() }
    var selectedSurah by remember(surahNumbers) { mutableIntStateOf(surahNumbers.first()) }
    val maxAyahForSurah = remember(selectedSurah) {
        QuranConstants.SURAHS.firstOrNull { it.number == selectedSurah }?.ayahCount ?: 7
    }
    val defaultStart = remember(selectedSurah, pageAyahs) {
        pageAyahs.firstOrNull { it.surah == selectedSurah }?.ayah ?: 1
    }
    val defaultEnd = remember(selectedSurah, pageAyahs) {
        pageAyahs.lastOrNull { it.surah == selectedSurah }?.ayah ?: maxAyahForSurah
    }

    var startAyah by remember(selectedSurah) { mutableIntStateOf(defaultStart) }
    var endAyah by remember(selectedSurah) { mutableIntStateOf(defaultEnd) }
    var repeatCount by remember { mutableIntStateOf(1) }
    val repeatOptions = listOf(1, 3, 5, 7, 10)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = "تحديد نطاق التلاوة",
                fontWeight = FontWeight.Bold,
                color = palette.accent
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (surahNumbers.size > 1) {
                    Text("اختر السورة:", style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        surahNumbers.forEach { num ->
                            val active = num == selectedSurah
                            Surface(
                                onClick = { selectedSurah = num },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) palette.accent else palette.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = QuranConstants.surahName(num),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    color = if (active) Color.White else palette.textPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "سورة ${QuranConstants.surahName(selectedSurah)} (عدد الآيات: ${ArabicNormalizer.toArabicDigits(maxAyahForSurah)})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                // Start ayah
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("من الآية", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { if (startAyah > 1) startAyah-- },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            modifier = Modifier.size(34.dp)
                        ) { Text("-") }
                        Text(
                            text = ArabicNormalizer.toArabicDigits(startAyah),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = palette.accent)
                        )
                        OutlinedButton(
                            onClick = {
                                if (startAyah < maxAyahForSurah) {
                                    startAyah++
                                    if (endAyah < startAyah) endAyah = startAyah
                                }
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            modifier = Modifier.size(34.dp)
                        ) { Text("+") }
                    }
                }

                // End ayah
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("إلى الآية", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { if (endAyah > startAyah) endAyah-- },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            modifier = Modifier.size(34.dp)
                        ) { Text("-") }
                        Text(
                            text = ArabicNormalizer.toArabicDigits(endAyah),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = palette.gold)
                        )
                        OutlinedButton(
                            onClick = { if (endAyah < maxAyahForSurah) endAyah++ },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            modifier = Modifier.size(34.dp)
                        ) { Text("+") }
                    }
                }

                Text("تكرار كل آية:", style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeatOptions.forEach { count ->
                        val active = count == repeatCount
                        Surface(
                            onClick = { repeatCount = count },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.accent else palette.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "×$count",
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                color = if (active) Color.White else palette.textPrimary,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStartRange(selectedSurah, startAyah, endAyah, repeatCount) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("بدء التلاوة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = palette.textMuted)
            }
        }
    )
}
