package com.abdulrahmandawood.quran.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.core.util.AppNotificationItem
import com.abdulrahmandawood.quran.core.util.ArabicNormalizer
import com.abdulrahmandawood.quran.core.util.NotificationInboxStore
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette

@Composable
fun NotificationsScreen(
    notifications: List<AppNotificationItem>,
    systemNotificationsAllowed: Boolean,
    onRequestPermission: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val palette = LocalQuranPalette.current
    var showClearConfirm by remember { mutableStateOf(false) }
    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (!systemNotificationsAllowed) {
            Surface(
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = palette.gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "الإشعارات موقوفة من إعدادات الجهاز",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    TextButton(
                        onClick = onRequestPermission,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "تفعيل",
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (notifications.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.background)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (unreadCount > 0) {
                        "${ArabicNormalizer.toArabicDigits(notifications.size)} إشعار · ${ArabicNormalizer.toArabicDigits(unreadCount)} غير مقروء"
                    } else {
                        "${ArabicNormalizer.toArabicDigits(notifications.size)} إشعار"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (unreadCount > 0) {
                        TextButton(
                            onClick = onMarkAllRead,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DoneAll,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "قراءة الكل",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = palette.accent,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                    TextButton(
                        onClick = { showClearConfirm = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "مسح الكل",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = palette.textMuted,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.divider)
        }

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "لا توجد إشعارات",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "ستُحفظ الرسائل والتنبيهات الواردة هنا تلقائياً لتتمكن من الرجوع إليها أو حذفها في أي وقت.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = palette.textMuted,
                            lineHeight = 20.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.surface),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                itemsIndexed(
                    items = notifications,
                    key = { _, item -> item.id }
                ) { index, item ->
                    NotificationRow(
                        item = item,
                        onOpen = {
                            if (!item.isRead) onMarkRead(item.id)
                        },
                        onDelete = { onDelete(item.id) }
                    )
                    if (index < notifications.lastIndex) {
                        HorizontalDivider(
                            color = palette.divider,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = palette.surface,
            title = {
                Text(
                    text = "مسح جميع الإشعارات؟",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "سيتم حذف جميع الإشعارات المحفوظة على هذا الجهاز نهائياً.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = palette.textMuted)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    }
                ) {
                    Text("حذف الكل", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("إلغاء", color = palette.textMuted)
                }
            }
        )
    }
}

@Composable
private fun NotificationRow(
    item: AppNotificationItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalQuranPalette.current
    val rowBg = if (!item.isRead) palette.accent.copy(alpha = 0.045f) else palette.surface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(if (!item.isRead) palette.accent else palette.surface.copy(alpha = 0f))
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.Medium,
                        color = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = NotificationInboxStore.formatTimestampAr(item.receivedAtMillis),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.body,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = palette.textPrimary.copy(alpha = if (!item.isRead) 0.88f else 0.72f),
                    lineHeight = 20.sp,
                    fontSize = 13.5.sp
                )
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "حذف الإشعار",
                tint = palette.textMuted.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
