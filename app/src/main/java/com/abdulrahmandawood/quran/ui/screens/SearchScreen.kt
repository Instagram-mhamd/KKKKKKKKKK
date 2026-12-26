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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.domain.model.Ayah
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun SearchScreen(
    query: String,
    results: List<Ayah>,
    cachedPageCount: Int,
    onQueryChange: (String) -> Unit,
    onOpenAyah: (Ayah) -> Unit
) {
    val palette = LocalQuranPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "البحث الذكي في القرآن الكريم",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "ابحث بالتشكيل أو بدون تشكيل في الصفحات المحفوظة (${ArabicNormalizer.toArabicDigits(cachedPageCount)} من ٦٠٤)",
            style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.accent) },
            placeholder = { Text("مثال: الحمد لله، آية الكرسي، الرحمن...") }
        )

        Spacer(modifier = Modifier.height(10.dp))
        if (query.trim().length >= 2) {
            Text(
                text = "عدد النتائج: ${ArabicNormalizer.toArabicDigits(results.size)}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (query.trim().length >= 2 && results.isEmpty()) {
            Text(
                text = "لا توجد نتائج في الصفحات المحفوظة محلياً. تأكد من تحميل المصحف كاملاً من الشاشة الرئيسية للبحث في كل الآيات.",
                style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted),
                modifier = Modifier.padding(top = 18.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.key }) { ayah ->
                    val surahName = QuranConstants.surahName(ayah.surah)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAyah(ayah) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سورة $surahName · آية ${ArabicNormalizer.toArabicDigits(ayah.ayah)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "ص ${ArabicNormalizer.toArabicDigits(ayah.page)}",
                                    style = MaterialTheme.typography.labelMedium.copy(color = palette.gold)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = ayah.textUthmani,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 18.sp,
                                    lineHeight = 30.sp
                                )
                            )
                        }
                    }
                    HorizontalDivider(color = palette.divider)
                }
            }
        }
    }
}
