package com.rork.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.Order
import com.rork.app.model.OrderStatus
import com.rork.app.model.MultiOrderStatus
import com.rork.app.model.CancelReason
import com.rork.app.model.VerificationStatus
import com.rork.app.model.haversineKm
import com.rork.app.model.estimateEtaMinutes
import com.rork.app.ui.MapComingSoonBox
import com.rork.app.ui.color
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.SectionTitle
import com.rork.app.ui.components.StatusChip
import com.rork.app.ui.labelKey
import com.rork.app.ui.theme.Brand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border

@Composable
fun OrderDetailScreen(
    vm: AppViewModel,
    orderId: String,
    isCourierView: Boolean,
    onCall: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onToast: (String) -> Unit = {},
    onTakeOrder: (() -> Unit)? = null,
    onVerify: () -> Unit = {},
    onOpenOrder: (String) -> Unit = {},
) {
    val t = LocalTranslator.current
    val context = LocalContext.current
    val orders by vm.orders.collectAsStateSafe()
    val order = orders.firstOrNull { it.id == orderId } ?: return
    var showCancel by remember { mutableStateOf(false) }
    var showCourierCancel by remember { mutableStateOf(false) }
    var showRouteDialog by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var showVerifyDialog by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(order.number, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            StatusChip(t[order.status.labelKey()], order.status.color())
        }
        Spacer(Modifier.height(16.dp))

        if (isCourierView) {
            val showContacts = order.courierId != null
            if (order.courierId != null) {
                // Courier active order: one navigation map to the pickup address.
                CourierOrderMap(
                    order = order,
                    onOpenNavigation = { showRouteDialog = true },
                )
                Spacer(Modifier.height(16.dp))
            }
            // Order details (contacts hidden until taken)
            CourierOrderInfoCard(order, onCall, onToast, showContacts)
            Spacer(Modifier.height(16.dp))
            // Delivery address (recipient phone hidden until taken)
            CourierDeliveryInfoCard(order, onToast, showContacts)
            Spacer(Modifier.height(16.dp))
            if (order.courierId == null) {
                val currentUser by vm.currentUser.collectAsStateSafe()
                onTakeOrder?.let { take ->
                    PrimaryButton(t["take_order"]) {
                        if (currentUser?.verification != VerificationStatus.APPROVED) {
                            showVerifyDialog = true
                        } else {
                            take()
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            } else {
                // Chat with sender + stage action buttons
                PrimaryButton(t["chat"], leadingIcon = Icons.Filled.Chat) { onOpenChat(order.id) }
                Spacer(Modifier.height(12.dp))
                when (order.status) {
                    OrderStatus.FOUND -> {
                        PrimaryButton(
                            t["stage_heading_to_pickup"],
                            leadingIcon = Icons.Filled.DeliveryDining,
                        ) { vm.advanceCourierStage(order.id) }
                        Spacer(Modifier.height(16.dp))
                    }
                    OrderStatus.GOING -> {
                        PrimaryButton(
                            t["stage_picked_up"],
                            leadingIcon = Icons.Filled.Check,
                        ) { vm.advanceCourierStage(order.id) }
                        Spacer(Modifier.height(16.dp))
                    }
                    OrderStatus.PICKED_UP -> {
                        PrimaryButton(
                            t["stage_at_location"],
                            leadingIcon = Icons.Filled.LocationOn,
                        ) { vm.advanceCourierStage(order.id) }
                        Spacer(Modifier.height(16.dp))
                    }
                    OrderStatus.IN_TRANSIT -> {
                        PrimaryButton(
                            t["complete_order"],
                            leadingIcon = Icons.Filled.Check,
                            gradient = Brush.linearGradient(listOf(Brand.Success, Brand.Success.copy(alpha = 0.85f))),
                            textColor = Color.White,
                        ) { showCompleteDialog = true }
                        Spacer(Modifier.height(16.dp))
                    }
                    else -> {}
                }
                // Courier cancel button (only for active orders before completion)
                if (order.status in listOf(OrderStatus.FOUND, OrderStatus.GOING, OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT)) {
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(
                        t["cancel_order"],
                        leadingIcon = Icons.Filled.Close,
                        gradient = Brush.linearGradient(listOf(Brand.Danger, Brand.Danger.copy(alpha = 0.85f))),
                        textColor = Color.White,
                    ) { showCourierCancel = true }
                    Spacer(Modifier.height(16.dp))
                }
            }
        } else {
            // Sender view: one tracking map with courier's live position
            TrackingMap(order)
            Spacer(Modifier.height(16.dp))

            // Courier card (name / phone / type / status / chat) — shown once courier is assigned
            if (order.courierId != null) {
                SenderCourierCard(order, vm, onCall, onOpenChat)
                Spacer(Modifier.height(16.dp))
            }

            // Parcel info
            NurCard {
                SectionTitle(t["details"])
                Spacer(Modifier.height(12.dp))
                InfoRow(t["from_address"], order.fromAddress)
                InfoRow(t["to_address"], order.toAddress)
                InfoRow(t["parcel_desc"], order.description)
                InfoRow(t["weight"], order.weight)
                InfoRow(t["type"], t[order.tariff.labelKeySafe()])
                InfoRow(t["price"], "${order.tariff.price} ${t["somoni"]}")
            }
            Spacer(Modifier.height(16.dp))
        }

        // Multi-order siblings card (shown for both courier and sender views)
        if (order.multiOrderId != null) {
            MultiOrderSiblingsCard(vm, order.id, onOpenOrder = { siblingId ->
                onOpenOrder(siblingId)
            })
            Spacer(Modifier.height(16.dp))
        }

        // Sender view: cancel only while still searching for a courier
        if (!isCourierView && order.status == OrderStatus.SEARCHING) {
            PrimaryButton(t["cancel_order"], leadingIcon = Icons.Filled.Close, gradient = Brush.linearGradient(listOf(Brand.Danger, Brand.Danger.copy(alpha = 0.85f))), textColor = Color.White) { showCancel = true }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showCancel) {
        CancelDialog(onDismiss = { showCancel = false }) { reason ->
            vm.cancelOrder(order.id, reason); showCancel = false
        }
    }

    if (showCourierCancel) {
        AlertDialog(
            onDismissRequest = { showCourierCancel = false },
            title = { Text(t["cancel_order"], fontWeight = FontWeight.Bold) },
            text = { Text(t["courier_cancel_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    vm.courierCancelOrder(order.id)
                    showCourierCancel = false
                }) { Text(t["confirm"], color = Brand.Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCourierCancel = false }) { Text(t["close"]) } },
        )
    }

    if (showRouteDialog) {
        CourierRouteDialog(
            order = order,
            onDismiss = { showRouteDialog = false },
        )
    }

    if (showCompleteDialog) {
        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = { Text(t["complete_order"], fontWeight = FontWeight.Bold) },
            text = { Text(t["complete_order_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    vm.completeOrder(order.id)
                    showCompleteDialog = false
                }) { Text(t["confirm"], color = Brand.Success) }
            },
            dismissButton = { TextButton(onClick = { showCompleteDialog = false }) { Text(t["close"]) } },
        )
    }

    if (showVerifyDialog) {
        AlertDialog(
            onDismissRequest = { showVerifyDialog = false },
            title = { Text(t["verification"], fontWeight = FontWeight.Bold) },
            text = { Text(t["verify_to_take_order"]) },
            confirmButton = {
                TextButton(onClick = {
                    showVerifyDialog = false
                    onVerify()
                }) { Text(t["verify_to_take_order_btn"], color = Brand.Navy, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showVerifyDialog = false }) { Text(t["close"]) } },
        )
    }
}

private fun com.rork.app.model.Tariff.labelKeySafe(): String =
    if (this == com.rork.app.model.Tariff.WALK) "tariff_walk" else "tariff_auto"

/** Maps an internal [OrderStatus] to the three sender-facing status labels. */
private fun OrderStatus.senderStatusLabelKey(): String = when (this) {
    OrderStatus.SEARCHING -> "status_searching"
    OrderStatus.FOUND, OrderStatus.GOING -> "status_heading_to_pickup"
    OrderStatus.PICKED_UP -> "status_package_with_courier"
    OrderStatus.IN_TRANSIT -> "status_delivering"
    OrderStatus.COMPLETED -> "status_completed"
    OrderStatus.CANCELLED -> "status_cancelled"
    else -> "status_searching"
}

/** Sender-side courier card: avatar, name, transport type, phone, status, chat button. */
@Composable
private fun SenderCourierCard(
    order: Order,
    vm: AppViewModel,
    onCall: (String) -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val t = LocalTranslator.current
    val context = LocalContext.current
    val users by vm.users.collectAsStateSafe()
    val courier = users.firstOrNull { it.id == order.courierId }
    val typeLabel = when (courier?.transportType) {
        com.rork.app.model.TransportType.WALK -> t["courier_walk"]
        com.rork.app.model.TransportType.AUTO -> t["courier_auto"]
        null -> ""
    }
    val statusLabel = t[order.status.senderStatusLabelKey()]
    val statusColor = when (order.status) {
        OrderStatus.DELIVERED, OrderStatus.COMPLETED -> Brand.Success
        OrderStatus.SEARCHING -> Brand.InkMuted
        else -> Brand.Amber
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
                Text(
                    (order.courierName ?: "?").take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge, color = Brand.Ink, fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    order.courierName ?: "",
                    style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold,
                )
                if (typeLabel.isNotBlank()) {
                    Text(typeLabel, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Phone with copy + call
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t["phone"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    courier?.phone ?: "",
                    style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = t["phone_copied"],
                    tint = Brand.Navy,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            courier?.phone?.let { p ->
                                copyToClipboard(context, t["phone"], p)
                            }
                        }
                        .padding(4.dp),
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Filled.Call,
                    contentDescription = t["call"],
                    tint = Brand.Success,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { courier?.phone?.let { onCall(it) } }
                        .padding(4.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        // Current status row
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(statusColor))
            Spacer(Modifier.width(10.dp))
            Text(statusLabel, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(t["chat"], leadingIcon = Icons.Filled.Chat) { onOpenChat(order.id) }
    }
}

/** Copies [text] to the system clipboard and labels it with [label]. */
private fun copyToClipboard(context: android.content.Context, label: String, text: String) {
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}

@Composable
private fun CourierOrderMap(order: Order, onOpenNavigation: () -> Unit) {
    val t = LocalTranslator.current
    // For PICKED_UP and later statuses, the courier has the package — navigate to dropoff
    val targetIsDropoff = order.status == OrderStatus.PICKED_UP ||
        order.status == OrderStatus.IN_TRANSIT ||
        order.status == OrderStatus.DELIVERED ||
        order.status == OrderStatus.COMPLETED
    val targetLat = if (targetIsDropoff) order.toLat else order.fromLat
    val targetLng = if (targetIsDropoff) order.toLng else order.fromLng

    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brand.NavyDeep)
                .clickable(onClick = onOpenNavigation),
        ) {
            MapComingSoonBox(modifier = Modifier.fillMaxSize(), showHint = false)
            // Navigation hint overlay
            Row(
                Modifier.align(Alignment.BottomCenter).padding(12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brand.NavyDeep.copy(alpha = 0.85f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Explore, null, tint = Brand.Amber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    t["open_navigation"],
                    style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun CourierOrderInfoCard(order: Order, onCall: (String) -> Unit, onToast: (String) -> Unit, showContacts: Boolean) {
    val t = LocalTranslator.current
    val context = LocalContext.current

    NurCard {
        SectionTitle(t["details"])
        Spacer(Modifier.height(14.dp))

        // Sender name
        InfoRow(t["name"], order.senderName)

        // Sender phone is hidden until the order is taken by this courier
        if (showContacts) {
            val phone = order.senderPhone
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t["sender_phone"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(phone, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = t["phone_copied"],
                        tint = Brand.Navy,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                copyToClipboard(context, t["phone"] ?: "phone", phone)
                                onToast(t["phone_copied"])
                            }
                            .padding(4.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.Call,
                        contentDescription = t["call"],
                        tint = Brand.Success,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCall(phone) }
                            .padding(4.dp),
                    )
                }
            }
        }

        // Sender address with copy action
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t["from_address"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    order.fromAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Ink,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                )
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = t["address_copied"],
                    tint = Brand.Navy,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            copyToClipboard(context, t["address"] ?: "address", order.fromAddress)
                            onToast(t["address_copied"])
                        }
                        .padding(4.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        SectionTitle(t["parcel_details"])
        Spacer(Modifier.height(10.dp))
        InfoRow(t["parcel_desc"], order.description)
        InfoRow(t["weight"], order.weight)
        InfoRow(t["type"], t[order.tariff.labelKeySafe()])
        InfoRow(t["price"], "${order.tariff.price} ${t["somoni"]}")
        if (order.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            SectionTitle(t["comment"])
            Spacer(Modifier.height(6.dp))
            Text(
                order.note,
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Ink,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun CourierDeliveryInfoCard(order: Order, onToast: (String) -> Unit, showContacts: Boolean) {
    val t = LocalTranslator.current
    val context = LocalContext.current

    NurCard {
        SectionTitle(t["delivery_address"])
        Spacer(Modifier.height(14.dp))

        // Recipient address with copy action
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t["to_address"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    order.toAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Brand.Ink,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                )
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = t["address_copied"],
                    tint = Brand.Navy,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            copyToClipboard(context, t["address"] ?: "address", order.toAddress)
                            onToast(t["address_copied"])
                        }
                        .padding(4.dp),
                )
            }
        }

        // Recipient phone is hidden until the order is taken by this courier
        if (showContacts) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t["recipient_phone"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        order.recipientPhone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.Ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = t["phone_copied"],
                        tint = Brand.Navy,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                copyToClipboard(context, t["phone"] ?: "phone", order.recipientPhone)
                                onToast(t["phone_copied"])
                            }
                            .padding(4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CourierRouteDialog(order: Order, onDismiss: () -> Unit) {
    val t = LocalTranslator.current
    var byBus by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brand.Surface)
                .padding(20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(t["route"], style = MaterialTheme.typography.titleLarge, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text(t["close"], style = MaterialTheme.typography.labelLarge, color = Brand.Navy, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onDismiss() })
            }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                MapComingSoonBox(modifier = Modifier.fillMaxSize(), showHint = false)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RouteModeChip(
                    icon = Icons.Filled.DirectionsBus,
                    label = t["in_app_bus_route"],
                    selected = byBus,
                    modifier = Modifier.weight(1f),
                ) { byBus = true }
                RouteModeChip(
                    icon = Icons.Filled.DeliveryDining,
                    label = t["in_app_route"],
                    selected = !byBus,
                    modifier = Modifier.weight(1f),
                ) { byBus = false }
            }
        }
    }
}

@Composable
private fun CancelDialog(onDismiss: () -> Unit, onConfirm: (CancelReason) -> Unit) {
    val t = LocalTranslator.current
    var selected by remember { mutableStateOf(CancelReason.ADDRESS) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t["cancel_reason"]) },
        text = {
            Column {
                CancelReason.entries.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (r == selected) Brand.CloudDeep else Color.Transparent)
                            .clickable { selected = r }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (r == selected) Brand.Navy else Color.Transparent)
                            .border(2.dp, if (r == selected) Brand.Navy else Brand.Line, RoundedCornerShape(9.dp)))
                        Spacer(Modifier.width(10.dp))
                        Text(t[r.key], style = MaterialTheme.typography.bodyMedium, color = Brand.Ink)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selected) }) { Text(t["confirm"], color = Brand.Danger) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t["close"]) } },
    )
}

