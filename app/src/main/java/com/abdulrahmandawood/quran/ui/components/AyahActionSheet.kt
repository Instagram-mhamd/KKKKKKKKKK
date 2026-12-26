package com.abdulrahmandawood.quran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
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
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.ShareHelper
import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.domain.model.BookmarkCategory
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AyahActionSheet(
    ayah: Ayah,
    surahName: String,
    existingNoteText: String,
    onDismiss: () -> Unit,
    onBookmark: (BookmarkCategory) -> Unit,
    onSaveNote: (String) -> Unit,
    onPlayAyah: (Ayah) -> Unit,
    onNavigateTafsir: (Int) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalQuranPalette.current
    var showTafsir by remember(ayah.key) { mutableStateOf(false) }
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
                    lineHeight = 34.sp
                )
            )
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = palette.divider)
            Spacer(modifier = Modifier.height(14.dp))

            // Primary actions row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showTafsir = !showTafsir; showNoteEditor = false },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (showTafsir) palette.accent else palette.divider)
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = palette.accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("التفسير الميسر", color = palette.textPrimary)
                }

                OutlinedButton(
                    onClick = { onPlayAyah(ayah) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, palette.divider)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = palette.accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استماع للآية", color = palette.textPrimary)
                }

                OutlinedButton(
                    onClick = { showNoteEditor = !showNoteEditor; showTafsir = false },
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
                                tint = Color(category.colorHex)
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

            if (showTafsir) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "التفسير الميسر",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Row {
                                IconButton(onClick = { onNavigateTafsir(-1) }) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "الآية السابقة")
                                }
                                IconButton(onClick = { onNavigateTafsir(1) }) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "الآية التالية")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ayah.tafsirMuyassar.ifBlank { "التفسير الميسر غير محفوظ محلياً لهذه الصفحة بعد. اتصل بالإنترنت أو حمّل المصحف كاملاً." },
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 25.sp),
                            textAlign = TextAlign.Start
                        )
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
