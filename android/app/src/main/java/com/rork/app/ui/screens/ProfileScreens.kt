package com.rork.app.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.Language
import com.rork.app.model.Order
import com.rork.app.model.OrderStatus
import com.rork.app.model.User
import com.rork.app.model.VerificationStatus
import com.rork.app.ui.color
import com.rork.app.ui.components.BlueGradientV
import com.rork.app.ui.components.NavyGradient
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.SectionTitle
import com.rork.app.ui.components.StatusChip
import com.rork.app.ui.formatMoney
import com.rork.app.ui.labelKey
import com.rork.app.ui.theme.Brand

@Composable
private fun ProfileHeader(user: User, subtitle: String, showOnlineBadge: Boolean = false) {
    val t = LocalTranslator.current
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(BlueGradientV).padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(user.name.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
            }
            if (showOnlineBadge) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Brand.Success))
                        Spacer(Modifier.width(6.dp))
                        Text(t["you_online"], style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    tint: Color = Brand.Navy,
    badgeCount: Int = 0,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = Brand.Ink, modifier = Modifier.weight(1f))
        if (badgeCount > 0) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Brand.Danger),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun SenderProfile(vm: AppViewModel, user: User, onSupport: () -> Unit, onHistory: () -> Unit, onEditContacts: () -> Unit, onStartCourier: () -> Unit, onLogout: () -> Unit) {
    val t = LocalTranslator.current
    val lang by vm.language.collectAsStateSafe()
    val notifications by vm.notifications.collectAsStateSafe()
    val unreadCount = remember(notifications) { notifications.count { it.userId == user.id && !it.read } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(8.dp))
        ProfileHeader(user, user.phone)
        Spacer(Modifier.height(16.dp))

        // Sender contact info card
        NurCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Phone, null, tint = Brand.Navy)
                Spacer(Modifier.width(10.dp))
                Text(t["sender_contacts_title"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            InfoRow(t["work_phone"], user.workPhone ?: "—")
            InfoRow(t["whatsapp"], user.whatsapp ?: "—")
            InfoRow(t["telegram"], user.telegram ?: "—")
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton(t["edit_contacts"]) { onEditContacts() }
        Spacer(Modifier.height(16.dp))
        NurCard(padding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
            MenuRow(Icons.Filled.History, t["order_history"], onHistory)
            MenuRow(Icons.AutoMirrored.Filled.Chat, t["support"], onSupport, Brand.Info, badgeCount = unreadCount)
            MenuRow(Icons.Filled.PersonAdd, t["invite_friend"], { }, Brand.AmberDeep)
        }
        Spacer(Modifier.height(16.dp))
        LanguageCard(lang) { vm.setLanguage(it) }
        Spacer(Modifier.height(16.dp))
        NurCard(padding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
            MenuRow(Icons.Filled.DeliveryDining, t["become_courier"], onStartCourier, Brand.Blue)
            MenuRow(Icons.AutoMirrored.Filled.Logout, t["logout"], onLogout, Brand.Danger)
        }
        Spacer(Modifier.height(16.dp))
        DeleteAccountSection(vm, user)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun CourierProfile(vm: AppViewModel, user: User, onSupport: () -> Unit, onArchive: () -> Unit, onStatistics: () -> Unit, onInvite: () -> Unit, onTopUp: () -> Unit, onVerify: () -> Unit, onLogout: () -> Unit) {
    val t = LocalTranslator.current
    val lang by vm.language.collectAsStateSafe()
    val orders by vm.orders.collectAsStateSafe()
    val notifications by vm.notifications.collectAsStateSafe()
    val unreadCount = remember(notifications) { notifications.count { it.userId == user.id && !it.read } }
    val completed = orders.filter { it.courierId == user.id && it.status == OrderStatus.COMPLETED }
    val incomeMonth = completed.sumOf { it.tariff.price.toDouble() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(8.dp))
        ProfileHeader(user, user.phone, showOnlineBadge = true)
        Spacer(Modifier.height(16.dp))

        // Balance + pay debt button
        val effectiveBalance = user.balance - user.debt
        PrimaryButton(
            if (effectiveBalance < 0) "${t["pay_debt"]} — ${formatMoney(effectiveBalance)} ${t["somoni"]}"
            else "${t["payment_current_balance"]}: ${formatMoney(effectiveBalance)} ${t["somoni"]}",
            leadingIcon = Icons.Filled.AccountBalanceWallet,
        ) { onTopUp() }

        // Verification status banner for unverified couriers
        if (user.verification != VerificationStatus.APPROVED) {
            Spacer(Modifier.height(16.dp))
            VerificationPromptCard(user.verification, onVerify)
        }
        Spacer(Modifier.height(16.dp))

        // verification + contacts
        NurCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Verified, null, tint = user.verification.color())
                    Spacer(Modifier.width(10.dp))
                    Text(t["verification"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
                }
                StatusChip(t[user.verification.labelKey()], user.verification.color())
            }
            Spacer(Modifier.height(12.dp))
            InfoRow(t["phone"], user.phone)
            InfoRow(t["whatsapp"], user.whatsapp ?: "—")
            InfoRow(t["telegram"], user.telegram ?: "—")
        }
        Spacer(Modifier.height(16.dp))

        NurCard(padding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
            MenuRow(Icons.Filled.Person, t["back_to_sender_account"], { vm.switchToSenderAccount() }, Brand.Info)
            MenuRow(Icons.Filled.PieChart, t["statistics"], onStatistics)
            MenuRow(Icons.Filled.Archive, t["orders_archive"], onArchive)
            MenuRow(Icons.AutoMirrored.Filled.Chat, t["support"], onSupport, Brand.Info, badgeCount = unreadCount)
            MenuRow(Icons.Filled.PersonAdd, t["invite_friend"], onInvite, Brand.AmberDeep)
        }
        Spacer(Modifier.height(16.dp))
        LanguageCard(lang) { vm.setLanguage(it) }
        Spacer(Modifier.height(16.dp))
        NurCard(padding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
            MenuRow(Icons.AutoMirrored.Filled.Logout, t["logout"], onLogout, Brand.Danger)
        }
        Spacer(Modifier.height(16.dp))
        DeleteAccountSection(vm, user)
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Red "delete account" entry at the very bottom of the profile (below logout).
 * Confirming only SENDS a deletion request to the admin — the account itself
 * is deleted after the admin approves the request. While the request is
 * pending, a status card is shown instead of the button.
 */
@Composable
private fun DeleteAccountSection(vm: AppViewModel, user: User) {
    val t = LocalTranslator.current
    var showConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (user.deletionRequestedAt != null) {
        NurCard(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Schedule, null, tint = Brand.AmberDeep)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(t["deletion_pending"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(t["deletion_pending_sub"], style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
                }
            }
        }
    } else {
        NurCard(padding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
            MenuRow(Icons.Filled.DeleteForever, t["delete_account"], { showConfirm = true }, Brand.Danger)
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(t["delete_account_title"], fontWeight = FontWeight.Bold) },
            text = { Text(t["delete_account_confirm"]) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    vm.requestAccountDeletion()
                    Toast.makeText(context, t["delete_request_sent"], Toast.LENGTH_LONG).show()
                }) {
                    Text(t["delete_account"], color = Brand.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text(t["cancel"]) }
            },
        )
    }
}

