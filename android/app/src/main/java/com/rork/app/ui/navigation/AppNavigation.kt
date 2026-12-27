package com.rork.app.ui.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rork.app.data.AppStore
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.i18n.Translator
import com.rork.app.model.Order
import com.rork.app.model.Role
import com.rork.app.ui.screens.AdminDashboard
import com.rork.app.ui.screens.AdminOrderDetail
import com.rork.app.ui.screens.AdminOrders
import com.rork.app.ui.screens.AdminPaymentDetail
import com.rork.app.ui.screens.AdminPaymentSettings
import com.rork.app.ui.screens.AdminPayments
import com.rork.app.ui.screens.AdminSocialLinks
import com.rork.app.ui.screens.AdminStatistics
import com.rork.app.ui.screens.AdminSupport
import com.rork.app.ui.screens.AdminUserProfile
import com.rork.app.ui.screens.AdminUserSearch
import com.rork.app.ui.screens.AdminVerificationDetail
import com.rork.app.ui.screens.AdminVerifications
import com.rork.app.ui.screens.AdminNotificationsScreen
import com.rork.app.ui.screens.AdminCourierManagementDetail
import com.rork.app.ui.screens.AdminSenderManagementDetail
import com.rork.app.ui.screens.AuthFlow
import com.rork.app.ui.screens.CourierArchive
import com.rork.app.ui.screens.CourierHome
import com.rork.app.ui.screens.CourierMultiOrderDetailScreen
import com.rork.app.ui.screens.CourierOrders
import com.rork.app.ui.screens.CourierProfile
import com.rork.app.ui.screens.CourierStatisticsScreen
import com.rork.app.ui.screens.CreateOrderScreen
import com.rork.app.ui.screens.CreateMultiOrderScreen
import com.rork.app.ui.screens.HistoryList
import com.rork.app.ui.screens.InviteFriendScreen
import com.rork.app.ui.screens.MapPickerScreen
import com.rork.app.ui.screens.PermissionsScreen
import com.rork.app.ui.screens.OrderChatScreen
import com.rork.app.ui.screens.OrderDetailScreen
import com.rork.app.ui.screens.SenderArchive
import com.rork.app.ui.screens.SenderArchiveDetail
import com.rork.app.ui.screens.SenderContactsScreen
import com.rork.app.ui.screens.SenderHome
import com.rork.app.ui.screens.SenderOrders
import com.rork.app.ui.screens.SenderProfile
import com.rork.app.ui.screens.StartCourierScreen
import com.rork.app.ui.screens.SupportScreen
import com.rork.app.ui.screens.TopUpScreen
import com.rork.app.ui.screens.VerificationScreen
import com.rork.app.ui.screens.collectAsStateSafe
import com.rork.app.ui.theme.Brand
import androidx.compose.runtime.CompositionLocalProvider

/** Sub-routes pushed on top of a tab. */
private sealed class Sub {
    data object None : Sub()
    data object CreateOrder : Sub()
    data object CreateMultiOrder : Sub()
    data class Detail(val orderId: String, val courierView: Boolean) : Sub()
    data class MultiDetail(val multiOrderId: String) : Sub()
    data object Verification : Sub()
    data object TopUp : Sub()
    data object Archive : Sub()
    data object CourierStatistics : Sub()
    data object SenderArchive : Sub()
    data class ArchiveDetail(val orderId: String) : Sub()
    data object Invite : Sub()
    data object History : Sub()
    data class Support(val threadId: String, val isAdmin: Boolean = false) : Sub()
    data class OrderChat(val orderId: String) : Sub()
    data object SocialLinks : Sub()
    data object Verifications : Sub()
    data class VerificationDetail(val courierId: String) : Sub()
    data object SenderContacts : Sub()
    data object StartCourier : Sub()
    data object PaymentSettings : Sub()
    data class PaymentDetail(val topUpId: String) : Sub()
    data class AdminOrderDetail(val orderId: String) : Sub()
    data object AdminStatistics : Sub()
    data object AdminUserSearch : Sub()
    data class AdminUserProfile(val userId: String) : Sub()
    data class AdminCourierManagementDetail(val courierId: String) : Sub()
    data class AdminSenderManagementDetail(val senderId: String) : Sub()
    data object AdminNotifications : Sub()
    data class MapPicker(val title: String, val isPickup: Boolean, val initialQuery: String = "") : Sub()
}

