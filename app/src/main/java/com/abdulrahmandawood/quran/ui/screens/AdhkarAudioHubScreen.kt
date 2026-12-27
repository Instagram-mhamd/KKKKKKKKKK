package com.abdulrahmandawood.quran.ui.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.AudioCacheManager
import com.abdulrahmandawood.quran.core.util.CachedAudioProgress
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.AdhkarReciter
import com.abdulrahmandawood.quran.domain.model.DhikrCategory
import com.abdulrahmandawood.quran.domain.model.KhatmahHistoryItem
import com.abdulrahmandawood.quran.domain.model.KhatmahPlan
import com.abdulrahmandawood.quran.domain.model.TasbeehSession
import com.abdulrahmandawood.quran.domain.model.UserProgressStats
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun AdhkarAudioHubScreen(
    selectedReciterId: String,
    stats: UserProgressStats,
    initialSubTab: Int = 0,
    khatmahPlan: KhatmahPlan,
    khatmahHistory: List<KhatmahHistoryItem>,
    tasbeehSoundEnabled: Boolean,
    tasbeehSessions: List<TasbeehSession>,
    onSelectReciter: (AdhkarReciter) -> Unit,
    onMarkAdhkarDone: (isMorning: Boolean) -> Unit,
    onToggleTasbeehSound: (Boolean) -> Unit,
    onSaveTasbeehSession: (dhikrKey: String, count: Int, note: String) -> Unit,
    onDeleteTasbeehSession: (Long) -> Unit,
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
    val scope = rememberCoroutineScope()
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val dhikrCounts = remember { mutableStateMapOf<String, Int>() }

    // Real MP3 player for famous reciters' Morning & Evening Adhkar with local caching
    val selectedReciter = remember(selectedReciterId) { AdhkarReciter.fromId(selectedReciterId) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var playingTrackKey by remember { mutableStateOf<String?>(null) }
    var audioError by remember { mutableStateOf<String?>(null) }
    val downloadStates = remember { mutableStateMapOf<String, CachedAudioProgress>() }

    fun stopAudio() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        isPlaying = false
        isBuffering = false
        playingTrackKey = null
    }

    fun startSource(source: String, trackKey: String) {
        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener {
                    isBuffering = false
                    isPlaying = true
                    it.start()
                }
                setOnCompletionListener { stopAudio() }
                setOnErrorListener { _, _, _ ->
                    stopAudio()
                    audioError = "تعذر تشغيل الصوت حالياً — تحقق من الاتصال بالإنترنت"
                    true
                }
                prepareAsync()
            }
        }.onFailure {
            stopAudio()
            audioError = "تعذر تشغيل الصوت حالياً"
        }
    }

    fun downloadOnly(url: String, trackKey: String) {
        if (downloadStates[trackKey]?.isDownloading == true) return
        audioError = null
        scope.launch {
            AudioCacheManager.downloadWithProgress(context, url) { p ->
                downloadStates[trackKey] = p
            }
        }
    }

    fun playAudio(url: String, trackKey: String) {
        if (playingTrackKey == trackKey && mediaPlayer != null) {
            if (isPlaying) {
                runCatching { mediaPlayer?.pause() }
                isPlaying = false
            } else {
                runCatching { mediaPlayer?.start() }
                isPlaying = true
            }
            return
        }
        stopAudio()
        audioError = null
        isBuffering = true
        playingTrackKey = trackKey

        val cached = AudioCacheManager.getCachedFile(context, url)
        if (cached != null) {
            downloadStates[trackKey] = CachedAudioProgress(cached.length(), cached.length(), false, true)
            startSource(cached.absolutePath, trackKey)
            return
        }

        scope.launch {
            val result = AudioCacheManager.downloadWithProgress(context, url) { p ->
                downloadStates[trackKey] = p
            }
            val source = result.getOrNull()?.absolutePath ?: url
            startSource(source, trackKey)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudio() }
    }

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
            listOf("الصباح", "المساء", "بعد الصلاة", "المسبحة").forEachIndexed { idx, label ->
                val active = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) palette.surface else Color.Transparent)
                        .clickable { subTab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.accent else palette.textMuted
                        )
                    )
                }
            }
        }

        if (subTab == 3) {
            // Reuse our polished original Digital Tally Counter inside ToolsScreen tab
            ToolsScreen(
                khatmahPlan = khatmahPlan,
                khatmahHistory = khatmahHistory,
                tasbeehSoundEnabled = tasbeehSoundEnabled,
                tasbeehSessions = tasbeehSessions,
                initialTab = 1,
                onToggleTasbeehSound = onToggleTasbeehSound,
                onSaveTasbeehSession = onSaveTasbeehSession,
                onDeleteTasbeehSession = onDeleteTasbeehSession,
                onUpdateKhatmah = onUpdateKhatmah,
                onCompleteTodayWird = onCompleteTodayWird,
                onDeleteKhatmahHistory = onDeleteKhatmahHistory,
                onOpenPage = onOpenPage,
                observeTasbeeh = observeTasbeeh,
                onSaveTasbeeh = onSaveTasbeeh
            )
        } else {
        val category = when (subTab) {
            0 -> DhikrCategory.MORNING
            1 -> DhikrCategory.EVENING
            else -> DhikrCategory.AFTER_PRAYER
        }
        val itemsList = remember(category) {
            QuranConstants.ADHKAR.filter { it.category == category }
        }
        val isMorning = subTab == 0
        val isEvening = subTab == 1
        val trackUrl = if (isMorning) selectedReciter.morningUrl else selectedReciter.eveningUrl
        val trackKey = "${selectedReciter.id}_${if (isMorning) "m" else "e"}"
        val thisTrackActive = playingTrackKey == trackKey

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Real Famous Reciters Audio Player (for Morning & Evening)
            if (isMorning || isEvening) {
                item(key = "audio_player") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surface,
                        border = BorderStroke(1.2.dp, palette.gold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Headphones, contentDescription = null, tint = Color(0xFFE9C96E))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (isMorning) "الاستماع لأذكار الصباح" else "الاستماع لأذكار المساء",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = palette.accent
                                            )
                                        )
                                        Text(
                                            text = "بصوت ${selectedReciter.nameAr}",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val cachedFile = AudioCacheManager.getCachedFile(context, trackUrl)
                                    val dl = downloadStates[trackKey] ?: CachedAudioProgress(
                                        loadedBytes = cachedFile?.length() ?: 0L,
                                        totalBytes = cachedFile?.length() ?: 0L,
                                        isCached = cachedFile != null
                                    )
                                    if (dl.isCached) {
                                        IconButton(onClick = {
                                            if (thisTrackActive) stopAudio()
                                            AudioCacheManager.deleteCached(context, trackUrl)
                                            downloadStates[trackKey] = CachedAudioProgress()
                                        }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف المحفوظ", tint = palette.textMuted)
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { downloadOnly(trackUrl, trackKey) },
                                            enabled = !dl.isDownloading
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = "تحميل وحفظ", tint = palette.gold)
                                        }
                                    }
                                    if (thisTrackActive && (isPlaying || isBuffering)) {
                                        IconButton(onClick = { stopAudio() }) {
                                            Icon(Icons.Default.Stop, contentDescription = "إيقاف", tint = palette.textMuted)
                                        }
                                    }
                                    Surface(
                                        onClick = { playAudio(trackUrl, trackKey) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.accent
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (thisTrackActive && isBuffering) {
                                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                            } else {
                                                Icon(
                                                    imageVector = if (thisTrackActive && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = "تشغيل",
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val activeCachedFile = AudioCacheManager.getCachedFile(context, trackUrl)
                            val activeDl = downloadStates[trackKey] ?: CachedAudioProgress(
                                loadedBytes = activeCachedFile?.length() ?: 0L,
                                totalBytes = activeCachedFile?.length() ?: 0L,
                                isCached = activeCachedFile != null
                            )
                            if (activeDl.isDownloading) {
                                val frac = activeDl.fraction
                                if (frac != null) {
                                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth(), color = palette.accent)
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = palette.accent)
                                }
                                Text(
                                    text = if (activeDl.totalBytes > 0L) {
                                        "جاري التحميل والحفظ محلياً: ${activeDl.percent}% (${AudioCacheManager.formatBytesAr(activeDl.loadedBytes)} / ${AudioCacheManager.formatBytesAr(activeDl.totalBytes)})"
                                    } else {
                                        "جاري التحميل والحفظ محلياً: ${AudioCacheManager.formatBytesAr(activeDl.loadedBytes)}..."
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted)
                                )
                            } else if (activeDl.isCached) {
                                Text(
                                    text = "محفوظ محلياً (${AudioCacheManager.formatBytesAr(activeDl.totalBytes)}) — يعمل فوراً بدون إنترنت",
                                    style = MaterialTheme.typography.labelSmall.copy(color = palette.accent, fontWeight = FontWeight.Bold)
                                )
                            }

                            // Famous Reciter selector row
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdhkarReciter.entries.chunked(2).forEach { pair ->
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pair.forEach { r ->
                                            val active = r.id == selectedReciter.id
                                            Surface(
                                                onClick = {
                                                    onSelectReciter(r)
                                                    if (playingTrackKey != null) {
                                                        stopAudio()
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (active) palette.accent.copy(alpha = 0.1f) else palette.surfaceVariant,
                                                border = BorderStroke(1.dp, if (active) palette.accent else palette.divider),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = r.nameAr,
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = if (active) palette.accent else palette.textPrimary,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (audioError != null) {
                                Text(
                                    text = audioError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.error)
                                )
                            }

                            // Mark completed today button -> builds daily streak!
                            val doneToday = if (isMorning) stats.morningDoneToday else stats.eveningDoneToday
                            val streakDays = if (isMorning) stats.morningAdhkarStreak else stats.eveningAdhkarStreak
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onMarkAdhkarDone(isMorning)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (doneToday) palette.gold else palette.accent
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (doneToday) {
                                        "مكتملة اليوم · السلسلة: ${ArabicNormalizer.toArabicDigits(streakDays)} أيام"
                                    } else {
                                        if (isMorning) "تسجيل إتمام أذكار الصباح اليوم" else "تسجيل إتمام أذكار المساء اليوم"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Dhikr Cards
            items(itemsList, key = { it.id }) { item ->
                val doneCount = dhikrCounts[item.id] ?: 0
                val isDone = doneCount >= item.targetCount
                Surface(
                    onClick = {
                        if (!isDone) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dhikrCounts[item.id] = doneCount + 1
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDone) palette.accent.copy(alpha = 0.08f) else palette.surface,
                    border = BorderStroke(1.dp, if (isDone) palette.accent.copy(alpha = 0.45f) else palette.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontSize = 18.sp,
                                lineHeight = 32.sp,
                                color = palette.textPrimary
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
                                style = MaterialTheme.typography.labelSmall.copy(color = palette.textMuted)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDone) palette.accent else palette.surfaceVariant
                            ) {
                                Text(
                                    text = if (isDone) "تم ✓" else "${ArabicNormalizer.toArabicDigits(doneCount)} / ${ArabicNormalizer.toArabicDigits(item.targetCount)}",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (isDone) Color.White else palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { itemsList.forEach { dhikrCounts[it.id] = 0 } },
                    border = BorderStroke(1.dp, palette.divider),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إعادة تصفير عدادات الأذكار", color = palette.textMuted)
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
        }
    }
}
