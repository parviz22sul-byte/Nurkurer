package com.rork.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.net.Uri
import coil3.compose.AsyncImage
import com.rork.app.data.AppViewModel
import com.rork.app.data.AppViewModel.Companion.FIXED_COMMISSION
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.Order
import com.rork.app.model.OrderStatus
import com.rork.app.model.OfferAgreement
import com.rork.app.model.PaymentSettings
import com.rork.app.model.PaymentStatus
import com.rork.app.model.Role
import com.rork.app.model.User
import com.rork.app.model.VerificationStatus
import com.rork.app.ui.color
import com.rork.app.ui.ensurePhonePrefix
import com.rork.app.ui.components.BlueGradientV
import com.rork.app.ui.components.GlowDot
import com.rork.app.ui.components.NavyGradient
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.components.NurTextField
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.SectionTitle
import com.rork.app.ui.components.StatusChip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Call
import androidx.compose.ui.unit.sp
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import com.rork.app.model.OrderHistoryEntry
import com.rork.app.model.PaymentMethod
import com.rork.app.model.Tariff
import com.rork.app.model.haversineKm
import com.rork.app.ui.formatMoney
import com.rork.app.ui.formatDate
import com.rork.app.ui.formatRelativeTime
import com.rork.app.ui.labelKey
import com.rork.app.ui.theme.Brand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton

@Composable
fun AdminDashboard(vm: AppViewModel, onLogout: () -> Unit = {}, onSocialLinks: () -> Unit = {}, onUserSearch: () -> Unit = {}, onNotifications: () -> Unit = {}) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val orders by vm.orders.collectAsStateSafe()

    val senders = users.filter { it.role == Role.SENDER }
    val couriers = users.filter { it.role == Role.COURIER }
    val sendersOnline = senders.count { it.online }
    val couriersOnline = couriers.count { it.online }
    val activeOrders = orders.count { !it.deleted && it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED) }
    val deliveringNow = orders.count { !it.deleted && it.courierId != null && it.status in listOf(OrderStatus.FOUND, OrderStatus.GOING, OrderStatus.IN_TRANSIT) }
    val totalCompleted = orders.count { it.status == OrderStatus.COMPLETED }
    val totalOrders = orders.count { !it.deleted }
    val revenue = totalCompleted * FIXED_COMMISSION

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(t["admin_panel"], style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Notification bell with badge
                val adminNotifs by vm.adminNotifications.collectAsStateSafe()
                val unreadCount = adminNotifs.count { !it.read }
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onNotifications),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Notifications, t["admin_notif_title"], tint = Color.White, modifier = Modifier.size(22.dp))
                    if (unreadCount > 0) {
                        Box(
                            Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp)
                                .size(18.dp).clip(CircleShape).background(Brand.Danger),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (unreadCount > 9) "9+" else unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brand.Danger.copy(alpha = 0.12f)).clickable(onClick = onLogout),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.Logout, t["logout"], tint = Brand.Danger, modifier = Modifier.size(22.dp)) }
            }
        }
        Spacer(Modifier.height(20.dp))

        // Revenue hero
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(BlueGradientV).padding(24.dp)) {
            Column {
                Text(t["stat_revenue"], style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.7f))
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(formatMoney(revenue), style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(6.dp))
                    Text(t["somoni"], style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 4.dp))
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Brand.Success))
                    Spacer(Modifier.width(6.dp))
                    Text("${sendersOnline + couriersOnline} ${t["online_now"]}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        // ===== Senders block =====
        StatBlockHeader(
            title = t["stat_senders_block"],
            icon = Icons.Filled.Person,
            accent = Brand.Blue,
        )
        Spacer(Modifier.height(12.dp))
        val senderStats = listOf(
            StatItem(t["stat_total_senders"], senders.size.toString(), Brand.Blue),
            StatItem(t["stat_online_now"], sendersOnline.toString(), Brand.Success),
            StatItem(t["stat_offline_now"], (senders.size - sendersOnline).toString(), Brand.InkMuted),
            StatItem(t["stat_orders_now"], activeOrders.toString(), Brand.Warning),
            StatItem(t["stat_total_orders"], totalOrders.toString(), Brand.BlueDeep),
        )
        StatGrid(senderStats)
        Spacer(Modifier.height(24.dp))

        // ===== Couriers block =====
        StatBlockHeader(
            title = t["stat_couriers_block"],
            icon = Icons.Filled.DeliveryDining,
            accent = Brand.BlueGlow,
        )
        Spacer(Modifier.height(12.dp))
        val courierStats = listOf(
            StatItem(t["stat_total_couriers"], couriers.size.toString(), Brand.Blue),
            StatItem(t["stat_online_now"], couriersOnline.toString(), Brand.Success),
            StatItem(t["stat_offline_now"], (couriers.size - couriersOnline).toString(), Brand.InkMuted),
            StatItem(t["stat_delivering_now"], deliveringNow.toString(), Brand.Warning),
            StatItem(t["stat_total_completed"], totalCompleted.toString(), Brand.Success),
        )
        StatGrid(courierStats)
        Spacer(Modifier.height(24.dp))

        // Online couriers list
        SectionTitle(t["online_couriers"])
        Spacer(Modifier.height(12.dp))
        val onlineCouriers = couriers.filter { it.online }.sortedByDescending { it.lastActiveAt }
        if (onlineCouriers.isEmpty()) {
            Text(t["no_online_couriers"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                onlineCouriers.forEach { courier ->
                    OnlineCourierRow(courier)
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        // User search entry
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f)).clickable(onClick = onUserSearch).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(t["user_search"], style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))

        // Social links management
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).clickable(onClick = onSocialLinks).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brand.Info.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Share, null, tint = Brand.Info, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(t["social_links"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))

        // Logout button
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Danger.copy(alpha = 0.15f)).clickable(onClick = onLogout).padding(vertical = 16.dp, horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brand.Danger.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Brand.Danger, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(t["logout"], style = MaterialTheme.typography.titleSmall, color = Brand.Danger, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(24.dp))
    }
}

private data class StatItem(val label: String, val value: String, val color: Color)

