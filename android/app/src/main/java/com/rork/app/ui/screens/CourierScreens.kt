package com.rork.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.MultiOrderStatus
import com.rork.app.model.Order
import com.rork.app.model.OrderStatus
import com.rork.app.model.Role
import com.rork.app.model.Transaction
import com.rork.app.model.TransactionType
import com.rork.app.model.User
import com.rork.app.model.VerificationStatus
import com.rork.app.ui.color
import com.rork.app.ui.ensurePhonePrefix
import com.rork.app.ui.components.BlueGradientV
import com.rork.app.ui.components.GlowDot
import com.rork.app.ui.components.NavyGradient
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.components.NurTextField
import com.rork.app.ui.components.RussianTextField
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.SectionTitle
import com.rork.app.ui.components.StatusChip
import com.rork.app.ui.formatMoney
import com.rork.app.ui.formatRelativeTime
import com.rork.app.ui.labelKey
import com.rork.app.ui.theme.Brand

@Composable
fun CourierHome(vm: AppViewModel, user: User, onVerify: () -> Unit, onTopUp: () -> Unit, onOpenLink: (String) -> Unit, onOpenChat: (String) -> Unit = {}, onOpenOrder: (Order) -> Unit = {}) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val lang by vm.language.collectAsStateSafe()
    var showCompleteDialog by remember { mutableStateOf(false) }
    val activeStatuses = listOf(OrderStatus.FOUND, OrderStatus.GOING, OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED)
    val activeOrder = orders.firstOrNull { it.courierId == user.id && it.status in activeStatuses }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(user.name, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                Text(user.phone, style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft.copy(alpha = 0.8f))
                Spacer(Modifier.height(6.dp))
                StatusChip(t[user.verification.labelKey()], user.verification.color())
            }
            LanguageSelector(currentLanguage = lang, onSelect = { vm.setLanguage(it) })
        }
        Spacer(Modifier.height(20.dp))

        // Blocked courier banner with countdown
        if (vm.isCourierBlocked(user.id)) {
            BlockedCourierBanner(
                blockedUntil = user.blockedUntil,
                reason = user.blockReason,
            )
            Spacer(Modifier.height(16.dp))
        }

        activeOrder?.let { order ->
            val isCompleted = order.status == OrderStatus.COMPLETED
            val statusLabel = if (isCompleted) t["status_completed"] else t["order_active"]
            val statusColor = if (isCompleted) Brand.Success else Brand.Amber
            NurCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(t["current_order"], style = MaterialTheme.typography.labelMedium, color = Brand.InkSoft)
                        Spacer(Modifier.height(4.dp))
                        Text(order.number, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.Bold)
                    }
                    StatusChip(statusLabel, statusColor)
                }
                Spacer(Modifier.height(12.dp))
                RoutePreview(order.fromAddress, order.toAddress)
                Spacer(Modifier.height(14.dp))
                PrimaryButton(t["chat"], leadingIcon = Icons.Filled.Chat) { onOpenChat(order.id) }
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    t["open_order"],
                    leadingIcon = Icons.Filled.Info,
                ) { onOpenOrder(order) }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Online status hero (automatic)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(BlueGradientV).padding(24.dp),
        ) {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlowDot(if (user.online) Brand.Success else Brand.InkSoft, size = 10)
                        Spacer(Modifier.width(8.dp))
                        Text(if (user.online) t["you_online"] else t["you_offline"], color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(20.dp))
                val effectiveBalance = user.balance - user.debt
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeroStat(
                        t["payment_current_balance"],
                        "${formatMoney(effectiveBalance)} ${t["somoni"]}",
                        if (effectiveBalance < 0) Brand.DangerSoft else Color.White,
                        Modifier.weight(1f),
                    )
                    if (effectiveBalance < 0) {
                        SmallPayButton(onTopUp)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        if (user.verification != VerificationStatus.APPROVED) {
            VerifyBanner(user.verification, onVerify)
            Spacer(Modifier.height(16.dp))
        }
        SectionTitle(t["our_socials"])
        Spacer(Modifier.height(12.dp))
        val (igUrl, tgUrl, waUrl) = vm.socialLinksFor(Role.COURIER)
        if (igUrl.isNotBlank() || tgUrl.isNotBlank() || waUrl.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (igUrl.isNotBlank()) {
                    CourierLinkCard(SocialBrand.Instagram, t["social_ig_sub"], Modifier.weight(1f)) { onOpenLink(igUrl) }
                }
                if (tgUrl.isNotBlank()) {
                    CourierLinkCard(SocialBrand.Telegram, t["social_tg_sub"], Modifier.weight(1f)) { onOpenLink(tgUrl) }
                }
                if (waUrl.isNotBlank()) {
                    CourierLinkCard(SocialBrand.WhatsApp, t["social_wa_sub"], Modifier.weight(1f)) { onOpenLink(waUrl) }
                }
            }
        } else {
            Text(t["social_no_link"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
        }
        Spacer(Modifier.height(12.dp))
    }

    if (showCompleteDialog) {
        AlertDialog(
            onDismissRequest = { showCompleteDialog = false },
            title = { Text(t["complete_order"], fontWeight = FontWeight.Bold) },
            text = { Text(t["complete_order_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    activeOrder?.let { vm.completeOrder(it.id) }
                    showCompleteDialog = false
                }) { Text(t["confirm"], color = Brand.Success) }
            },
            dismissButton = { TextButton(onClick = { showCompleteDialog = false }) { Text(t["close"]) } },
        )
    }
}

@Composable
private fun BlockedCourierBanner(blockedUntil: Long, reason: String?) {
    val t = LocalTranslator.current
    var remainingMs by remember { mutableStateOf(blockedUntil - System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            remainingMs = blockedUntil - System.currentTimeMillis()
            if (remainingMs <= 0) break
            kotlinx.coroutines.delay(1000)
        }
    }

    val hours = remainingMs / 3_600_000
    val minutes = (remainingMs % 3_600_000) / 60_000
    val seconds = (remainingMs % 60_000) / 1000
    val countdownText = if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brand.Danger.copy(alpha = 0.1f)).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(Brand.Danger.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Block, null, tint = Brand.Danger, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(t["blocked_title"], style = MaterialTheme.typography.titleMedium, color = Brand.Danger, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text(t["blocked_countdown"], style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.height(4.dp))
        Text(countdownText, style = MaterialTheme.typography.headlineMedium, color = Brand.Danger, fontWeight = FontWeight.ExtraBold)
        if (!reason.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(t["blocked_reason_label"], style = MaterialTheme.typography.labelMedium, color = Brand.InkMuted)
            Spacer(Modifier.height(4.dp))
            Text(reason, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Brand.Warning.copy(alpha = 0.12f)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Warning, null, tint = Brand.Warning, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(t["blocked_warning"], style = MaterialTheme.typography.bodySmall, color = Brand.Ink)
        }
    }
}

@Composable
private fun SmallPayButton(onClick: () -> Unit) {
    val t = LocalTranslator.current
    Box(
        Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.15f)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(t["pay"], color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HeroStat(label: String, value: String, valueColor: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.15f)).padding(16.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f))
        Spacer(Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.ExtraBold)
    }
}