@Composable
private fun TrackingMap(order: Order) {
    val t = LocalTranslator.current
    val hasCourier = order.courierId != null
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "p",
    )

    // Карта временно отключена — заглушка «скоро» вместо трекинга

    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            MapComingSoonBox(modifier = Modifier.fillMaxSize(), showHint = false)
            // floating status chip (non-interactive overlay)
            Row(
                Modifier.align(Alignment.TopStart).padding(12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brand.NavyDeep.copy(alpha = 0.75f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.DeliveryDining, null, tint = if (hasCourier) Brand.Amber else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (hasCourier) t["live_tracking"] else t["status_searching"],
                    style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold,
                )
            }
            // live pulsing dot — indicates real-time position updates
            if (hasCourier && order.status != OrderStatus.COMPLETED && order.status != OrderStatus.CANCELLED) {
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brand.NavyDeep.copy(alpha = 0.75f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size((8f + pulse * 4f).dp).clip(CircleShape).background(Brand.Amber))
                    Spacer(Modifier.width(6.dp))
                    Text(t["live_tracking"], style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        }
        // Live tracking panel below the map
        if (hasCourier) {
            Spacer(Modifier.height(12.dp))
            LiveTrackingPanel(order)
        }
    }
}

/**
 * Live tracking panel — shows ETA + remaining distance + current status label.
 * Distance is computed from courier's live position to the relevant target
 * (pickup while heading there, dropoff after pickup).
 */
