package com.abdulrahmandawood.quran.ui.screens

import android.app.TimePickerDialog
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.DhikrCategory
import com.abdulrahmandawood.quran.domain.model.KhatmahHistoryItem
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

private data class TasbeehFinish(
    val id: String,
    val labelAr: String,
    val bodyTop: Color,
    val bodyBottom: Color,
    val bodyEdge: Color,
    val bezelOuter: Color,
    val bezelInner: Color,
    val lcdBg: Color,
    val lcdText: Color,
    val buttonTop: Color,
    val buttonBottom: Color,
    val swatch: Color
)

private val TASBEEH_FINISHES = listOf(
    TasbeehFinish(
        id = "emerald",
        labelAr = "الزمردي الملكي",
        bodyTop = Color(0xFF1A6B46),
        bodyBottom = Color(0xFF0A3A24),
        bodyEdge = Color(0xFF3FA171),
        bezelOuter = Color(0xFF071B12),
        bezelInner = Color(0xFFC59B38),
        lcdBg = Color(0xFFBDD0BF),
        lcdText = Color(0xFF112118),
        buttonTop = Color(0xFFE7C86E),
        buttonBottom = Color(0xFFA77A1D),
        swatch = Color(0xFF0F5132)
    ),
    TasbeehFinish(
        id = "ivory",
        labelAr = "العاجي الذهبي",
        bodyTop = Color(0xFFFCF7EC),
        bodyBottom = Color(0xFFE3D5BC),
        bodyEdge = Color(0xFFC9A652),
        bezelOuter = Color(0xFF2B261C),
        bezelInner = Color(0xFFC29A3E),
        lcdBg = Color(0xFFD5DCD3),
        lcdText = Color(0xFF1D221B),
        buttonTop = Color(0xFF1F6E4A),
        buttonBottom = Color(0xFF0D4229),
        swatch = Color(0xFFE8DCC6)
    ),
    TasbeehFinish(
        id = "obsidian",
        labelAr = "الأسود الليلي",
        bodyTop = Color(0xFF262D2A),
        bodyBottom = Color(0xFF0E1210),
        bodyEdge = Color(0xFF5A6862),
        bezelOuter = Color(0xFF050606),
        bezelInner = Color(0xFF9FB0A8),
        lcdBg = Color(0xFFC8CFB9),
        lcdText = Color(0xFF131914),
        buttonTop = Color(0xFFDDE3DF),
        buttonBottom = Color(0xFF8C9690),
        swatch = Color(0xFF1B211E)
    )
)

private fun surahAtPage(page: Int): String {
    return QuranConstants.SURAHS.lastOrNull { it.startPage <= page }?.nameAr ?: "الفاتحة"
}

private fun formatTimeAr(hour: Int, minute: Int): String {
    val isPm = hour >= 12
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val hh = h12.toString().padStart(2, '0')
    val mm = minute.toString().padStart(2, '0')
    val suffix = if (isPm) "مساءً" else "صباحاً"
    return "${ArabicNormalizer.toArabicDigits(hh.toInt())}:${if (minute < 10) "٠" else ""}${ArabicNormalizer.toArabicDigits(mm.toInt())} $suffix"
}