@Composable
fun AppNavigation() {
    val vm: AppViewModel = viewModel()
    val user by vm.currentUser.collectAsStateSafe()
    val language by vm.language.collectAsStateSafe()

    CompositionLocalProvider(LocalTranslator provides Translator(language)) {
        AnimatedContent(
            targetState = user != null,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
            label = "root",
        ) { loggedIn ->
            if (!loggedIn || user == null) {
                AuthFlow(vm)
            } else {
                val u = user
                // Флаг шлюза живёт в хранилище, а не в состоянии — держим реактивную
                // копию, чтобы кнопка «Продолжить» гарантированно закрывала экран.
                var gateDone by remember(u?.id) { mutableStateOf(u != null && AppStore.isPermissionsGateShown(u.id)) }
                if (u != null && u.role != Role.ADMIN && !gateDone) {
                    // Ask senders and couriers once for notifications.
                    PermissionsScreen {
                        AppStore.markPermissionsGateShown(u.id)
                        gateDone = true
                    }
                } else {
                    MainShell(vm)
                }
            }
        }
    }
}

@Composable
private fun MainShell(vm: AppViewModel) {
    val user by vm.currentUser.collectAsStateSafe()
    val u = user ?: return
    val context = LocalContext.current
    val t = LocalTranslator.current
    var tab by remember { mutableStateOf(0) }
    var sub by remember { mutableStateOf<Sub>(Sub.None) }

    // reset navigation when role changes
    val role = u.role

    fun openLink(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
    fun call(phone: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
    }
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    val tabs: List<TabItem> = when (role) {
        Role.SENDER -> listOf(
            TabItem(t["tab_home"], Icons.Filled.Home),
            TabItem(t["tab_orders"], Icons.AutoMirrored.Filled.ListAlt),
            TabItem(t["tab_profile"], Icons.Filled.Person),
        )
        Role.COURIER -> listOf(
            TabItem(t["tab_home"], Icons.Filled.Home),
            TabItem(t["tab_orders"], Icons.AutoMirrored.Filled.ListAlt),
            TabItem(t["tab_profile"], Icons.Filled.Person),
        )
        Role.ADMIN -> {
            val unreadSupport = vm.unreadSupportTotal()
            val pendingVerifications = vm.users.value.count { it.role == Role.COURIER && it.verification == com.rork.app.model.VerificationStatus.PENDING }
            val pendingPayments = vm.topUps.value.count { it.status == com.rork.app.model.PaymentStatus.PENDING }
            listOf(
                TabItem(t["admin_dashboard"], Icons.Filled.Dashboard),
                TabItem(t["admin_payments"], Icons.Filled.Payments, badge = pendingPayments),
                TabItem(t["admin_orders"], Icons.AutoMirrored.Filled.ListAlt),
                TabItem(t["admin_verifications"], Icons.Filled.Verified, badge = pendingVerifications),
                TabItem(t["admin_support"], Icons.Filled.SupportAgent, badge = unreadSupport),
            )
        }
    }

    val subTitle: String? = when (sub) {
        Sub.CreateOrder -> t["create_order"]
        Sub.CreateMultiOrder -> t["multi_order_title"]
        is Sub.Detail -> t["details"]
        is Sub.MultiDetail -> t["multi_order_title"]
        Sub.Verification -> t["verification"]
        Sub.TopUp -> t["top_up"]
        Sub.Archive -> t["orders_archive"]
        Sub.CourierStatistics -> t["statistics"]
        Sub.SenderArchive -> t["orders_archive"]
        is Sub.ArchiveDetail -> t["details"]
        is Sub.OrderChat -> t["chat"]
        Sub.SocialLinks -> t["social_links"]
        Sub.Verifications -> t["admin_verifications"]
        is Sub.VerificationDetail -> t["verification_detail"]
        Sub.SenderContacts -> t["sender_contacts_title"]
        Sub.StartCourier -> t["start_courier_title"]
        Sub.PaymentSettings -> t["payment_edit_settings"]
        is Sub.PaymentDetail -> t["admin_payments"]
        is Sub.AdminOrderDetail -> t["details"]
        Sub.AdminStatistics -> t["statistics"]
        Sub.AdminUserSearch -> t["user_search"]
        is Sub.AdminUserProfile -> t["user_profile"]
        is Sub.AdminCourierManagementDetail -> t["block_title"]
        is Sub.AdminSenderManagementDetail -> t["sender_mgmt_title"]
        Sub.AdminNotifications -> t["admin_notif_title"]
        Sub.Invite -> t["invite_friend"]
        Sub.History -> t["order_history"]
        is Sub.Support -> t["support_title"]
        is Sub.MapPicker -> (sub as Sub.MapPicker).title
        Sub.None -> null
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brand.NavyDeep)
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            if (sub != Sub.None && sub !is Sub.MapPicker) {
                TopBar(subTitle ?: "") { sub = Sub.None }
            }
            val cloudOnline by vm.cloudOnline.collectAsStateSafe()
            if (!cloudOnline) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brand.Danger.copy(alpha = 0.15f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.CloudOff, null, tint = Brand.Danger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        t["cloud_offline"],
                        style = MaterialTheme.typography.bodySmall,
                        color = Brand.Danger,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = Pair(tab, sub),
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "content",
                ) { (curTab, curSub) ->
                    when (curSub) {
                        Sub.CreateOrder -> CreateOrderScreen(vm,
                            onPickPickup = { sub = Sub.MapPicker(t["pickup_point"], isPickup = true, initialQuery = "") },
                            onPickDropoff = { sub = Sub.MapPicker(t["delivery_point"], isPickup = false, initialQuery = "") },
                            onDone = { sub = Sub.None; tab = 1 },
                        )
                        Sub.CreateMultiOrder -> CreateMultiOrderScreen(vm,
                            onPickPickup = { sub = Sub.MapPicker(t["multi_order_pickup"], isPickup = true, initialQuery = "") },
                            onDone = { sub = Sub.None; tab = 1 },
                        )
                        is Sub.MapPicker -> MapPickerScreen(
                            title = curSub.title,
                            initialQuery = curSub.initialQuery,
                            onConfirm = { address, lat, lng ->
                                vm.setDraftPoint(curSub.isPickup, address, lat, lng)
                                sub = if (curSub.title == t["multi_order_pickup"]) Sub.CreateMultiOrder else Sub.CreateOrder
                            },
                            onBack = { sub = if (curSub.title == t["multi_order_pickup"]) Sub.CreateMultiOrder else Sub.CreateOrder },
                        )
                        is Sub.Detail -> OrderDetailScreen(
                            vm = vm,
                            orderId = curSub.orderId,
                            isCourierView = curSub.courierView,
                            onCall = ::call,
                            onOpenChat = { threadId -> sub = Sub.OrderChat(threadId) },
                            onToast = ::toast,
                            onVerify = { sub = Sub.Verification },
                            onTakeOrder = if (curSub.courierView) {
                                {
                                    val order = vm.orders.value.firstOrNull { it.id == curSub.orderId }
                                    val user = vm.currentUser.value
                                    when {
                                        order == null -> {}
                                        user?.verification != com.rork.app.model.VerificationStatus.APPROVED -> toast(t["verify_first"])
                                        (user.balance - user.debt) <= -AppViewModel.MAX_DEBT -> toast(t["pay_debt_first"])
                                        else -> { vm.takeOrder(order.id) }
                                    }
                                }
                            } else null,
                            onOpenOrder = { siblingId -> sub = Sub.Detail(siblingId, curSub.courierView) },
                        )
                        is Sub.MultiDetail -> CourierMultiOrderDetailScreen(
                            vm = vm,
                            multiOrderId = curSub.multiOrderId,
                            onBack = { sub = Sub.None },
                            onToast = ::toast,
                            onTaken = { sub = Sub.None },
                        )
                        Sub.Verification -> VerificationScreen(vm, u) { sub = Sub.None }
                        Sub.TopUp -> TopUpScreen(vm, u) { sub = Sub.None }
                        Sub.Archive -> CourierArchive(vm, u)
                        Sub.CourierStatistics -> CourierStatisticsScreen(vm, u)
                        Sub.SenderArchive -> SenderArchive(vm, u) { sub = Sub.ArchiveDetail(it.id) }
                        is Sub.ArchiveDetail -> SenderArchiveDetail(vm, curSub.orderId) { id -> sub = Sub.OrderChat(id) }
                        is Sub.OrderChat -> {
                            val order = vm.orders.value.firstOrNull { it.id == curSub.orderId }
                            val title = if (order?.courierId == vm.currentUser.value?.id) t["chat_with_sender"] else t["chat_with_courier"]
                            OrderChatScreen(vm, curSub.orderId, title)
                        }
                        Sub.SocialLinks -> AdminSocialLinks(vm)
                        Sub.Verifications -> AdminVerifications(vm, onOpenDetail = { courierId -> sub = Sub.VerificationDetail(courierId) }, onOpenCourierManagement = { courierId -> sub = Sub.AdminCourierManagementDetail(courierId) }, onOpenSenderManagement = { senderId -> sub = Sub.AdminSenderManagementDetail(senderId) })
                        is Sub.VerificationDetail -> AdminVerificationDetail(vm, (curSub as Sub.VerificationDetail).courierId) { sub = Sub.Verifications }
                        Sub.SenderContacts -> SenderContactsScreen(vm, u) { sub = Sub.None }
                        Sub.StartCourier -> StartCourierScreen(vm, u) { sub = Sub.None }
                        Sub.PaymentSettings -> AdminPaymentSettings(vm) { sub = Sub.None }
                        is Sub.PaymentDetail -> AdminPaymentDetail(vm, (curSub as Sub.PaymentDetail).topUpId) { sub = Sub.None }
                        is Sub.AdminOrderDetail -> AdminOrderDetail(vm, (curSub as Sub.AdminOrderDetail).orderId, onBack = { sub = Sub.None }, onOpenOrderDetail = { sub = Sub.AdminOrderDetail(it) })
                        Sub.AdminStatistics -> AdminStatistics(vm)
                        Sub.AdminUserSearch -> AdminUserSearch(vm) { sub = Sub.AdminUserProfile(it) }
                        is Sub.AdminUserProfile -> AdminUserProfile(vm, (curSub as Sub.AdminUserProfile).userId, onBack = { sub = Sub.None }, onOpenOrderDetail = { sub = Sub.AdminOrderDetail(it) })
                        is Sub.AdminCourierManagementDetail -> AdminCourierManagementDetail(
                            vm,
                            (curSub as Sub.AdminCourierManagementDetail).courierId,
                            onBack = { sub = Sub.Verifications },
                            onOpenChat = { threadId -> sub = Sub.Support(threadId, isAdmin = true) },
                        )
                        is Sub.AdminSenderManagementDetail -> AdminSenderManagementDetail(
                            vm,
                            (curSub as Sub.AdminSenderManagementDetail).senderId,
                            onBack = { sub = Sub.Verifications },
                            onOpenChat = { threadId -> sub = Sub.Support(threadId, isAdmin = true) },
                        )
                        Sub.AdminNotifications -> AdminNotificationsScreen(
                            vm = vm,
                            onOpenPayment = { sub = Sub.PaymentDetail(it) },
                            onOpenVerification = { sub = Sub.VerificationDetail(it) },
                            onOpenOrder = { sub = Sub.AdminOrderDetail(it) },
                            onOpenSupport = { tab = 4; sub = Sub.None },
                        )
                        Sub.Invite -> InviteFriendScreen()
                        Sub.History -> HistoryList(vm, u) { sub = Sub.Detail(it.id, false) }
                        is Sub.Support -> {
                            val user = vm.users.value.firstOrNull { it.id == curSub.threadId }
                            SupportScreen(vm, curSub.threadId, fromAdmin = curSub.isAdmin, title = user?.name ?: t["support_title"])
                        }
                        Sub.None -> TabContent(vm, u, curTab, openLink = ::openLink, call = ::call, toast = ::toast,
                            openDetail = { order, courierView -> sub = Sub.Detail(order.id, courierView) },
                            onOpenMultiDetail = { sub = Sub.MultiDetail(it) },
                            onOpenChat = { sub = Sub.OrderChat(it) },
                            onCreate = {
                                if (u.role == Role.SENDER && !vm.senderContactsFilled(u)) {
                                    sub = Sub.SenderContacts
                                } else if (u.role == Role.SENDER && vm.isUserBlocked(u.id)) {
                                    toast(t["account_blocked_toast"])
                                } else {
                                    sub = Sub.CreateOrder
                                }
                            },
                            onCreateMultiOrder = {
                                if (u.role == Role.SENDER && !vm.senderContactsFilled(u)) {
                                    sub = Sub.SenderContacts
                                } else if (u.role == Role.SENDER && vm.isUserBlocked(u.id)) {
                                    toast(t["account_blocked_toast"])
                                } else {
                                    sub = Sub.CreateMultiOrder
                                }
                            },
                            onVerify = { sub = Sub.Verification },
                            onTopUp = { sub = Sub.TopUp },
                            onArchive = { sub = Sub.Archive },
                            onStatistics = { sub = Sub.CourierStatistics },
                            onSenderArchive = { sub = Sub.SenderArchive },
                            onEditContacts = { sub = Sub.SenderContacts },
                            onStartCourier = { sub = Sub.StartCourier },
                            onInvite = { sub = Sub.Invite },
                            onHistory = { sub = Sub.History },
                            onSupport = { sub = Sub.Support(u.id) },
                            onSocialLinks = { sub = Sub.SocialLinks },
                            onOpenVerification = { sub = Sub.VerificationDetail(it) },
                            onEditPaymentSettings = { sub = Sub.PaymentSettings },
                            onOpenPaymentDetail = { sub = Sub.PaymentDetail(it) },
                            onOpenOrderDetail = { sub = Sub.AdminOrderDetail(it) },
                            onAdminStatistics = { sub = Sub.AdminStatistics },
                            onUserSearch = { sub = Sub.AdminUserSearch },
                            onOpenCourierManagement = { sub = Sub.AdminCourierManagementDetail(it) },
                            onOpenSenderManagement = { sub = Sub.AdminSenderManagementDetail(it) },
                            onNotifications = { sub = Sub.AdminNotifications },
                            onLogout = { vm.logout() },
                        )
                    }
                }
            }
            if (sub == Sub.None) {
                BottomBar(tabs, tab) { tab = it }
            }
        }
    }
}