@Composable
private fun StatBlockHeader(title: String, icon: ImageVector, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatGrid(items: List<StatItem>) {
    val rowCount = (items.size + 1) / 2
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.height((rowCount * 90).dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false,
    ) {
        items(items) { stat ->
            Column(Modifier.clip(RoundedCornerShape(20.dp)).background(Brand.Surface).padding(18.dp).fillMaxWidth()) {
                Text(stat.value, style = MaterialTheme.typography.headlineMedium, color = stat.color, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(stat.label, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
            }
        }
    }
}

@Composable
private fun OnlineCourierRow(courier: User) {
    val t = LocalTranslator.current
    val lastSeen = formatRelativeTime(courier.lastActiveAt)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(Brand.Success))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(courier.name, style = MaterialTheme.typography.bodyLarge, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
            Text("${t["phone"]}: ${courier.phone}", style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
        }
        Text(lastSeen, style = MaterialTheme.typography.bodySmall, color = Brand.Success)
    }
}

@Composable
fun AdminPayments(vm: AppViewModel, onEditSettings: () -> Unit = {}, onOpenDetail: (String) -> Unit = {}) {
    val t = LocalTranslator.current
    val topUps by vm.topUps.collectAsStateSafe()
    val users by vm.users.collectAsStateSafe()
    var statPeriod by remember { mutableStateOf(0) }

    val now = System.currentTimeMillis()
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
    val todayStart = cal.apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val weekStart = todayStart - 6L * 86_400_000L
    val monthStart = todayStart - 29L * 86_400_000L

    val periodStart = when (statPeriod) {
        0 -> todayStart
        1 -> weekStart
        2 -> monthStart
        else -> 0L
    }

    val couriers = users.filter { it.role == Role.COURIER }

    val approvedToday = topUps.filter { it.status == PaymentStatus.APPROVED && (it.reviewedAt ?: 0L) >= todayStart }
    val revenueToday = approvedToday.sumOf { it.approvedAmount }
    val paidTodayCount = approvedToday.size
    val pendingCount = topUps.count { it.status == PaymentStatus.PENDING }

    val totalDebt = couriers.sumOf { it.debt.coerceAtLeast(0.0) }
    val debtorsCount = couriers.count { it.debt > 0 }

    val periodApproved = topUps.filter { it.status == PaymentStatus.APPROVED && (it.reviewedAt ?: 0L) >= periodStart }
    val periodRevenue = periodApproved.sumOf { it.approvedAmount }
    val periodPaidCount = periodApproved.size
    val periodPending = topUps.count { it.status == PaymentStatus.PENDING }

    val pendingList = topUps.filter { it.status == PaymentStatus.PENDING }.sortedByDescending { it.timestamp }
    val paymentsToday = topUps.filter { it.timestamp >= todayStart && it.status != PaymentStatus.PENDING }.sortedByDescending { it.reviewedAt ?: it.timestamp }
    val historyPayments = topUps.filter { it.status != PaymentStatus.PENDING && (it.reviewedAt ?: it.timestamp) >= periodStart }.sortedByDescending { it.reviewedAt ?: it.timestamp }

    val periodLabels = listOf(
        t["date_filter_today"], t["paystat_period_week"], t["paystat_period_month"], t["date_filter_all"],
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(t["admin_payments"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Brand.Navy.copy(alpha = 0.08f)).clickable(onClick = onEditSettings).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Edit, null, tint = Brand.Navy, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(t["payment_edit_settings"], style = MaterialTheme.typography.labelMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(NavyGradient).padding(20.dp)) {
                    Column {
                        Text(t["paystat_revenue_today"], style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.7f))
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(formatMoney(revenueToday), style = MaterialTheme.typography.headlineMedium, color = Brand.Amber, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.width(6.dp))
                            Text(t["somoni"], style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.7f))
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("$paidTodayCount", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(t["paystat_paid_today"], style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                            }
                            Column {
                                Text("$pendingCount", style = MaterialTheme.typography.titleLarge, color = if (pendingCount > 0) Brand.Amber else Color.White, fontWeight = FontWeight.Bold)
                                Text(t["paystat_pending_count"], style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            item {
                NurCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(t["paystat_total_debt"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(formatMoney(totalDebt), style = MaterialTheme.typography.headlineSmall, color = Brand.Danger, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.width(4.dp))
                                Text(t["somoni"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$debtorsCount", style = MaterialTheme.typography.headlineSmall, color = Brand.Navy, fontWeight = FontWeight.ExtraBold)
                            Text(t["paystat_debtors_count"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                        }
                    }
                }
            }

            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    periodLabels.forEachIndexed { idx, label ->
                        FilterChip(label, statPeriod == idx, false) { statPeriod = idx }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(formatMoney(periodRevenue), style = MaterialTheme.typography.titleMedium, color = Brand.Success, fontWeight = FontWeight.ExtraBold)
                        Text(t["paystat_received"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$periodPaidCount", style = MaterialTheme.typography.titleMedium, color = Brand.Info, fontWeight = FontWeight.ExtraBold)
                        Text(t["paystat_paid_count"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$periodPending", style = MaterialTheme.typography.titleMedium, color = Brand.Warning, fontWeight = FontWeight.ExtraBold)
                        Text(t["paystat_pending_count"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                    }
                }
            }

            if (pendingList.isNotEmpty()) {
                item { SectionTitle("${t["payment_pending_requests"]} (${pendingList.size})") }
                items(pendingList, key = { "p-${it.id}" }) { tu -> AdminPaymentCard(tu, vm, onOpenDetail) }
            }

            if (paymentsToday.isNotEmpty()) {
                item { Spacer(Modifier.height(8.dp)); SectionTitle("${t["paystat_payments_today"]} (${paymentsToday.size})") }
                items(paymentsToday, key = { "td-${it.id}" }) { tu -> AdminPaymentCard(tu, vm, onOpenDetail) }
            }

            if (historyPayments.isNotEmpty()) {
                item { Spacer(Modifier.height(8.dp)); SectionTitle(t["paystat_history"]) }
                items(historyPayments, key = { "h-${it.id}" }) { tu -> AdminPaymentCard(tu, vm, onOpenDetail) }
            }

            if (pendingList.isEmpty() && paymentsToday.isEmpty() && historyPayments.isEmpty()) {
                item { EmptyState(t["payment_no_requests"]) }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AdminPaymentCard(topUp: com.rork.app.model.TopUp, vm: AppViewModel, onOpenDetail: (String) -> Unit) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val courier = users.firstOrNull { it.id == topUp.courierId }
    val effectiveBalance = courier?.let { it.balance - it.debt } ?: 0.0
    val statusLabel = when (topUp.status) {
        PaymentStatus.PENDING -> t["payment_pending"]
        PaymentStatus.APPROVED -> t["payment_approved"]
        PaymentStatus.REJECTED -> t["payment_rejected"]
    }
    val statusColor = when (topUp.status) {
        PaymentStatus.PENDING -> Brand.Warning
        PaymentStatus.APPROVED -> Brand.Success
        PaymentStatus.REJECTED -> Brand.Danger
    }
    NurCard(onClick = { onOpenDetail(topUp.id) }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                Text(topUp.courierName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(topUp.courierName, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text(topUp.courierId.take(8), style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
            }
            StatusChip(statusLabel, statusColor)
        }
        Spacer(Modifier.height(10.dp))
        InfoRow(t["payment_requested_amount"], "${formatMoney(topUp.amount)} ${t["somoni"]}")
        if (topUp.status == PaymentStatus.APPROVED) {
            InfoRow(t["payment_approved_amount"], "${formatMoney(topUp.approvedAmount)} ${t["somoni"]}")
        }
        InfoRow(t["payment_current_balance"], "${formatMoney(effectiveBalance)} ${t["somoni"]}")
        InfoRow(t["submitted_at"], formatDate(topUp.timestamp))
        topUp.reviewedAt?.let { InfoRow(t["payment_reviewed_at"], formatDate(it)) }
        topUp.reviewedBy?.let { InfoRow(t["paystat_reviewed_by"], it) }
        if (topUp.status == PaymentStatus.REJECTED) {
            topUp.rejectionReason?.let { reason ->
                InfoRow(t["payment_rejected_reason"], reason)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Receipt, null, tint = Brand.Navy, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(t["tap_to_view"], style = MaterialTheme.typography.bodySmall, color = Brand.Navy, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun AdminPaymentDetail(vm: AppViewModel, topUpId: String, onBack: () -> Unit) {
    val t = LocalTranslator.current
    val topUps by vm.topUps.collectAsStateSafe()
    val users by vm.users.collectAsStateSafe()
    val topUp = topUps.firstOrNull { it.id == topUpId }
    var zoomImageUrl by remember { mutableStateOf<String?>(null) }
    var showApproveDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var approvedAmount by remember { mutableStateOf("") }
    var rejectReason by remember { mutableStateOf("") }

    if (topUp == null) {
        EmptyState(t["no_data"])
        return
    }
    val courier = users.firstOrNull { it.id == topUp.courierId }
    val effectiveBalance = courier?.let { it.balance - it.debt } ?: 0.0
    val isPending = topUp.status == PaymentStatus.PENDING

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            // Courier header card
            NurCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                        Text(topUp.courierName.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = Brand.Navy, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(topUp.courierName, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        val statusLabel = when (topUp.status) {
                            PaymentStatus.PENDING -> t["payment_pending"]
                            PaymentStatus.APPROVED -> t["payment_approved"]
                            PaymentStatus.REJECTED -> t["payment_rejected"]
                        }
                        val statusColor = when (topUp.status) {
                            PaymentStatus.PENDING -> Brand.Warning
                            PaymentStatus.APPROVED -> Brand.Success
                            PaymentStatus.REJECTED -> Brand.Danger
                        }
                        StatusChip(statusLabel, statusColor)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Payment info card
            NurCard {
                Text(t["sender_info"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                InfoRow(t["payment_current_balance"], "${formatMoney(effectiveBalance)} ${t["somoni"]}")
                InfoRow(t["payment_requested_amount"], "${formatMoney(topUp.amount)} ${t["somoni"]}")
                courier?.let { InfoRow(t["phone"], it.phone) }
                InfoRow(t["submitted_at"], formatRelativeTime(topUp.timestamp))
                if (topUp.status == PaymentStatus.APPROVED) {
                    InfoRow(t["payment_approved_amount"], "${formatMoney(topUp.approvedAmount)} ${t["somoni"]}")
                    topUp.reviewedAt?.let { InfoRow(t["payment_reviewed_at"], formatRelativeTime(it)) }
                }
                if (topUp.status == PaymentStatus.REJECTED && topUp.rejectionReason != null) {
                    InfoRow(t["payment_rejected_reason"], topUp.rejectionReason!!)
                    topUp.reviewedAt?.let { InfoRow(t["payment_reviewed_at"], formatRelativeTime(it)) }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Review hint
            if (isPending) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Info.copy(alpha = 0.08f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Info, null, tint = Brand.Info, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(t["payment_review_hint"], style = MaterialTheme.typography.bodySmall, color = Brand.Ink)
                }
                Spacer(Modifier.height(16.dp))
            }

            // Receipt photo
            Text(t["payment_proof_photo"], style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            DocumentPhotoCard(
                label = t["payment_proof_photo"],
                icon = Icons.Filled.Receipt,
                imageUrl = topUp.proofUrl,
                onTap = { topUp.proofUrl?.let { zoomImageUrl = it } },
            )
            Spacer(Modifier.height(16.dp))

            // Action buttons
            if (isPending) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionMini(Icons.Filled.Check, t["approve"], Brand.Success, Modifier.weight(1f)) {
                        approvedAmount = formatMoney(topUp.amount)
                        showApproveDialog = true
                    }
                    ActionMini(Icons.Filled.Close, t["reject"], Brand.Danger, Modifier.weight(1f)) {
                        showRejectDialog = true
                    }
                }
            } else if (topUp.status == PaymentStatus.APPROVED) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Success.copy(alpha = 0.1f)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Check, null, tint = Brand.Success, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(t["payment_approved"], style = MaterialTheme.typography.titleSmall, color = Brand.Success, fontWeight = FontWeight.Bold)
                }
            } else if (topUp.status == PaymentStatus.REJECTED) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Danger.copy(alpha = 0.1f)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Close, null, tint = Brand.Danger, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(t["payment_rejected"], style = MaterialTheme.typography.titleSmall, color = Brand.Danger, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // Full-screen zoomable image viewer
    if (zoomImageUrl != null) {
        ZoomableImageViewer(zoomImageUrl!!) { zoomImageUrl = null }
    }

    // Approve dialog with actual amount input
    if (showApproveDialog) {
        AlertDialog(
            onDismissRequest = { showApproveDialog = false },
            title = { Text(t["approve"], fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(t["payment_actual_amount"])
                    Spacer(Modifier.height(12.dp))
                    NurTextField(approvedAmount, { approvedAmount = it.filter { c -> c.isDigit() || c == '.' } }, t["payment_enter_amount"], keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = approvedAmount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        vm.approveTopUp(topUpId, amt)
                        showApproveDialog = false
                        onBack()
                    }
                }) { Text(t["approve"], color = Brand.Success, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showApproveDialog = false }) { Text(t["close"]) } },
        )
    }

    // Reject dialog with reason
    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text(t["reject"], fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(t["payment_reject_hint"])
                    Spacer(Modifier.height(12.dp))
                    NurTextField(rejectReason, { rejectReason = it }, t["payment_reject_reason"])
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.rejectTopUp(topUpId, rejectReason)
                    showRejectDialog = false
                    rejectReason = ""
                    onBack()
                }) { Text(t["reject"], color = Brand.Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showRejectDialog = false }) { Text(t["close"]) } },
        )
    }
}

@Composable
fun AdminPaymentSettings(vm: AppViewModel, onBack: () -> Unit) {
    val t = LocalTranslator.current
    val paymentSettings by vm.paymentSettings.collectAsStateSafe()
    var cardNumber by remember(paymentSettings.cardNumber) { mutableStateOf(paymentSettings.cardNumber) }
    var bankName by remember(paymentSettings.bankName) { mutableStateOf(paymentSettings.bankName) }
    var showSaved by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text(t["payment_edit_settings"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))

        NurCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brand.Navy.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.CreditCard, null, tint = Brand.Navy, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text(t["payment_card_number_label"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
            NurTextField(cardNumber, { cardNumber = it }, t["payment_card_number_label"])
            Spacer(Modifier.height(16.dp))
            NurTextField(bankName, { bankName = it }, t["payment_bank_name_label"])
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(t["save"]) {
            vm.updatePaymentSettings(cardNumber, bankName)
            showSaved = true
        }
        if (showSaved) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Success.copy(alpha = 0.1f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, tint = Brand.Success, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(t["save"], style = MaterialTheme.typography.bodyMedium, color = Brand.Success, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun AdminVerifications(vm: AppViewModel, onOpenDetail: (String) -> Unit = {}, onOpenCourierManagement: (String) -> Unit = {}, onOpenSenderManagement: (String) -> Unit = {}) {
    val t = LocalTranslator.current
    var tab by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["admin_verifications"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        SegmentedTabs(listOf(t["block_tab_verification"], t["block_tab_management"], t["block_tab_senders"]), tab) { tab = it }
        Spacer(Modifier.height(16.dp))

        when (tab) {
            0 -> AdminVerificationList(vm, onOpenDetail)
            1 -> AdminCourierManagementList(vm, onOpenCourierManagement)
            else -> AdminSenderManagementList(vm, onOpenSenderManagement)
        }
    }
}

@Composable
private fun AdminVerificationList(vm: AppViewModel, onOpenDetail: (String) -> Unit) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val pending = users.filter { it.role == Role.COURIER && it.verification == VerificationStatus.PENDING }
        .sortedByDescending { it.verificationSubmittedAt ?: 0L }
    val rejected = users.filter { it.role == Role.COURIER && it.verification == VerificationStatus.REJECTED }
        .sortedByDescending { it.verificationSubmittedAt ?: 0L }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pending.isNotEmpty()) {
            item { SectionTitle("${t["pending_verifications"]} (${pending.size})") }
            items(pending, key = { it.id }) { courier -> AdminVerificationCard(courier) { onOpenDetail(courier.id) } }
        }
        if (rejected.isNotEmpty()) {
            item { Spacer(Modifier.height(8.dp)); SectionTitle(t["rejected_verifications"]) }
            items(rejected, key = { it.id }) { courier -> AdminVerificationCard(courier) { onOpenDetail(courier.id) } }
        }
        if (pending.isEmpty() && rejected.isEmpty()) {
            item { EmptyState(t["no_data"]) }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun AdminCourierManagementList(vm: AppViewModel, onOpenProfile: (String) -> Unit) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim()
    val qDigits = q.filter { it.isDigit() }

    val couriers = users.filter { it.role == Role.COURIER }
        .sortedByDescending { it.isBlocked }
        .sortedBy { !it.isBlocked }
        .filter { courier ->
            if (q.isEmpty()) {
                true
            } else {
                val nameMatch = courier.name.contains(q, ignoreCase = true)
                val phoneMatch = qDigits.isNotEmpty() && courier.phone.filter { it.isDigit() }.contains(qDigits)
                nameMatch || phoneMatch
            }
        }

    Column {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(t["courier_mgmt_search_hint"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = Brand.InkMuted, modifier = Modifier.size(20.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Brand.Surface,
                unfocusedContainerColor = Brand.CloudDeep,
                focusedIndicatorColor = Brand.Amber,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Brand.Amber,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { SectionTitle(t["block_select_courier"]) }
            if (couriers.isEmpty()) {
                item { EmptyState(if (q.isNotEmpty()) t["user_search_no_results"] else t["block_no_couriers"]) }
            } else {
                items(couriers, key = { it.id }) { courier ->
                    AdminCourierManagementCard(courier, vm) { onOpenProfile(courier.id) }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AdminCourierManagementCard(courier: User, vm: AppViewModel, onOpen: () -> Unit) {
    val t = LocalTranslator.current
    val isBlockedNow = courier.isBlocked && System.currentTimeMillis() < courier.blockedUntil
    val statusLabel = if (isBlockedNow) t["block_blocked_status"] else t["block_active_status"]
    val statusColor = if (isBlockedNow) Brand.Danger else Brand.Success

    NurCard(onClick = onOpen) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                Text(courier.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(courier.name, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text(courier.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
            }
            StatusChip(statusLabel, statusColor)
        }
        if (isBlockedNow) {
            Spacer(Modifier.height(8.dp))
            InfoRow(t["block_blocked_until"], formatDate(courier.blockedUntil))
        }
    }
}

@Composable
fun AdminCourierManagementDetail(vm: AppViewModel, courierId: String, onBack: () -> Unit, onOpenChat: (String) -> Unit = {}) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val courier = users.firstOrNull { it.id == courierId }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showUnblockDialog by remember { mutableStateOf(false) }

    if (courier == null) {
        EmptyState(t["no_data"])
        return
    }

    val isBlockedNow = courier.isBlocked && System.currentTimeMillis() < courier.blockedUntil

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            // Courier header card
            NurCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                        Text(courier.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = Brand.Navy, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(courier.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        val statusLabel = if (isBlockedNow) t["block_blocked_status"] else t["block_active_status"]
                        val statusColor = if (isBlockedNow) Brand.Danger else Brand.Success
                        StatusChip(statusLabel, statusColor)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Contact info card
            NurCard {
                Text(t["sender_info"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                ContactRow(t["phone"], courier.phone, isPhone = true)
                ContactRow(t["whatsapp"], courier.whatsapp ?: "—", isPhone = false)
                InfoRow(t["telegram"], courier.telegram ?: "—")
                InfoRow(t["verification"], t[courier.verification.labelKey()])
            }
            Spacer(Modifier.height(16.dp))

            // Block info or action
            if (isBlockedNow) {
                // Blocked status card
                NurCard {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Danger.copy(alpha = 0.1f)).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Block, null, tint = Brand.Danger, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(t["block_blocked_status"], style = MaterialTheme.typography.titleSmall, color = Brand.Danger, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    InfoRow(t["block_blocked_until"], formatDate(courier.blockedUntil))
                    val remainingMs = courier.blockedUntil - System.currentTimeMillis()
                    if (remainingMs > 0) {
                        InfoRow(t["block_time_left"], formatDuration(remainingMs))
                    }
                    if (!courier.blockReason.isNullOrBlank()) {
                        InfoRow(t["block_reason_label"], courier.blockReason)
                    }
                }
                Spacer(Modifier.height(16.dp))

                // Unblock button
                ActionMini(Icons.Filled.LockOpen, t["block_unblock_account"], Brand.Success, Modifier.fillMaxWidth()) {
                    showUnblockDialog = true
                }
            } else {
                // Active status card
                NurCard {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Success.copy(alpha = 0.1f)).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Check, null, tint = Brand.Success, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(t["block_active_status"], style = MaterialTheme.typography.titleSmall, color = Brand.Success, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                // Block button
                ActionMini(Icons.Filled.Block, t["block_account"], Brand.Danger, Modifier.fillMaxWidth()) {
                    showBlockDialog = true
                }
                Spacer(Modifier.height(12.dp))
                ActionMini(Icons.Filled.Chat, t["chat_with_courier"], Brand.Blue, Modifier.fillMaxWidth()) {
                    onOpenChat(courier.id)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // Block dialog
    if (showBlockDialog) {
        BlockCourierDialog(
            courierName = courier.name,
            onDismiss = { showBlockDialog = false },
            onConfirm = { durationMs, reason ->
                vm.blockCourier(courierId, durationMs, reason)
                showBlockDialog = false
            },
        )
    }

    // Unblock confirmation dialog
    if (showUnblockDialog) {
        AlertDialog(
            onDismissRequest = { showUnblockDialog = false },
            title = { Text(t["block_unblock_account"], fontWeight = FontWeight.Bold) },
            text = { Text(t["block_unblock_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    vm.unblockCourier(courierId)
                    showUnblockDialog = false
                }) { Text(t["confirm"], color = Brand.Success, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showUnblockDialog = false }) { Text(t["close"]) } },
        )
    }
}

@Composable
private fun AdminSenderManagementList(vm: AppViewModel, onOpenProfile: (String) -> Unit) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim()
    val qDigits = q.filter { it.isDigit() }

    val senders = users.filter { it.role == Role.SENDER }
        .sortedByDescending { it.isBlocked }
        .sortedBy { !it.isBlocked }
        .filter { sender ->
            if (q.isEmpty()) {
                true
            } else {
                val nameMatch = sender.name.contains(q, ignoreCase = true)
                val phoneMatch = qDigits.isNotEmpty() && sender.phone.filter { it.isDigit() }.contains(qDigits)
                nameMatch || phoneMatch
            }
        }

    Column {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(t["courier_mgmt_search_hint"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = Brand.InkMuted, modifier = Modifier.size(20.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Brand.Surface,
                unfocusedContainerColor = Brand.CloudDeep,
                focusedIndicatorColor = Brand.Amber,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Brand.Amber,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { SectionTitle(t["sender_select_title"]) }
            if (senders.isEmpty()) {
                item { EmptyState(if (q.isNotEmpty()) t["user_search_no_results"] else t["block_no_senders"]) }
            } else {
                items(senders, key = { it.id }) { sender ->
                    AdminSenderManagementCard(sender, vm) { onOpenProfile(sender.id) }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AdminSenderManagementCard(sender: User, vm: AppViewModel, onOpen: () -> Unit) {
    val t = LocalTranslator.current
    val isBlockedNow = sender.isBlocked && System.currentTimeMillis() < sender.blockedUntil
    val statusLabel = if (isBlockedNow) t["block_blocked_status"] else t["block_active_status"]
    val statusColor = if (isBlockedNow) Brand.Danger else Brand.Success

    NurCard(onClick = onOpen) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                Text(sender.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(sender.name, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text(sender.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
            }
            StatusChip(statusLabel, statusColor)
        }
        if (isBlockedNow) {
            Spacer(Modifier.height(8.dp))
            InfoRow(t["block_blocked_until"], formatDate(sender.blockedUntil))
        }
    }
}

@Composable
fun AdminSenderManagementDetail(vm: AppViewModel, senderId: String, onBack: () -> Unit, onOpenChat: (String) -> Unit = {}) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val orders by vm.orders.collectAsStateSafe()
    val sender = users.firstOrNull { it.id == senderId }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showUnblockDialog by remember { mutableStateOf(false) }

    if (sender == null) {
        EmptyState(t["no_data"])
        return
    }

    val isBlockedNow = sender.isBlocked && System.currentTimeMillis() < sender.blockedUntil
    val totalOrders = orders.count { it.senderId == sender.id }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            // Sender header card
            NurCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                        Text(sender.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = Brand.Navy, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sender.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        val statusLabel = if (isBlockedNow) t["block_blocked_status"] else t["block_active_status"]
                        val statusColor = if (isBlockedNow) Brand.Danger else Brand.Success
                        StatusChip(statusLabel, statusColor)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Contact info card
            NurCard {
                Text(t["sender_info"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                ContactRow(t["phone"], sender.phone, isPhone = true)
                ContactRow(t["work_phone"], sender.workPhone ?: "—", isPhone = true)
                ContactRow(t["whatsapp"], sender.whatsapp ?: "—", isPhone = false)
                InfoRow(t["telegram"], sender.telegram ?: "—")
                InfoRow(t["sender_total_orders"], totalOrders.toString())
            }
            Spacer(Modifier.height(16.dp))

            // Block info or action
            if (isBlockedNow) {
                NurCard {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Danger.copy(alpha = 0.1f)).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Block, null, tint = Brand.Danger, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(t["block_blocked_status"], style = MaterialTheme.typography.titleSmall, color = Brand.Danger, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    InfoRow(t["block_blocked_until"], formatDate(sender.blockedUntil))
                    val remainingMs = sender.blockedUntil - System.currentTimeMillis()
                    if (remainingMs > 0) {
                        InfoRow(t["block_time_left"], formatDuration(remainingMs))
                    }
                    if (!sender.blockReason.isNullOrBlank()) {
                        InfoRow(t["block_reason_label"], sender.blockReason)
                    }
                }
                Spacer(Modifier.height(16.dp))

                ActionMini(Icons.Filled.LockOpen, t["block_unblock_account"], Brand.Success, Modifier.fillMaxWidth()) {
                    showUnblockDialog = true
                }
                Spacer(Modifier.height(12.dp))
            } else {
                NurCard {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Success.copy(alpha = 0.1f)).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Check, null, tint = Brand.Success, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(t["block_active_status"], style = MaterialTheme.typography.titleSmall, color = Brand.Success, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))

                ActionMini(Icons.Filled.Block, t["block_account"], Brand.Danger, Modifier.fillMaxWidth()) {
                    showBlockDialog = true
                }
                Spacer(Modifier.height(12.dp))
            }
            ActionMini(Icons.Filled.Chat, t["chat_with_sender"], Brand.Blue, Modifier.fillMaxWidth()) {
                onOpenChat(sender.id)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // Block dialog
    if (showBlockDialog) {
        BlockCourierDialog(
            courierName = sender.name,
            onDismiss = { showBlockDialog = false },
            onConfirm = { durationMs, reason ->
                vm.blockCourier(senderId, durationMs, reason)
                showBlockDialog = false
            },
        )
    }

    // Unblock confirmation dialog
    if (showUnblockDialog) {
        AlertDialog(
            onDismissRequest = { showUnblockDialog = false },
            title = { Text(t["block_unblock_account"], fontWeight = FontWeight.Bold) },
            text = { Text(t["block_unblock_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    vm.unblockCourier(senderId)
                    showUnblockDialog = false
                }) { Text(t["confirm"], color = Brand.Success, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showUnblockDialog = false }) { Text(t["close"]) } },
        )
    }
}

private val WhatsAppGreen = Color(0xFF25D366)

/** Contact row with tap action: phone numbers open the dialer, WhatsApp numbers open wa.me chat. */
@Composable
private fun ContactRow(label: String, value: String, isPhone: Boolean) {
    val digits = value.filter { it.isDigit() }
    if (value.isBlank() || value == "—" || digits.isEmpty()) {
        InfoRow(label, value)
        return
    }
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                val intent = if (isPhone) {
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$value"))
                } else {
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
                }
                runCatching { context.startActivity(intent) }
            }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
        Spacer(Modifier.width(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isPhone) Brand.Blue else WhatsAppGreen,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                if (isPhone) Icons.Filled.Call else Icons.Filled.Chat,
                null,
                tint = if (isPhone) Brand.Blue else WhatsAppGreen,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun BlockCourierDialog(
    courierName: String,
    onDismiss: () -> Unit,
    onConfirm: (durationMs: Long, reason: String) -> Unit,
) {
    val t = LocalTranslator.current
    var selectedDuration by remember { mutableStateOf(0) }
    var customHours by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var showConfirm by remember { mutableStateOf(false) }

    val durationOptions = listOf(
        3_600_000L to t["block_1h"],
        7_200_000L to t["block_2h"],
        21_600_000L to t["block_6h"],
        43_200_000L to t["block_12h"],
        86_400_000L to t["block_24h"],
        259_200_000L to t["block_3d"],
        604_800_000L to t["block_7d"],
    )

    val selectedDurationMs = if (selectedDuration < durationOptions.size) {
        durationOptions[selectedDuration].first
    } else {
        (customHours.toLongOrNull() ?: 1L) * 3_600_000L
    }

    val unblockTime = System.currentTimeMillis() + selectedDurationMs

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(t["block_confirm_title"], fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("${t["block_confirm_duration"]}: ${formatDuration(selectedDurationMs)}")
                    Spacer(Modifier.height(8.dp))
                    Text("${t["block_blocked_until"]}: ${formatDate(unblockTime)}")
                    if (reason.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("${t["block_confirm_reason"]}: $reason")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onConfirm(selectedDurationMs, reason)
                    showConfirm = false
                }) { Text(t["block_confirm_btn"], color = Brand.Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text(t["block_cancel_btn"]) } },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t["block_account"], fontWeight = FontWeight.Bold, color = Brand.Danger) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 400.dp)) {
                Text(courierName, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text(t["block_duration_title"], style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                durationOptions.forEachIndexed { idx, (_, label) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (selectedDuration == idx) Brand.Navy.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { selectedDuration = idx }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(18.dp).clip(CircleShape)
                            .background(if (selectedDuration == idx) Brand.Navy else Color.Transparent)
                            .border(2.dp, if (selectedDuration == idx) Brand.Navy else Brand.InkMuted, CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink)
                    }
                }
                // Custom duration option
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(if (selectedDuration == durationOptions.size) Brand.Navy.copy(alpha = 0.08f) else Color.Transparent)
                        .clickable { selectedDuration = durationOptions.size }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(18.dp).clip(CircleShape)
                        .background(if (selectedDuration == durationOptions.size) Brand.Navy else Color.Transparent)
                        .border(2.dp, if (selectedDuration == durationOptions.size) Brand.Navy else Brand.InkMuted, CircleShape))
                    Spacer(Modifier.width(10.dp))
                    Text(t["block_custom"], style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, modifier = Modifier.weight(1f))
                    if (selectedDuration == durationOptions.size) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.width(60.dp).clip(RoundedCornerShape(8.dp))
                                .background(Brand.CloudDeep).padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            OutlinedTextField(
                                value = customHours,
                                onValueChange = { customHours = it.filter { c -> c.isDigit() } },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Brand.Ink, textAlign = TextAlign.Center),
                                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Brand.CloudDeep,
                                    unfocusedContainerColor = Brand.CloudDeep,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    cursorColor = Brand.Navy,
                                ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // Show unblock time
                Text("${t["block_blocked_until"]}: ${formatDate(unblockTime)}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                Spacer(Modifier.height(12.dp))
                // Reason field
                NurTextField(reason, { reason = it }, t["block_reason_hint"], singleLine = false)
            }
        },
        confirmButton = {
            TextButton(onClick = { showConfirm = true }) {
                Text(t["block_confirm_btn"], color = Brand.Danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t["block_cancel_btn"]) } },
    )
}

private fun formatDuration(ms: Long): String {
    val totalMinutes = ms / 60_000
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val mins = totalMinutes % 60
    return when {
        days > 0 -> "$days д ${hours}ч ${mins}мин"
        hours > 0 -> "$hours ч ${mins} мин"
        else -> "$mins мин"
    }
}

@Composable
private fun AdminVerificationCard(courier: User, onOpenDetail: () -> Unit) {
    val t = LocalTranslator.current
    NurCard(onClick = onOpenDetail) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                Text(courier.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(courier.name, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text(courier.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
            }
            StatusChip(t[courier.verification.labelKey()], courier.verification.color())
        }
        Spacer(Modifier.height(10.dp))
        courier.verificationSubmittedAt?.let {
            InfoRow(t["submitted_at"], formatRelativeTime(it))
        }
        Spacer(Modifier.height(10.dp))
        // Document presence indicators
        Row(verticalAlignment = Alignment.CenterVertically) {
            DocPresentDot(t["passport_front"], courier.passportFrontUrl != null)
            Spacer(Modifier.width(16.dp))
            DocPresentDot(t["passport_back"], courier.passportBackUrl != null)
            Spacer(Modifier.width(16.dp))
            DocPresentDot(t["selfie_with_passport"], courier.selfieWithPassportUrl != null)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DocumentScanner, null, tint = Brand.Navy, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(t["tap_to_view"], style = MaterialTheme.typography.bodySmall, color = Brand.Navy, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DocPresentDot(label: String, present: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (present) Brand.Success else Brand.InkMuted.copy(alpha = 0.3f)))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (present) Brand.Ink else Brand.InkMuted, maxLines = 1)
    }
}

@Composable
fun AdminVerificationDetail(vm: AppViewModel, courierId: String, onBack: () -> Unit) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val courier = users.firstOrNull { it.id == courierId }
    var zoomImageUrl by remember { mutableStateOf<String?>(null) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }

    if (courier == null) {
        EmptyState(t["no_data"])
        return
    }

    val isPending = courier.verification == VerificationStatus.PENDING
    val isRejected = courier.verification == VerificationStatus.REJECTED

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            // Courier header card
            NurCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                        Text(courier.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = Brand.Navy, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(courier.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        StatusChip(t[courier.verification.labelKey()], courier.verification.color())
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Contact info card
            NurCard {
                Text(t["sender_info"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                InfoRow(t["phone"], courier.phone)
                InfoRow(t["whatsapp"], courier.whatsapp ?: "—")
                InfoRow(t["telegram"], courier.telegram ?: "—")
                courier.verificationSubmittedAt?.let {
                    InfoRow(t["submitted_at"], formatRelativeTime(it))
                }
            }
            Spacer(Modifier.height(16.dp))

            // Review hint
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Info.copy(alpha = 0.08f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Verified, null, tint = Brand.Info, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(t["review_documents_hint"], style = MaterialTheme.typography.bodySmall, color = Brand.Ink)
            }
            Spacer(Modifier.height(16.dp))

            // Documents section
            Text(t["verification_documents"], style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            // Passport front
            DocumentPhotoCard(
                label = t["passport_front"],
                icon = Icons.Filled.DocumentScanner,
                imageUrl = courier.passportFrontUrl,
                onTap = { zoomImageUrl = courier.passportFrontUrl },
            )
            Spacer(Modifier.height(12.dp))

            // Passport back
            DocumentPhotoCard(
                label = t["passport_back"],
                icon = Icons.Filled.DocumentScanner,
                imageUrl = courier.passportBackUrl,
                onTap = { zoomImageUrl = courier.passportBackUrl },
            )
            Spacer(Modifier.height(12.dp))

            // Selfie with passport
            DocumentPhotoCard(
                label = t["selfie_with_passport"],
                icon = Icons.Filled.PhotoCamera,
                imageUrl = courier.selfieWithPassportUrl,
                onTap = { zoomImageUrl = courier.selfieWithPassportUrl },
            )
            Spacer(Modifier.height(16.dp))

            // Rejection reason (if previously rejected)
            if (isRejected) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Danger.copy(alpha = 0.1f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Close, null, tint = Brand.Danger, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(t["rejection_reason"], style = MaterialTheme.typography.titleSmall, color = Brand.Danger, fontWeight = FontWeight.Bold)
                        Text(
                            courier.verificationRejectionReason?.takeIf { it.isNotBlank() } ?: t["reason_not_specified"],
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (courier.verificationRejectionReason?.isNotBlank() == true) Brand.Ink else Brand.InkMuted,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Action buttons — only show for PENDING or REJECTED
            if (isPending || isRejected) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionMini(Icons.Filled.Check, t["approve"], Brand.Success, Modifier.weight(1f)) {
                        vm.approveVerification(courier.id)
                        onBack()
                    }
                    ActionMini(Icons.Filled.Close, t["reject"], Brand.Danger, Modifier.weight(1f)) {
                        showRejectDialog = true
                    }
                }
            } else if (courier.verification == VerificationStatus.APPROVED) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Success.copy(alpha = 0.1f)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Verified, null, tint = Brand.Success, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(t["verified_badge"], style = MaterialTheme.typography.titleSmall, color = Brand.Success, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // Full-screen zoomable image viewer
    if (zoomImageUrl != null) {
        ZoomableImageViewer(zoomImageUrl!!) { zoomImageUrl = null }
    }

    // Reject dialog with reason
    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text(t["reject"], fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(t["reject_reason_hint"])
                    Spacer(Modifier.height(12.dp))
                    NurTextField(rejectReason, { rejectReason = it }, t["rejection_reason"])
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.rejectVerification(courier.id, rejectReason)
                    showRejectDialog = false
                    rejectReason = ""
                    onBack()
                }) { Text(t["reject"], color = Brand.Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showRejectDialog = false }) { Text(t["close"]) } },
        )
    }
}

@Composable
private fun DocumentPhotoCard(label: String, icon: ImageVector, imageUrl: String?, onTap: () -> Unit) {
    val t = LocalTranslator.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).clickable(onClick = onTap),
    ) {
        if (imageUrl != null) {
            // Photo preview — tap to open full-screen zoomable viewer
            Box(
                Modifier.fillMaxWidth().aspectRatio(1.5f).background(Brand.CloudDeep),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize(),
                )
                // Overlay hint
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.ZoomIn, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t["pinch_to_zoom"], style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        } else {
            // No document placeholder
            Box(
                Modifier.fillMaxWidth().height(120.dp).background(Brand.CloudDeep.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, null, tint = Brand.InkMuted.copy(alpha = 0.4f), modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(t["document_not_uploaded"], style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                }
            }
        }
        // Label bar
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = if (imageUrl != null) Brand.Navy else Brand.InkMuted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = if (imageUrl != null) Brand.Ink else Brand.InkMuted, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (imageUrl != null) {
                Icon(Icons.Filled.ZoomIn, null, tint = Brand.Navy, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ZoomableImageViewer(imageUrl: String, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.95f))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 5f)
                    if (scale > 1f) {
                        offsetX += pan.x
                        offsetY += pan.y
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY,
                ),
        )
        // Close button
        Row(
            Modifier.align(Alignment.TopEnd).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        // Hint text at bottom
        if (scale == 1f) {
            Text(
                LocalTranslator.current["pinch_to_zoom"],
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
            )
        }
    }
}

@Composable
fun AdminOrders(vm: AppViewModel, onOpenDetail: (String) -> Unit = {}, onStatistics: () -> Unit = {}) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val users by vm.users.collectAsStateSafe()
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(0) }
    var dateFilter by remember { mutableStateOf(0) }

    val now = System.currentTimeMillis()
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
    val todayStart = cal.apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val yesterdayStart = todayStart - 86_400_000L
    val weekStart = todayStart - 6L * 86_400_000L
    val monthStart = todayStart - 29L * 86_400_000L

    val dateFiltered = orders.filter { o ->
        when (dateFilter) {
            1 -> o.createdAt >= todayStart
            2 -> o.createdAt in yesterdayStart until todayStart
            3 -> o.createdAt >= weekStart
            4 -> o.createdAt >= monthStart
            else -> true
        }
    }

    val statusFiltered = dateFiltered.filter { o ->
        when (statusFilter) {
            1 -> !o.deleted && o.status == OrderStatus.SEARCHING
            2 -> !o.deleted && o.status in listOf(OrderStatus.FOUND, OrderStatus.GOING)
            3 -> !o.deleted && o.status in listOf(OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED)
            4 -> !o.deleted && o.status in listOf(OrderStatus.DELIVERED, OrderStatus.COMPLETED)
            5 -> !o.deleted && o.status == OrderStatus.CANCELLED
            6 -> o.deleted
            else -> true
        }
    }

    val sortedFiltered = if (statusFilter == 4) {
        statusFiltered.sortedByDescending { it.completedAt ?: it.updatedAt }
    } else {
        statusFiltered.sortedByDescending { it.createdAt }
    }

    val searchFiltered = if (searchQuery.isBlank()) sortedFiltered else {
        val q = searchQuery.trim().lowercase()
        statusFiltered.filter { o ->
            o.number.lowercase().contains(q) ||
                o.senderName.lowercase().contains(q) ||
                o.senderPhone.lowercase().contains(q) ||
                (o.courierName?.lowercase()?.contains(q) == true) ||
                (users.firstOrNull { it.id == o.courierId }?.phone?.lowercase()?.contains(q) == true)
        }
    }

    // Stats
    val allOrders = orders
    val totalOrders = allOrders.size
    val todayCount = allOrders.count { it.createdAt >= todayStart }
    val newCount = allOrders.count { !it.deleted && it.status == OrderStatus.SEARCHING }
    val activeCount = allOrders.count { !it.deleted && it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED, OrderStatus.SEARCHING) }
    val deliveredToday = allOrders.count { !it.deleted && it.status == OrderStatus.COMPLETED && (it.completedAt ?: 0L) >= todayStart }
    val cancelledToday = allOrders.count { !it.deleted && it.status == OrderStatus.CANCELLED && it.updatedAt >= todayStart }

    val statusLabels = listOf(
        t["filter_all"], t["filter_new"], t["filter_accepted"],
        t["filter_in_transit"], t["filter_delivered"], t["filter_cancelled"], t["filter_deleted"],
    )
    val dateLabels = listOf(
        t["date_filter_all"], t["date_filter_today"], t["date_filter_yesterday"],
        t["date_filter_week"], t["date_filter_month"],
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(t["admin_orders"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Brand.AmberDeep.copy(alpha = 0.12f)).clickable(onClick = onStatistics).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.TrendingUp, null, tint = Brand.AmberDeep, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(t["statistics"], style = MaterialTheme.typography.labelMedium, color = Brand.AmberDeep, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(12.dp))

        // Stats bar
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            StatMini(t["order_stats_total"], totalOrders, Brand.Navy)
            StatMini(t["order_stats_today"], todayCount, Brand.Info)
            StatMini(t["order_stats_new"], newCount, Brand.Warning)
            StatMini(t["order_stats_active"], activeCount, Brand.AmberDeep)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            StatMini(t["order_stats_delivered"], deliveredToday, Brand.Success)
            StatMini(t["order_stats_cancelled"], cancelledToday, Brand.Danger)
        }
        Spacer(Modifier.height(12.dp))

        // Search field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(t["search_hint"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = Brand.InkMuted, modifier = Modifier.size(20.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Brand.Surface,
                unfocusedContainerColor = Brand.CloudDeep,
                focusedIndicatorColor = Brand.Amber,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Brand.Amber,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        Spacer(Modifier.height(10.dp))

        // Status filter chips — scrollable
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            statusLabels.forEachIndexed { idx, label ->
                FilterChip(label, statusFilter == idx, idx == statusLabels.lastIndex) {
                    statusFilter = idx
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // Date filter chips — scrollable
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            dateLabels.forEachIndexed { idx, label ->
                FilterChip(label, dateFilter == idx, false) {
                    dateFilter = idx
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (searchFiltered.isEmpty()) {
            EmptyState(t["no_data"])
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(searchFiltered, key = { it.id }) { order ->
                    AdminOrderCard(vm, order, onOpenDetail)
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, isDanger: Boolean = false, onClick: () -> Unit) {
    val bg = if (selected) (if (isDanger) Brand.Danger else Brand.Navy) else Brand.CloudDeep
    val fg = if (selected) Color.White else Brand.InkMuted
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}

@Composable
private fun AdminOrderCard(vm: AppViewModel, order: Order, onOpenDetail: (String) -> Unit) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    var showAssign by remember { mutableStateOf(false) }
    var showDeletePerm by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    val isActive = order.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED)
    val courier = users.firstOrNull { it.id == order.courierId }

    NurCard(onClick = { onOpenDetail(order.id) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(order.number, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
            StatusChip(t[order.status.labelKey()], order.status.color())
        }
        Spacer(Modifier.height(8.dp))
        RoutePreview(order.fromAddress, order.toAddress)
        Spacer(Modifier.height(8.dp))
        InfoRow(t["sender_phone"], order.senderPhone)
        InfoRow(t["payment_method"], t[order.paymentMethod.key])
        InfoRow(t["order_created_at"], formatDate(order.createdAt))
        if (order.courierName != null) {
            InfoRow(t["courier_type"], order.courierName ?: "")
        }
        Spacer(Modifier.height(8.dp))
        if (!order.deleted) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isActive) {
                    ActionMini(
                        if (order.courierId == null) Icons.Filled.DeliveryDining else Icons.Filled.PersonAdd,
                        if (order.courierId == null) t["assign_courier"] else t["reassign_courier"],
                        Brand.Info, Modifier.weight(1f),
                    ) { showAssign = true }
                }
                if (isActive) {
                    ActionMini(Icons.Filled.Edit, t["edit_order"], Brand.Navy, Modifier.weight(1f)) {
                        onOpenDetail(order.id)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isActive) {
                    ActionMini(Icons.Filled.Close, t["cancel_order_admin"], Brand.Danger, Modifier.weight(1f)) {
                        showCancelDialog = true
                    }
                }
                ActionMini(Icons.Filled.Delete, t["delete"], Brand.Danger, Modifier.weight(1f)) { vm.deleteOrder(order.id) }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionMini(Icons.Filled.Restore, t["restore"], Brand.Success, Modifier.weight(1f)) { vm.restoreOrder(order.id) }
                ActionMini(Icons.Filled.DeleteForever, t["delete_permanently"], Brand.Danger, Modifier.weight(1f)) { showDeletePerm = true }
            }
        }
    }

    if (showAssign) {
        AdminAssignCourierDialog(
            vm = vm,
            order = order,
            onDismiss = { showAssign = false },
        )
    }
    if (showCancelDialog) {
        AdminCancelOrderDialog(
            vm = vm,
            orderId = order.id,
            onDismiss = { showCancelDialog = false },
        )
    }
    if (showDeletePerm) {
        AlertDialog(
            onDismissRequest = { showDeletePerm = false },
            title = { Text(t["delete_permanently"], color = Brand.Danger, fontWeight = FontWeight.Bold) },
            text = { Text(t["delete_permanently_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    vm.permanentlyDeleteOrder(order.id)
                    showDeletePerm = false
                }) { Text(t["delete"], color = Brand.Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDeletePerm = false }) { Text(t["close"]) } },
        )
    }
}

@Composable
fun AdminAssignCourierDialog(vm: AppViewModel, order: Order, onDismiss: () -> Unit) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val couriers = users
        .filter { it.role == Role.COURIER && it.verification == VerificationStatus.APPROVED }
        .sortedWith(
            compareByDescending<User> { it.online }
                .thenBy { vm.courierActiveOrders(it.id) }
                .thenBy { haversineKm(com.rork.app.model.DUSHANBE_LAT, com.rork.app.model.DUSHANBE_LNG, order.fromLat, order.fromLng) },
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t["assign_courier"], fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 400.dp)) {
                couriers.forEach { c ->
                    val activeCount = vm.courierActiveOrders(c.id)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (c.id == order.courierId) Brand.Navy.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable {
                                if (order.courierId != null && order.courierId != c.id) {
                                    vm.assignCourier(order.id, c.id)
                                } else {
                                    vm.assignCourier(order.id, c.id)
                                }
                                onDismiss()
                            }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (c.online) Brand.Success else Brand.InkMuted))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(c.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Filled.Star, null, tint = Brand.Amber, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(String.format("%.1f", c.rating), style = MaterialTheme.typography.labelSmall, color = Brand.Amber, fontWeight = FontWeight.Bold)
                            }
                            Text("${t["courier_active_orders"]}: $activeCount", style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                        }
                        if (c.id == order.courierId) {
                            Icon(Icons.Filled.Check, null, tint = Brand.Success, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t["close"]) } },
    )
}

@Composable
fun AdminCancelOrderDialog(vm: AppViewModel, orderId: String, onDismiss: () -> Unit) {
    val t = LocalTranslator.current
    var reasonText by remember { mutableStateOf("") }
    var selectedReason by remember { mutableStateOf(0) }
    val reasonOptions = listOf(
        t["cancel_reason_client"],
        t["cancel_reason_no_courier"],
        t["cancel_reason_error"],
        t["cancel_reason_other"],
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t["cancel_order_admin"], fontWeight = FontWeight.Bold, color = Brand.Danger) },
        text = {
            Column {
                Text(t["cancel_reason_hint"], style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                Spacer(Modifier.height(12.dp))
                reasonOptions.forEachIndexed { idx, label ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (selectedReason == idx) Brand.Navy.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { selectedReason = idx }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(18.dp).clip(CircleShape)
                            .background(if (selectedReason == idx) Brand.Navy else Color.Transparent)
                            .border(2.dp, if (selectedReason == idx) Brand.Navy else Brand.InkMuted, CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink)
                    }
                }
                Spacer(Modifier.height(12.dp))
                NurTextField(reasonText, { reasonText = it }, t["cancel_reason_hint"], singleLine = false)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val finalReason = if (reasonText.isNotBlank()) reasonText else reasonOptions[selectedReason]
                vm.adminCancelOrder(orderId, finalReason)
                onDismiss()
            }) { Text(t["cancel_order_admin"], color = Brand.Danger, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t["close"]) } },
    )
}

@Composable
fun AdminOrderDetail(vm: AppViewModel, orderId: String, onBack: () -> Unit, onOpenOrderDetail: (String) -> Unit = {}) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val users by vm.users.collectAsStateSafe()
    val history by vm.orderHistory.collectAsStateSafe()
    val order = orders.firstOrNull { it.id == orderId }
    var showAssign by remember { mutableStateOf(false) }
    var showCancel by remember { mutableStateOf(false) }
    var showDeletePerm by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }

    if (order == null) {
        EmptyState(t["no_data"])
        return
    }

    val courier = users.firstOrNull { it.id == order.courierId }
    val isActive = order.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED)
    val orderHistory = history.filter { it.orderId == orderId }.sortedBy { it.timestamp }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            // Header
            NurCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(order.number, style = MaterialTheme.typography.headlineSmall, color = Brand.Ink, fontWeight = FontWeight.ExtraBold)
                        Text(formatDate(order.createdAt), style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                    }
                    StatusChip(t[order.status.labelKey()], order.status.color())
                }
            }
            Spacer(Modifier.height(16.dp))

            // Sender info
            SectionTitle(t["sender_info"])
            Spacer(Modifier.height(8.dp))
            NurCard {
                InfoRow(t["name"], order.senderName)
                InfoRow(t["phone"], order.senderPhone)
                InfoRow(t["from_address"], order.fromAddress)
            }
            Spacer(Modifier.height(16.dp))

            // Route info
            SectionTitle(t["route"])
            Spacer(Modifier.height(8.dp))
            NurCard {
                RoutePreview(order.fromAddress, order.toAddress)
                Spacer(Modifier.height(8.dp))
                InfoRow(t["from_address"], order.fromAddress)
                InfoRow(t["to_address"], order.toAddress)
            }
            Spacer(Modifier.height(16.dp))

            // Order info
            SectionTitle(t["order_info"])
            Spacer(Modifier.height(8.dp))
            NurCard {
                InfoRow(t["order_no"], order.number)
                InfoRow(t["order_created_at"], formatDate(order.createdAt))
                InfoRow(t["order_updated_at"], formatDate(order.updatedAt))
                if (order.description.isNotBlank()) InfoRow(t["parcel_desc"], order.description)
                InfoRow(t["price"], "${formatMoney(order.tariff.price.toDouble())} ${t["somoni"]}")
                InfoRow(t["payment_method"], t[order.paymentMethod.key])
                if (order.note.isNotBlank()) InfoRow(t["comment"], order.note)
                if (order.recipientName.isNotBlank()) InfoRow(t["recipient_name"], order.recipientName)
                if (order.recipientPhone.isNotBlank()) InfoRow(t["recipient_phone"], order.recipientPhone)
            }
            Spacer(Modifier.height(16.dp))

            // Courier info
            SectionTitle(t["courier_type"])
            Spacer(Modifier.height(8.dp))
            if (courier != null) {
                NurCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                            Text(courier.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(courier.name, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                            Text(courier.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, null, tint = Brand.Amber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(String.format("%.1f", courier.rating), style = MaterialTheme.typography.labelMedium, color = Brand.Amber, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.size(8.dp).clip(CircleShape).background(if (courier.online) Brand.Success else Brand.InkMuted))
                                Spacer(Modifier.width(4.dp))
                                Text(if (courier.online) t["you_online"] else t["you_offline"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoRow(t["courier_active_orders"], vm.courierActiveOrders(courier.id).toString())
                    order.takenAt?.let { InfoRow(t["taken_at"], formatDate(it)) }
                    order.completedAt?.let { InfoRow(t["completed_at"], formatDate(it)) }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.CloudDeep).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Info, null, tint = Brand.InkMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(t["courier_not_assigned"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
                }
            }
            Spacer(Modifier.height(16.dp))

            // Multi-order siblings card (if part of a multi-order)
            if (order.multiOrderId != null) {
                MultiOrderSiblingsCard(vm, orderId, onOpenOrder = { siblingId ->
                    onOpenOrderDetail(siblingId)
                })
                Spacer(Modifier.height(16.dp))
            }

            // History timeline
            SectionTitle(t["order_history_title"])
            Spacer(Modifier.height(8.dp))
            if (orderHistory.isEmpty()) {
                Text(t["no_data"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
            } else {
                NurCard {
                    orderHistory.forEach { entry ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Brand.Navy.copy(alpha = 0.3f)))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t[entry.actionKey], style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.Medium)
                                if (entry.details.isNotBlank()) {
                                    Text(entry.details, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                                }
                                Text(formatDate(entry.timestamp), style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            // Cancel reason if cancelled
            if (order.status == OrderStatus.CANCELLED && order.cancelReasonText.isNotBlank()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Danger.copy(alpha = 0.1f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Close, null, tint = Brand.Danger, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(t["cancel_reason"], style = MaterialTheme.typography.titleSmall, color = Brand.Danger, fontWeight = FontWeight.Bold)
                        Text(order.cancelReasonText, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Action buttons
            if (!order.deleted) {
                if (isActive) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionMini(
                            if (order.courierId == null) Icons.Filled.DeliveryDining else Icons.Filled.PersonAdd,
                            if (order.courierId == null) t["assign_courier"] else t["reassign_courier"],
                            Brand.Info, Modifier.weight(1f),
                        ) { showAssign = true }
                        ActionMini(Icons.Filled.Edit, t["edit_order"], Brand.Navy, Modifier.weight(1f)) { showEdit = true }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionMini(Icons.Filled.Close, t["cancel_order_admin"], Brand.Danger, Modifier.weight(1f)) { showCancel = true }
                        ActionMini(Icons.Filled.Delete, t["delete"], Brand.Danger, Modifier.weight(1f)) { vm.deleteOrder(order.id) }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionMini(Icons.Filled.Delete, t["delete"], Brand.Danger, Modifier.weight(1f)) { vm.deleteOrder(order.id) }
                        ActionMini(Icons.Filled.DeleteForever, t["delete_permanently"], Brand.Danger, Modifier.weight(1f)) { showDeletePerm = true }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionMini(Icons.Filled.Restore, t["restore"], Brand.Success, Modifier.weight(1f)) { vm.restoreOrder(order.id) }
                    ActionMini(Icons.Filled.DeleteForever, t["delete_permanently"], Brand.Danger, Modifier.weight(1f)) { showDeletePerm = true }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAssign) {
        AdminAssignCourierDialog(vm, order, onDismiss = { showAssign = false })
    }
    if (showCancel) {
        AdminCancelOrderDialog(vm, order.id, onDismiss = { showCancel = false })
    }
    if (showDeletePerm) {
        AlertDialog(
            onDismissRequest = { showDeletePerm = false },
            title = { Text(t["delete_permanently"], color = Brand.Danger, fontWeight = FontWeight.Bold) },
            text = { Text(t["delete_permanently_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    vm.permanentlyDeleteOrder(order.id)
                    showDeletePerm = false
                    onBack()
                }) { Text(t["delete"], color = Brand.Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDeletePerm = false }) { Text(t["close"]) } },
        )
    }
    if (showEdit) {
        AdminEditOrderDialog(vm, order, onDismiss = { showEdit = false })
    }
}

@Composable
fun AdminEditOrderDialog(vm: AppViewModel, order: Order, onDismiss: () -> Unit) {
    val t = LocalTranslator.current
    var fromAddress by remember { mutableStateOf(order.fromAddress) }
    var toAddress by remember { mutableStateOf(order.toAddress) }
    var senderPhone by remember { mutableStateOf(ensurePhonePrefix(order.senderPhone)) }
    var recipientName by remember { mutableStateOf(order.recipientName) }
    var recipientPhone by remember { mutableStateOf(ensurePhonePrefix(order.recipientPhone)) }
    var description by remember { mutableStateOf(order.description) }
    var price by remember { mutableStateOf(order.tariff.price.toString()) }
    var paymentMethod by remember { mutableStateOf(order.paymentMethod) }
    var note by remember { mutableStateOf(order.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t["edit_order"], fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 500.dp)) {
                NurTextField(fromAddress, { fromAddress = it }, t["edit_from_address"], singleLine = false)
                Spacer(Modifier.height(8.dp))
                NurTextField(toAddress, { toAddress = it }, t["edit_to_address"], singleLine = false)
                Spacer(Modifier.height(8.dp))
                NurTextField(senderPhone, { newValue -> val v = newValue.filter { c -> c.isDigit() || c == '+' }; senderPhone = if (v.startsWith("+992")) v else "+992" }, t["edit_sender_phone"], keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
                Spacer(Modifier.height(8.dp))
                NurTextField(recipientName, { recipientName = it }, t["edit_recipient_name"])
                Spacer(Modifier.height(8.dp))
                NurTextField(recipientPhone, { newValue -> val v = newValue.filter { c -> c.isDigit() || c == '+' }; recipientPhone = if (v.startsWith("+992")) v else "+992" }, t["edit_recipient_phone"], keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
                Spacer(Modifier.height(8.dp))
                NurTextField(description, { description = it }, t["edit_description"], singleLine = false)
                Spacer(Modifier.height(8.dp))
                NurTextField(price, { price = it.filter { c -> c.isDigit() } }, t["edit_price"], keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                Spacer(Modifier.height(8.dp))
                // Payment method selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PaymentMethod.CASH, PaymentMethod.CARD).forEach { pm ->
                        Row(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (paymentMethod == pm) Brand.Navy.copy(alpha = 0.1f) else Brand.CloudDeep)
                                .clickable { paymentMethod = pm }.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(16.dp).clip(CircleShape)
                                .background(if (paymentMethod == pm) Brand.Navy else Color.Transparent)
                                .border(2.dp, if (paymentMethod == pm) Brand.Navy else Brand.InkMuted, CircleShape))
                            Spacer(Modifier.width(8.dp))
                            Text(t[pm.key], style = MaterialTheme.typography.bodySmall, color = Brand.Ink)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                NurTextField(note, { note = it }, t["edit_note"], singleLine = false)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.adminEditOrder(
                    orderId = order.id,
                    fromAddress = fromAddress,
                    toAddress = toAddress,
                    senderPhone = senderPhone,
                    recipientName = recipientName,
                    recipientPhone = recipientPhone,
                    description = description,
                    price = price.toIntOrNull() ?: order.tariff.price,
                    paymentMethod = paymentMethod,
                    note = note,
                )
                onDismiss()
            }) { Text(t["save"], color = Brand.Navy, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t["close"]) } },
    )
}

@Composable
fun AdminSupport(vm: AppViewModel) {
    val t = LocalTranslator.current
    val messages by vm.messages.collectAsStateSafe()
    val users by vm.users.collectAsStateSafe()
    var openThread by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf(0) } // 0 = senders, 1 = couriers, 2 = deletion requests

    // Mark thread as read when opened
    LaunchedEffect(openThread) {
        if (openThread != null) vm.markThreadReadByAdmin(openThread!!)
    }

    if (openThread != null) {
        val user = users.firstOrNull { it.id == openThread }
        SupportScreen(vm, openThread!!, fromAdmin = true, title = user?.name ?: t["support_title"])
        return
    }

    val deletionRequests = users.filter { it.deletionRequestedAt != null }
    val selectedRole = if (tab == 0) Role.SENDER else Role.COURIER
    val roleUserIds = users.filter { it.role == selectedRole }.map { it.id }.toSet()
    val threadIds = messages.map { it.threadId }.distinct().filter { it in roleUserIds }
    val senderUnread = vm.unreadSupportCount(Role.SENDER)
    val courierUnread = vm.unreadSupportCount(Role.COURIER)
    val tabLabels = listOf(
        t["support_senders"] + if (senderUnread > 0) " ($senderUnread)" else "",
        t["support_couriers"] + if (courierUnread > 0) " ($courierUnread)" else "",
        t["admin_delete_tab"] + if (deletionRequests.isNotEmpty()) " (${deletionRequests.size})" else "",
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["admin_support"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        SegmentedTabs(tabLabels, tab) { tab = it }
        Spacer(Modifier.height(16.dp))
        if (tab == 2) {
            DeletionRequestsList(vm, deletionRequests)
        } else if (threadIds.isEmpty()) {
            EmptyState(t["support_no_messages"])
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(threadIds, key = { it }) { tid ->
                    val user = users.firstOrNull { it.id == tid }
                    val threadMsgs = messages.filter { it.threadId == tid }.sortedBy { it.timestamp }
                    val last = threadMsgs.lastOrNull()
                    val unreadCount = threadMsgs.count { !it.fromAdmin && !it.readByAdmin }
                    NurCard(onClick = { openThread = tid }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                                Text((user?.name ?: "?").take(1).uppercase(), color = Brand.Navy, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(user?.name ?: t["support_title"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                                Text(user?.phone ?: "", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                                Text(last?.text ?: "", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted, maxLines = 1)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatRelativeTime(last?.timestamp ?: 0L), style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (unreadCount > 0) {
                                        Box(
                                            Modifier.size(20.dp).clip(CircleShape).background(Brand.Danger),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(unreadCount.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(t["support_unread"], style = MaterialTheme.typography.labelSmall, color = Brand.Danger)
                                    } else {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(Brand.Success))
                                        Spacer(Modifier.width(6.dp))
                                        Text(t["support_read"], style = MaterialTheme.typography.labelSmall, color = Brand.Success)
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

/**
 * Admin tab «Удаление»: accounts whose owners asked to delete them. Approving
 * permanently deletes the account and all its personal data on the server;
 * the user's devices log out automatically on their next sync (tombstone).
 */
@Composable
private fun DeletionRequestsList(vm: AppViewModel, requests: List<User>) {
    val t = LocalTranslator.current
    val context = LocalContext.current
    var pendingId by remember { mutableStateOf<String?>(null) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    if (requests.isEmpty()) {
        EmptyState(t["admin_delete_empty"])
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(requests, key = { it.id }) { user ->
                NurCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(Brand.Danger.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Text(user.name.take(1).uppercase(), color = Brand.Danger, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(user.name, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                                Text(user.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                            }
                            Text(formatRelativeTime(user.deletionRequestedAt ?: 0L), style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                        }
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            if (deletingId == user.id) t["admin_deleting"] else t["admin_delete_approve"],
                            enabled = deletingId == null,
                            loading = deletingId == user.id,
                        ) { pendingId = user.id }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (pendingId != null) {
        val user = requests.firstOrNull { it.id == pendingId }
        AlertDialog(
            onDismissRequest = { if (deletingId == null) pendingId = null },
            title = { Text(t["admin_delete_approve_title"], fontWeight = FontWeight.Bold) },
            text = {
                Text((user?.name ?: "") + " · " + (user?.phone ?: "") + "\n\n" + t["admin_delete_approve_text"])
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = user ?: return@TextButton
                        deletingId = target.id
                        vm.adminApproveAccountDeletion(target) { ok ->
                            deletingId = null
                            pendingId = null
                            Toast.makeText(
                                context,
                                if (ok) t["account_deleted"] else t["admin_delete_failed"],
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
                    enabled = deletingId == null && user != null,
                ) {
                    Text(t["admin_delete_approve"], color = Brand.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingId = null }, enabled = deletingId == null) { Text(t["cancel"]) }
            },
        )
    }
}

@Composable
fun AdminSocialLinks(vm: AppViewModel) {
    val t = LocalTranslator.current
    val links by vm.socialLinks.collectAsStateSafe()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["social_links"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))

        // ===== Senders section =====
        SocialSection(
            title = t["social_senders"],
            instagram = links.senderInstagram,
            telegram = links.senderTelegram,
            whatsapp = links.senderWhatsapp,
            prefix = "sender",
            onUpdate = vm::updateSocialLink,
        )
        Spacer(Modifier.height(24.dp))

        // ===== Couriers section =====
        SocialSection(
            title = t["social_couriers"],
            instagram = links.courierInstagram,
            telegram = links.courierTelegram,
            whatsapp = links.courierWhatsapp,
            prefix = "courier",
            onUpdate = vm::updateSocialLink,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SocialSection(
    title: String,
    instagram: String,
    telegram: String,
    whatsapp: String,
    prefix: String,
    onUpdate: (field: String, value: String) -> Unit,
) {
    val t = LocalTranslator.current
    NurCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(3.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(Brand.Amber))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        SocialLinkRow(label = t["social_instagram"], icon = "IG", color = Brand.Danger, value = instagram, field = "${prefix}Instagram", onUpdate = onUpdate)
        Spacer(Modifier.height(12.dp))
        SocialLinkRow(label = t["social_telegram"], icon = "TG", color = Brand.Info, value = telegram, field = "${prefix}Telegram", onUpdate = onUpdate)
        Spacer(Modifier.height(12.dp))
        SocialLinkRow(label = t["social_whatsapp"], icon = "WA", color = Brand.Success, value = whatsapp, field = "${prefix}Whatsapp", onUpdate = onUpdate)
    }
}

@Composable
private fun SocialLinkRow(
    label: String,
    icon: String,
    color: Color,
    value: String,
    field: String,
    onUpdate: (field: String, value: String) -> Unit,
) {
    val t = LocalTranslator.current
    var editing by remember { mutableStateOf(false) }
    var draft by remember(value) { mutableStateOf(value) }

    Column {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.CloudDeep).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Text(icon, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                Text(
                    if (value.isBlank()) t["social_no_link"] else value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (value.isBlank()) Brand.InkMuted else Brand.Ink,
                    fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.Medium,
                    maxLines = 1,
                )
            }
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).background(Brand.Navy.copy(alpha = 0.08f)).clickable { editing = !editing; draft = value }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t["edit"], style = MaterialTheme.typography.labelSmall, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }
        }
        if (editing) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                NurTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = t["social_link_hint"],
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (value.isNotBlank()) {
                        Row(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(Brand.Danger.copy(alpha = 0.1f)).clickable {
                                onUpdate(field, "")
                                draft = ""
                                editing = false
                            }.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(t["social_clear_link"], style = MaterialTheme.typography.labelSmall, color = Brand.Danger, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(Brand.Success).clickable {
                            onUpdate(field, draft)
                            editing = false
                        }.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(t["save"], style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUserSearch(vm: AppViewModel, onOpenProfile: (String) -> Unit = {}) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    var searchQuery by remember { mutableStateOf("") }

    val q = searchQuery.trim().lowercase()
    val filtered = if (q.isBlank()) users.filter { it.role == Role.SENDER || it.role == Role.COURIER } else {
        users.filter { it.role == Role.SENDER || it.role == Role.COURIER }.filter { u ->
            u.name.lowercase().contains(q) ||
                u.phone.lowercase().contains(q) ||
                u.id.lowercase().contains(q) ||
                (u.workPhone?.lowercase()?.contains(q) == true)
        }
    }
    val couriersFound = filtered.filter { it.role == Role.COURIER }
    val sendersFound = filtered.filter { it.role == Role.SENDER }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["user_search"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(t["user_search_hint"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = Brand.InkMuted, modifier = Modifier.size(20.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Brand.Surface,
                unfocusedContainerColor = Brand.CloudDeep,
                focusedIndicatorColor = Brand.Amber,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Brand.Amber,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        Spacer(Modifier.height(16.dp))

        if (q.isNotBlank() && couriersFound.isEmpty() && sendersFound.isEmpty()) {
            EmptyState(t["user_search_no_results"])
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (couriersFound.isNotEmpty()) {
                    item { SearchSectionHeader(t["role_courier"], couriersFound.size, Brand.AmberDeep) }
                    items(couriersFound, key = { it.id }) { user ->
                        UserSearchCard(user, vm, onOpenProfile)
                    }
                }
                if (sendersFound.isNotEmpty()) {
                    item { Spacer(Modifier.height(8.dp)) }
                    item { SearchSectionHeader(t["role_sender"], sendersFound.size, Brand.Info) }
                    items(sendersFound, key = { it.id }) { user ->
                        UserSearchCard(user, vm, onOpenProfile)
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String, count: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Spacer(Modifier.width(8.dp))
        Text("$title ($count)", style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun UserSearchCard(user: User, vm: AppViewModel, onOpenProfile: (String) -> Unit) {
    val t = LocalTranslator.current
    val isCourier = user.role == Role.COURIER
    val accentColor = if (isCourier) Brand.AmberDeep else Brand.Info
    val roleLabel = if (isCourier) t["role_courier"] else t["role_sender"]

    NurCard(onClick = { onOpenProfile(user.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(
                    if (isCourier) Icons.Filled.DeliveryDining else Icons.Filled.Person,
                    null, tint = accentColor, modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text(user.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                Text("ID: ${user.id}", style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(roleLabel, style = MaterialTheme.typography.labelMedium, color = accentColor, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                if (isCourier) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (user.online) Brand.Success else Brand.InkMuted))
                        Spacer(Modifier.width(4.dp))
                        Text(if (user.online) t["you_online"] else t["you_offline"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUserProfile(vm: AppViewModel, userId: String, onBack: () -> Unit, onOpenOrderDetail: (String) -> Unit = {}) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val orders by vm.orders.collectAsStateSafe()
    val user = users.firstOrNull { it.id == userId }

    var searchOrderQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(0) }
    var statusFilter by remember { mutableStateOf(0) }

    if (user == null) {
        EmptyState(t["no_data"])
        return
    }

    val isCourier = user.role == Role.COURIER
    val accentColor = if (isCourier) Brand.AmberDeep else Brand.Info
    val roleLabel = if (isCourier) t["role_courier"] else t["role_sender"]

    val userOrders = if (isCourier) {
        orders.filter { it.courierId == userId }
    } else {
        orders.filter { it.senderId == userId }
    }

    val now = System.currentTimeMillis()
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
    val todayStart = cal.apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val yesterdayStart = todayStart - 86_400_000L
    val weekStart = todayStart - 6L * 86_400_000L
    val monthStart = todayStart - 29L * 86_400_000L

    val totalOrders = userOrders.size
    val deliveredCount = userOrders.count { it.status == OrderStatus.COMPLETED }
    val cancelledCount = userOrders.count { it.status == OrderStatus.CANCELLED }
    val activeCount = userOrders.count { it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED) }
    val todayCount = userOrders.count { it.createdAt >= todayStart }
    val weekCount = userOrders.count { it.createdAt >= weekStart }
    val monthCount = userOrders.count { it.createdAt >= monthStart }

    val dateFiltered = userOrders.filter { o ->
        when (dateFilter) {
            1 -> o.createdAt >= todayStart
            2 -> o.createdAt in yesterdayStart until todayStart
            3 -> o.createdAt >= weekStart
            4 -> o.createdAt >= monthStart
            else -> true
        }
    }
    val statusFiltered = dateFiltered.filter { o ->
        when (statusFilter) {
            1 -> !o.deleted && o.status == OrderStatus.SEARCHING
            2 -> !o.deleted && o.status in listOf(OrderStatus.FOUND, OrderStatus.GOING, OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED)
            3 -> !o.deleted && o.status == OrderStatus.COMPLETED
            4 -> !o.deleted && o.status == OrderStatus.CANCELLED
            else -> true
        }
    }
    val searchFiltered = if (searchOrderQuery.isBlank()) statusFiltered else {
        val sq = searchOrderQuery.trim().lowercase()
        statusFiltered.filter { it.number.lowercase().contains(sq) }
    }

    val dateLabels = listOf(t["date_filter_all"], t["date_filter_today"], t["date_filter_yesterday"], t["date_filter_week"], t["date_filter_month"])
    val statusLabels = listOf(t["filter_all"], t["filter_new"], t["filter_active_orders"], t["filter_delivered"], t["filter_cancelled"])

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            // Profile header
            NurCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Text(user.name.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(roleLabel, style = MaterialTheme.typography.labelMedium, color = accentColor, fontWeight = FontWeight.Bold)
                        Text(user.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                        Text("ID: ${user.id}", style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCourier) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (user.online) Brand.Success else Brand.InkMuted))
                        Spacer(Modifier.width(6.dp))
                        Text(if (user.online) t["you_online"] else t["you_offline"], style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                        Spacer(Modifier.width(16.dp))
                    }
                    if (isCourier) {
                        Icon(Icons.Filled.Star, null, tint = Brand.Amber, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(String.format("%.1f", user.rating), style = MaterialTheme.typography.labelMedium, color = Brand.Amber, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(16.dp))
                    }
                    Text(t["courier_active_orders"], style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                    Spacer(Modifier.width(4.dp))
                    Text(activeCount.toString(), style = MaterialTheme.typography.bodySmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(8.dp).clip(CircleShape).background(
                            if (user.offerAcceptedVersion == OfferAgreement.VERSION) Brand.Success else Brand.Warning,
                        ),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (user.offerAcceptedAt != null) {
                            "${t["offer_accepted_at"]}: ${formatDate(user.offerAcceptedAt)} · ${t["offer_version"]} ${user.offerAcceptedVersion}"
                        } else {
                            t["offer_not_accepted"]
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Brand.InkMuted,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            // Stats
            SectionTitle(if (isCourier) t["courier_orders_title"] else t["sender_orders_title"])
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                StatMini(t["user_orders_total"], totalOrders, Brand.Navy)
                StatMini(t["filter_delivered"], deliveredCount, Brand.Success)
                StatMini(t["filter_cancelled"], cancelledCount, Brand.Danger)
                StatMini(t["filter_active_orders"], activeCount, Brand.AmberDeep)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Surface).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                StatMini(t["order_stats_today"], todayCount, Brand.Info)
                StatMini(t["user_orders_week"], weekCount, Brand.Warning)
                StatMini(t["user_orders_month"], monthCount, Brand.Navy)
            }
            Spacer(Modifier.height(16.dp))

            // Order search
            OutlinedTextField(
                value = searchOrderQuery,
                onValueChange = { searchOrderQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(t["search_order_hint"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = Brand.InkMuted, modifier = Modifier.size(20.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Brand.Surface,
                    unfocusedContainerColor = Brand.CloudDeep,
                    focusedIndicatorColor = Brand.Amber,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Brand.Amber,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
            Spacer(Modifier.height(10.dp))

            // Status filter chips
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                statusLabels.forEachIndexed { idx, label ->
                    FilterChip(label, statusFilter == idx, false) { statusFilter = idx }
                }
            }
            Spacer(Modifier.height(8.dp))

            // Date filter chips
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dateLabels.forEachIndexed { idx, label ->
                    FilterChip(label, dateFilter == idx, false) { dateFilter = idx }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (searchFiltered.isEmpty()) {
                EmptyState(t["no_data"])
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    searchFiltered.forEach { order ->
                        UserProfileOrderCard(order, isCourier, users, onOpenOrderDetail)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun UserProfileOrderCard(order: Order, isCourier: Boolean, users: List<User>, onOpenDetail: (String) -> Unit) {
    val t = LocalTranslator.current
    NurCard(onClick = { onOpenDetail(order.id) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(order.number, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
            StatusChip(t[order.status.labelKey()], order.status.color())
        }
        Spacer(Modifier.height(8.dp))
        InfoRow(t["order_created_at"], formatDate(order.createdAt))
        if (!isCourier) {
            // Sender view: show courier info
            order.courierName?.let { courierName ->
                val courierUser = users.firstOrNull { it.id == order.courierId }
                InfoRow(t["courier_type"], courierName)
                courierUser?.let { InfoRow(t["phone"], it.phone) }
            } ?: run {
                InfoRow(t["courier_type"], t["courier_not_assigned"])
            }
        } else {
            // Courier view: show sender info
            InfoRow(t["name"], order.senderName)
            InfoRow(t["phone"], order.senderPhone)
        }
        InfoRow(t["from_address"], order.fromAddress)
        InfoRow(t["to_address"], order.toAddress)
        InfoRow(t["price"], "${formatMoney(order.tariff.price.toDouble())} ${t["somoni"]}")
        InfoRow(t["payment_method"], t[order.paymentMethod.key])
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, null, tint = Brand.Navy, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(t["tap_to_view"], style = MaterialTheme.typography.bodySmall, color = Brand.Navy, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ---------- Admin Statistics Screen ----------

private data class UserStatRow(
    val user: User,
    val today: Int,
    val week: Int,
    val month: Int,
    val total: Int,
    val delivered: Int = 0,
)

@Composable
fun AdminStatistics(vm: AppViewModel) {
    val t = LocalTranslator.current
    val users by vm.users.collectAsStateSafe()
    val orders by vm.orders.collectAsStateSafe()
    var period by remember { mutableStateOf(0) } // 0=today, 1=yesterday, 2=7days, 3=30days, 4=all

    val now = System.currentTimeMillis()
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
    val todayStart = cal.apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val yesterdayStart = todayStart - 86_400_000L
    val yesterdayEnd = todayStart
    val weekStart = todayStart - 6L * 86_400_000L
    val monthStart = todayStart - 29L * 86_400_000L

    val periodLabels = listOf(
        t["date_filter_today"],
        t["date_filter_yesterday"],
        t["stats_7days"],
        t["stats_30days"],
        t["date_filter_all"],
    )

    // Calculate courier stats (completed orders by courierId)
    val courierStats = users.filter { it.role == Role.COURIER }.map { courier ->
        val completed = orders.filter { it.courierId == courier.id && it.status == OrderStatus.COMPLETED }
        UserStatRow(
            user = courier,
            today = completed.count { (it.completedAt ?: it.updatedAt) >= todayStart },
            week = completed.count { (it.completedAt ?: it.updatedAt) >= weekStart },
            month = completed.count { (it.completedAt ?: it.updatedAt) >= monthStart },
            total = completed.size,
            delivered = completed.size,
        )
    }.sortedWith(
        compareByDescending<UserStatRow> {
            when (period) {
                0 -> it.today
                1 -> orders.filter { o -> o.courierId == it.user.id && o.status == OrderStatus.COMPLETED && (o.completedAt ?: o.updatedAt) in yesterdayStart until yesterdayEnd }.size
                2 -> it.week
                3 -> it.month
                else -> it.total
            }
        }.thenByDescending { it.total },
    )

    // Calculate sender stats (created orders by senderId)
    val senderStats = users.filter { it.role == Role.SENDER }.map { sender ->
        val created = orders.filter { it.senderId == sender.id }
        UserStatRow(
            user = sender,
            today = created.count { it.createdAt >= todayStart },
            week = created.count { it.createdAt >= weekStart },
            month = created.count { it.createdAt >= monthStart },
            total = created.size,
            delivered = created.count { it.status == OrderStatus.COMPLETED },
        )
    }.sortedWith(
        compareByDescending<UserStatRow> {
            when (period) {
                0 -> it.today
                1 -> orders.filter { o -> o.senderId == it.user.id && o.createdAt in yesterdayStart until yesterdayEnd }.size
                2 -> it.week
                3 -> it.month
                else -> it.total
            }
        }.thenByDescending { it.total },
    )

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["statistics"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // Period filter chips
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            periodLabels.forEachIndexed { idx, label ->
                FilterChip(label, period == idx, false) { period = idx }
            }
        }
        Spacer(Modifier.height(20.dp))

        // ===== Couriers section =====
        SectionTitle(t["stat_couriers_block"])
        Spacer(Modifier.height(12.dp))
        if (courierStats.isEmpty()) {
            EmptyState(t["no_data"])
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                courierStats.forEachIndexed { idx, stat ->
                    UserStatCard(
                        stat = stat,
                        rank = idx,
                        period = period,
                        yesterdayStart = yesterdayStart,
                        yesterdayEnd = yesterdayEnd,
                        orders = orders,
                        isCourier = true,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        // ===== Senders section =====
        SectionTitle(t["stat_senders_block"])
        Spacer(Modifier.height(12.dp))
        if (senderStats.isEmpty()) {
            EmptyState(t["no_data"])
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                senderStats.forEachIndexed { idx, stat ->
                    UserStatCard(
                        stat = stat,
                        rank = idx,
                        period = period,
                        yesterdayStart = yesterdayStart,
                        yesterdayEnd = yesterdayEnd,
                        orders = orders,
                        isCourier = false,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun UserStatCard(
    stat: UserStatRow,
    rank: Int,
    period: Int,
    yesterdayStart: Long,
    yesterdayEnd: Long,
    orders: List<Order>,
    isCourier: Boolean,
) {
    val t = LocalTranslator.current
    val user = stat.user
    val accentColor = if (isCourier) Brand.AmberDeep else Brand.Info
    val medal = when (rank) {
        0 -> "\uD83E\uDD47" // 🥇
        1 -> "\uD83E\uDD48" // 🥈
        2 -> "\uD83E\uDD49" // 🥉
        else -> null
    }
    val periodCount = when (period) {
        0 -> stat.today
        1 -> if (isCourier) {
            orders.filter { it.courierId == user.id && it.status == OrderStatus.COMPLETED && (it.completedAt ?: it.updatedAt) in yesterdayStart until yesterdayEnd }.size
        } else {
            orders.filter { it.senderId == user.id && it.createdAt in yesterdayStart until yesterdayEnd }.size
        }
        2 -> stat.week
        3 -> stat.month
        else -> stat.total
    }
    val periodLabel = when (period) {
        0 -> t["date_filter_today"]
        1 -> t["date_filter_yesterday"]
        2 -> t["stats_7days"]
        3 -> t["stats_30days"]
        else -> t["date_filter_all"]
    }

    NurCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Avatar with medal
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    if (user.photoUrl != null) {
                        AsyncImage(
                            model = user.photoUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    } else {
                        Text(user.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                }
                if (medal != null) {
                    Text(
                        medal,
                        modifier = Modifier.align(Alignment.TopStart).offset(x = (-8).dp, y = (-8).dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text(user.phone, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                if (isCourier) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (user.online) Brand.Success else Brand.InkMuted))
                        Spacer(Modifier.width(4.dp))
                        Text(if (user.online) t["you_online"] else t["you_offline"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(periodCount.toString(), style = MaterialTheme.typography.headlineSmall, color = accentColor, fontWeight = FontWeight.ExtraBold)
                Text(periodLabel, style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
            }
        }
        Spacer(Modifier.height(10.dp))
        // Detailed stats row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatMini(t["date_filter_today"], stat.today, Brand.Info)
            StatMini(t["stats_7days"], stat.week, Brand.Warning)
            StatMini(t["stats_30days"], stat.month, Brand.Navy)
            StatMini(t["date_filter_all"], stat.total, Brand.AmberDeep)
        }
        if (!isCourier) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Brand.Success.copy(alpha = 0.08f)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, tint = Brand.Success, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("${t["stats_completed"]}: ${stat.delivered}", style = MaterialTheme.typography.bodySmall, color = Brand.Success, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
