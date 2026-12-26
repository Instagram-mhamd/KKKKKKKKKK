package com.abdulrahmandawood.quran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.QuranConstants
import com.abdulrahmandawood.quran.core.util.ShareHelper
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun SadaqahJariyahButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalQuranPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.2.dp, palette.gold.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            palette.accent.copy(alpha = 0.08f),
                            palette.goldSoft,
                            palette.accent.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = palette.gold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = QuranConstants.SADAQAH_BUTTON_TEXT,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.textPrimary
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SadaqahJariyahDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalQuranPalette.current
    val shareMessage = "تطبيق القرآن الكريم — صدقة جارية من قبل ABDULRAHMAN DAWOOD\n\nقراءة كاملة بدون إنترنت، التفسير الميسر، التلاوة الصوتية، الأذكار، المسبحة، ومتتبع الختمة.\n${QuranConstants.SHARE_APP_URL}"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        titleContentColor = palette.accent,
        textContentColor = palette.textPrimary,
        title = {
            Text(
                text = "صدقة جارية لوجه الله تعالى",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "اللهم اجعل هذا العمل خالصاً لوجهك الكريم، وتقبله صدقة جارية عن ABDULRAHMAN DAWOOD وعن والديه وعن جميع المسلمين والمسلمات الأحياء منهم والأموات.",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 25.sp),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "اللهم اغفر لهم وارحمهم، واجعل القرآن الكريم ربيع قلوبنا ونور صدورنا وجلاء أحزاننا.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = palette.gold,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 24.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { ShareHelper.shareText(context, shareMessage, "مشاركة التطبيق كصدقة جارية") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("مشاركة التطبيق كصدقة جارية")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { ShareHelper.copyText(context, "رابط التطبيق", QuranConstants.SHARE_APP_URL) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, palette.divider),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = palette.textPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("نسخ رابط المشاركة", color = palette.textPrimary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = palette.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