@Composable
private fun TabContent(
    vm: AppViewModel,
    u: com.rork.app.model.User,
    tab: Int,
    openLink: (String) -> Unit,
    call: (String) -> Unit,
    toast: (String) -> Unit,
    openDetail: (Order, Boolean) -> Unit,
    onOpenMultiDetail: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onCreate: () -> Unit,
    onCreateMultiOrder: () -> Unit,
    onVerify: () -> Unit,
    onTopUp: () -> Unit,
    onArchive: () -> Unit,
    onStatistics: () -> Unit,
    onSenderArchive: () -> Unit,
    onEditContacts: () -> Unit,
    onStartCourier: () -> Unit,
    onInvite: () -> Unit,
    onHistory: () -> Unit,
    onSupport: () -> Unit,
    onSocialLinks: () -> Unit,
    onOpenVerification: (String) -> Unit,
    onEditPaymentSettings: () -> Unit,
    onOpenPaymentDetail: (String) -> Unit,
    onOpenOrderDetail: (String) -> Unit,
    onAdminStatistics: () -> Unit,
    onUserSearch: () -> Unit,
    onOpenCourierManagement: (String) -> Unit,
    onOpenSenderManagement: (String) -> Unit,
    onNotifications: () -> Unit,
    onLogout: () -> Unit,
) {
    when (u.role) {
        Role.SENDER -> when (tab) {
            0 -> SenderHome(vm, u, onCreate, openLink,
                onOpenOrder = { openDetail(it, false) },
                onOpenChat = { openDetail(it, false) },
                onCreateMultiOrder = onCreateMultiOrder,
            )
            1 -> SenderOrders(vm, u) { openDetail(it, false) }
            else -> SenderProfile(vm, u, onSupport, onSenderArchive, onEditContacts, onStartCourier, onLogout)
        }
        Role.COURIER -> when (tab) {
            0 -> CourierHome(vm, u, onVerify, onTopUp, openLink, onOpenChat, onOpenOrder = { openDetail(it, true) })
            1 -> CourierOrders(vm, u, onOpen = { openDetail(it, true) }, onOpenMulti = onOpenMultiDetail, onVerify = onVerify, onToast = toast)
            else -> CourierProfile(vm, u, onSupport, onArchive, onStatistics, onInvite, onTopUp, onVerify, onLogout)
        }
        Role.ADMIN -> when (tab) {
            0 -> AdminDashboard(vm, onLogout, onSocialLinks, onUserSearch, onNotifications = onNotifications)
            1 -> AdminPayments(vm, onEditSettings = onEditPaymentSettings, onOpenDetail = onOpenPaymentDetail)
            2 -> AdminOrders(vm, onOpenDetail = onOpenOrderDetail, onStatistics = onAdminStatistics)
            3 -> AdminVerifications(vm, onOpenDetail = { onOpenVerification(it) }, onOpenCourierManagement = onOpenCourierManagement, onOpenSenderManagement = onOpenSenderManagement)
            else -> AdminSupport(vm)
        }
    }
}

private data class TabItem(val label: String, val icon: ImageVector, val badge: Int = 0)

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brand.NavyMist).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
        Spacer(Modifier.size(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BottomBar(tabs: List<TabItem>, selected: Int, onSelect: (Int) -> Unit) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = navBarPadding.calculateBottomPadding())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brand.Navy)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, item ->
                val active = i == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelect(i) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(width = 48.dp, height = 32.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) Brand.Blue.copy(alpha = 0.2f) else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(item.icon, item.label, tint = if (active) Brand.Blue else Brand.InkSoft.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
                        if (item.badge > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Brand.Danger)
                                ,
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (item.badge > 9) "9+" else item.badge.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Brand.Blue else Brand.InkSoft.copy(alpha = 0.7f),
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
