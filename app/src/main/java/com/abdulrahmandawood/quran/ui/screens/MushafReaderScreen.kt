package com.abdulrahmandawood.quran.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onRetryPage: (Int) -> Unit,
    onBookmark: (Ayah, BookmarkCategory) -> Unit,
    onLoadNote: suspend (Int, Int) -> String,
    onSaveNote: (Ayah, String) -> Unit,
    onPlayAyah: (Ayah) -> Unit,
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
    var selectedAyah by remember { mutableStateOf<Ayah?>(null) }
    var selectedNoteText by remember { mutableStateOf("") }

    // Keep screen on while reading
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
    val surahTitle = currentPageData?.primarySurahName ?: QuranConstants.SURAHS.lastOrNull { it.startPage <= currentPageNo }?.nameAr.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface)
    ) {
        // Horizontal RTL pager simulating paper Mushaf pages (CompositionLocal provides RTL)
        HorizontalPager(
            state = pagerState,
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
                    val fontFamily = when (settings.fontStyle) {
                        QuranFontStyle.UTHMANI -> FontFamily.Serif
                        QuranFontStyle.NASKH -> FontFamily.SansSerif
                        QuranFontStyle.BOLD -> FontFamily.Serif
                    }
                    val fontWeight = if (settings.fontStyle == QuranFontStyle.BOLD) FontWeight.Bold else FontWeight.Normal

                    val groupedBySurah = remember(page.ayahs) { page.ayahs.groupBy { it.surah } }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 72.dp)
                    ) {
                        groupedBySurah.forEach { (surahNum, ayahs) ->
                            val startsSurah = ayahs.firstOrNull()?.ayah == 1
                            if (startsSurah) {
                                // Ornate Surah Header Banner
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.surfaceVariant,
                                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "سورة ${QuranConstants.surahName(surahNum)}",
                                        modifier = Modifier.padding(vertical = 10.dp),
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
                                            .padding(bottom = 12.dp),
                                        textAlign = TextAlign.Center,
                                        style = TextStyle(
                                            fontFamily = FontFamily.Serif,
                                            fontSize = (settings.fontSizeSp * 0.92f).sp,
                                            color = palette.textPrimary
                                        )
                                    )
                                }
                            }

                            val annotated = remember(ayahs, highlightedAyahKey, selectedAyah?.key, palette) {
                                buildAnnotatedString {
                                    ayahs.forEach { ayah ->
                                        val isHighlighted = ayah.key == highlightedAyahKey || ayah.key == selectedAyah?.key
                                        pushStringAnnotation(tag = "AYAH", annotation = ayah.key)
                                        withStyle(
                                            SpanStyle(
                                                background = if (isHighlighted) palette.highlightAyah else androidx.compose.ui.graphics.Color.Transparent,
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
                            text = "— ${ArabicNormalizer.toArabicDigits(pageNo)} —",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.gold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Toggleable Top Bar
        AnimatedVisibility(
            visible = showChrome,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.background.copy(alpha = 0.96f),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "سورة $surahTitle",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "الجزء ${ArabicNormalizer.toArabicDigits(juzNo)} · الحزب ${ArabicNormalizer.toArabicDigits(hizbNo)} · الصفحة ${ArabicNormalizer.toArabicDigits(currentPageNo)}",
                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                        )
                    }
                    IconButton(onClick = { showTypographySheet = true }) {
                        Icon(Icons.Default.FormatSize, contentDescription = "الخط والمظهر", tint = palette.accent)
                    }
                }
            }
        }

        // Bottom Sheet on Ayah Tap
        val activeAyah = selectedAyah
        if (activeAyah != null) {
            AyahActionSheet(
                ayah = activeAyah,
                surahName = QuranConstants.surahName(activeAyah.surah),
                existingNoteText = selectedNoteText,
                onDismiss = { selectedAyah = null },
                onBookmark = { category ->
                    onBookmark(activeAyah, category)
                    selectedAyah = null
                },
                onSaveNote = { text -> onSaveNote(activeAyah, text) },
                onPlayAyah = { ayah -> onPlayAyah(ayah) },
                onNavigateTafsir = { delta ->
                    val pageAyahs = currentPageData?.ayahs.orEmpty()
                    val idx = pageAyahs.indexOfFirst { it.key == activeAyah.key }
                    if (idx != -1) {
                        val nextIdx = (idx + delta).coerceIn(0, pageAyahs.lastIndex)
                        selectedAyah = pageAyahs[nextIdx]
                    }
                }
            )
        }

        // Font, Line Spacing & Theme Sheet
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
                                    color = if (settings.theme == theme) androidx.compose.ui.graphics.Color.White else palette.textPrimary,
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
                                    color = if (settings.fontStyle == style) androidx.compose.ui.graphics.Color.White else palette.textPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    Text("حجم الخط: ${settings.fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium)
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