/** Карточка соцсети: фирменная иконка сверху, название приложения и подпись снизу — три карточки в одном ряду. */
@Composable
private fun CourierLinkCard(brand: SocialBrand, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalTranslator.current
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Brand.Surface).border(1.dp, Brand.Line, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (brand) {
            SocialBrand.Instagram -> Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFEDA75), Color(0xFFD62976), Color(0xFF962FBF)))),
                contentAlignment = Alignment.Center,
            ) { InstagramGlyph() }
            SocialBrand.Telegram -> Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF229ED9)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Send, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
            SocialBrand.WhatsApp -> Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF25D366)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Phone, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            t["app_name"],
            style = MaterialTheme.typography.titleSmall,
            color = Brand.Ink,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF64748B),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun VerifyBanner(status: VerificationStatus, onVerify: () -> Unit) {
    val t = LocalTranslator.current
    val pending = status == VerificationStatus.PENDING
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Warning.copy(alpha = 0.12f))
            .clickable(enabled = !pending, onClick = onVerify).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Verified, null, tint = Brand.Warning)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t["verification"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
            Text(if (pending) t["verif_pending"] else t["start_verification"], style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        }
    }
}

@Composable
fun CourierOrders(vm: AppViewModel, user: User, onOpen: (Order) -> Unit, onOpenMulti: (String) -> Unit, onVerify: () -> Unit, onToast: (String) -> Unit) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val multiOrders by vm.multiOrders.collectAsStateSafe()
    var tab by remember { mutableStateOf(0) }
    var showVerifyDialog by remember { mutableStateOf(false) }
    val available = orders.filter { it.status == OrderStatus.SEARCHING && !it.deleted && it.courierId == null && it.multiOrderId == null }
    val availableMulti = multiOrders.filter { it.status == MultiOrderStatus.SEARCHING }
    val activeStatuses = listOf(OrderStatus.FOUND, OrderStatus.GOING, OrderStatus.PICKED_UP, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED)
    val mine = orders.filter { it.courierId == user.id && it.status in activeStatuses && it.multiOrderId == null }
    val completed = orders.filter { it.courierId == user.id && it.status in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED) }
    val myMulti = multiOrders.filter { it.courierId == user.id && it.status == MultiOrderStatus.IN_PROGRESS }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["tab_orders"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        SegmentedTabs(listOf(t["available_orders"], t["my_orders"], t["orders_done"]), tab) { tab = it }
        Spacer(Modifier.height(16.dp))
        val list = when (tab) {
            0 -> available
            1 -> mine
            else -> completed
        }
        if (tab == 0 && availableMulti.isNotEmpty()) {
            // Show available multi-orders at the top of the available list
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(availableMulti, key = { it.id }) { multi ->
                    val subOrders = vm.multiOrderSubOrders(multi.id)
                    // Курьер сначала смотрит детали (все адреса); заказ назначается
                    // только по кнопке «Взять заказ» на экране деталей.
                    MultiOrderCard(multi, subOrders) { onOpenMulti(multi.id) }
                }
                if (list.isEmpty() && availableMulti.isEmpty()) {
                    item { EmptyState(t["no_orders"]) }
                } else {
                    items(list, key = { it.id }) { order ->
                        AvailableOrderCard(order, onOpen = { onOpen(order) }) {
                            when {
                                user.verification != VerificationStatus.APPROVED -> showVerifyDialog = true
                                (user.balance - user.debt) <= -AppViewModel.MAX_DEBT -> onToast(t["pay_debt_first"])
                                else -> { vm.takeOrder(order.id) }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        } else if (tab == 1 && myMulti.isNotEmpty()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(myMulti, key = { it.id }) { multi ->
                    val subOrders = vm.multiOrderSubOrders(multi.id)
                    MultiOrderCard(multi, subOrders) {
                        // Open first active sub-order
                        val firstActive = subOrders.firstOrNull { it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED) }
                        if (firstActive != null) onOpen(firstActive)
                    }
                }
                if (list.isNotEmpty()) {
                    item { Spacer(Modifier.height(8.dp)) }
                    items(list, key = { it.id }) { order ->
                        OrderCard(order, onClick = { onOpen(order) })
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        } else if (list.isEmpty()) {
            EmptyState(t["no_orders"])
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(list, key = { it.id }) { order ->
                    if (tab == 0) {
                        AvailableOrderCard(order, onOpen = { onOpen(order) }) {
                            when {
                                user.verification != VerificationStatus.APPROVED -> showVerifyDialog = true
                                (user.balance - user.debt) <= -AppViewModel.MAX_DEBT -> onToast(t["pay_debt_first"])
                                else -> { vm.takeOrder(order.id) }
                            }
                        }
                    } else OrderCard(order, onClick = { onOpen(order) })
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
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

@Composable
private fun AvailableOrderCard(order: Order, onOpen: () -> Unit, onTake: () -> Unit) {
    val t = LocalTranslator.current
    NurCard(onClick = onOpen) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${order.tariff.price} ${t["somoni"]}", style = MaterialTheme.typography.titleLarge, color = Brand.Navy, fontWeight = FontWeight.ExtraBold)
            StatusChip(t[order.tariff.labelKey2()], Brand.Info)
        }
        Spacer(Modifier.height(12.dp))
        RoutePreview(order.fromAddress, order.toAddress)
        Spacer(Modifier.height(10.dp))
        Text("${t["weight"]}: ${order.weight}", style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        Spacer(Modifier.height(14.dp))
        PrimaryButton(t["take_order"]) { onTake() }
    }
}

private fun com.rork.app.model.Tariff.labelKey2(): String =
    if (this == com.rork.app.model.Tariff.WALK) "tariff_walk" else "tariff_auto"

@Composable
fun VerificationScreen(vm: AppViewModel, user: User, onDone: () -> Unit) {
    val t = LocalTranslator.current
    // Имя уже сохранено при регистрации отправителя — здесь не спрашиваем повторно.
    var phone by remember { mutableStateOf(ensurePhonePrefix(user.phone)) }
    var whatsapp by remember { mutableStateOf(ensurePhonePrefix(user.whatsapp)) }
    var telegram by remember { mutableStateOf(user.telegram ?: "") }
    var passportFrontAdded by remember { mutableStateOf(user.passportFrontUrl != null) }
    var passportBackAdded by remember { mutableStateOf(user.passportBackUrl != null) }
    var selfieAdded by remember { mutableStateOf(user.selfieWithPassportUrl != null) }
    var showValidationError by remember { mutableStateOf(false) }
    val isPending = user.verification == VerificationStatus.PENDING

    val canSubmit = remember(
        phone, whatsapp, telegram, passportFrontAdded, passportBackAdded, selfieAdded
    ) {
        phone.isNotBlank() &&
            (whatsapp.isNotBlank() || telegram.isNotBlank()) &&
            passportFrontAdded && passportBackAdded && selfieAdded
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text(t["verification"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        StatusChip(t[user.verification.labelKey()], user.verification.color())
        if (user.verification == VerificationStatus.REJECTED) {
            Spacer(Modifier.height(12.dp))
            RejectionReasonCard(user.verificationRejectionReason)
        }
        Spacer(Modifier.height(18.dp))

        RussianTextField(telegram, { telegram = it }, t["telegram"])
        Spacer(Modifier.height(16.dp))

        SectionTitle(t["verification_documents"])
        Spacer(Modifier.height(12.dp))
        PhotoUploadRow(
            label = t["passport_front"],
            icon = Icons.Filled.AccountBox,
            added = passportFrontAdded,
        ) { passportFrontAdded = !passportFrontAdded }
        Spacer(Modifier.height(10.dp))
        PhotoUploadRow(
            label = t["passport_back"],
            icon = Icons.Filled.AccountCircle,
            added = passportBackAdded,
        ) { passportBackAdded = !passportBackAdded }
        Spacer(Modifier.height(10.dp))
        PhotoUploadRow(
            label = t["selfie_with_passport"],
            icon = Icons.Filled.PhotoCamera,
            added = selfieAdded,
        ) { selfieAdded = !selfieAdded }

        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            t["submit_verification"],
            enabled = !isPending,
        ) {
            if (!canSubmit) {
                showValidationError = true
            } else {
                showValidationError = false
                vm.submitVerification(
                    fullName = user.name,
                    phone = phone,
                    whatsapp = whatsapp,
                    telegram = telegram,
                    passportFrontUrl = if (passportFrontAdded) "passport_front" else null,
                    passportBackUrl = if (passportBackAdded) "passport_back" else null,
                    selfieWithPassportUrl = if (selfieAdded) "selfie_passport" else null,
                )
                onDone()
            }
        }
        if (showValidationError) {
            Spacer(Modifier.height(12.dp))
            Text(
                t["verification_fill_all"],
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Danger,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PhotoUploadRow(label: String, icon: ImageVector, added: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (added) Brand.Success.copy(alpha = 0.1f) else Brand.CloudDeep)
            .clickable(onClick = onToggle).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (added) Icons.Filled.Check else icon, null, tint = if (added) Brand.Success else Brand.InkMuted)
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (added) Brand.Success else Brand.InkMuted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(if (added) "\u2713" else "+", style = MaterialTheme.typography.bodyMedium, color = if (added) Brand.Success else Brand.InkMuted)
    }
}

@Composable
private fun RejectionReasonCard(reason: String?) {
    val t = LocalTranslator.current
    val hasReason = !reason.isNullOrBlank()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Danger.copy(alpha = 0.1f)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Warning, null, tint = Brand.Danger)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(t["rejection_reason"], style = MaterialTheme.typography.titleSmall, color = Brand.Danger, fontWeight = FontWeight.Bold)
            Text(
                if (hasReason) reason!! else t["reason_not_specified"],
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasReason) Brand.Ink else Brand.InkMuted,
            )
        }
    }
}

@Composable
fun TopUpScreen(vm: AppViewModel, user: User, onDone: () -> Unit) {
    val t = LocalTranslator.current
    val clipboardManager = LocalClipboardManager.current
    val paymentSettings by vm.paymentSettings.collectAsStateSafe()
    val transactions by vm.transactions.collectAsStateSafe()
    var amount by remember { mutableStateOf("") }
    var proofAdded by remember { mutableStateOf(false) }
    var showSuccess by remember { mutableStateOf(false) }
    val effectiveBalance = user.balance - user.debt

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text(t["payment_title"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            "${t["payment_current_balance"]}: ${formatMoney(effectiveBalance)} ${t["somoni"]}",
            style = MaterialTheme.typography.bodyLarge,
            color = if (effectiveBalance < 0) Brand.Danger else Brand.Success,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(18.dp))

        // Payment details card
        NurCard {
            Text(t["payment_card_number"], style = MaterialTheme.typography.labelMedium, color = Brand.InkMuted)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    paymentSettings.cardNumber,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Brand.Navy,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brand.Navy.copy(alpha = 0.08f))
                        .clickable {
                            clipboardManager.setText(AnnotatedString(paymentSettings.cardNumber))
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.ContentCopy, null, tint = Brand.Navy, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t["payment_copy_card"], style = MaterialTheme.typography.labelMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(t["payment_bank_name"], style = MaterialTheme.typography.labelMedium, color = Brand.InkMuted)
            Spacer(Modifier.height(4.dp))
            Text(paymentSettings.bankName, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(16.dp))

        // Amount input
        NurTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, t["amount"], keyboardType = KeyboardType.Number)
        Spacer(Modifier.height(16.dp))

        // Proof photo upload
        Text(t["payment_proof_photo"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(if (proofAdded) Brand.Success.copy(alpha = 0.1f) else Brand.CloudDeep)
                .clickable { proofAdded = !proofAdded }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (proofAdded) Icons.Filled.Check else Icons.Filled.PhotoCamera, null, tint = if (proofAdded) Brand.Success else Brand.InkMuted)
            Spacer(Modifier.width(10.dp))
            Text(
                if (proofAdded) t["payment_proof_photo"] + " \u2713" else t["payment_proof_photo"],
                color = if (proofAdded) Brand.Success else Brand.InkMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(24.dp))

        val amountValue = amount.toDoubleOrNull()
        val canSubmit = amountValue != null && amountValue >= AppViewModel.MIN_PAYMENT && proofAdded
        PrimaryButton(
            t["payment_send_for_review"],
            enabled = canSubmit,
        ) {
            vm.requestTopUp(amountValue ?: 0.0, if (proofAdded) "proof_receipt" else null)
            showSuccess = true
            amount = ""
            proofAdded = false
        }

        if (amountValue != null && amountValue > 0 && amountValue < AppViewModel.MIN_PAYMENT) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brand.Danger.copy(alpha = 0.08f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Info, null, tint = Brand.Danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(t["payment_min_amount"], style = MaterialTheme.typography.bodySmall, color = Brand.Danger, fontWeight = FontWeight.Medium)
            }
        }

        if (showSuccess) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Success.copy(alpha = 0.1f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, tint = Brand.Success, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(t["payment_pending"], style = MaterialTheme.typography.bodyMedium, color = Brand.Success, fontWeight = FontWeight.SemiBold)
            }
        }

        // Transaction history
        Spacer(Modifier.height(24.dp))
        SectionTitle(t["payment_history"])
        Spacer(Modifier.height(12.dp))
        val myTransactions = transactions.filter { it.courierId == user.id }.sortedByDescending { it.timestamp }
        if (myTransactions.isEmpty()) {
            Text(t["no_data"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                myTransactions.take(20).forEach { tx ->
                    TransactionRow(tx, t)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TransactionRow(tx: Transaction, t: com.rork.app.i18n.Translator) {
    val isPositive = tx.type == TransactionType.TOPUP
    val label = when (tx.type) {
        TransactionType.TOPUP -> t["payment_transaction_topup"]
        TransactionType.COMMISSION -> t["payment_transaction_commission"]
        TransactionType.REJECTED -> t["payment_transaction_rejected"]
    }
    val sign = if (isPositive) "+" else "-"
    val color = when {
        isPositive -> Brand.Success
        tx.type == TransactionType.REJECTED -> Brand.Danger
        else -> Brand.InkMuted
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brand.Surface).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isPositive) Icons.Filled.AccountBalanceWallet else Icons.Filled.Info,
                null, tint = color, modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.Medium)
            if (tx.description.isNotBlank()) {
                Text(tx.description, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
            }
            Text(formatRelativeTime(tx.timestamp), style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)
        }
        Text(
            "$sign${formatMoney(tx.amount)} ${t["somoni"]}",
            style = MaterialTheme.typography.titleSmall,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}
