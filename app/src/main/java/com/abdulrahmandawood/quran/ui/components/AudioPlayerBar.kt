package com.abdulrahmandawood.quran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.AudioPlaybackState
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun AudioPlayerBar(
    state: AudioPlaybackState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onCycleRepeat: () -> Unit,
    onDownloadSurah: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQuranPalette.current
    var reciterMenuExpanded by remember { mutableStateOf(false) }
    val surahName = QuranConstants.surahName(state.currentSurah)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.divider),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onTogglePlayPause) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = palette.accent
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = palette.accent
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سورة $surahName • آية ${ArabicNormalizer.toArabicDigits(state.currentAyah)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = { reciterMenuExpanded = true },
                            modifier = Modifier.padding(0.dp)
                        ) {
                            Text(
                                text = state.reciter.nameAr,
                                style = MaterialTheme.typography.labelMedium.copy(color = palette.accent),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = reciterMenuExpanded,
                            onDismissRequest = { reciterMenuExpanded = false }
                        ) {
                            Reciter.entries.forEach { reciter ->
                                DropdownMenuItem(
                                    text = { Text(reciter.nameAr) },
                                    onClick = {
                                        onSelectReciter(reciter)
                                        reciterMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onCycleRepeat) {
                        Icon(Icons.Default.Repeat, contentDescription = "تكرار الآية", tint = palette.gold)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "×${state.repeatTotal}",
                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textPrimary)
                        )
                    }
                    IconButton(onClick = { onDownloadSurah(state.currentSurah) }) {
                        Icon(
                            Icons.Default.CloudDownload,
                            contentDescription = "تحميل السورة للاستماع بدون إنترنت",
                            tint = palette.accent
                        )
                    }
                    IconButton(onClick = onStop) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "إغلاق المشغل",
                            tint = palette.textMuted
                        )
                    }
                }
            }

            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.error),
                    modifier = Modifier.padding(top = 2.dp, start = 8.dp, end = 8.dp)
                )
            }
        }
    }
}
