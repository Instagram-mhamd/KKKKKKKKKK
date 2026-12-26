package com.abdulrahmandawood.quran.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.DhikrCategory
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette
import kotlinx.coroutines.flow.Flow

@Composable
fun ToolsScreen(
    khatmahPlan: KhatmahPlan,
    onUpdateKhatmah: (totalDays: Int, currentPage: Int, reminderEnabled: Boolean) -> Unit,
    onOpenPage: (Int) -> Unit,
    observeTasbeeh: (String) -> Flow<Int>,
    onSaveTasbeeh: (String, Int) -> Unit
) {
    val palette = LocalQuranPalette.current
    val haptic = LocalHapticFeedback.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = palette.surface,
            contentColor = palette.accent
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الختمة") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("المسبحة") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الأذكار") })
        }

        when (selectedTab) {
            0 -> {
                var daysDraft by remember(khatmahPlan.totalDays) { mutableStateOf(khatmahPlan.totalDays.toFloat()) }
                val estimatedDaily = kotlin.math.ceil(604.0 / daysDraft.toInt().coerceAtLeast(1)).toInt()

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "متتبع الختمة اليومي",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { khatmahPlan.progressFraction },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = palette.accent
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "التقدم: ص ${ArabicNormalizer.toArabicDigits(khatmahPlan.currentPage)} من ٦٠٤ · المتبقي: ${ArabicNormalizer.toArabicDigits(khatmahPlan.remainingPages)} صفحة",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { onOpenPage(khatmahPlan.currentPage) },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("فتح ورد اليوم (ص ${ArabicNormalizer.toArabicDigits(khatmahPlan.currentPage)})")
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "مدة الختمة: ${ArabicNormalizer.toArabicDigits(daysDraft.toInt())} يوماً",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "الورد اليومي المحسوب: ${ArabicNormalizer.toArabicDigits(estimatedDaily)} صفحة يومياً",
                                    style = MaterialTheme.typography.labelMedium.copy(color = palette.accent)
                                )
                                Slider(
                                    value = daysDraft,
                                    onValueChange = { daysDraft = it },
                                    valueRange = 7f..120f,
                                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("إشعار تذكير يومي محلي (8:00 م)")
                                    Switch(
                                        checked = khatmahPlan.reminderEnabled,
                                        onCheckedChange = { enabled ->
                                            onUpdateKhatmah(daysDraft.toInt(), khatmahPlan.currentPage, enabled)
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        onUpdateKhatmah(daysDraft.toInt(), khatmahPlan.currentPage, khatmahPlan.reminderEnabled)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("حفظ خطة الختمة", color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                var phraseIndex by remember { mutableIntStateOf(0) }
                val currentPhrase = QuranConstants.TASBEEH_PHRASES[phraseIndex]
                val count by observeTasbeeh(currentPhrase).collectAsState(initial = 0)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = currentPhrase,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(26.dp))
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveTasbeeh(currentPhrase, count + 1)
                        },
                        shape = CircleShape,
                        color = palette.accent,
                        modifier = Modifier.size(190.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = ArabicNormalizer.toArabicDigits(count),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color.White
                                )
                            )
                            Text(
                                text = "اضغط للتسبيح",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { onSaveTasbeeh(currentPhrase, 0) }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تصفير")
                        }
                        Button(
                            onClick = { phraseIndex = (phraseIndex + 1) % QuranConstants.TASBEEH_PHRASES.size },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.gold)
                        ) {
                            Text("الذكر التالي")
                        }
                    }
                }
            }

            2 -> {
                var selectedCategory by remember { mutableStateOf(DhikrCategory.MORNING) }
                val counters = remember { mutableStateMapOf<String, Int>() }
                val filteredAdhkar = QuranConstants.ADHKAR.filter { it.category == selectedCategory }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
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
                                            color = if (selectedCategory == cat) androidx.compose.ui.graphics.Color.White else palette.textPrimary,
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
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp)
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
                }
            }
        }
    }
}
