package com.rork.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.AdminNotification
import com.rork.app.model.AdminNotificationType
import com.rork.app.ui.formatRelativeTime
import com.rork.app.ui.theme.Brand

@Composable
fun AdminNotificationsScreen(
    vm: AppViewModel,
    onOpenPayment: (String) -> Unit,
    onOpenVerification: (String) -> Unit,
    onOpenOrder: (String) -> Unit,
    onOpenSupport: (String) -> Unit,
) {
    val t = LocalTranslator.current
    val notifications by vm.adminNotifications.collectAsStateSafe()
    val list = remember(notifications) { notifications.sortedByDescending { it.timestamp } }
    val unreadCount = list.count { !it.read }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                t["admin_notif_title"],
                style = MaterialTheme.typography.headlineSmall,
                color = Brand.Ink,
                fontWeight = FontWeight.Bold,
            )
            if (unreadCount > 0) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brand.Navy.copy(alpha = 0.08f))
                        .clickable { vm.markAllAdminNotificationsRead() }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Check, null, tint = Brand.Navy, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        t["admin_notif_mark_all_read"],
                        style = MaterialTheme.typography.labelMedium,
                        color = Brand.Navy,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        if (unreadCount > 0) {
            Text(
                "$unreadCount ${t["admin_notif_unread"]}",
                style = MaterialTheme.typography.bodySmall,
                color = Brand.Danger,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(12.dp))

        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Notifications,
                        null,
                        tint = Brand.InkMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        t["admin_notif_empty"],
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.InkMuted,
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.id }) { notif ->
                    AdminNotificationCard(notif) {
                        vm.markAdminNotificationRead(notif.id)
                        when (notif.type) {
                            AdminNotificationType.PAYMENT -> onOpenPayment(notif.targetId)
                            AdminNotificationType.VERIFICATION -> onOpenVerification(notif.targetId)
                            AdminNotificationType.ORDER_CREATED,
                            AdminNotificationType.ORDER_TAKEN,
                            AdminNotificationType.ORDER_CANCELLED,
                            AdminNotificationType.ORDER_DELIVERED -> onOpenOrder(notif.targetId)
                            AdminNotificationType.SUPPORT_COURIER,
                            AdminNotificationType.SUPPORT_SENDER -> onOpenSupport(notif.targetId)
                            AdminNotificationType.DELETE_REQUEST -> Unit // handled in the «Удаление» tab
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun AdminNotificationCard(
    notif: AdminNotification,
    onClick: () -> Unit,
) {
    val t = LocalTranslator.current
    val isUnread = !notif.read
    val accentColor = notifTypeColor(notif.type)
    val icon = notifTypeIcon(notif.type)

    val bg = if (isUnread) Brand.BlueDim.copy(alpha = 0.18f) else Brand.Surface
    val titleColor = if (isUnread) Color.White else Brand.InkSoft

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Icon circle
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = accentColor, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))

        // Content
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isUnread) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Brand.Danger),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    t[notif.titleKey],
                    style = MaterialTheme.typography.titleSmall,
                    color = titleColor,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Medium,
                )
            }
            if (notif.body.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    notif.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isUnread) Color.White.copy(alpha = 0.8f) else Brand.InkSoft,
                    maxLines = 2,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                formatRelativeTime(notif.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = if (isUnread) Brand.BlueSoft else Brand.InkSoft,
            )
        }

        // Unread badge on the right
        if (isUnread) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Brand.Danger),
            )
        }
    }
}

private fun notifTypeColor(type: AdminNotificationType): Color = when (type) {
    AdminNotificationType.SUPPORT_COURIER -> Brand.AmberDeep
    AdminNotificationType.SUPPORT_SENDER -> Brand.Info
    AdminNotificationType.PAYMENT -> Brand.Success
    AdminNotificationType.VERIFICATION -> Brand.Navy
    AdminNotificationType.ORDER_CREATED -> Brand.Info
    AdminNotificationType.ORDER_TAKEN -> Brand.AmberDeep
    AdminNotificationType.ORDER_CANCELLED -> Brand.Danger
    AdminNotificationType.ORDER_DELIVERED -> Brand.Success
    AdminNotificationType.DELETE_REQUEST -> Brand.Danger
}

private fun notifTypeIcon(type: AdminNotificationType): ImageVector = when (type) {
    AdminNotificationType.SUPPORT_COURIER -> Icons.AutoMirrored.Filled.Message
    AdminNotificationType.SUPPORT_SENDER -> Icons.AutoMirrored.Filled.Message
    AdminNotificationType.PAYMENT -> Icons.Filled.CreditCard
    AdminNotificationType.VERIFICATION -> Icons.Filled.Verified
    AdminNotificationType.ORDER_CREATED -> Icons.Filled.Person
    AdminNotificationType.ORDER_TAKEN -> Icons.Filled.DeliveryDining
    AdminNotificationType.ORDER_CANCELLED -> Icons.Filled.Cancel
    AdminNotificationType.ORDER_DELIVERED -> Icons.Filled.Check
    AdminNotificationType.DELETE_REQUEST -> Icons.Filled.DeleteForever
}
