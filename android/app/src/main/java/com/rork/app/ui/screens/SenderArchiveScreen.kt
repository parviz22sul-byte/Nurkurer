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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.Order
import com.rork.app.model.OrderStatus
import com.rork.app.model.TransportType
import com.rork.app.model.User
import com.rork.app.ui.color
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.SectionTitle
import com.rork.app.ui.labelKey
import com.rork.app.ui.theme.Brand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Sender's archive of completed orders. */
@Composable
fun SenderArchive(vm: AppViewModel, user: User, onOpen: (Order) -> Unit) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val done = orders.filter { it.senderId == user.id && it.status == OrderStatus.COMPLETED }
        .sortedByDescending { it.completedAt ?: it.createdAt }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["orders_archive"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        if (done.isEmpty()) EmptyState(t["no_orders"])
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(done, key = { it.id }) { order ->
                ArchiveOrderCard(order, onClick = { onOpen(order) })
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ArchiveOrderCard(order: Order, onClick: () -> Unit) {
    val t = LocalTranslator.current
    val fmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brand.Surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(order.number, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
            Text(t["delivered"], style = MaterialTheme.typography.labelMedium, color = Brand.Success, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        Text("${t["created"]}: ${fmt.format(Date(order.createdAt))}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        order.completedAt?.let {
            Spacer(Modifier.height(2.dp))
            Text("${t["completed_date"]}: ${fmt.format(Date(it))}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        }
        order.courierName?.let { name ->
            Spacer(Modifier.height(2.dp))
            Text("${t["your_courier"]}: $name", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        }
        Spacer(Modifier.height(8.dp))
        Text(order.fromAddress, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(order.toAddress, style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted, maxLines = 1)
    }
}

/** Detailed view of a completed order in the sender's archive. */
@Composable
fun SenderArchiveDetail(vm: AppViewModel, orderId: String, onOpenChat: (String) -> Unit) {
    val t = LocalTranslator.current
    val context = LocalContext.current
    val orders by vm.orders.collectAsStateSafe()
    val users by vm.users.collectAsStateSafe()
    val order = orders.firstOrNull { it.id == orderId } ?: return
    val courier = users.firstOrNull { it.id == order.courierId }
    val fmt = remember { SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault()) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(order.number, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(t["delivered"], style = MaterialTheme.typography.labelLarge, color = Brand.Success, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text("${t["created"]}: ${fmt.format(Date(order.createdAt))}", style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
        order.completedAt?.let {
            Text("${t["completed_date"]}: ${fmt.format(Date(it))}", style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
        }
        Spacer(Modifier.height(16.dp))

        // Courier card
        if (courier != null) {
            CourierInfoCard(
                courier = courier,
                onCopyPhone = { phone ->
                    copyToClipboard(context, t["phone"], phone)
                },
            )
            Spacer(Modifier.height(16.dp))
        }

        // Status timeline
        SectionTitle(t["status"])
        Spacer(Modifier.height(8.dp))
        StatusTimelineArchive(order.status)
        Spacer(Modifier.height(16.dp))

        // Parcel info
        NurCard {
            SectionTitle(t["details"])
            Spacer(Modifier.height(12.dp))
            InfoRow(t["from_address"], order.fromAddress)
            InfoRow(t["to_address"], order.toAddress)
            InfoRow(t["parcel_desc"], order.description)
            InfoRow(t["weight"], order.weight)
            InfoRow(t["type"], if (order.tariff == com.rork.app.model.Tariff.WALK) t["tariff_walk"] else t["tariff_auto"])
            InfoRow(t["price"], "${order.tariff.price} ${t["somoni"]}")
            if (order.note.isNotBlank()) InfoRow(t["comment"], order.note)
        }
        Spacer(Modifier.height(16.dp))

        // Open chat (read-only)
        PrimaryButton(t["chat"], leadingIcon = Icons.Filled.Chat) { onOpenChat(order.id) }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CourierInfoCard(courier: User, onCopyPhone: (String) -> Unit) {
    val t = LocalTranslator.current
    val typeLabel = when (courier.transportType) {
        TransportType.WALK -> t["courier_walk"]
        TransportType.AUTO -> t["courier_auto"]
        null -> ""
    }
    NurCard {
        SectionTitle(t["your_courier"])
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Brand.Amber, Brand.AmberDeep))),
                contentAlignment = Alignment.Center,
            ) {
                Text(courier.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = Brand.Ink, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(courier.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
                if (typeLabel.isNotBlank()) {
                    Text(typeLabel, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t["phone"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(courier.phone, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = t["phone_copied"],
                    tint = Brand.Navy,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCopyPhone(courier.phone) }
                        .padding(4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusTimelineArchive(current: OrderStatus) {
    val t = LocalTranslator.current
    val steps = listOf(
        OrderStatus.SEARCHING, OrderStatus.FOUND, OrderStatus.GOING,
        OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED, OrderStatus.COMPLETED,
    )
    val curIndex = steps.indexOf(current).coerceAtLeast(0)
    NurCard {
        steps.forEachIndexed { i, s ->
            val done = i <= curIndex
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(22.dp).clip(RoundedCornerShape(11.dp))
                            .background(if (done) Brand.Success else Brand.CloudDeep),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                    if (i < steps.size - 1) Box(Modifier.width(2.dp).height(18.dp).background(if (i < curIndex) Brand.Success else Brand.Line))
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    t[s.labelKey()],
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (done) Brand.Ink else Brand.InkMuted,
                    fontWeight = if (i == curIndex) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(bottom = if (i < steps.size - 1) 18.dp else 0.dp),
                )
            }
        }
    }
}

private fun copyToClipboard(context: android.content.Context, label: String, text: String) {
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}
