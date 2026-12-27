package com.rork.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Phone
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.State
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.ui.containsPhoneNumber
import com.rork.app.model.DUSHANBE_LAT
import com.rork.app.model.DUSHANBE_LNG
import com.rork.app.model.DUSHANBE_PLACES
import com.rork.app.model.Language
import com.rork.app.model.Order
import com.rork.app.model.OrderStatus
import com.rork.app.model.Role
import com.rork.app.model.Tariff
import com.rork.app.model.User
import com.rork.app.model.haversineKm
import com.rork.app.model.estimateEtaMinutes
import com.rork.app.ui.MapComingSoonBox
import com.rork.app.ui.color
import com.rork.app.ui.ensurePhonePrefix
import com.rork.app.ui.components.AmberGradient
import com.rork.app.ui.components.BlueGradientV
import com.rork.app.ui.components.NavyGradient
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.components.NurTextField
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.RussianTextField
import com.rork.app.ui.components.SectionTitle
import com.rork.app.ui.components.StatusChip
import com.rork.app.ui.formatDate
import com.rork.app.ui.labelKey
import com.rork.app.R
import com.rork.app.ui.theme.Brand

@Composable
fun SenderHome(vm: AppViewModel, user: User, onCreate: () -> Unit, onOpenLink: (String) -> Unit, onOpenOrder: (Order) -> Unit = {}, onOpenChat: (Order) -> Unit = {}, onCreateMultiOrder: () -> Unit = {}) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val lang by vm.language.collectAsStateSafe()
    val activeOrder = orders.firstOrNull {
        it.senderId == user.id &&
            it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED) &&
            !it.deleted
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${t["welcome_back"]},", style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft.copy(alpha = 0.8f))
                Text(user.name, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
            LanguageSelector(currentLanguage = lang, onSelect = { vm.setLanguage(it) })
        }
        Spacer(Modifier.height(20.dp))

        // Active order tracking card (shown when courier has taken or is about to take the order)
        if (activeOrder != null) {
            ActiveOrderCard(activeOrder, vm, onClick = { onOpenOrder(activeOrder) }, onChat = { onOpenChat(activeOrder) })
            Spacer(Modifier.height(20.dp))
        }

        // Hero create-order card with scooter courier illustration
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 185.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(BlueGradientV)
                .clickable(onClick = onCreate)
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(0.52f),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (lang == Language.RU) {
                        Column {
                            Text(
                                t["hero_deliver"],
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 28.sp,
                            )
                            Text(
                                t["hero_anything"],
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 28.sp,
                            )
                            Text(
                                t["hero_anywhere"],
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 28.sp,
                            )
                        }
                    } else {
                        Text(
                            t["quick_delivery_city"],
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 30.sp,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brand.Blue)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(t["create_order"], style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    Modifier.weight(0.48f).fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hero_scooter_courier),
                        contentDescription = null,
                        modifier = Modifier
                            .height(160.dp)
                            .width(175.dp)
                            .offset(y = 18.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Multi-order card — same blue style as the hero card above
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(BlueGradientV)
                .clickable(onClick = onCreateMultiOrder)
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Inventory2, null, tint = Brand.Amber, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(t["multi_order_hint_title"], style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(t["multi_order_hint_desc"], style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                }
                Spacer(Modifier.width(10.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
        // Social links — only show buttons for links that admin has set
        val (igUrl, tgUrl, waUrl) = vm.socialLinksFor(Role.SENDER)
        if (igUrl.isNotBlank() || tgUrl.isNotBlank() || waUrl.isNotBlank()) {
            SectionTitle(t["our_socials"])
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (igUrl.isNotBlank()) {
                    SocialCard(SocialBrand.Instagram, t["social_ig_sub"], Modifier.weight(1f)) { onOpenLink(igUrl) }
                }
                if (tgUrl.isNotBlank()) {
                    SocialCard(SocialBrand.Telegram, t["social_tg_sub"], Modifier.weight(1f)) { onOpenLink(tgUrl) }
                }
                if (waUrl.isNotBlank()) {
                    SocialCard(SocialBrand.WhatsApp, t["social_wa_sub"], Modifier.weight(1f)) { onOpenLink(waUrl) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ActiveOrderCard(order: Order, vm: AppViewModel, onClick: () -> Unit, onChat: () -> Unit) {
    val t = LocalTranslator.current
    val hasCourier = order.courierId != null
    val users by vm.users.collectAsStateSafe()
    val courier = users.firstOrNull { it.id == order.courierId }
    val typeLabel = when (courier?.transportType) {
        com.rork.app.model.TransportType.WALK -> t["courier_walk"]
        com.rork.app.model.TransportType.AUTO -> t["courier_auto"]
        null -> ""
    }
    val statusLabel = when (order.status) {
        OrderStatus.SEARCHING -> t["status_searching"]
        OrderStatus.FOUND, OrderStatus.GOING -> t["status_heading_to_pickup"]
        OrderStatus.PICKED_UP -> t["status_package_with_courier"]
        OrderStatus.IN_TRANSIT -> t["status_delivering"]
        OrderStatus.COMPLETED -> t["status_completed"]
        else -> t["status_searching"]
    }
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "p",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Brand.NavyDeep, Brand.Navy)))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(3.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(Brand.Amber))
                Spacer(Modifier.width(8.dp))
                Text(t["active_order"], style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text(order.number, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(14.dp))

        // Карта временно отключена — заглушка «скоро»
        Box(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            MapComingSoonBox(modifier = Modifier.fillMaxSize(), showHint = false)
            // overlay label (non-interactive, above webview)
            Row(
                Modifier.align(Alignment.TopStart).padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brand.NavyDeep.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.DeliveryDining, null, tint = if (hasCourier) Brand.Amber else Color.White.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (hasCourier) t["live_tracking"] else t["status_searching"],
                    style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Medium,
                )
            }
            // live pulsing dot when courier is moving
            if (hasCourier && order.status != OrderStatus.COMPLETED) {
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(12.dp)
                        .size((10f + pulse * 6f).dp)
                        .clip(CircleShape)
                        .background(Brand.Amber.copy(alpha = 0.9f - pulse * 0.6f)),
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // Courier info row + live ETA/distance panel
        if (hasCourier) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Brand.Amber, Brand.AmberDeep))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (order.courierName?.firstOrNull() ?: '?').toString().uppercase(),
                        color = Brand.NavyDeep, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t["your_courier"], style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
                    Text(
                        order.courierName ?: "",
                        style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    if (typeLabel.isNotBlank()) {
                        Text(typeLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                    }
                }
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onChat),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Chat, t["chat"], tint = Brand.Amber, modifier = Modifier.size(20.dp)) }
            }
            Spacer(Modifier.height(10.dp))
            // Current delivery status row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Brand.Amber))
                Spacer(Modifier.width(10.dp))
                Text(statusLabel, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(14.dp))
            LiveTrackingPanel(order)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Brand.Amber.copy(alpha = 0.4f + pulse * 0.4f)))
                Spacer(Modifier.width(8.dp))
                Text(t["courier_en_route"], style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
            }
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
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(14.dp),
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

internal enum class SocialBrand { Instagram, Telegram, WhatsApp }

/** Иконка в стиле Instagram: скруглённый квадрат-рамка, объектив-круг и точка вспышки сверху справа. */
@Composable
internal fun InstagramGlyph(modifier: Modifier = Modifier) {
    Box(modifier.size(22.dp)) {
        Box(
            Modifier.fillMaxSize().border(1.8.dp, Color.White, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(10.dp).border(1.8.dp, Color.White, CircleShape))
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(2.dp).size(3.dp).clip(CircleShape).background(Color.White),
        )
    }
}

/** Карточка соцсети: фирменная иконка сверху, название приложения и подпись снизу — три карточки в одном ряду. */
@Composable
private fun SocialCard(brand: SocialBrand, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalTranslator.current
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brand.Surface)
            .border(1.dp, Brand.Line, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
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

/** Finds the first popular place whose name matches [query] exactly (case-insensitive). */
internal fun resolvePlaceCoordinates(query: String): Pair<Double, Double>? {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return null
    return DUSHANBE_PLACES.firstOrNull { (name, _) ->
        name.equals(trimmed, ignoreCase = true)
    }?.second
}

@Composable
fun CreateOrderScreen(vm: AppViewModel, onPickPickup: () -> Unit, onPickDropoff: () -> Unit, onDone: () -> Unit) {
    val t = LocalTranslator.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val tapInteractionSource = remember { MutableInteractionSource() }
    var step by remember { mutableStateOf(1) }

    // step 1
    var from by remember { mutableStateOf("") }
    val currentUser by vm.currentUser.collectAsStateSafe()
    var senderPhone by remember { mutableStateOf(ensurePhonePrefix(currentUser?.workPhone)) }
    var fromLat by remember { mutableStateOf(DUSHANBE_LAT) }
    var fromLng by remember { mutableStateOf(DUSHANBE_LNG) }
    var fromPicked by remember { mutableStateOf(false) }
    // step 2
    var to by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("+992") }
    var toLat by remember { mutableStateOf(DUSHANBE_LAT) }
    var toLng by remember { mutableStateOf(DUSHANBE_LNG) }
    var toPicked by remember { mutableStateOf(false) }
    // step 3
    var weight by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var photoAdded by remember { mutableStateOf(false) }
    var tariff by remember { mutableStateOf(Tariff.WALK) }
    var error by remember { mutableStateOf<String?>(null) }
    var noteError by remember { mutableStateOf<String?>(null) }

    // Consume draft points picked from the in-app MapPickerScreen.
    val draftPickup by vm.draftPickup.collectAsStateSafe()
    val draftDropoff by vm.draftDropoff.collectAsStateSafe()
    LaunchedEffect(draftPickup) {
        draftPickup?.let {
            from = it.address; fromLat = it.lat; fromLng = it.lng; fromPicked = true; error = null
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    LaunchedEffect(draftDropoff) {
        draftDropoff?.let {
            to = it.address; toLat = it.lat; toLng = it.lng; toPicked = true; error = null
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
        Text(t["create_order"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            when (step) {
                1 -> t["step_1"]
                2 -> t["step_2"]
                else -> t["step_3"]
            },
            style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted,
        )
        Spacer(Modifier.height(10.dp))
        StepProgress(step)
        Spacer(Modifier.height(22.dp))

        when (step) {
            1 -> {
                SectionTitle(t["pickup_point"])
                Spacer(Modifier.height(12.dp))
                RussianTextField(from, {
                    from = it; error = null; fromPicked = false
                    resolvePlaceCoordinates(it)?.let { coords ->
                        fromLat = coords.first; fromLng = coords.second; fromPicked = true
                    }
                }, t["from_address_full"])
                Spacer(Modifier.height(12.dp))
                // In-app Yandex Maps preview of the pickup point
                MapPreviewBox(
                    label = if (fromPicked) from else t["pickup_point"],
                )
                Spacer(Modifier.height(12.dp))
                Spacer(Modifier.height(12.dp))
                NurTextField(senderPhone, { newValue -> senderPhone = if (newValue.startsWith("+992")) newValue else "+992"; error = null }, t["sender_phone"], keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(24.dp))
                PrimaryButton(t["continue"]) {
                    if (from.isBlank() || senderPhone.isBlank()) { error = t["fill_required"]; return@PrimaryButton }
                    step = 2
                }
            }
            2 -> {
                SectionTitle(t["delivery_point"])
                Spacer(Modifier.height(12.dp))
                RussianTextField(to, {
                    to = it; error = null; toPicked = false
                    resolvePlaceCoordinates(it)?.let { coords ->
                        toLat = coords.first; toLng = coords.second; toPicked = true
                    }
                }, t["to_address_full"])
                Spacer(Modifier.height(12.dp))
                // In-app Yandex Maps preview of the dropoff point
                MapPreviewBox(
                    label = if (toPicked) to else t["delivery_point"],
                )
                Spacer(Modifier.height(12.dp))
                Spacer(Modifier.height(12.dp))
                NurTextField(recipientPhone, { newValue -> recipientPhone = if (newValue.startsWith("+992")) newValue else "+992"; error = null }, t["recipient_phone"], keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done)
                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(24.dp))
                PrimaryButton(t["continue"]) {
                    if (to.isBlank() || recipientPhone.isBlank()) { error = t["fill_required"]; return@PrimaryButton }
                    step = 3
                }
            }
            else -> {
                SectionTitle(t["parcel_details"])
                Spacer(Modifier.height(12.dp))
                NurTextField(weight, { weight = it }, t["weight_optional"])
                Spacer(Modifier.height(12.dp))
                RussianTextField(note, { note = it; noteError = null }, t["comment_optional"], singleLine = false, imeAction = ImeAction.Done)
                if (noteError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(noteError!!, color = Brand.Danger, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (photoAdded) Brand.Success.copy(alpha = 0.1f) else Brand.CloudDeep)
                        .clickable { photoAdded = !photoAdded }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (photoAdded) Icons.Filled.Check else Icons.Filled.Camera, null, tint = if (photoAdded) Brand.Success else Brand.InkMuted)
                    Spacer(Modifier.width(10.dp))
                    Text(if (photoAdded) t["parcel_photo"] else t["add_photo"], color = if (photoAdded) Brand.Success else Brand.InkMuted, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(22.dp))
                SectionTitle(t["choose_tariff"])
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TariffCard(t["tariff_walk"], Tariff.WALK.price, "🚶", tariff == Tariff.WALK, Modifier.weight(1f)) { tariff = Tariff.WALK }
                    TariffCard(t["tariff_auto"], Tariff.AUTO.price, "🚗", tariff == Tariff.AUTO, Modifier.weight(1f), disabled = true) { tariff = Tariff.AUTO }
                }
                Spacer(Modifier.height(24.dp))
                PrimaryButton(t["create_order_btn"]) {
                    if (containsPhoneNumber(note)) {
                        noteError = t["no_phone_in_text"]
                        return@PrimaryButton
                    }
                    vm.createOrder(
                        from, to, "", weight, tariff, note, if (photoAdded) "photo" else null,
                        senderPhone, recipientPhone,
                        fromLat, fromLng, toLat, toLng,
                    )
                    vm.clearDraftPoints()
                    onDone()
                }
            }
        }
        if (step > 1) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(t["back"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { step-- })
            }
        }
        Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StepProgress(current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i ->
            val active = i < current
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (active) Brand.Amber else Brand.Line),
            )
        }
    }
}

