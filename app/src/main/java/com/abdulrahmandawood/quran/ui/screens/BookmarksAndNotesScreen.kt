package com.abdulrahmandawood.quran.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.domain.model.AyahNote
import com.abdulrahmandawood.quran.domain.model.Bookmark
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun BookmarksAndNotesScreen(
    bookmarks: List<Bookmark>,
    notes: List<AyahNote>,
    onOpenPageAndAyah: (page: Int, ayahKey: String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    val palette = LocalQuranPalette.current
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = tab,
            containerColor = palette.surface,
            contentColor = palette.accent
        ) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الفواصل (${bookmarks.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الملاحظات (${notes.size})") })
        }

        if (tab == 0) {
            if (bookmarks.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("لا توجد فواصل محفوظة بعد", color = palette.textMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("انقر على أي آية أثناء القراءة لحفظ فاصل الختمة أو فواصل الحفظ والمراجعة والتدبر.", color = palette.textMuted)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPageAndAyah(bm.page, "${bm.surah}:${bm.ayah}") }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.Bookmark,
                                        contentDescription = null,
                                        tint = Color(bm.category.colorHex)
                                    )
                                    Column(modifier = Modifier.padding(start = 10.dp)) {
                                        Text(
                                            text = "${bm.category.labelAr} · سورة ${bm.surahName} آية ${ArabicNormalizer.toArabicDigits(bm.ayah)}",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "ص ${ArabicNormalizer.toArabicDigits(bm.page)} · ${bm.ayahPreview}",
                                            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted),
                                            maxLines = 1
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف الفاصل", tint = palette.textMuted)
                                }
                            }
                        }
                        HorizontalDivider(color = palette.divider)
                    }
                }
            }
        } else {
            if (notes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("لا توجد ملاحظات أو خواطر محفوظة بعد", color = palette.textMuted)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPageAndAyah(note.page, "${note.surah}:${note.ayah}") }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "سورة ${note.surahName} · آية ${ArabicNormalizer.toArabicDigits(note.ayah)} · ص ${ArabicNormalizer.toArabicDigits(note.page)}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = note.noteText,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف الملاحظة", tint = palette.textMuted)
                                }
                            }
                        }
                        HorizontalDivider(color = palette.divider)
                    }
                }
            }
        }
    }
}
