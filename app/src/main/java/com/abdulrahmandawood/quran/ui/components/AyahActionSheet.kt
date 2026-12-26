package com.abdulrahmandawood.quran.ui.components

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.ShareHelper
import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.domain.model.BookmarkCategory
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AyahActionSheet(
    ayah: Ayah,
    surahName: String,
    existingNoteText: String,
    onDismiss: () -> Unit,
    onOpenTafsir: () -> Unit,
    onBookmark: (BookmarkCategory) -> Unit,
    onSaveNote: (String) -> Unit,
    onPlayAyah: (Ayah) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalQuranPalette.current
    var showNoteEditor by remember(ayah.key) { mutableStateOf(false) }
    var noteDraft by remember(ayah.key, existingNoteText) { mutableStateOf(existingNoteText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "سورة $surahName • الآية ${ArabicNormalizer.toArabicDigits(ayah.ayah)}",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ayah.textUthmani,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    lineHeight = 36.sp
                )
            )
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = palette.divider)
            Spacer(modifier = Modifier.height(14.dp))

            // Primary prominent Tafsir + Play row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenTafsir,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("التفسير الميسر", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { onPlayAyah(ayah) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.65f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = palette.gold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استماع للآية", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showNoteEditor = !showNoteEditor },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (showNoteEditor) palette.accent else palette.divider)
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, tint = palette.gold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ملاحظة", color = palette.textPrimary)
                }

                OutlinedButton(
                    onClick = {
                        ShareHelper.copyText(
                            context,
                            "الآية",
                            ShareHelper.formatAyahForShare(surahName, ayah)
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.divider)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = palette.textPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ", color = palette.textPrimary)
                }

                OutlinedButton(
                    onClick = {
                        ShareHelper.shareText(
                            context,
                            ShareHelper.formatAyahForShare(surahName, ayah),
                            "مشاركة الآية"
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.divider)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = palette.textPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة نص", color = palette.textPrimary)
                }

                OutlinedButton(
                    onClick = { ShareHelper.shareAyahAsImageCard(context, surahName, ayah) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = palette.gold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بطاقة صورة", color = palette.textPrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "حفظ فاصل عند هذه الآية",
                style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BookmarkCategory.entries.forEach { category ->
                    Surface(
                        onClick = { onBookmark(category) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(category.colorHex).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(category.colorHex).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Bookmark,
                                contentDescription = null,
                                tint = Color(category.colorHex),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                category.labelAr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }

            if (showNoteEditor) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    label = { Text("اكتب خاطرتك أو ملاحظتك الشخصية حول الآية") }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showNoteEditor = false }) {
                        Text("إلغاء", color = palette.textMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSaveNote(noteDraft)
                            showNoteEditor = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text("حفظ الملاحظة")
                    }
                }
            }
        }
    }
}

@Composable
fun TafsirCardDialog(
    ayah: Ayah,
    surahName: String,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPlayAyah: (Ayah) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalQuranPalette.current
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsMessage by remember { mutableStateOf<String?>(null) }
    val ttsHolder = remember { mutableStateOf<TextToSpeech?>(null) }

    val tafsirBody = ayah.tafsirMuyassar.ifBlank {
        "التفسير الميسر غير محمّل لهذه الصفحة بعد. تحقق من اتصال الإنترنت لإحضاره تلقائياً."
    }

    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = instance?.setLanguage(Locale("ar"))
                ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                instance?.setSpeechRate(0.92f)
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeaking = true
                    }

                    override fun onDone(utteranceId: String?) {
                        isSpeaking = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                    }
                })
            }
        }
        ttsHolder.value = instance
        onDispose {
            instance?.stop()
            instance?.shutdown()
            ttsHolder.value = null
        }
    }

    LaunchedEffect(ayah.key) {
        ttsHolder.value?.stop()
        isSpeaking = false
        ttsMessage = null
    }

    Dialog(
        onDismissRequest = {
            ttsHolder.value?.stop()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.2.dp, palette.gold.copy(alpha = 0.55f)),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "التفسير الميسر",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "سورة $surahName · الآية ${ArabicNormalizer.toArabicDigits(ayah.ayah)}",
                            style = MaterialTheme.typography.labelMedium.copy(color = palette.gold)
                        )
                    }
                    IconButton(onClick = {
                        ttsHolder.value?.stop()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = palette.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Ornate Verse box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceVariant,
                    border = BorderStroke(1.dp, palette.gold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${ayah.textUthmani} ﴿${ArabicNormalizer.toArabicDigits(ayah.ayah)}﴾",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = 19.sp,
                            lineHeight = 34.sp,
                            color = palette.textPrimary
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Tafsir body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp, max = 260.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = tafsirBody,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 29.sp,
                            color = palette.textPrimary
                        ),
                        textAlign = TextAlign.Start
                    )
                }

                if (ttsMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = ttsMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(color = palette.gold)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = palette.divider)
                Spacer(modifier = Modifier.height(12.dp))

                // Voice read Tafsir + Play Ayah
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val tts = ttsHolder.value
                            if (isSpeaking) {
                                tts?.stop()
                                isSpeaking = false
                            } else if (tts != null && ttsReady && ayah.tafsirMuyassar.isNotBlank()) {
                                ttsMessage = null
                                tts.speak(ayah.tafsirMuyassar, TextToSpeech.QUEUE_FLUSH, null, "tafsir_${ayah.key}")
                            } else {
                                ttsMessage = "ميزة النطق العربي غير مفعلة في إعدادات صوت الهاتف."
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSpeaking) palette.gold else palette.accent
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSpeaking) "إيقاف القراءة" else "قراءة التفسير صوتياً")
                    }

                    OutlinedButton(
                        onClick = { onPlayAyah(ayah) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.divider)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "تلاوة الآية", tint = palette.accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الآية", color = palette.textPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Prev / Next Verse navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onPrev, enabled = canGoPrev) {
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الآية السابقة")
                    }
                    TextButton(onClick = {
                        ShareHelper.copyText(
                            context,
                            "تفسير الآية",
                            "سورة $surahName آية ${ArabicNormalizer.toArabicDigits(ayah.ayah)}\n﴿${ayah.textUthmani}﴾\n\nالتفسير الميسر:\n$tafsirBody"
                        )
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.gold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("نسخ", color = palette.gold)
                    }
                    TextButton(onClick = onNext, enabled = canGoNext) {
                        Text("الآية التالية")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ChevronLeft, contentDescription = null)
                    }
                }
            }
        }
    }
}