@Composable
private fun VerificationPromptCard(status: VerificationStatus, onVerify: () -> Unit) {
    val t = LocalTranslator.current
    val pending = status == VerificationStatus.PENDING
    val rejected = status == VerificationStatus.REJECTED
    val bgColor = when {
        pending -> Brand.Warning.copy(alpha = 0.12f)
        rejected -> Brand.Danger.copy(alpha = 0.1f)
        else -> Brand.Warning.copy(alpha = 0.12f)
    }
    val iconTint = when {
        pending -> Brand.Warning
        rejected -> Brand.Danger
        else -> Brand.Warning
    }
    NurCard(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, null, tint = iconTint)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t["verification"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when {
                            pending -> t["verif_pending"]
                            rejected -> t["verif_rejected"]
                            else -> t["verif_not_started"]
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = iconTint,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (!pending) {
                Spacer(Modifier.height(12.dp))
                PrimaryButton(t["start_verification"]) { onVerify() }
            }
        }
    }
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier) {
    val t = LocalTranslator.current
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Brand.Surface).padding(16.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = Brand.Navy, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted)
    }
}

@Composable
private fun LanguageCard(current: Language, onSelect: (Language) -> Unit) {
    val t = LocalTranslator.current
    NurCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Language, null, tint = Brand.Navy)
            Spacer(Modifier.width(10.dp))
            Text(t["language"], style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { lang ->
                val active = lang == current
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (active) Brand.Blue else Brand.SurfaceElevated).clickable { onSelect(lang) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(lang.label, style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else Brand.Ink, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun CourierArchive(vm: AppViewModel, user: User) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val done = orders.filter { it.courierId == user.id && it.status == OrderStatus.COMPLETED }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["orders_archive"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("${t["income"]}: ${formatMoney(done.sumOf { it.tariff.price.toDouble() })} ${t["somoni"]}", style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
        Spacer(Modifier.height(16.dp))
        if (done.isEmpty()) EmptyState(t["no_orders"])
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(done, key = { it.id }) { OrderCard(it) {} }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun InviteFriendScreen() {
    val t = LocalTranslator.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(90.dp).clip(CircleShape).background(Brand.AmberSoft), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PersonAdd, null, tint = Brand.AmberDeep, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(t["invite_friend"], style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(t["coming_soon"], style = MaterialTheme.typography.bodyLarge, color = Brand.InkMuted)
    }
}

@Composable
fun HistoryList(vm: AppViewModel, user: User, onOpen: (Order) -> Unit) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val mine = orders.filter { it.senderId == user.id }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["order_history"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        if (mine.isEmpty()) EmptyState(t["no_orders"])
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(mine, key = { it.id }) { OrderCard(it, onClick = { onOpen(it) }) }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
