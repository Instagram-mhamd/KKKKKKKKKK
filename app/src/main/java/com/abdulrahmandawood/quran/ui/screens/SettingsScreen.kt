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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.domain.model.QuranTheme
import com.abdulrahmandawood.quran.domain.model.ReaderSettings
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahButton
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun SettingsScreen(
    settings: ReaderSettings,
    cachedPageCount: Int,
    systemNotificationsAllowed: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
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
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(
                    1.dp,
                    if (systemNotificationsAllowed) palette.divider else palette.gold.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (systemNotificationsAllowed) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = if (systemNotificationsAllowed) palette.accent else palette.gold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("الإشعارات والتنبيهات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = if (systemNotificationsAllowed) "إذن الإشعارات مفعّل على هاتفك" else "إذن الإشعارات غير مفعّل بعد على هاتفك",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (systemNotificationsAllowed) palette.accent else palette.gold
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("إشعارات وتحديثات التطبيق العامة", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.pushNotificationsEnabled,
                            onCheckedChange = onSetPushNotificationsEnabled
                        )
                    }

                    if (!systemNotificationsAllowed) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تفعيل إذن الإشعارات الآن")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenNotificationSettings,
                        border = BorderStroke(1.dp, palette.divider),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("فتح إعدادات الإشعارات في الهاتف", color = palette.textPrimary)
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
                                        color = if (settings.theme == theme) Color.White else palette.textPrimary,
                                        fontWeight = if (settings.theme == theme) FontWeight.Bold else FontWeight.Normal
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
                shape = RoundedCornerShape(16.dp),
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
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("القراءة بدون إنترنت", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "الصفحات المحفوظة على جهازك: ${ArabicNormalizer.toArabicDigits(cachedPageCount)} من ٦٠٤",
                        style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted)
                    )
                    Button(
                        onClick = onStartOfflineDownload,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تحميل المصحف والتفسير كاملاً")
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حول التطبيق", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "القرآن الكريم — رفيقك اليومي لقراءة كتاب الله وتدبره، مع التفسير الميسر، التلاوة الصوتية العذبة، متابعة الختمة، الأذكار، والمسبحة الإلكترونية. مجاني بالكامل وخالٍ من الإعلانات.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SadaqahJariyahButton(onClick = onOpenSadaqahDialog)
                }
            }
        }
    }
}