@Composable
private fun LiveTrackingPanel(order: Order) {
    val t = LocalTranslator.current
    val headingToDropoff = order.status == OrderStatus.PICKED_UP ||
        order.status == OrderStatus.IN_TRANSIT ||
        order.status == OrderStatus.DELIVERED
    val targetLat = if (headingToDropoff) order.toLat else order.fromLat
    val targetLng = if (headingToDropoff) order.toLng else order.fromLng
    val distanceKm = haversineKm(order.courierLat, order.courierLng, targetLat, targetLng)
    val etaMin = estimateEtaMinutes(distanceKm, order.tariff)

    val statusText = when (order.status) {
        OrderStatus.FOUND, OrderStatus.GOING -> t["heading_to_pickup"]
        OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT -> t["heading_to_dropoff"]
        OrderStatus.DELIVERED, OrderStatus.COMPLETED -> t["arrived"]
        else -> t["courier_en_route"]
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Brand.NavyDeep, Brand.Navy)))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text(t["distance_left"], style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
            Spacer(Modifier.height(4.dp))
            Text(
                if (distanceKm >= 1) String.format("%.1f %s", distanceKm, t["km"]) else "${(distanceKm * 1000).toInt()} ${t["m"]}",
                style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t["eta"], style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
            Spacer(Modifier.height(4.dp))
            Text(
                "$etaMin ${t["min"]}",
                style = MaterialTheme.typography.titleLarge, color = Brand.Amber, fontWeight = FontWeight.Bold,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(t["status"], style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
            Spacer(Modifier.height(4.dp))
            Text(
                statusText,
                style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun StatusTimeline(current: OrderStatus) {
    val t = LocalTranslator.current
    val steps = listOf(
        OrderStatus.SEARCHING, OrderStatus.FOUND, OrderStatus.GOING,
        OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED, OrderStatus.COMPLETED,
    )
    val curIndex = steps.indexOf(current)
    NurCard {
        steps.forEachIndexed { i, s ->
            val done = i <= curIndex && curIndex >= 0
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

/**
 * In-app map action block — all maps stay inside the app (no external Yandex launch).
 * - Courier view: shows route from courier's current position to pickup or dropoff
 *   with a public-transport (bus) route on a real Yandex map inside the app.
 *   A toggle lets the courier switch between bus route and car route.
 * - Sender view: shows the courier's live position with a route to dropoff.
 */
@Composable
private fun YandexMapsActions(context: android.content.Context, order: Order, isCourierView: Boolean) {
    val t = LocalTranslator.current
    val taken = order.courierId != null
    if (!taken) return

    if (isCourierView) {
        val targetIsDropoff = order.status == OrderStatus.PICKED_UP ||
            order.status == OrderStatus.IN_TRANSIT ||
            order.status == OrderStatus.DELIVERED
        val targetLat = if (targetIsDropoff) order.toLat else order.fromLat
        val targetLng = if (targetIsDropoff) order.toLng else order.fromLng
        val label = if (targetIsDropoff) t["to_address"] else t["from_address"]
        InAppRouteCard(
            title = t["in_app_route"],
            subtitle = label,
            fromLat = order.courierLat, fromLng = order.courierLng,
            toLat = targetLat, toLng = targetLng,
            defaultPublicTransport = true,
        )
    } else {
        InAppRouteCard(
            title = t["your_courier"],
            subtitle = order.courierName ?: "",
            fromLat = order.courierLat, fromLng = order.courierLng,
            toLat = order.toLat, toLng = order.toLng,
            defaultPublicTransport = true,
        )
    }
}

/**
 * In-app route card with a real Yandex map showing the route between two points.
 * Includes a bus/car toggle so couriers (who mostly use buses in Dushanbe)
 * can see the public-transport route inside the app without leaving it.
 */
@Composable
private fun InAppRouteCard(
    title: String,
    subtitle: String,
    fromLat: Double, fromLng: Double,
    toLat: Double, toLng: Double,
    defaultPublicTransport: Boolean,
) {
    val t = LocalTranslator.current
    var byBus by remember { mutableStateOf(defaultPublicTransport) }
    NurCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Brand.Amber, Brand.AmberDeep))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Explore, null, tint = Brand.NavyDeep, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted, maxLines = 1)
            }
        }
        Spacer(Modifier.height(14.dp))
        // Карта временно отключена — заглушка «скоро» вместо маршрута
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp)),
        ) {
            MapComingSoonBox(modifier = Modifier.fillMaxSize(), showHint = false)
        }
        Spacer(Modifier.height(12.dp))
        // Bus / car toggle — both render inside the in-app map.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RouteModeChip(
                icon = Icons.Filled.DirectionsBus,
                label = t["in_app_bus_route"],
                selected = byBus,
                modifier = Modifier.weight(1f),
            ) { byBus = true }
            RouteModeChip(
                icon = Icons.Filled.DeliveryDining,
                label = t["in_app_route"],
                selected = !byBus,
                modifier = Modifier.weight(1f),
            ) { byBus = false }
        }
    }
}

@Composable
private fun RouteModeChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Brand.Navy else Brand.CloudDeep)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) Brand.Amber else Brand.InkMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else Brand.InkMuted, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
        Spacer(Modifier.width(16.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
fun ActionMini(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
    }
}
