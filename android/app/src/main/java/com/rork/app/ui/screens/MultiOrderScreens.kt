package com.rork.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.Tariff
import com.rork.app.model.MultiOrder
import com.rork.app.model.MultiOrderStatus
import com.rork.app.model.Order
import com.rork.app.model.OrderStatus
import com.rork.app.model.VerificationStatus
import com.rork.app.ui.screens.collectAsStateSafe
import com.rork.app.ui.components.AmberGradient
import com.rork.app.ui.components.NavyGradient
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.components.NurTextField
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.SectionTitle
import com.rork.app.ui.components.StatusChip
import com.rork.app.ui.formatDate
import com.rork.app.ui.labelKey
import com.rork.app.ui.color
import com.rork.app.ui.ensurePhonePrefix
import com.rork.app.ui.containsPhoneNumber
import com.rork.app.ui.theme.Brand

private data class DeliveryDraft(
    val recipientPhone: String = "+992",
    val toAddress: String = "",
    val description: String = "",
    val comment: String = "",
)

@Composable
fun CreateMultiOrderScreen(
    vm: AppViewModel,
    onPickPickup: () -> Unit,
    onDone: () -> Unit,
) {
    val t = LocalTranslator.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val tapInteractionSource = remember { MutableInteractionSource() }
    val currentUser by vm.currentUser.collectAsStateSafe()
    val draftPickup by vm.draftPickup.collectAsStateSafe()

    var fromAddress by remember { mutableStateOf("") }
    var fromLat by remember { mutableStateOf(com.rork.app.model.DUSHANBE_LAT) }
    var fromLng by remember { mutableStateOf(com.rork.app.model.DUSHANBE_LNG) }
    var fromPicked by remember { mutableStateOf(false) }
    var senderPhone by remember { mutableStateOf(ensurePhonePrefix(currentUser?.workPhone)) }
    var deliveries by remember { mutableStateOf(listOf(DeliveryDraft(), DeliveryDraft())) }
    var error by remember { mutableStateOf<String?>(null) }

    // Consume draft pickup from MapPicker
    androidx.compose.runtime.LaunchedEffect(draftPickup) {
        draftPickup?.let {
            fromAddress = it.address
            fromLat = it.lat
            fromLng = it.lng
            fromPicked = true
            error = null
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = tapInteractionSource,
                indication = null,
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(t["multi_order_title"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            // Info banner
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Info, null, tint = Brand.Blue, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(t["multi_order_info"], style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            }
            Spacer(Modifier.height(20.dp))

            // Shared pickup location
            SectionTitle(t["multi_order_pickup"])
            Spacer(Modifier.height(12.dp))

            NurTextField(fromAddress, {
                fromAddress = it; error = null; fromPicked = false
            }, t["from_address_full"], imeAction = ImeAction.Next)

            Spacer(Modifier.height(12.dp))
            NurTextField(senderPhone, { newValue -> senderPhone = if (newValue.startsWith("+992")) newValue else "+992"; error = null }, t["sender_phone"], keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)

            Spacer(Modifier.height(24.dp))

            // Deliveries section
            SectionTitle(t["multi_order_deliveries"])
            Spacer(Modifier.height(12.dp))

            deliveries.forEachIndexed { index, draft ->
                DeliveryCard(
                    index = index,
                    draft = draft,
                    t = t,
                    canDelete = deliveries.size > 2,
                    onChange = { updated ->
                        deliveries = deliveries.toMutableList().also { it[index] = updated }
                    },
                    onDelete = {
                        deliveries = deliveries.toMutableList().also { it.removeAt(index) }
                    },
                )
                if (index < deliveries.size - 1) {
                    Spacer(Modifier.height(12.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            // Add delivery button
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brand.CloudDeep)
                    .border(2.dp, Brand.Amber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable {
                        deliveries = deliveries + DeliveryDraft()
                        error = null
                    }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Add, null, tint = Brand.Navy, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t["multi_order_add_delivery"], style = MaterialTheme.typography.titleSmall, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(20.dp))

            // Tariff selection — same style as the single-order creation screen.
            // Price shown is the total for all deliveries (e.g. 2 × 25 = 50 сомони).
            SectionTitle(t["choose_tariff"])
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MultiTariffCard(
                    title = t["tariff_walk"],
                    orderCount = deliveries.size,
                    perOrderPrice = Tariff.WALK.price,
                    emoji = "🚶",
                    selected = true,
                    modifier = Modifier.weight(1f),
                )
                MultiTariffCard(
                    title = t["tariff_auto"],
                    orderCount = deliveries.size,
                    perOrderPrice = Tariff.AUTO.price,
                    emoji = "🚗",
                    selected = false,
                    modifier = Modifier.weight(1f),
                    disabled = true,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "${t["multi_order_count"]}: ${deliveries.size} · ${t["multi_order_total"]}: ${deliveries.size * Tariff.WALK.price} ${t["somoni"]}",
                style = MaterialTheme.typography.bodySmall,
                color = Brand.InkMuted,
            )

            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(t["multi_order_create_btn"]) {
                if (fromAddress.isBlank() || senderPhone.isBlank()) {
                    error = t["fill_required"]
                    return@PrimaryButton
                }
                if (deliveries.size < 2) {
                    error = t["multi_order_min_two"]
                    return@PrimaryButton
                }
                val allFilled = deliveries.all { d ->
                    d.recipientPhone.isNotBlank() &&
                        d.toAddress.isNotBlank()
                }
                if (!allFilled) {
                    error = t["multi_order_fill_all"]
                    return@PrimaryButton
                }
                val hasPhoneInText = deliveries.any { d ->
                    containsPhoneNumber(d.description) || containsPhoneNumber(d.comment)
                }
                if (hasPhoneInText) {
                    error = t["no_phone_in_text"]
                    return@PrimaryButton
                }
                vm.createMultiOrder(
                    fromAddress = fromAddress,
                    fromLat = fromLat,
                    fromLng = fromLng,
                    senderPhone = senderPhone,
                    deliveries = deliveries.map {
                        AppViewModel.MultiOrderDelivery(
                            recipientName = "",
                            recipientPhone = it.recipientPhone,
                            toAddress = it.toAddress,
                            description = it.description,
                            comment = it.comment,
                        )
                    },
                )
                vm.clearDraftPoints()
                onDone()
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Tariff card for multi-order, mirroring the single-order TariffCard style.
 * Shows the TOTAL price for all deliveries (perOrderPrice × orderCount).
 */
@Composable
private fun MultiTariffCard(
    title: String,
    orderCount: Int,
    perOrderPrice: Int,
    emoji: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    disabled: Boolean = false,
) {
    val t = LocalTranslator.current
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (disabled) Brand.InkMuted.copy(alpha = 0.12f) else if (selected) Brand.Navy else Brand.Surface)
            .border(2.dp, if (disabled) Brand.InkMuted.copy(alpha = 0.2f) else if (selected) Brand.Navy else Brand.Line, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, style = MaterialTheme.typography.headlineMedium, color = if (disabled) Brand.InkMuted.copy(alpha = 0.4f) else Color.Unspecified)
            if (disabled) {
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brand.InkMuted.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(t["soon_available"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = if (disabled) Brand.InkMuted.copy(alpha = 0.5f) else if (selected) Color.White else Brand.Ink, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${orderCount * perOrderPrice}", style = MaterialTheme.typography.headlineSmall, color = if (disabled) Brand.InkMuted.copy(alpha = 0.4f) else Brand.Amber, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(4.dp))
            Text(t["somoni"], style = MaterialTheme.typography.bodySmall, color = if (disabled) Brand.InkMuted.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "$perOrderPrice ${t["somoni"]} × $orderCount",
            style = MaterialTheme.typography.labelSmall,
            color = if (disabled) Brand.InkMuted.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun DeliveryCard(
    index: Int,
    draft: DeliveryDraft,
    t: com.rork.app.i18n.Translator,
    canDelete: Boolean,
    onChange: (DeliveryDraft) -> Unit,
    onDelete: () -> Unit,
) {
        NurCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(AmberGradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(10.dp))
                Text("${t["multi_order_delivery_n"]} ${index + 1}", style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
            }
            if (canDelete) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Brand.Danger.copy(alpha = 0.1f)).clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Delete, null, tint = Brand.Danger, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        NurTextField(draft.recipientPhone, { newValue -> val v = newValue.filter { c -> c.isDigit() || c == '+' }; onChange(draft.copy(recipientPhone = if (v.startsWith("+992")) v else "+992")) }, t["multi_order_recipient_phone"], keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
        Spacer(Modifier.height(10.dp))
        NurTextField(draft.toAddress, { onChange(draft.copy(toAddress = it)) }, t["multi_order_delivery_address"], imeAction = ImeAction.Next)
        Spacer(Modifier.height(10.dp))
        NurTextField(draft.description, { onChange(draft.copy(description = it)) }, t["multi_order_description"], imeAction = ImeAction.Next)
        if (draft.description.isNotBlank() && containsPhoneNumber(draft.description)) {
            Text(t["no_phone_in_text"], color = Brand.Danger, style = MaterialTheme.typography.bodySmall)
        }
        Text("(${t["optional"]})", style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
        Spacer(Modifier.height(10.dp))
        NurTextField(draft.comment, { onChange(draft.copy(comment = it)) }, t["multi_order_comment"], imeAction = ImeAction.Done)
        if (draft.comment.isNotBlank() && containsPhoneNumber(draft.comment)) {
            Text(t["no_phone_in_text"], color = Brand.Danger, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------- Courier Multi-Order Display ----------

@Composable
fun MultiOrderCard(
    multi: MultiOrder,
    subOrders: List<Order>,
    onClick: () -> Unit,
) {
    val t = LocalTranslator.current
    val delivered = subOrders.count { it.status == OrderStatus.COMPLETED }
    val cancelled = subOrders.count { it.status == OrderStatus.CANCELLED }
    val total = subOrders.size
    val totalPrice = total * multi.pricePerOrder

    NurCard(onClick = onClick) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(NavyGradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Inventory2, null, tint = Brand.Amber, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(multi.number, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                    Text("${t["multi_order_deliveries_count"]}: $total", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                }
            }
            StatusChip(
                when (multi.status) {
                    MultiOrderStatus.SEARCHING -> t["status_searching"]
                    MultiOrderStatus.IN_PROGRESS -> t["status_in_transit"]
                    MultiOrderStatus.COMPLETED -> t["status_completed"]
                },
                when (multi.status) {
                    MultiOrderStatus.SEARCHING -> Brand.InkMuted
                    MultiOrderStatus.IN_PROGRESS -> Brand.Amber
                    MultiOrderStatus.COMPLETED -> Brand.Success
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        RoutePreview(multi.fromAddress, if (subOrders.isNotEmpty()) subOrders.first().toAddress else "")
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (multi.status == MultiOrderStatus.IN_PROGRESS || multi.status == MultiOrderStatus.COMPLETED) {
                Text("$delivered / $total ${t["multi_order_progress"]}", style = MaterialTheme.typography.bodyMedium, color = Brand.Success, fontWeight = FontWeight.SemiBold)
                if (cancelled > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text("$cancelled ${t["multi_order_cancelled"]}", style = MaterialTheme.typography.bodySmall, color = Brand.Danger)
                }
            }
            Text("$totalPrice ${t["somoni"]}", style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
        }
    }
}

// ---------- Courier: multi-order details BEFORE taking ----------

/** Курьер открывает доступный мульти-заказ, чтобы ПОСМОТРЕТЬ все адреса:
 * откуда забрать и куда доставить каждую посылку. Заказ назначается курьеру
 * только после нажатия кнопки «Взять заказ» внизу экрана. */
@Composable
fun CourierMultiOrderDetailScreen(
    vm: AppViewModel,
    multiOrderId: String,
    onBack: () -> Unit,
    onToast: (String) -> Unit,
    onTaken: () -> Unit,
) {
    val t = LocalTranslator.current
    val user by vm.currentUser.collectAsStateSafe()
    val multiOrders by vm.multiOrders.collectAsStateSafe()
    val orders by vm.orders.collectAsStateSafe()

    val multi = multiOrders.firstOrNull { it.id == multiOrderId }
    // Мульти-заказ исчез (например, его успел взять другой курьер и это пришло по синхронизации) — выходим назад.
    LaunchedEffect(multi == null) { if (multi == null) onBack() }
    if (multi == null) return

    val subOrders = orders.filter { it.multiOrderId == multiOrderId }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(multi.number, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            StatusChip(
                if (multi.status == MultiOrderStatus.SEARCHING) t["status_searching"] else t["status_in_transit"],
                if (multi.status == MultiOrderStatus.SEARCHING) Brand.Amber else Brand.Blue,
            )
        }
        Spacer(Modifier.height(16.dp))

        // Итог: сколько доставок и общая стоимость
        NurCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${t["multi_order_deliveries_count"]}: ${subOrders.size}", style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                Text("${subOrders.size * multi.pricePerOrder} ${t["somoni"]}", style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text("${multi.pricePerOrder} ${t["somoni"]} × ${subOrders.size}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        }
        Spacer(Modifier.height(16.dp))

        // Общая точка забора для всех посылок
        SectionTitle(t["pickup_point"])
        Spacer(Modifier.height(8.dp))
        NurCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, null, tint = Brand.Amber)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(multi.fromAddress, style = MaterialTheme.typography.bodyLarge, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                    Text("${t["sender_phone"]}: ${multi.senderPhone}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // Все адреса доставки
        SectionTitle(t["multi_order_deliveries"])
        Spacer(Modifier.height(8.dp))
        subOrders.forEachIndexed { index, order ->
            NurCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${t["multi_order_delivery_n"]} ${index + 1}", style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                    Text("${multi.pricePerOrder} ${t["somoni"]}", style = MaterialTheme.typography.titleSmall, color = Brand.Navy, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, null, tint = Brand.Amber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(order.toAddress, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, maxLines = 2)
                }
                if (order.recipientPhone.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Call, null, tint = Brand.Blue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${t["recipient_phone"]}: ${order.recipientPhone}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                    }
                }
                if (order.weight.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("${t["weight"]}: ${order.weight}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                }
                if (order.note.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("${t["comment"]}: ${order.note}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(16.dp))

        if (multi.status == MultiOrderStatus.SEARCHING) {
            // Назначение происходит ТОЛЬКО здесь — по явному нажатию курьера.
            PrimaryButton(t["take_order"]) {
                val u = user
                when {
                    u == null -> {}
                    u.verification != VerificationStatus.APPROVED -> onToast(t["verify_first"])
                    (u.balance - u.debt) <= -AppViewModel.MAX_DEBT -> onToast(t["pay_debt_first"])
                    else -> {
                        if (vm.takeMultiOrder(multiOrderId)) onTaken() else onToast(t["multi_order_taken"])
                    }
                }
            }
        } else {
            Text(
                t["multi_order_taken"],
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.InkSoft,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------- Multi-Order Detail (Courier view of sibling deliveries) ----------

@Composable
fun MultiOrderSiblingsCard(
    vm: AppViewModel,
    orderId: String,
    onOpenOrder: (String) -> Unit,
) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val siblings = vm.siblingOrders(orderId)
    val multi = vm.multiOrderFor(orderId)

    if (siblings.isEmpty() || multi == null) return

    val allSubs = orders.filter { it.multiOrderId == multi.id }
    val delivered = allSubs.count { it.status == OrderStatus.COMPLETED }
    val cancelled = allSubs.count { it.status == OrderStatus.CANCELLED }
    val total = allSubs.size
    val allDone = allSubs.all { it.status == OrderStatus.COMPLETED || it.status == OrderStatus.CANCELLED }

    NurCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("${t["multi_order_courier_title"]} ${multi.number}")
            Text("${t["multi_order_deliveries_count"]}: $total", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        }
        Spacer(Modifier.height(8.dp))

        // Progress summary
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brand.CloudDeep).padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$delivered / $total ${t["multi_order_progress"]}", style = MaterialTheme.typography.bodyMedium, color = if (delivered == total) Brand.Success else Brand.Ink, fontWeight = FontWeight.SemiBold)
            if (cancelled > 0) {
                Text("$cancelled ${t["multi_order_cancelled"]}", style = MaterialTheme.typography.bodySmall, color = Brand.Danger)
            }
            if (allDone) {
                StatusChip(t["status_completed"], Brand.Success)
            }
        }
        Spacer(Modifier.height(14.dp))

        // Sibling list
        allSubs.forEachIndexed { index, order ->
            SubOrderRow(
                index = index,
                order = order,
                t = t,
                onClick = { onOpenOrder(order.id) },
            )
            if (index < allSubs.size - 1) {
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SubOrderRow(
    index: Int,
    order: Order,
    t: com.rork.app.i18n.Translator,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (order.status == OrderStatus.COMPLETED) Brand.Success.copy(alpha = 0.06f)
                else if (order.status == OrderStatus.CANCELLED) Brand.Danger.copy(alpha = 0.06f)
                else Brand.CloudDeep
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(
                when (order.status) {
                    OrderStatus.COMPLETED -> Brand.Success.copy(alpha = 0.15f)
                    OrderStatus.CANCELLED -> Brand.Danger.copy(alpha = 0.15f)
                    else -> Brand.Navy.copy(alpha = 0.1f)
                }
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (order.recipientPhone.isNotBlank()) order.recipientPhone else "${t["multi_order_sub_order"]} ${index + 1}",
                style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold, maxLines = 1,
            )
            Text(order.toAddress, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted, maxLines = 1)
        }
        StatusChip(
            t[order.status.labelKey()],
            order.status.color(),
        )
    }
}