/**
 * Заглушка вместо карты в мастере создания заказа: карта временно отключена,
 * отправитель видит надпись «Карта скоро будет работать» и адрес точки.
 */
@Composable
private fun MapPreviewBox(label: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(20.dp)),
    ) {
        MapComingSoonBox(modifier = Modifier.fillMaxSize(), showHint = false)
        Row(
            Modifier.align(Alignment.TopStart).padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brand.NavyDeep.copy(alpha = 0.75f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.LocationOn, null, tint = Brand.Amber, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TariffCard(title: String, price: Int, emoji: String, selected: Boolean, modifier: Modifier, disabled: Boolean = false, onClick: () -> Unit) {
    val t = LocalTranslator.current
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (disabled) Brand.InkMuted.copy(alpha = 0.12f) else if (selected) Brand.Navy else Brand.Surface)
            .border(2.dp, if (disabled) Brand.InkMuted.copy(alpha = 0.2f) else if (selected) Brand.Navy else Brand.Line, RoundedCornerShape(20.dp))
            .then(if (disabled) Modifier else Modifier.clickable(onClick = onClick))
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
                    Text(t["coming_soon"], style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = if (disabled) Brand.InkMuted.copy(alpha = 0.5f) else if (selected) Color.White else Brand.Ink, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$price", style = MaterialTheme.typography.headlineSmall, color = if (disabled) Brand.InkMuted.copy(alpha = 0.4f) else if (selected) Brand.Amber else Brand.Navy, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(4.dp))
            Text(t["somoni"], style = MaterialTheme.typography.bodySmall, color = if (disabled) Brand.InkMuted.copy(alpha = 0.4f) else if (selected) Color.White.copy(alpha = 0.7f) else Brand.InkMuted, modifier = Modifier.padding(bottom = 4.dp))
        }
    }
}

@Composable
fun SenderOrders(vm: AppViewModel, user: User, onOpen: (Order) -> Unit) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    var tab by remember { mutableStateOf(0) }
    val mine = orders.filter { it.senderId == user.id }
    val filtered = when (tab) {
        0 -> mine.filter { it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED) }
        else -> mine.filter { it.status in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["tab_orders"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        SegmentedTabs(listOf(t["orders_active"], t["orders_done"]), tab) { tab = it }
        Spacer(Modifier.height(16.dp))
        if (filtered.isEmpty()) {
            EmptyState(t["no_orders"])
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.id }) { OrderCard(it, onClick = { onOpen(it) }) }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
fun SegmentedTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brand.CloudDeep)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) Brand.Surface else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) Brand.Navy else Brand.InkMuted, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OrderCard(order: Order, onClick: () -> Unit) {
    val t = LocalTranslator.current
    NurCard(onClick = onClick) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(order.number, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
            StatusChip(t[order.status.labelKey()], order.status.color())
        }
        Spacer(Modifier.height(12.dp))
        RoutePreview(order.fromAddress, order.toAddress)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${order.tariff.price} ${t["somoni"]}", style = MaterialTheme.typography.titleMedium, color = Brand.Navy, fontWeight = FontWeight.Bold)
            Text(formatDate(order.createdAt), style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
        }
    }
}

