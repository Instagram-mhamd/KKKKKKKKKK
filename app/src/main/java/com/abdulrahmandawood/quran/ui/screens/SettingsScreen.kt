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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abdulrahmandawood.quran.domain.model.QuranTheme
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahButton
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun SettingsScreen(
    settings: ReaderSettings,
    cachedPageCount: Int,
    onSetTheme: (QuranTheme) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onStartOfflineDownload: () -> Unit,
    onOpenSadaqahDialog: () -> Unit
) {
    val palette = LocalQuranPalette.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "الإعدادات وحول التطبيق",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مظهر التطبيق", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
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
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (settings.theme == theme) androidx.compose.ui.graphics.Color.White else palette.textPrimary
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("إبقاء الشاشة مضاءة أثناء القراءة")
                        Switch(checked = settings.keepScreenOn, onCheckedChange = onSetKeepScreenOn)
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("القارئ الافتراضي", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Reciter.entries.forEach { reciter ->
                        val active = settings.selectedReciter == reciter
                        Surface(
                            onClick = { onSelectReciter(reciter) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.accent.copy(alpha = 0.1f) else palette.surfaceVariant,
                            border = BorderStroke(1.dp, if (active) palette.accent else palette.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${reciter.nameAr} (${reciter.styleAr})",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) palette.accent else palette.textPrimary
                                )
                            )
                        }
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("التخزين المحلي (Offline-First)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "الصفحات المحفوظة في قاعدة البيانات المحلية: $cachedPageCount / 604",
                        style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted)
                    )
                    Button(
                        onClick = onStartOfflineDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تحميل المصحف والتفسير كاملاً")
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حول التطبيق", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "القرآن الكريم — الإصدار 1.0.0\nيعمل بدون أي خادم خاص مع حفظ محلي كامل للنص العثماني، التفسير الميسر، الفواصل، الملاحظات، وخطط الختمة.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SadaqahJariyahButton(onClick = onOpenSadaqahDialog)
                }
            }
        }
    }
}