@Composable
fun ToolsScreen(
    khatmahPlan: KhatmahPlan,
    khatmahHistory: List<KhatmahHistoryItem>,
    onUpdateKhatmah: (totalDays: Int, currentPage: Int, reminderEnabled: Boolean, reminderHour: Int, reminderMinute: Int) -> Unit,
    onCompleteTodayWird: () -> Unit,
    onDeleteKhatmahHistory: (Long) -> Unit,
    onOpenPage: (Int) -> Unit,
    observeTasbeeh: (String) -> Flow<Int>,
    onSaveTasbeeh: (String, Int) -> Unit
) {
    val palette = LocalQuranPalette.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Segmented tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("الختمة", "المسبحة", "الأذكار").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) palette.surface else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.accent else palette.textMuted
                        )
                    )
                }
            }
        }

        when (selectedTab) {
            // === KHATMAH TAB ===
            0 -> {
                var daysDraft by remember(khatmahPlan.totalDays) { mutableFloatStateOf(khatmahPlan.totalDays.toFloat()) }
                val estimatedDaily = ceil(604.0 / daysDraft.toInt().coerceAtLeast(1)).toInt()
                val startPage = khatmahPlan.todayStartPage
                val endPage = khatmahPlan.todayEndPage
                val startSurah = remember(startPage) { surahAtPage(startPage) }
                val endSurah = remember(endPage) { surahAtPage(endPage) }
                val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd", Locale("ar")) }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Today's Daily Wird Card
                    item(key = "wird_card") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.surface,
                            border = BorderStroke(1.2.dp, palette.gold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "ورد اليوم",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accent
                                        )
                                    )
                                    Text(
                                        "${ArabicNormalizer.toArabicDigits((khatmahPlan.progressFraction * 100).toInt())}٪ مكتمل",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = palette.gold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { khatmahPlan.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    color = palette.accent,
                                    trackColor = palette.surfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                // Exact From -> To guidance
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.surfaceVariant)
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "تبدأ من",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                        )
                                        Text(
                                            "صفحة ${ArabicNormalizer.toArabicDigits(startPage)}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = palette.accent
                                            )
                                        )
                                        Text(
                                            "سورة $startSurah",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textPrimary)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(48.dp)
                                            .background(palette.divider)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 14.dp)
                                    ) {
                                        Text(
                                            "إلى",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                        )
                                        Text(
                                            "صفحة ${ArabicNormalizer.toArabicDigits(endPage)}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = palette.gold
                                            )
                                        )
                                        Text(
                                            "سورة $endSurah",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textPrimary)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "المتبقي لإتمام الختمة: ${ArabicNormalizer.toArabicDigits(khatmahPlan.remainingPages)} صفحة",
                                    style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onOpenPage(startPage) },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("قراءة الورد")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onCompleteTodayWird()
                                        },
                                        border = BorderStroke(1.2.dp, palette.gold.copy(alpha = 0.7f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1.1f)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = palette.gold, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تم إتمام الورد", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Plan Customization & Reminder Time Picker
                    item(key = "plan_settings") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "تخصيص مدة الختمة",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(15, 30, 60, 90).forEach { preset ->
                                        val selected = daysDraft.toInt() == preset
                                        Surface(
                                            onClick = { daysDraft = preset.toFloat() },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) palette.accent else palette.surfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "${ArabicNormalizer.toArabicDigits(preset)} يوم",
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

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "المدة المختارة: ${ArabicNormalizer.toArabicDigits(daysDraft.toInt())} يوماً",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        "${ArabicNormalizer.toArabicDigits(estimatedDaily)} صفحة/يوم",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Slider(
                                    value = daysDraft,
                                    onValueChange = { daysDraft = it },
                                    valueRange = 7f..365f,
                                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                                )

                                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))

                                // Daily reminder with custom TimePicker
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("تذكير يومي بالورد", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "الموعد: ${formatTimeAr(khatmahPlan.reminderHour, khatmahPlan.reminderMinute)}",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.gold)
                                        )
                                    }
                                    Switch(
                                        checked = khatmahPlan.reminderEnabled,
                                        onCheckedChange = { enabled ->
                                            onUpdateKhatmah(
                                                daysDraft.toInt(),
                                                khatmahPlan.currentPage,
                                                enabled,
                                                khatmahPlan.reminderHour,
                                                khatmahPlan.reminderMinute
                                            )
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, hourOfDay, minute ->
                                                onUpdateKhatmah(
                                                    daysDraft.toInt(),
                                                    khatmahPlan.currentPage,
                                                    true,
                                                    hourOfDay,
                                                    minute
                                                )
                                            },
                                            khatmahPlan.reminderHour,
                                            khatmahPlan.reminderMinute,
                                            false
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.divider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AccessTime, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تغيير وقت التذكير", color = palette.textPrimary)
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        onUpdateKhatmah(
                                            daysDraft.toInt(),
                                            khatmahPlan.currentPage,
                                            khatmahPlan.reminderEnabled,
                                            khatmahPlan.reminderHour,
                                            khatmahPlan.reminderMinute
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("حفظ خطة الختمة")
                                }
                            }
                        }
                    }

                    // Completed Khatmah Archive
                    item(key = "history_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = palette.gold)
                            Text(
                                text = "سجل الختمات المكتملة (${ArabicNormalizer.toArabicDigits(khatmahHistory.size)})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (khatmahHistory.isEmpty()) {
                        item(key = "history_empty") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "عند إتمام كل ختمة سيتم حفظها هنا تلقائياً لتبقى شاهدة على إنجازك المبارك.",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(khatmahHistory, key = { "kh_${it.id}" }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ختمة كاملة مباركة",
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = palette.accent
                                            )
                                        )
                                        Text(
                                            text = "تاريخ الإتمام: ${dateFormatter.format(Date(item.completedAtMillis))} · الخطة: ${ArabicNormalizer.toArabicDigits(item.totalDaysPlanned)} يوماً",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteKhatmahHistory(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف السجل", tint = palette.textMuted)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            // === ORIGINAL DIGITAL TALLY COUNTER TASBEEH TAB ===
            1 -> {
                var phraseIndex by remember { mutableIntStateOf(0) }
                var finishIndex by remember { mutableIntStateOf(0) }
                var mainPressed by remember { mutableStateOf(false) }
                val finish = TASBEEH_FINISHES[finishIndex]
                val currentPhrase = QuranConstants.TASBEEH_PHRASES[phraseIndex]
                val count by observeTasbeeh(currentPhrase).collectAsState(initial = 0)
                val buttonScale by animateFloatAsState(
                    targetValue = if (mainPressed) 0.92f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessHigh),
                    label = "tasbeeh_btn_scale"
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentPhrase,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    // Original finish selector (Emerald / Ivory / Obsidian)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TASBEEH_FINISHES.forEachIndexed { idx, f ->
                            val selected = idx == finishIndex
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 30.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(f.swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) palette.gold else palette.divider,
                                        shape = CircleShape
                                    )
                                    .clickable { finishIndex = idx }
                            )
                        }
                    }
                    Text(
                        text = finish.labelAr,
                        style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted),
                        modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                    )

                    // Contoured Ergonomic Digital Tally Counter
                    Box(
                        modifier = Modifier.size(width = 250.dp, height = 310.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        // Body + LCD Bezel drawn via original Bezier Canvas
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            val bodyPath = Path().apply {
                                moveTo(w * 0.50f, h * 0.03f)
                                cubicTo(w * 0.84f, h * 0.03f, w * 0.96f, h * 0.14f, w * 0.93f, h * 0.34f)
                                cubicTo(w * 0.90f, h * 0.48f, w * 0.85f, h * 0.56f, w * 0.86f, h * 0.72f)
                                cubicTo(w * 0.87f, h * 0.89f, w * 0.70f, h * 0.97f, w * 0.50f, h * 0.97f)
                                cubicTo(w * 0.30f, h * 0.97f, w * 0.13f, h * 0.89f, w * 0.14f, h * 0.72f)
                                cubicTo(w * 0.15f, h * 0.56f, w * 0.10f, h * 0.48f, w * 0.07f, h * 0.34f)
                                cubicTo(w * 0.04f, h * 0.14f, w * 0.16f, h * 0.03f, w * 0.50f, h * 0.03f)
                                close()
                            }

                            // Soft drop shadow
                            drawPath(
                                path = bodyPath,
                                color = Color.Black.copy(alpha = 0.2f),
                                style = Stroke(width = 16f)
                            )

                            // Main contoured shell gradient
                            drawPath(
                                path = bodyPath,
                                brush = Brush.verticalGradient(listOf(finish.bodyTop, finish.bodyBottom))
                            )

                            // Specular rim stroke
                            drawPath(
                                path = bodyPath,
                                color = finish.bodyEdge.copy(alpha = 0.65f),
                                style = Stroke(width = 3.5f)
                            )

                            // Subtle geometric diamond ornament above LCD
                            val diamondY = h * 0.08f
                            val dPath = Path().apply {
                                moveTo(w * 0.50f, diamondY - 5f)
                                lineTo(w * 0.50f + 7f, diamondY)
                                lineTo(w * 0.50f, diamondY + 5f)
                                lineTo(w * 0.50f - 7f, diamondY)
                                close()
                            }
                            drawPath(dPath, color = finish.bezelInner.copy(alpha = 0.8f))

                            // Dark recessed bezel around LCD
                            drawRoundRect(
                                color = finish.bezelOuter,
                                topLeft = Offset(w * 0.15f, h * 0.13f),
                                size = Size(w * 0.70f, h * 0.29f),
                                cornerRadius = CornerRadius(34f, 34f)
                            )
                            drawRoundRect(
                                color = finish.bezelInner.copy(alpha = 0.65f),
                                topLeft = Offset(w * 0.15f, h * 0.13f),
                                size = Size(w * 0.70f, h * 0.29f),
                                cornerRadius = CornerRadius(34f, 34f),
                                style = Stroke(width = 2.5f)
                            )

                            // LCD Screen panel
                            drawRoundRect(
                                color = finish.lcdBg,
                                topLeft = Offset(w * 0.20f, h * 0.18f),
                                size = Size(w * 0.60f, h * 0.19f),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.22f),
                                topLeft = Offset(w * 0.20f, h * 0.18f),
                                size = Size(w * 0.60f, h * 0.19f),
                                cornerRadius = CornerRadius(14f, 14f),
                                style = Stroke(width = 2f)
                            )
                        }

                        // Digital LCD Readout Text
                        Box(
                            modifier = Modifier
                                .padding(top = 56.dp)
                                .size(width = 148.dp, height = 58.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = count.toString().padStart(5, '0'),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 36.sp,
                                letterSpacing = 2.sp,
                                color = finish.lcdText,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }

                        // Small tactile Reset Button (upper right side of lower grip)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = 36.dp, y = 145.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(listOf(finish.bezelInner, finish.bezelOuter))
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF)))
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSaveTasbeeh(currentPhrase, 0)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تصفير",
                                tint = Color(0xFF1F2937),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Large Convex Primary Count Button
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 32.dp)
                                .size(116.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(listOf(finish.bezelOuter, finish.bezelInner))
                                )
                                .padding(7.dp)
                                .graphicsLayer {
                                    scaleX = buttonScale
                                    scaleY = buttonScale
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(listOf(finish.buttonTop, finish.buttonBottom))
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    mainPressed = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSaveTasbeeh(currentPhrase, count + 1)
                                    mainPressed = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "تسبيح",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (finish.id == "ivory") Color.White else Color(0xFF1A1E1B),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "اضغط على الزر الكبير للتسبيح أو الزر الصغير للتصفير",
                        style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onSaveTasbeeh(currentPhrase, 0) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تصفير العداد")
                        }
                        Button(
                            onClick = { phraseIndex = (phraseIndex + 1) % QuranConstants.TASBEEH_PHRASES.size },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.gold),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("الذكر التالي")
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // === ADHKAR TAB ===
            2 -> {
                var selectedCategory by remember { mutableStateOf(DhikrCategory.MORNING) }
                val counters = remember { mutableStateMapOf<String, Int>() }
                val filteredAdhkar = remember(selectedCategory) {
                    QuranConstants.ADHKAR.filter { it.category == selectedCategory }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "adhkar_cats") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DhikrCategory.entries.forEach { cat ->
                                Surface(
                                    onClick = { selectedCategory = cat },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedCategory == cat) palette.accent else palette.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = cat.labelAr,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selectedCategory == cat) Color.White else palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    items(filteredAdhkar, key = { it.id }) { item ->
                        val current = counters[item.id] ?: 0
                        val done = current >= item.targetCount
                        Surface(
                            onClick = {
                                if (!done) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    counters[item.id] = current + 1
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (done) palette.accent.copy(alpha = 0.09f) else palette.surface,
                            border = BorderStroke(1.dp, if (done) palette.accent else palette.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 18.sp,
                                        lineHeight = 32.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.reference,
                                        style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                    )
                                    Text(
                                        text = "${ArabicNormalizer.toArabicDigits(current)} / ${ArabicNormalizer.toArabicDigits(item.targetCount)}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (done) palette.accent else palette.gold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(14.dp)) }
                }
            }
        }
    }
}