@Composable
fun RoutePreview(from: String, to: String) {
    Row(verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 4.dp)) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Brand.Navy))
            Box(Modifier.width(2.dp).height(22.dp).background(Brand.Line))
            Box(Modifier.size(10.dp).clip(CircleShape).background(Brand.Amber))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(from, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, maxLines = 1)
            Spacer(Modifier.height(12.dp))
            Text(to, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, maxLines = 1)
        }
    }
}

@Composable
fun EmptyState(text: String) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(Brand.CloudDeep), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Place, null, tint = Brand.InkMuted, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(text, style = MaterialTheme.typography.bodyLarge, color = Brand.InkMuted)
            }
        }
    }
}

/** Safe collector alias to keep imports tidy. */
@Composable
fun <T> kotlinx.coroutines.flow.StateFlow<T>.collectAsStateSafe(): State<T> =
    this.collectAsStateWithLifecycle()

/** Form for the sender to fill mandatory contact info (work phone + WhatsApp or Telegram) before first order. */
@Composable
fun SenderContactsScreen(vm: AppViewModel, user: User, onDone: () -> Unit) {
    val t = LocalTranslator.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var workPhone by remember { mutableStateOf(ensurePhonePrefix(user.workPhone)) }
    var whatsapp by remember { mutableStateOf(ensurePhonePrefix(user.whatsapp)) }
    var telegram by remember { mutableStateOf(user.telegram ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(t["sender_contacts_title"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(t["sender_contacts_hint"], style = MaterialTheme.typography.bodyMedium, color = Brand.InkMuted)
        Spacer(Modifier.height(24.dp))

        NurTextField(workPhone, { newValue -> workPhone = if (newValue.startsWith("+992")) newValue else "+992"; error = null }, t["work_phone"], keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
        Spacer(Modifier.height(12.dp))
        NurTextField(whatsapp, { newValue -> whatsapp = if (newValue.startsWith("+992")) newValue else "+992"; error = null }, t["whatsapp"], keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
        Spacer(Modifier.height(12.dp))
        NurTextField(telegram, { telegram = it; error = null }, t["telegram"], imeAction = ImeAction.Done)
        Text("(${t["optional"]})", style = MaterialTheme.typography.labelSmall, color = Brand.InkMuted)

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error!!, color = Brand.Danger, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(24.dp))
        PrimaryButton(t["save"]) {
            val phoneOk = workPhone.trim().isNotBlank()
            val waOk = whatsapp.trim().isNotBlank()
            val tgOk = telegram.trim().isNotBlank()
            if (!phoneOk || (!waOk && !tgOk)) {
                error = t["sender_contacts_required"]
                return@PrimaryButton
            }
            vm.updateSenderContacts(workPhone, whatsapp, telegram)
            onDone()
        }
    }
}
