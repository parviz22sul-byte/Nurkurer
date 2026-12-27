package com.rork.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rork.app.model.AppNotification
import com.rork.app.model.AdminNotification
import com.rork.app.model.AdminNotificationType
import com.rork.app.model.CancelReason
import com.rork.app.model.ChatMessage
import com.rork.app.model.DUSHANBE_LAT
import com.rork.app.model.DUSHANBE_LNG
import com.rork.app.model.Language
import com.rork.app.model.MULTI_ORDER_PRICE
import com.rork.app.model.MultiOrder
import com.rork.app.model.MultiOrderStatus
import com.rork.app.model.Order
import com.rork.app.model.OrderHistoryEntry
import com.rork.app.model.OrderChatMessage
import com.rork.app.model.OrderStatus
import com.rork.app.model.OfferAgreement
import com.rork.app.model.Role
import com.rork.app.model.PaymentMethod
import com.rork.app.model.PaymentSettings
import com.rork.app.model.PaymentStatus
import com.rork.app.model.SocialLinks
import com.rork.app.model.Tariff
import com.rork.app.model.TopUp
import com.rork.app.model.Transaction
import com.rork.app.model.TransactionType
import com.rork.app.model.TransportType
import com.rork.app.model.User
import com.rork.app.model.VerificationStatus
import com.rork.app.model.haversineKm
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.util.Calendar
import java.util.UUID

/** Central in-memory store for the whole app. Simulates the backend. */
class AppViewModel : ViewModel() {

    // ---------- Persistent state (loaded from / auto-saved to AppStore) ----------

    private val initialUsersRaw: List<User> = AppStore.loadUsers()
    private val seededUsersAtStartup: Boolean = initialUsersRaw.isEmpty()
    private val _users = MutableStateFlow(migrateUsers(initialUsersRaw.ifEmpty { seedUsers() }))
    val users: StateFlow<List<User>> = _users.asStateFlow()

    private val _orders = MutableStateFlow(AppStore.loadOrders())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val initialMessagesRaw: List<ChatMessage> = AppStore.loadMessages()
    private val _messages = MutableStateFlow(initialMessagesRaw.ifEmpty { seedMessages() })
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _orderChat = MutableStateFlow(AppStore.loadOrderChat())
    val orderChat: StateFlow<List<OrderChatMessage>> = _orderChat.asStateFlow()

    private val _topUps = MutableStateFlow(AppStore.loadTopUps())
    val topUps: StateFlow<List<TopUp>> = _topUps.asStateFlow()

    private val _notifications = MutableStateFlow(AppStore.loadNotifications())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(AppStore.loadCurrentUser())
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _language = MutableStateFlow(AppStore.loadLanguage() ?: Language.TJ)
    val language: StateFlow<Language> = _language.asStateFlow()

    private val _socialLinks = MutableStateFlow(AppStore.loadSocialLinks())
    val socialLinks: StateFlow<SocialLinks> = _socialLinks.asStateFlow()

    private val _paymentSettings = MutableStateFlow(AppStore.loadPaymentSettings())
    val paymentSettings: StateFlow<PaymentSettings> = _paymentSettings.asStateFlow()

    private val _transactions = MutableStateFlow(AppStore.loadTransactions())
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    private val _orderHistory = MutableStateFlow(AppStore.loadOrderHistory())
    val orderHistory: StateFlow<List<OrderHistoryEntry>> = _orderHistory.asStateFlow()

    private val _multiOrders = MutableStateFlow(AppStore.loadMultiOrders())
    val multiOrders: StateFlow<List<MultiOrder>> = _multiOrders.asStateFlow()

    private val _adminNotifications = MutableStateFlow(AppStore.loadAdminNotifications())
    val adminNotifications: StateFlow<List<AdminNotification>> = _adminNotifications.asStateFlow()

    // (no delete-account state flow — the deletion request is a plain user flag)

    /** Живая связь с облаком: false, пока последняя попытка синхронизации не удалась. */
    private val _cloudOnline = MutableStateFlow(true)
    val cloudOnline: StateFlow<Boolean> = _cloudOnline.asStateFlow()

    val companyCard: String get() = _paymentSettings.value.cardNumber
    private val adminCode = "0000"
    private val masterAdminCode = "0009"
    private val adminPhoneDigits = "554884242"
    private val adminFirstCode = "777003955"

    fun setLanguage(lang: Language) {
        _language.value = lang
        _currentUser.value?.let { u -> updateUser(u.copy(language = lang)) }
    }

    // ---------- SOCIAL LINKS (admin-managed) ----------

    /** Updates a single social link field. Empty string removes the link (button hidden on home screens). */
    fun updateSocialLink(field: String, value: String) {
        val current = _socialLinks.value
        _socialLinks.value = when (field) {
            "senderInstagram" -> current.copy(senderInstagram = value.trim())
            "senderTelegram" -> current.copy(senderTelegram = value.trim())
            "senderWhatsapp" -> current.copy(senderWhatsapp = value.trim())
            "courierInstagram" -> current.copy(courierInstagram = value.trim())
            "courierTelegram" -> current.copy(courierTelegram = value.trim())
            "courierWhatsapp" -> current.copy(courierWhatsapp = value.trim())
            else -> current
        }
    }

    /** Returns the social links relevant to the given role (sender or courier). */
    fun socialLinksFor(role: Role): Triple<String, String, String> = when (role) {
        Role.SENDER -> Triple(
            _socialLinks.value.senderInstagram,
            _socialLinks.value.senderTelegram,
            _socialLinks.value.senderWhatsapp,
        )
        Role.COURIER -> Triple(
            _socialLinks.value.courierInstagram,
            _socialLinks.value.courierTelegram,
            _socialLinks.value.courierWhatsapp,
        )
        Role.ADMIN -> Triple("", "", "")
    }

    // ---------- AUTH ----------

    /** Returns true on success, false if account not found. Logins always land in SENDER role for non-admin users. */
    fun login(phone: String, passcode: String, role: Role): Boolean {
        val user = _users.value.firstOrNull {
            it.phone == phone.trim() && it.passcode == passcode.trim() && it.role != Role.ADMIN
        } ?: return false
        _currentUser.value = ensureSenderRole(user)
        _language.value = user.language
        setUserOnline(true)
        return true
    }

    /** One-tap entry for sender — no login form. Uses the demo seed sender. */
    fun loginAsSender() {
        val sender = _users.value.firstOrNull { it.role == Role.SENDER }
            ?: User(id = uid(), role = Role.SENDER, name = "Отправитель", phone = "900111111", passcode = "1111")
                .also { u -> _users.value = _users.value + u }
        _currentUser.value = sender
        _language.value = sender.language
        setUserOnline(true)
    }

    /** Switches the current sender account into courier mode (same user, no separate registration). */
    fun becomeCourier() {
        val u = _currentUser.value ?: return
        if (u.role == Role.COURIER) return
        updateUser(
            u.copy(
                role = Role.COURIER,
                transportType = u.transportType ?: TransportType.WALK,
                verification = VerificationStatus.APPROVED,
                online = true,
                lastActiveAt = System.currentTimeMillis(),
            )
        )
    }

    /** True if this user is the owner's dual account (sender + courier, phone 777003955). */
    fun isDualAccount(user: User): Boolean = normalizePhone(user.phone) == DUAL_ACCOUNT_PHONE_DIGITS

    /** Every non-admin login starts in sender mode; courier mode is entered only through the profile. */
    private fun ensureSenderRole(user: User): User {
        if (user.role == Role.SENDER) return user
        val switched = user.copy(role = Role.SENDER, online = false)
        updateUser(switched)
        return switched
    }

    /** Switches the owner's dual account into courier mode (entered from the sender profile). */
    fun switchToCourierAccount() {
        val u = _currentUser.value ?: return
        if (u.role == Role.COURIER) return
        updateUser(
            u.copy(
                role = Role.COURIER,
                transportType = u.transportType ?: TransportType.WALK,
                verification = VerificationStatus.APPROVED,
                online = true,
                lastActiveAt = System.currentTimeMillis(),
            )
        )
    }

    /** Switches the owner's dual account back into sender mode. */
    fun switchToSenderAccount() {
        val u = _currentUser.value ?: return
        if (u.role == Role.SENDER) return
        updateUser(u.copy(role = Role.SENDER, online = false))
    }

    /** One-tap entry for courier — no login form. Uses the demo seed courier. */
    fun loginAsCourier() {
        val courier = _users.value.firstOrNull { it.role == Role.COURIER }
            ?: User(id = uid(), role = Role.COURIER, name = "Курьер", phone = "900222222", passcode = "2222")
                .also { u -> _users.value = _users.value + u }
        _currentUser.value = courier
        _language.value = courier.language
        setUserOnline(true)
    }

    /** One-tap entry for admin — no phone or code required. */
    fun loginAsAdmin() {
        val admin = _users.value.firstOrNull { it.role == Role.ADMIN }
            ?: User(id = uid(), role = Role.ADMIN, name = "Администратор", phone = "900000000", passcode = adminCode)
                .also { a -> _users.value = _users.value + a }
        _currentUser.value = admin
        _language.value = admin.language
    }

    fun registerSender(name: String, phone: String, passcode: String, language: Language): Boolean {
        if (_users.value.any { it.phone == phone.trim() && it.role == Role.SENDER }) return false
        val user = User(
            id = uid(), role = Role.SENDER, name = name.trim(), phone = phone.trim(),
            passcode = passcode.trim(), language = language,
        )
        _users.value = _users.value + user
        _currentUser.value = user
        _language.value = language
        setUserOnline(true)
        return true
    }

    fun registerCourier(
        name: String, phone: String, passcode: String, age: Int?,
        address: String, whatsapp: String, telegram: String, language: Language,
        transportType: TransportType,
    ): Boolean {
        if (_users.value.any { it.phone == phone.trim() && it.role == Role.COURIER }) return false
        val user = User(
            id = uid(), role = Role.COURIER, name = name.trim(), phone = phone.trim(),
            passcode = passcode.trim(), language = language, age = age, address = address.trim(),
            whatsapp = whatsapp.trim(), telegram = telegram.trim(),
            verification = VerificationStatus.NOT_STARTED, online = false, balance = 0.0, debt = 0.0,
            transportType = transportType,
        )
        _users.value = _users.value + user
        _currentUser.value = user
        _language.value = language
        setUserOnline(true)
        return true
    }

    // ---------- TELEGRAM VERIFICATION AUTH ----------

    fun normalizePhone(phone: String): String =
        phone.filter { it.isDigit() }.takeLast(9)

    fun isPhoneRegistered(phone: String): Boolean {
        val normalized = normalizePhone(phone)
        return _users.value.any { normalizePhone(it.phone) == normalized && it.role != Role.ADMIN }
    }

    fun isAdminPhone(phone: String): Boolean = normalizePhone(phone) == adminPhoneDigits

    /** Migrates old persisted seed data: the admin user always has the correct phone,
     *  and the owner's dual account always starts in sender mode. */
    private fun migrateUsers(loaded: List<User>): List<User> {
        var users = loaded
        val admin = users.firstOrNull { it.role == Role.ADMIN }
        if (admin != null && normalizePhone(admin.phone) != adminPhoneDigits) {
            users = users.map { if (it.role == Role.ADMIN) it.copy(phone = "+992$adminPhoneDigits") else it }
        } else if (users.none { it.role == Role.ADMIN }) {
            // Also ensure the admin user exists even if the list was loaded from old prefs without it.
            users = users + User(id = "admin-1", role = Role.ADMIN, name = "Администратор", phone = "+992$adminPhoneDigits", passcode = "0000")
        }
        // The owner's dual account (777003955) always starts in sender mode;
        // courier mode is entered from the sender profile.
        return users.map {
            if (it.role == Role.COURIER && normalizePhone(it.phone) == DUAL_ACCOUNT_PHONE_DIGITS) it.copy(role = Role.SENDER) else it
        }
    }

    fun verifyAdminFirstCode(code: String): Boolean = code.trim() == adminFirstCode

    /** Logs into the admin account using the admin phone + master code (second step). */
    fun loginAsAdminByPhone(phone: String, code: String): Boolean {
        if (code.trim() != masterAdminCode) return false
        val normalized = normalizePhone(phone)
        var admin = _users.value.firstOrNull {
            it.role == Role.ADMIN && normalizePhone(it.phone) == normalized
        }
        // Fallback: if the admin number is not found in persisted data, find any admin
        // and patch their phone to the expected admin number so the login still works.
        if (admin == null) {
            admin = _users.value.firstOrNull { it.role == Role.ADMIN }
            if (admin != null) {
                _users.value = _users.value.map {
                    if (it.id == admin.id) it.copy(phone = "+992$adminPhoneDigits") else it
                }
                admin = _users.value.firstOrNull { it.role == Role.ADMIN }
            }
        }
        admin ?: return false
        _currentUser.value = admin
        _language.value = admin.language
        setUserOnline(true)
        return true
    }

    fun findUserByPhone(phone: String): User? {
        val normalized = normalizePhone(phone)
        return _users.value.firstOrNull { normalizePhone(it.phone) == normalized && it.role != Role.ADMIN }
    }

    // ---------- OFFER AGREEMENT (Договор-оферта) ----------

    /** Deferred acceptance timestamp for a phone that is not registered yet. */
    private var pendingOfferAcceptedAt: Long? = null

    /** True when the user with this phone has accepted the current offer version. */
    fun hasAcceptedCurrentOffer(phone: String): Boolean =
        findUserByPhone(phone)?.offerAcceptedVersion == OfferAgreement.VERSION

    /** Records acceptance of the current offer version: for an existing user
     *  it is stored on the user record (date, time and version); for a phone
     *  that is still being registered it is deferred until the account is created. */
    fun recordOfferAcceptance(phone: String) {
        val now = System.currentTimeMillis()
        val user = findUserByPhone(phone)
        if (user != null) {
            updateUser(user.copy(offerAcceptedAt = now, offerAcceptedVersion = OfferAgreement.VERSION))
        } else {
            pendingOfferAcceptedAt = now
        }
    }

    fun loginByPhone(phone: String): Boolean {
        val user = ensureSenderRole(findUserByPhone(phone) ?: return false)
        _currentUser.value = user
        _language.value = user.language
        setUserOnline(true)
        return true
    }

    /**
     * Admin master-code override. Allows an admin to log into any existing
     * sender or courier account by providing the universal code.
     * The Telegram bot never knows or sends this code. The user always lands as sender.
     */
    fun loginWithMasterAdminCode(phone: String, code: String): Boolean {
        if (code.trim() != masterAdminCode) return false
        val user = ensureSenderRole(findUserByPhone(phone) ?: return false)
        _currentUser.value = user
        _language.value = user.language
        setUserOnline(true)
        return true
    }

    fun registerSenderWithPhone(name: String, phone: String): Boolean {
        if (isPhoneRegistered(phone)) return false
        val user = User(
            id = uid(),
            role = Role.SENDER,
            name = name.trim().ifBlank { "Отправитель" },
            phone = phone.trim(),
            passcode = "",
            language = _language.value,
            offerAcceptedAt = pendingOfferAcceptedAt,
            offerAcceptedVersion = pendingOfferAcceptedAt?.let { OfferAgreement.VERSION },
        )
        pendingOfferAcceptedAt = null
        _users.value = _users.value + user
        _currentUser.value = user
        setUserOnline(true)
        return true
    }

    fun verifyAdminPasscode(passcode: String): Boolean {
        if (passcode.trim() != adminCode) return false
        loginAsAdmin()
        return true
    }

    fun logout() {
        setUserOnline(false)
        _currentUser.value = null
    }

    // ---------- DELETE ACCOUNT ----------

    /**
     * The current user asks to delete their account. Only marks the request
     * (synced to all devices) and notifies the admin — the account itself is
     * deleted only after the admin approves the request.
     */
    fun requestAccountDeletion() {
        val user = _currentUser.value ?: return
        if (user.role == Role.ADMIN) return
        val updated = user.copy(deletionRequestedAt = System.currentTimeMillis())
        updateUser(updated)
        notifyAdmin(
            AdminNotificationType.DELETE_REQUEST,
            "admin_delete_request_title",
            body = "${updated.name} · ${updated.phone}",
            targetId = updated.id,
        )
    }

    /**
     * Admin approves a deletion request: the account and all related personal
     * data are deleted on the server (Supabase) and on this device. The user's
     * own devices learn about the deletion from the anonymous tombstone the
     * server leaves in place of the user record, then log out automatically.
     */
    fun adminApproveAccountDeletion(user: User, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            CloudSync.deleteAccount(user.phone).fold(
                onSuccess = {
                    purgeLocalUserData(user)
                    onResult(true)
                },
                onFailure = { err ->
                    Log.w("AppSync", "admin delete account failed: ${err.message}")
                    onResult(false)
                },
            )
        }
    }

    /** Removes every locally stored record of the deleted user and drops their
     * sync snapshot keys so the purged records are never re-pushed to the cloud. */
    private fun purgeLocalUserData(user: User) {
        val normalized = normalizePhone(user.phone)
        val removedKeys = mutableListOf<String>()

        val removedUserIds = _users.value
            .filter { it.id == user.id || normalizePhone(it.phone) == normalized }
            .map { it.id }
        _users.value = _users.value.filter { it.id !in removedUserIds }
        removedUserIds.forEach { removedKeys.add("users:$it") }

        val deletedOrderIds = _orders.value
            .filter { it.senderId == user.id || normalizePhone(it.senderPhone) == normalized }
            .map { it.id }
        _orders.value = _orders.value.filter { it.id !in deletedOrderIds }
        deletedOrderIds.forEach { removedKeys.add("orders:$it") }

        val removedMultiIds = _multiOrders.value
            .filter { it.senderId == user.id || normalizePhone(it.senderPhone) == normalized }
            .map { it.id }
        _multiOrders.value = _multiOrders.value.filter { it.id !in removedMultiIds }
        removedMultiIds.forEach { removedKeys.add("multi_orders:$it") }

        val removedMessages = _messages.value.filter { it.threadId == user.id }
        _messages.value = _messages.value.filter { it.threadId != user.id }
        removedMessages.forEach { removedKeys.add("messages:${it.id}") }

        val removedOrderChat = _orderChat.value.filter {
            it.fromUserId == user.id || it.orderId in deletedOrderIds
        }
        _orderChat.value = _orderChat.value.filter { it.fromUserId != user.id && it.orderId !in deletedOrderIds }
        removedOrderChat.forEach { removedKeys.add("order_chat:${it.id}") }

        val removedHistory = _orderHistory.value.filter { it.orderId in deletedOrderIds }
        _orderHistory.value = _orderHistory.value.filter { it.orderId !in deletedOrderIds }
        removedHistory.forEach { removedKeys.add("order_history:${it.id}") }

        val removedTopUps = _topUps.value.filter { it.courierId == user.id }
        _topUps.value = _topUps.value.filter { it.courierId != user.id }
        removedTopUps.forEach { removedKeys.add("topups:${it.id}") }

        val removedTransactions = _transactions.value.filter { it.courierId == user.id }
        _transactions.value = _transactions.value.filter { it.courierId != user.id }
        removedTransactions.forEach { removedKeys.add("transactions:${it.id}") }

        val removedNotifications = _notifications.value.filter { it.userId == user.id }
        _notifications.value = _notifications.value.filter { it.userId != user.id }
        removedNotifications.forEach { removedKeys.add("notifications:${it.id}") }

        val removedTopUpIds = removedTopUps.map { it.id }.toSet()
        val removedAdminNotifs = _adminNotifications.value.filter {
            it.targetId == user.id || it.targetId in deletedOrderIds || it.targetId in removedTopUpIds
        }
        _adminNotifications.value = _adminNotifications.value.filter { it !in removedAdminNotifs }
        removedAdminNotifs.forEach { removedKeys.add("admin_notifications:${it.id}") }

        // Force a fresh FCM-token registration for whoever logs in next on this device.
        AppStore.loadFcmToken()?.let { removedKeys.add("fcm_tokens:$it") }

        removedKeys.forEach { syncSnapshot.remove(it) }
        AppStore.saveSyncSnapshot(syncSnapshot)
    }

    private fun updateUser(updated: User) {
        _users.value = _users.value.map { if (it.id == updated.id) updated else it }
        if (_currentUser.value?.id == updated.id) _currentUser.value = updated
    }

    // ---------- ONLINE STATUS (senders + couriers) ----------

    /** Marks the current user (sender or courier) as online or offline and updates last activity. */
    private fun setUserOnline(online: Boolean) {
        val u = _currentUser.value ?: return
        if (u.role != Role.SENDER && u.role != Role.COURIER) return
        if (online && u.role == Role.COURIER && isCourierBlocked(u.id)) return
        updateUser(u.copy(online = online, lastActiveAt = System.currentTimeMillis()))
    }

    /** Records a heartbeat for the current user to keep them online. */
    private fun pulseUserActivity() {
        val u = _currentUser.value ?: return
        if (u.role != Role.SENDER && u.role != Role.COURIER) return
        if (u.role == Role.COURIER && isCourierBlocked(u.id)) return
        updateUser(u.copy(online = true, lastActiveAt = System.currentTimeMillis()))
    }

    /**
     * Scans all senders and couriers; marks anyone silent for more than [OFFLINE_THRESHOLD_MS] as offline.
     * The currently active user is skipped — heartbeat keeps them online while the app is open.
     */
    private fun sweepInactiveUsers() {
        val now = System.currentTimeMillis()
        val currentId = _currentUser.value?.id
        _users.value = _users.value.map { user ->
            if ((user.role == Role.SENDER || user.role == Role.COURIER) &&
                user.id != currentId && user.online && now - user.lastActiveAt > OFFLINE_THRESHOLD_MS) {
                user.copy(online = false)
            } else user
        }
    }

    fun submitVerification(
        fullName: String,
        phone: String,
        whatsapp: String,
        telegram: String,
        passportFrontUrl: String?,
        passportBackUrl: String?,
        selfieWithPassportUrl: String?,
    ) {
        val u = _currentUser.value ?: return
        updateUser(
            u.copy(
                name = fullName.ifBlank { u.name },
                phone = phone.ifBlank { u.phone },
                whatsapp = whatsapp.trim(),
                telegram = telegram.trim(),
                passportFrontUrl = passportFrontUrl,
                passportBackUrl = passportBackUrl,
                selfieWithPassportUrl = selfieWithPassportUrl,
                verification = VerificationStatus.PENDING,
                verificationSubmittedAt = System.currentTimeMillis(),
                verificationRejectionReason = null,
            )
        )
        notifyAdmin(
            AdminNotificationType.VERIFICATION,
            "admin_notif_verification_title",
            body = u.name,
            targetId = u.id,
        )
    }

    fun requestTopUp(amount: Double, proofUrl: String?) {
        val u = _currentUser.value ?: return
        if (amount < MIN_PAYMENT) return
        val topUp = TopUp(
            id = uid(), courierId = u.id, courierName = u.name, amount = amount, proofUrl = proofUrl,
        )
        _topUps.value = _topUps.value + topUp
        notifyAdmin(
            AdminNotificationType.PAYMENT,
            "admin_notif_payment_title",
            body = "${u.name}: ${formatMoneyLocal(amount)} ${"сомони"}",
            targetId = topUp.id,
        )
    }

    private fun formatMoneyLocal(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(java.util.Locale.US, "%.1f", v)

    /** Returns the courier's effective balance (negative = debt, positive = surplus). */
    fun courierBalance(userId: String): Double {
        val courier = _users.value.firstOrNull { it.id == userId } ?: return 0.0
        return courier.balance - courier.debt
    }

    /** Returns transactions for a specific courier, sorted newest first. */
    fun courierTransactions(courierId: String): List<Transaction> =
        _transactions.value.filter { it.courierId == courierId }.sortedByDescending { it.timestamp }

    /** Admin updates the payment card number and bank name. Instantly visible to all couriers. */
    fun updatePaymentSettings(cardNumber: String, bankName: String) {
        _paymentSettings.value = _paymentSettings.value.copy(
            cardNumber = cardNumber.trim(),
            bankName = bankName.trim(),
        )
    }

    /** Admin approves a top-up with the actual received amount. Balance is updated automatically. */
    fun approveTopUp(topUpId: String, approvedAmount: Double) {
        val topUp = _topUps.value.firstOrNull { it.id == topUpId } ?: return
        if (topUp.status == PaymentStatus.APPROVED) return
        val reviewerName = _currentUser.value?.name ?: "Администратор"
        _topUps.value = _topUps.value.map {
            if (it.id == topUpId) it.copy(
                status = PaymentStatus.APPROVED,
                approvedAmount = approvedAmount,
                reviewedAt = System.currentTimeMillis(),
                reviewedBy = reviewerName,
            ) else it
        }
        _users.value.firstOrNull { it.id == topUp.courierId }?.let { c ->
            // First pay off debt, then add leftover to balance
            val newDebt = (c.debt - approvedAmount).coerceAtLeast(0.0)
            val leftover = (approvedAmount - c.debt).coerceAtLeast(0.0)
            updateUser(c.copy(debt = newDebt, balance = c.balance + leftover))
            // Record transaction
            _transactions.value = _transactions.value + Transaction(
                id = uid(), courierId = c.id, type = TransactionType.TOPUP,
                amount = approvedAmount,
                description = "Пополнение баланса",
            )
            notify(topUp.courierId, "notif_payment_ok")
        }
    }

    /** Admin rejects a top-up. No balance change. Courier can submit a new one. */
    fun rejectTopUp(topUpId: String, reason: String = "") {
        val topUp = _topUps.value.firstOrNull { it.id == topUpId } ?: return
        if (topUp.status != PaymentStatus.PENDING) return
        val reviewerName = _currentUser.value?.name ?: "Администратор"
        _topUps.value = _topUps.value.map {
            if (it.id == topUpId) it.copy(
                status = PaymentStatus.REJECTED,
                rejectionReason = reason.ifBlank { null },
                reviewedAt = System.currentTimeMillis(),
                reviewedBy = reviewerName,
            ) else it
        }
        // Record rejected transaction
        _transactions.value = _transactions.value + Transaction(
            id = uid(), courierId = topUp.courierId, type = TransactionType.REJECTED,
            amount = topUp.amount,
            description = "Отклонённый платёж",
        )
        notify(topUp.courierId, "notif_payment_rejected")
    }

    /** Returns pending top-up requests for admin review. */
    fun pendingTopUps(): List<TopUp> =
        _topUps.value.filter { it.status == PaymentStatus.PENDING }.sortedByDescending { it.timestamp }

    /** Returns all top-up requests sorted by newest first. */
    fun allTopUps(): List<TopUp> =
        _topUps.value.sortedByDescending { it.timestamp }

    /** Returns top-ups for a specific courier. */
    fun courierTopUps(courierId: String): List<TopUp> =
        _topUps.value.filter { it.courierId == courierId }.sortedByDescending { it.timestamp }

    // ---------- SENDER CONTACTS (required before first order) ----------

    /** Returns true if the sender has filled the mandatory contact info (workPhone + at least one of whatsapp/telegram). */
    fun senderContactsFilled(user: User): Boolean {
        val phone = user.workPhone?.trim()?.isNotBlank() == true
        val wa = user.whatsapp?.trim()?.isNotBlank() == true
        val tg = user.telegram?.trim()?.isNotBlank() == true
        return phone && (wa || tg)
    }

    /** Updates the current sender's contact info and persists it to their profile. */
    fun updateSenderContacts(workPhone: String, whatsapp: String, telegram: String) {
        val u = _currentUser.value ?: return
        updateUser(
            u.copy(
                workPhone = workPhone.trim(),
                whatsapp = whatsapp.trim(),
                telegram = telegram.trim(),
            )
        )
    }

    // ---------- ORDERS (sender) ----------

    /** Draft point picked from the in-app MapPickerScreen. Consumed by CreateOrderScreen. */
    private val _draftPickup = MutableStateFlow<DraftPoint?>(null)
    val draftPickup: StateFlow<DraftPoint?> = _draftPickup.asStateFlow()
    private val _draftDropoff = MutableStateFlow<DraftPoint?>(null)
    val draftDropoff: StateFlow<DraftPoint?> = _draftDropoff.asStateFlow()

    fun setDraftPoint(isPickup: Boolean, address: String, lat: Double, lng: Double) {
        val pt = DraftPoint(address, lat, lng)
        if (isPickup) _draftPickup.value = pt else _draftDropoff.value = pt
    }

    fun clearDraftPoints() {
        _draftPickup.value = null
        _draftDropoff.value = null
    }

    data class DraftPoint(val address: String, val lat: Double, val lng: Double)

    /** Input data for a single delivery inside a multi-order. */
    data class MultiOrderDelivery(
        val recipientName: String,
        val recipientPhone: String,
        val toAddress: String,
        val description: String,
        val comment: String,
    )

    fun createOrder(
        from: String, to: String, desc: String, weight: String, tariff: Tariff,
        note: String, photoUrl: String?, senderPhone: String, recipientPhone: String,
        fromLat: Double, fromLng: Double, toLat: Double, toLng: Double,
    ): Order {
        val u = _currentUser.value!!
        val number = "NUR-" + (1000 + _orders.value.size + 1)
        val now = System.currentTimeMillis()
        val order = Order(
            id = uid(), number = number, senderId = u.id, senderName = u.name, senderPhone = senderPhone,
            recipientPhone = recipientPhone,
            fromAddress = from, toAddress = to, description = desc, weight = weight, tariff = tariff,
            note = note, photoUrl = photoUrl, status = OrderStatus.SEARCHING,
            fromLat = fromLat, fromLng = fromLng, toLat = toLat, toLng = toLng,
            courierLat = fromLat, courierLng = fromLng,
            createdAt = now, updatedAt = now,
        )
        _orders.value = listOf(order) + _orders.value
        knownOrderIds.add(order.id)
        AppStore.saveKnownOrderIds(knownOrderIds)
        addHistory(order.id, "history_order_created", actorName = u.name, actorRole = u.role)
        notify(u.id, "notif_order_created")
        notifyAdmin(
            AdminNotificationType.ORDER_CREATED,
            "admin_notif_order_created",
            body = "${order.number} — ${u.name}",
            targetId = order.id,
        )
        // Push-style system notification for couriers: a new order is waiting in the app.
        runCatching { NotificationHelper.notifyNewOrder(AppStore.requireContext(), _language.value) }
        return order
    }

    /** Courier cancels an order they have already taken. Records the cancellation timestamp
     * and auto-blocks the courier if they cancel 2+ orders on the same calendar day. */
    fun courierCancelOrder(orderId: String): Boolean {
        val courier = _currentUser.value ?: return false
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return false
        if (order.courierId != courier.id) return false
        if (order.status in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED)) return false
        val now = System.currentTimeMillis()
        _orders.value = _orders.value.map {
            if (it.id == orderId) it.copy(
                status = OrderStatus.CANCELLED,
                cancelReason = CancelReason.OTHER,
                cancelReasonText = "Курьер отменил заказ",
                courierCancelledAt = now,
                updatedAt = now,
            ) else it
        }
        addHistory(orderId, "history_courier_cancelled", actorName = courier.name, actorRole = courier.role)
        notify(order.senderId, "notif_order_cancelled")
        notifyAdmin(
            AdminNotificationType.ORDER_CANCELLED,
            "admin_notif_order_cancelled",
            body = "${order.number} — ${courier.name}",
            targetId = order.id,
        )

        // Auto-block check: count courier cancellations in the same calendar day
        val dayStart = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todaysCancellations = _orders.value.count {
            it.courierId == courier.id && it.courierCancelledAt != null && it.courierCancelledAt!! >= dayStart
        }
        if (todaysCancellations >= 2) {
            blockCourier(courier.id, AUTO_BLOCK_DURATION_MS, AUTO_BLOCK_REASON)
        }
        order.multiOrderId?.let { refreshMultiOrderStatus(it) }
        return true
    }

    // ---------- MULTI-ORDER ----------

    /** Price per single delivery inside a multi-order. */
    val multiOrderPricePerOrder: Int get() = MULTI_ORDER_PRICE

    /** Creates a multi-order with multiple sub-orders sharing the same pickup location.
     * Each delivery has its own recipient name, phone, address, description, and comment.
     * Returns the created MultiOrder. */
    fun createMultiOrder(
        fromAddress: String,
        fromLat: Double,
        fromLng: Double,
        senderPhone: String,
        deliveries: List<MultiOrderDelivery>,
    ): MultiOrder {
        val u = _currentUser.value!!
        val multiId = uid()
        val multiNumber = "MUR-" + (500 + _multiOrders.value.size + 1)
        val now = System.currentTimeMillis()
        val subOrders = deliveries.mapIndexed { index, d ->
            val orderNumber = "NUR-" + (1000 + _orders.value.size + index + 1)
            Order(
                id = uid(),
                number = orderNumber,
                senderId = u.id,
                senderName = u.name,
                senderPhone = senderPhone,
                recipientName = d.recipientName,
                recipientPhone = d.recipientPhone,
                fromAddress = fromAddress,
                toAddress = d.toAddress,
                description = d.description,
                weight = "",
                tariff = Tariff.WALK,
                note = d.comment,
                status = OrderStatus.SEARCHING,
                fromLat = fromLat,
                fromLng = fromLng,
                toLat = DUSHANBE_LAT,
                toLng = DUSHANBE_LNG,
                courierLat = fromLat,
                courierLng = fromLng,
                multiOrderId = multiId,
                createdAt = now,
                updatedAt = now,
            )
        }
        val multi = MultiOrder(
            id = multiId,
            number = multiNumber,
            senderId = u.id,
            senderName = u.name,
            senderPhone = senderPhone,
            fromAddress = fromAddress,
            fromLat = fromLat,
            fromLng = fromLng,
            orderIds = subOrders.map { it.id },
            pricePerOrder = MULTI_ORDER_PRICE,
        )
        _orders.value = subOrders + _orders.value
        _multiOrders.value = listOf(multi) + _multiOrders.value
        subOrders.forEach { knownOrderIds.add(it.id) }
        AppStore.saveKnownOrderIds(knownOrderIds)
        subOrders.forEach { order ->
            addHistory(order.id, "history_order_created", actorName = u.name, actorRole = u.role)
        }
        notify(u.id, "notif_order_created")
        // Push-style system notification for couriers: a new order is waiting in the app.
        runCatching { NotificationHelper.notifyNewOrder(AppStore.requireContext(), _language.value) }
        return multi
    }

    /** Courier takes an entire multi-order — all sub-orders are assigned to this courier at once.
     * All sub-orders are set to PICKED_UP ("Посылка у меня") since the courier picks up
     * all packages simultaneously from the same location. Each sub-order is then
     * delivered independently: PICKED_UP → IN_TRANSIT → COMPLETED. */
    fun takeMultiOrder(multiOrderId: String): Boolean {
        val courier = _currentUser.value ?: return false
        if (courier.verification != VerificationStatus.APPROVED) return false
        if (isCourierBlocked(courier.id)) return false
        if (courier.balance - courier.debt <= -MAX_DEBT) return false
        val multi = _multiOrders.value.firstOrNull { it.id == multiOrderId } ?: return false
        if (multi.status != MultiOrderStatus.SEARCHING) return false
        val startLat = DUSHANBE_LAT + (Math.random() - 0.5) * 0.02
        val startLng = DUSHANBE_LNG + (Math.random() - 0.5) * 0.02
        val now = System.currentTimeMillis()
        _orders.value = _orders.value.map { order ->
            if (order.multiOrderId == multiOrderId && order.status == OrderStatus.SEARCHING) {
                notify(order.senderId, "notif_courier_found")
                order.copy(
                    status = OrderStatus.PICKED_UP,
                    courierId = courier.id,
                    courierName = courier.name,
                    courierStartLat = startLat,
                    courierStartLng = startLng,
                    courierLat = startLat,
                    courierLng = startLng,
                    takenAt = now,
                    updatedAt = now,
                )
            } else order
        }
        _multiOrders.value = _multiOrders.value.map {
            if (it.id == multiOrderId) it.copy(
                status = MultiOrderStatus.IN_PROGRESS,
                courierId = courier.id,
                courierName = courier.name,
            ) else it
        }
        multi.orderIds.forEach { oid ->
            addHistory(oid, "history_courier_assigned", actorName = courier.name, actorRole = courier.role)
            addHistory(oid, "history_order_picked_up", actorName = courier.name, actorRole = courier.role)
            startLiveTracking(oid)
        }
        notifyAdmin(
            AdminNotificationType.ORDER_TAKEN,
            "admin_notif_order_taken",
            body = "${multi.number} — ${courier.name}",
            targetId = multi.orderIds.firstOrNull() ?: "",
        )
        return true
    }

    /** Returns the MultiOrder that contains the given order ID, or null. */
    fun multiOrderFor(orderId: String): MultiOrder? {
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return null
        val multiId = order.multiOrderId ?: return null
        return _multiOrders.value.firstOrNull { it.id == multiId }
    }

    /** Returns all sibling orders in the same multi-order (excluding the given order). */
    fun siblingOrders(orderId: String): List<Order> {
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return emptyList()
        val multiId = order.multiOrderId ?: return emptyList()
        return _orders.value.filter { it.multiOrderId == multiId && it.id != orderId }
    }

    /** Returns all sub-orders belonging to a multi-order. */
    fun multiOrderSubOrders(multiOrderId: String): List<Order> =
        _orders.value.filter { it.multiOrderId == multiOrderId }

    /** Checks and updates multi-order status based on sub-order states.
     * Called after any sub-order status change. */
    private fun refreshMultiOrderStatus(multiOrderId: String) {
        val subs = _orders.value.filter { it.multiOrderId == multiOrderId }
        if (subs.isEmpty()) return
        val allDone = subs.all { it.status == OrderStatus.COMPLETED || it.status == OrderStatus.CANCELLED }
        if (allDone) {
            _multiOrders.value = _multiOrders.value.map {
                if (it.id == multiOrderId) it.copy(status = MultiOrderStatus.COMPLETED) else it
            }
        }
    }

    /** Available multi-orders (SEARCHING status) for couriers to take. */
    fun availableMultiOrders(): List<MultiOrder> =
        _multiOrders.value.filter { it.status == MultiOrderStatus.SEARCHING }

    /** Multi-orders created by a sender. */
    fun senderMultiOrders(senderId: String): List<MultiOrder> =
        _multiOrders.value.filter { it.senderId == senderId }

    /** Multi-orders assigned to a courier (in progress). */
    fun courierMultiOrders(courierId: String): List<MultiOrder> =
        _multiOrders.value.filter { it.courierId == courierId && it.status == MultiOrderStatus.IN_PROGRESS }

    fun cancelOrder(orderId: String, reason: CancelReason) {
        val now = System.currentTimeMillis()
        val order = _orders.value.firstOrNull { it.id == orderId }
        _orders.value = _orders.value.map {
            if (it.id == orderId) it.copy(status = OrderStatus.CANCELLED, cancelReason = reason, updatedAt = now) else it
        }
        addHistory(orderId, "history_order_cancelled", details = reason.key, actorName = _currentUser.value?.name ?: "", actorRole = _currentUser.value?.role ?: Role.SENDER)
        order?.multiOrderId?.let { refreshMultiOrderStatus(it) }
    }

    // ---------- ORDERS (courier) ----------

    fun takeOrder(orderId: String): Boolean {
        val courier = _currentUser.value ?: return false
        if (courier.verification != VerificationStatus.APPROVED) return false
        if (isCourierBlocked(courier.id)) return false
        if (courier.balance - courier.debt <= -MAX_DEBT) return false
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return false
        val startLat = DUSHANBE_LAT + (Math.random() - 0.5) * 0.02
        val startLng = DUSHANBE_LNG + (Math.random() - 0.5) * 0.02
        val now = System.currentTimeMillis()
        _orders.value = _orders.value.map {
            if (it.id == orderId && it.status == OrderStatus.SEARCHING) {
                notify(it.senderId, "notif_courier_found")
                it.copy(
                    status = OrderStatus.FOUND, courierId = courier.id, courierName = courier.name,
                    courierStartLat = startLat, courierStartLng = startLng,
                    courierLat = startLat, courierLng = startLng,
                    takenAt = now, updatedAt = now,
                )
            } else it
        }
        addHistory(orderId, "history_courier_assigned", actorName = courier.name, actorRole = courier.role)
        startLiveTracking(orderId)
        notifyAdmin(
            AdminNotificationType.ORDER_TAKEN,
            "admin_notif_order_taken",
            body = "${order.number} — ${courier.name}",
            targetId = orderId,
        )
        return true
    }

    private val flow = listOf(
        OrderStatus.FOUND, OrderStatus.GOING, OrderStatus.PICKED_UP,
        OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED, OrderStatus.COMPLETED,
    )

    /**
     * Background coroutine that keeps the courier position on the map while the courier is moving.
     * The courier now advances the order manually by tapping stage buttons. The tracker only loops
     * a small marker animation while the order is active (FOUND/GOING/IN_TRANSIT) so the sender
     * sees the courier near the destination. It stops when the order is completed or cancelled.
     */
    private val trackingJobs = mutableMapOf<String, kotlinx.coroutines.Job>()

    private fun startLiveTracking(orderId: String) {
        trackingJobs[orderId]?.cancel()
        trackingJobs[orderId] = viewModelScope.launch {
            while (true) {
                val order = _orders.value.firstOrNull { it.id == orderId } ?: break
                if (order.status == OrderStatus.COMPLETED || order.status == OrderStatus.CANCELLED) break
                if (order.status in listOf(OrderStatus.FOUND, OrderStatus.GOING, OrderStatus.IN_TRANSIT)) {
                    // Pulse the marker slightly to show the courier is active.
                    _orders.value = _orders.value.map {
                        if (it.id == orderId) it.copy(
                            courierLat = order.courierLat + (Math.random() - 0.5) * 0.0001,
                            courierLng = order.courierLng + (Math.random() - 0.5) * 0.0001,
                        ) else it
                    }
                }
                delay(3000)
            }
        }
    }

    /**
     * Courier advances the order to the next stage by pressing the stage buttons.
     * Regular orders: FOUND → GOING → IN_TRANSIT → COMPLETED
     * Multi-order sub-orders: PICKED_UP → IN_TRANSIT → COMPLETED
     *
     * - FOUND → GOING ("Иду за посылкой")
     * - GOING → IN_TRANSIT ("Посылка у меня, в путь")
     * - PICKED_UP → IN_TRANSIT ("Я на месте") — multi-order sub-orders
     * - IN_TRANSIT → COMPLETED ("Завершить заказ")
     */
    fun advanceCourierStage(orderId: String): Boolean {
        val courier = _currentUser.value ?: return false
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return false
        if (order.courierId != courier.id) return false
        val next = when (order.status) {
            OrderStatus.FOUND -> OrderStatus.GOING
            OrderStatus.GOING -> OrderStatus.IN_TRANSIT
            OrderStatus.PICKED_UP -> OrderStatus.IN_TRANSIT
            OrderStatus.IN_TRANSIT -> OrderStatus.COMPLETED
            else -> return false
        }
        val (targetLat, targetLng) = when (next) {
            OrderStatus.GOING -> order.fromLat to order.fromLng
            OrderStatus.IN_TRANSIT -> order.toLat to order.toLng
            OrderStatus.COMPLETED -> order.toLat to order.toLng
            else -> order.courierLat to order.courierLng
        }
        val now = System.currentTimeMillis()
        when (next) {
            OrderStatus.GOING -> { notify(order.senderId, "notif_courier_heading"); addHistory(orderId, "history_courier_going", actorName = courier.name, actorRole = courier.role) }
            OrderStatus.IN_TRANSIT -> {
                if (order.status == OrderStatus.PICKED_UP) {
                    notify(order.senderId, "notif_courier_at_location"); addHistory(orderId, "history_courier_at_location", actorName = courier.name, actorRole = courier.role)
                } else {
                    notify(order.senderId, "notif_picked_up"); addHistory(orderId, "history_order_picked_up", actorName = courier.name, actorRole = courier.role)
                }
            }
            OrderStatus.COMPLETED -> {
                trackingJobs[orderId]?.cancel()
                trackingJobs.remove(orderId)
                notify(order.senderId, "notif_completed")
                addHistory(orderId, "history_order_delivered", actorName = courier.name, actorRole = courier.role)
                notifyAdmin(
                    AdminNotificationType.ORDER_DELIVERED,
                    "admin_notif_order_delivered",
                    body = "${order.number} — ${courier.name}",
                    targetId = orderId,
                )
                _users.value.firstOrNull { it.id == courier.id }?.let { c ->
                    val newBalance = c.balance - FIXED_COMMISSION
                    updateUser(c.copy(balance = newBalance))
                    _transactions.value = _transactions.value + Transaction(
                        id = uid(), courierId = c.id, type = TransactionType.COMMISSION,
                        amount = FIXED_COMMISSION,
                        description = "Списание за заказ ${order.number}",
                    )
                }
            }
            else -> {}
        }
        _orders.value = _orders.value.map {
            if (it.id == orderId) it.copy(
                status = next,
                courierProgress = if (next == OrderStatus.COMPLETED) 1f else 0.5f,
                courierLat = targetLat, courierLng = targetLng,
                completedAt = if (next == OrderStatus.COMPLETED) now else it.completedAt,
                updatedAt = now,
            ) else it
        }
        order.multiOrderId?.let { refreshMultiOrderStatus(it) }
        return true
    }

    /**
     * Manual order completion by the courier. Only the assigned courier can complete.
     * Sets COMPLETED, records completedAt, charges commission, stops tracking, notifies sender.
     * The order then leaves the active list and appears in the sender's archive.
     * Kept for backward compatibility; the new flow uses advanceCourierStage().
     */
    fun completeOrder(orderId: String): Boolean {
        val courier = _currentUser.value ?: return false
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return false
        if (order.courierId != courier.id) return false
        if (order.status == OrderStatus.COMPLETED || order.status == OrderStatus.CANCELLED) return false
        return advanceCourierStage(orderId)
    }

    /** Linear interpolation between two geo points by t (0..1). */
    private fun lerpLeg(
        fromLat: Double, fromLng: Double,
        toLat: Double, toLng: Double,
        t: Float,
    ): Pair<Double, Double> {
        val tt = t.coerceIn(0f, 1f).toDouble()
        return (fromLat + (toLat - fromLat) * tt) to (fromLng + (toLng - fromLng) * tt)
    }

    fun advanceStatus(orderId: String) {
        // Manual advance is kept for admin/demo but the courier flow uses advanceCourierStage().
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return
        val idx = flow.indexOf(order.status)
        if (idx < 0 || idx >= flow.size - 1) return
        val next = flow[idx + 1]
        val progress = (idx + 1) / (flow.size - 1).toFloat()
        val (curLat, curLng) = lerpLeg(order.fromLat, order.fromLng, order.toLat, order.toLng, progress)
        _orders.value = _orders.value.map {
            if (it.id == orderId) it.copy(
                status = next, courierProgress = progress,
                courierLat = curLat, courierLng = curLng,
            ) else it
        }
    }

    // ---------- ORDER CHAT (sender ↔ courier) ----------

    fun sendOrderChatMessage(text: String, orderId: String) {
        if (text.isBlank()) return
        val u = _currentUser.value ?: return
        _orderChat.value = _orderChat.value + OrderChatMessage(
            id = uid(), orderId = orderId, fromUserId = u.id, fromRole = u.role, text = text.trim(),
        )
    }

    fun orderChatMessages(orderId: String): List<OrderChatMessage> =
        _orderChat.value.filter { it.orderId == orderId }.sortedBy { it.timestamp }

    // ---------- ADMIN ----------

    fun approveVerification(courierId: String) {
        _users.value.firstOrNull { it.id == courierId }?.let {
            updateUser(it.copy(verification = VerificationStatus.APPROVED))
            notify(courierId, "notif_verified")
        }
    }

    fun rejectVerification(courierId: String, reason: String = "") {
        _users.value.firstOrNull { it.id == courierId }?.let {
            updateUser(
                it.copy(
                    verification = VerificationStatus.REJECTED,
                    verificationRejectionReason = reason.ifBlank { null },
                )
            )
        }
    }

    // ---------- COURIER BLOCK / UNBLOCK ----------

    /** Blocks a courier for a given duration in milliseconds. Reason is optional. */
    fun blockCourier(courierId: String, durationMs: Long, reason: String = "") {
        val now = System.currentTimeMillis()
        _users.value.firstOrNull { it.id == courierId }?.let {
            updateUser(
                it.copy(
                    isBlocked = true,
                    blockedUntil = now + durationMs,
                    blockReason = reason.ifBlank { null },
                    blockedAt = now,
                    online = false,
                )
            )
        }
    }

    /** Removes the block from a courier immediately (early unblock). */
    fun unblockCourier(courierId: String) {
        _users.value.firstOrNull { it.id == courierId }?.let {
            updateUser(
                it.copy(
                    isBlocked = false,
                    blockedUntil = 0L,
                    blockReason = null,
                    blockedAt = 0L,
                )
            )
        }
    }

    /** Generic blocked check for any user (sender or courier). Auto-unblocks if expired. */
    fun isUserBlocked(userId: String): Boolean = isCourierBlocked(userId)

    /** Checks if a courier is currently blocked (and auto-unblocks if the time has elapsed). */
    fun isCourierBlocked(userId: String): Boolean {
        val u = _users.value.firstOrNull { it.id == userId } ?: return false
        if (!u.isBlocked) return false
        if (System.currentTimeMillis() >= u.blockedUntil) {
            updateUser(u.copy(isBlocked = false, blockedUntil = 0L, blockReason = null, blockedAt = 0L))
            return false
        }
        return true
    }

    /** Admin assigns (or reassigns) any courier to an order, regardless of current status. */
    fun assignCourier(orderId: String, courierId: String) {
        val courier = _users.value.firstOrNull { it.id == courierId } ?: return
        val admin = _currentUser.value
        val startLat = DUSHANBE_LAT + (Math.random() - 0.5) * 0.02
        val startLng = DUSHANBE_LNG + (Math.random() - 0.5) * 0.02
        val now = System.currentTimeMillis()
        val order = _orders.value.firstOrNull { it.id == orderId }
        _orders.value = _orders.value.map {
            if (it.id == orderId) {
                notify(it.senderId, "notif_courier_found")
                notify(courierId, "notif_order_assigned")
                it.copy(
                    status = OrderStatus.FOUND, courierId = courier.id, courierName = courier.name,
                    courierStartLat = startLat, courierStartLng = startLng,
                    courierLat = startLat, courierLng = startLng,
                    takenAt = now, updatedAt = now,
                )
            } else it
        }
        if (order?.courierId != null && order.courierId != courierId) {
            addHistory(orderId, "history_courier_reassigned", details = courier.name, actorName = admin?.name ?: "", actorRole = Role.ADMIN)
        } else {
            addHistory(orderId, "history_courier_assigned", actorName = admin?.name ?: "", actorRole = Role.ADMIN)
        }
        startLiveTracking(orderId)
    }

    /** Returns an order back to the available pool so any courier can take it again. */
    fun returnToAvailable(orderId: String) {
        trackingJobs[orderId]?.cancel()
        trackingJobs.remove(orderId)
        val admin = _currentUser.value
        val now = System.currentTimeMillis()
        _orders.value = _orders.value.map {
            if (it.id == orderId) it.copy(
                status = OrderStatus.SEARCHING,
                courierId = null, courierName = null,
                courierProgress = 0f,
                updatedAt = now,
            ) else it
        }
        addHistory(orderId, "history_order_returned", actorName = admin?.name ?: "", actorRole = admin?.role ?: Role.ADMIN)
    }

    fun deleteOrder(orderId: String) {
        val admin = _currentUser.value
        val now = System.currentTimeMillis()
        _orders.value = _orders.value.map { if (it.id == orderId) it.copy(deleted = true, updatedAt = now) else it }
        addHistory(orderId, "history_order_deleted", actorName = admin?.name ?: "", actorRole = Role.ADMIN)
    }

    fun restoreOrder(orderId: String) {
        val admin = _currentUser.value
        val now = System.currentTimeMillis()
        _orders.value = _orders.value.map { if (it.id == orderId) it.copy(deleted = false, updatedAt = now) else it }
        addHistory(orderId, "history_order_restored", actorName = admin?.name ?: "", actorRole = Role.ADMIN)
    }

    /** Permanently removes an order so couriers can no longer see it at all. */
    fun permanentlyDeleteOrder(orderId: String) {
        trackingJobs[orderId]?.cancel()
        trackingJobs.remove(orderId)
        _orders.value = _orders.value.filterNot { it.id == orderId }
        _orderChat.value = _orderChat.value.filterNot { it.orderId == orderId }
        _orderHistory.value = _orderHistory.value.filterNot { it.orderId == orderId }
    }

    /** Admin cancels an order with a text reason. Notifies sender and courier. */
    fun adminCancelOrder(orderId: String, reasonText: String) {
        val admin = _currentUser.value
        val now = System.currentTimeMillis()
        val order = _orders.value.firstOrNull { it.id == orderId } ?: return
        _orders.value = _orders.value.map {
            if (it.id == orderId) it.copy(
                status = OrderStatus.CANCELLED,
                cancelReason = CancelReason.OTHER,
                cancelReasonText = reasonText,
                updatedAt = now,
            ) else it
        }
        notify(order.senderId, "notif_order_cancelled")
        order.courierId?.let { notify(it, "notif_order_cancelled") }
        addHistory(orderId, "history_admin_cancelled", details = reasonText, actorName = admin?.name ?: "", actorRole = Role.ADMIN)
    }

    /** Admin edits order fields. Only non-null/non-blank fields are applied. */
    fun adminEditOrder(
        orderId: String,
        fromAddress: String,
        toAddress: String,
        senderPhone: String,
        recipientName: String,
        recipientPhone: String,
        description: String,
        price: Int,
        paymentMethod: PaymentMethod,
        note: String,
    ) {
        val admin = _currentUser.value
        val now = System.currentTimeMillis()
        val old = _orders.value.firstOrNull { it.id == orderId } ?: return
        val changes = mutableListOf<String>()
        if (fromAddress.isNotBlank() && fromAddress != old.fromAddress) changes.add("from_address")
        if (toAddress.isNotBlank() && toAddress != old.toAddress) changes.add("to_address")
        if (senderPhone.isNotBlank() && senderPhone != old.senderPhone) changes.add("sender_phone")
        if (recipientName != old.recipientName) changes.add("recipient_name")
        if (recipientPhone.isNotBlank() && recipientPhone != old.recipientPhone) changes.add("recipient_phone")
        if (description != old.description) changes.add("description")
        if (price != old.tariff.price) changes.add("price")
        if (paymentMethod != old.paymentMethod) changes.add("payment_method")
        if (note != old.note) changes.add("note")
        val newTariff = if (price != old.tariff.price) {
            if (price <= Tariff.WALK.price) Tariff.WALK else Tariff.AUTO
        } else old.tariff
        _orders.value = _orders.value.map {
            if (it.id == orderId) it.copy(
                fromAddress = fromAddress.ifBlank { it.fromAddress },
                toAddress = toAddress.ifBlank { it.toAddress },
                senderPhone = senderPhone.ifBlank { it.senderPhone },
                recipientName = recipientName,
                recipientPhone = recipientPhone.ifBlank { it.recipientPhone },
                description = description,
                tariff = newTariff,
                paymentMethod = paymentMethod,
                note = note,
                updatedAt = now,
            ) else it
        }
        if (changes.isNotEmpty()) {
            addHistory(orderId, "history_admin_edited", details = changes.joinToString(", "), actorName = admin?.name ?: "", actorRole = Role.ADMIN)
        }
    }

    /** Returns the count of active orders for a courier. */
    fun courierActiveOrders(courierId: String): Int =
        _orders.value.count {
            !it.deleted && it.courierId == courierId &&
                it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED)
        }

    /** Returns order history entries for a specific order, sorted oldest first. */
    fun orderHistory(orderId: String): List<OrderHistoryEntry> =
        _orderHistory.value.filter { it.orderId == orderId }.sortedBy { it.timestamp }

    /** Adds a history entry for an order. */
    private fun addHistory(
        orderId: String,
        actionKey: String,
        details: String = "",
        actorName: String = "",
        actorRole: Role = Role.SENDER,
    ) {
        _orderHistory.value = _orderHistory.value + OrderHistoryEntry(
            id = uid(), orderId = orderId, actionKey = actionKey,
            details = details, actorName = actorName, actorRole = actorRole,
        )
    }

    /** Returns couriers sorted by suitability for an order: online first, then by distance to pickup. */
    fun availableCouriersForOrder(order: Order): List<User> {
        return _users.value
            .filter { it.role == Role.COURIER && it.verification == VerificationStatus.APPROVED }
            .sortedWith(compareByDescending<User> { it.online }.thenBy { haversineKm(it.address?.let { _ -> DUSHANBE_LAT } ?: DUSHANBE_LAT, DUSHANBE_LNG, order.fromLat, order.fromLng) })
    }

    fun approveTopUp(topUpId: String) {
        val topUp = _topUps.value.firstOrNull { it.id == topUpId } ?: return
        approveTopUp(topUpId, topUp.amount)
    }

    // ---------- SUPPORT ----------

    fun sendSupportMessage(text: String, threadId: String, fromAdmin: Boolean) {
        if (text.isBlank()) return
        _messages.value = _messages.value + ChatMessage(
            id = uid(), threadId = threadId, fromAdmin = fromAdmin, text = text.trim(),
            readByAdmin = fromAdmin, // admin's own messages are auto-read
        )
        if (!fromAdmin) {
            val sender = _users.value.firstOrNull { it.id == threadId }
            val role = sender?.role
            val type = if (role == Role.COURIER) AdminNotificationType.SUPPORT_COURIER else AdminNotificationType.SUPPORT_SENDER
            val titleKey = if (role == Role.COURIER) "admin_notif_msg_courier" else "admin_notif_msg_sender"
            notifyAdmin(type, titleKey, body = "${sender?.name ?: ""}: ${text.trim()}", targetId = threadId)
        } else {
            // Notify the recipient that the admin has sent a message.
            notify(threadId, "support_new_admin_message")
        }
    }

    fun threadMessages(threadId: String): List<ChatMessage> =
        _messages.value.filter { it.threadId == threadId }.sortedBy { it.timestamp }

    /** Support thread IDs grouped by user role (SENDER or COURIER). */
    fun supportThreadIds(role: Role): List<String> {
        val userIds = _users.value.filter { it.role == role }.map { it.id }.toSet()
        return _messages.value.map { it.threadId }.distinct().filter { it in userIds }
    }

    /** Count of unread (non-admin, not readByAdmin) messages across all threads of the given role. */
    fun unreadSupportCount(role: Role): Int {
        val userIds = _users.value.filter { it.role == role }.map { it.id }.toSet()
        return _messages.value.count { !it.fromAdmin && !it.readByAdmin && it.threadId in userIds }
    }

    /** Total unread count across all support threads (for the badge on the tab). */
    fun unreadSupportTotal(): Int =
        _messages.value.count { !it.fromAdmin && !it.readByAdmin }

    /** Marks all messages in a thread as read by admin. */
    fun markThreadReadByAdmin(threadId: String) {
        _messages.value = _messages.value.map {
            if (it.threadId == threadId && !it.fromAdmin && !it.readByAdmin) it.copy(readByAdmin = true)
            else it
        }
    }

    // ---------- NOTIFICATIONS ----------

    private fun notify(userId: String, key: String) {
        _notifications.value = _notifications.value + AppNotification(id = uid(), userId = userId, titleKey = key)
    }

    /** Count of unread notifications for a specific user (e.g. courier/sender). */
    fun unreadNotificationsCount(userId: String): Int =
        _notifications.value.count { it.userId == userId && !it.read }

    /** Marks all notifications for a user as read. */
    fun markNotificationsRead(userId: String) {
        _notifications.value = _notifications.value.map {
            if (it.userId == userId && !it.read) it.copy(read = true) else it
        }
    }

    // ---------- ADMIN NOTIFICATIONS ----------

    /** Creates an admin notification for a new important event. */
    private fun notifyAdmin(type: AdminNotificationType, titleKey: String, body: String = "", targetId: String = "") {
        _adminNotifications.value = listOf(
            AdminNotification(id = uid(), type = type, titleKey = titleKey, body = body, targetId = targetId),
        ) + _adminNotifications.value
    }

    /** Count of unread admin notifications (for the bell badge). */
    fun unreadAdminNotificationsCount(): Int =
        _adminNotifications.value.count { !it.read }

    /** Returns admin notifications sorted newest first. */
    fun adminNotificationsList(): List<AdminNotification> =
        _adminNotifications.value.sortedByDescending { it.timestamp }

    /** Marks a single admin notification as read by ID. */
    fun markAdminNotificationRead(id: String) {
        _adminNotifications.value = _adminNotifications.value.map {
            if (it.id == id) it.copy(read = true) else it
        }
    }

    /** Marks all admin notifications as read. */
    fun markAllAdminNotificationsRead() {
        _adminNotifications.value = _adminNotifications.value.map { it.copy(read = true) }
    }

    // ---------- CLOUD SYNC ----------
    // Mirrors every collection to the Supabase `records` table via the `sync` edge
    // function: pushes records changed locally, pulls records changed on other
    // devices. Conflicts resolve by client timestamp (last write wins).

    private val syncJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var syncVersion: Long = AppStore.loadSyncVersion()
    private val syncSnapshot: MutableMap<String, String> = AppStore.loadSyncSnapshot()
    private var seedKeys: MutableSet<String> = AppStore.loadSyncSeedKeys().toMutableSet()
    private var knownOrderIds: MutableSet<String> = AppStore.loadKnownOrderIds().toMutableSet()
    private var syncInitialized: Boolean = AppStore.loadSyncInitialized()
    private val syncMutex = Mutex()

    /** Schedules a debounced push+pull round trip. Safe to call from any mutation. */
    private var syncScheduled = false

    /** One-shot guard: the auto re-seed after server data loss runs once per app session. */
    private var reseedDone = false
    private fun requestSync() {
        if (syncScheduled) return
        syncScheduled = true
        viewModelScope.launch {
            delay(SYNC_DEBOUNCE_MS)
            syncScheduled = false
            runSync()
        }
    }

    /** Watches connectivity: when the device regains internet, sync resumes at once. */
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    private fun registerConnectivityWatcher() {
        val cm = runCatching {
            AppStore.requireContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull() ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                Log.i("AppSync", "network back — requesting immediate sync")
                viewModelScope.launch { requestSync() }
            }
        }
        runCatching {
            cm.registerNetworkCallback(request, callback)
            connectivityCallback = callback
        }.onFailure { Log.w("AppSync", "connectivity watcher unavailable: ${it.message}") }
    }

    override fun onCleared() {
        connectivityCallback?.let { cb ->
            runCatching {
                (AppStore.requireContext()
                    .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)
                    ?.unregisterNetworkCallback(cb)
            }
        }
        connectivityCallback = null
        super.onCleared()
    }

    private fun runSync() {
        viewModelScope.launch {
            if (!syncMutex.tryLock()) return@launch
            try {
                val bootstrap = !syncInitialized
                val nowMs = System.currentTimeMillis()
                val pushes = mutableListOf<SyncPushDto>()
                val pushedSnapshot = mutableMapOf<String, String>()
                collectPushes(nowMs, pushes, pushedSnapshot)
                // Bootstrap: pull only, so a fresh install never overwrites
                // the server with its local seed data.
                val effectivePushes = if (bootstrap) emptyList() else pushes
                CloudSync.sync(syncVersion, effectivePushes).fold(
                    onSuccess = { resp ->
                        // Orders we push ourselves are "known" — never notify about them.
                        val pushedOrderIds = pushes.filter { it.collection == "orders" }
                        if (pushedOrderIds.isNotEmpty()) {
                            pushedOrderIds.forEach { knownOrderIds.add(it.recordId) }
                            AppStore.saveKnownOrderIds(knownOrderIds)
                        }
                        syncSnapshot.putAll(pushedSnapshot)
                        _cloudOnline.value = true
                        applySyncResponse(resp, bootstrap, pushes.isNotEmpty())
                    },
                    onFailure = { err ->
                        _cloudOnline.value = false
                        Log.w("AppSync", "cloud sync failed: ${err.message}")
                    },
                )
            } finally {
                syncMutex.unlock()
            }
        }
    }

    private fun applySyncResponse(resp: SyncResponseDto, bootstrap: Boolean, hadPushes: Boolean) {
        val newSearchingOrders = mutableListOf<Order>()
        var serverHasUsers = false
        for (record in resp.records) {
            if (record.collection == "users") serverHasUsers = true
            applyPulledRecord(record, bootstrap, newSearchingOrders)
        }
        refreshCurrentUserFromUsers()
        if (bootstrap && !serverHasUsers) {
            // Empty server: this is the first device ever — allow seeding the cloud.
            seedKeys.clear()
            AppStore.saveSyncSeedKeys(seedKeys)
        }
        val localVersionBefore = syncVersion
        syncVersion = resp.version
        AppStore.saveSyncVersion(syncVersion)
        AppStore.saveSyncSnapshot(syncSnapshot)
        // Server data-loss detection (e.g. the Supabase project was restored to
        // an older backup): the server's absolute version went BACKWARDS compared
        // to what this device already synced. Re-align to the server and re-seed
        // the cloud from local data, so history is not lost for other devices.
        // Compared against the version this device had BEFORE this response —
        // on the first (bootstrap) sync that persisted value is what reveals
        // the server was wiped.
        if (!reseedDone && localVersionBefore > 0 && syncSnapshot.isNotEmpty() && resp.serverVersion < localVersionBefore) {
            reseedDone = true
            Log.w(
                "AppSync",
                "server data loss: serverVersion=${resp.serverVersion} < local=$syncVersion — re-seeding cloud from local data",
            )
            seedKeys.clear()
            AppStore.saveSyncSeedKeys(seedKeys)
            syncSnapshot.clear()
            AppStore.saveSyncSnapshot(syncSnapshot)
            syncVersion = resp.serverVersion
            AppStore.saveSyncVersion(syncVersion)
            requestSync()
        }
        if (!syncInitialized) {
            syncInitialized = true
            AppStore.saveSyncInitialized(true)
        }
        if (newSearchingOrders.isNotEmpty()) {
            AppStore.saveKnownOrderIds(knownOrderIds)
            val cu = _currentUser.value
            if (!bootstrap && cu != null && cu.role == Role.COURIER) {
                // Cross-device notification: a new order appeared while the app was open.
                runCatching { NotificationHelper.notifyNewOrder(AppStore.requireContext(), _language.value) }
            }
        }
        // Bootstrap skipped pushes — push local-only records now.
        if (bootstrap && hadPushes) requestSync()
    }

    /** Keeps the current user record fresh with what arrived from the server. */
    private fun refreshCurrentUserFromUsers() {
        val cu = _currentUser.value ?: return
        val fresh = _users.value.firstOrNull { it.id == cu.id } ?: return
        if (fresh != cu) _currentUser.value = fresh
    }

    private fun collectPushes(
        nowMs: Long,
        pushes: MutableList<SyncPushDto>,
        pushedSnapshot: MutableMap<String, String>,
    ) {
        collectListPushes("users", _users.value, User.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("orders", _orders.value, Order.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("multi_orders", _multiOrders.value, MultiOrder.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("messages", _messages.value, ChatMessage.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("topups", _topUps.value, TopUp.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("notifications", _notifications.value, AppNotification.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("order_chat", _orderChat.value, OrderChatMessage.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("transactions", _transactions.value, Transaction.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("order_history", _orderHistory.value, OrderHistoryEntry.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectListPushes("admin_notifications", _adminNotifications.value, AdminNotification.serializer(), { it.id }, nowMs, pushes, pushedSnapshot)
        collectSingletonPush("social_links", _socialLinks.value, SocialLinks.serializer(), nowMs, pushes, pushedSnapshot)
        collectSingletonPush("payment_settings", _paymentSettings.value, PaymentSettings.serializer(), nowMs, pushes, pushedSnapshot)
        collectFcmTokenPush(nowMs, pushes, pushedSnapshot)
    }

    private fun <T> collectListPushes(
        name: String,
        list: List<T>,
        serializer: KSerializer<T>,
        idOf: (T) -> String,
        nowMs: Long,
        pushes: MutableList<SyncPushDto>,
        pushedSnapshot: MutableMap<String, String>,
    ) {
        for (item in list) {
            val recordId = idOf(item)
            val key = "$name:$recordId"
            if (key in seedKeys) continue
            val element = syncJson.encodeToJsonElement(serializer, item) as? JsonObject ?: continue
            val encoded = element.toString()
            if (syncSnapshot[key] == encoded) continue
            pushes.add(SyncPushDto(name, recordId, nowMs, element))
            pushedSnapshot[key] = encoded
        }
    }

    private fun <T> collectSingletonPush(
        name: String,
        value: T,
        serializer: KSerializer<T>,
        nowMs: Long,
        pushes: MutableList<SyncPushDto>,
        pushedSnapshot: MutableMap<String, String>,
    ) {
        val key = "$name:main"
        if (key in seedKeys) return
        val element = syncJson.encodeToJsonElement(serializer, value) as? JsonObject ?: return
        val encoded = element.toString()
        if (syncSnapshot[key] == encoded) return
        pushes.add(SyncPushDto(name, "main", nowMs, element))
        pushedSnapshot[key] = encoded
    }

    /**
     * Pushes this device's FCM token (with role/language) so the server can send
     * "new order" pushes. Push-only collection: pulls from other devices are ignored.
     */
    private fun collectFcmTokenPush(
        nowMs: Long,
        pushes: MutableList<SyncPushDto>,
        pushedSnapshot: MutableMap<String, String>,
    ) {
        val token = AppStore.loadFcmToken() ?: return
        val cu = _currentUser.value
        val element = buildJsonObject {
            put("token", token)
            put("userId", cu?.id ?: "")
            put("role", cu?.role?.name ?: "")
            put("language", (cu?.language ?: _language.value).name)
        }
        val key = "fcm_tokens:$token"
        val encoded = element.toString()
        if (syncSnapshot[key] == encoded) return
        pushes.add(SyncPushDto("fcm_tokens", token, nowMs, element))
        pushedSnapshot[key] = encoded
    }

    private fun applyPulledRecord(
        record: SyncPulledDto,
        bootstrap: Boolean,
        newSearchingOrders: MutableList<Order>,
    ): Boolean {
        return when (record.collection) {
            "users" -> {
                // Anonymous tombstone ({"deleted": true}) replaces the user record
                // when the account was deleted (admin-approved request).
                val tombstone = (record.data as? JsonObject)
                    ?.get("deleted")?.jsonPrimitive?.booleanOrNull == true
                if (tombstone) {
                    handleServerDeletedUser(record.recordId)
                    false
                } else {
                    mergeListRecord(record, User.serializer(), _users, { it.id }, prepend = false)
                }
            }
            "orders" -> {
                val applied = mergeListRecord(record, Order.serializer(), _orders, { it.id }, prepend = true)
                handlePulledOrder(record, applied, bootstrap, newSearchingOrders)
                applied
            }
            "multi_orders" -> mergeListRecord(record, MultiOrder.serializer(), _multiOrders, { it.id }, prepend = true)
            "messages" -> mergeListRecord(record, ChatMessage.serializer(), _messages, { it.id }, prepend = false)
            "topups" -> mergeListRecord(record, TopUp.serializer(), _topUps, { it.id }, prepend = false)
            "notifications" -> mergeListRecord(record, AppNotification.serializer(), _notifications, { it.id }, prepend = false)
            "order_chat" -> mergeListRecord(record, OrderChatMessage.serializer(), _orderChat, { it.id }, prepend = false)
            "transactions" -> mergeListRecord(record, Transaction.serializer(), _transactions, { it.id }, prepend = false)
            "order_history" -> mergeListRecord(record, OrderHistoryEntry.serializer(), _orderHistory, { it.id }, prepend = false)
            "admin_notifications" -> mergeListRecord(record, AdminNotification.serializer(), _adminNotifications, { it.id }, prepend = false)
            "social_links" -> mergeSingletonRecord(record, SocialLinks.serializer(), _socialLinks, "social_links")
            "payment_settings" -> mergeSingletonRecord(record, PaymentSettings.serializer(), _paymentSettings, "payment_settings")
            "fcm_tokens" -> false // push-only: each device owns its own token record
            else -> false
        }
    }

    /** Merges one pulled record into a list flow. Records with unpushed local
     * changes are kept locally — their next push wins by timestamp. */
    private fun <T> mergeListRecord(
        record: SyncPulledDto,
        serializer: KSerializer<T>,
        flow: MutableStateFlow<List<T>>,
        idOf: (T) -> String,
        prepend: Boolean,
    ): Boolean {
        val key = "${record.collection}:${record.recordId}"
        val decoded = runCatching {
            syncJson.decodeFromJsonElement(serializer, record.data)
        }.getOrNull() ?: return false
        // Snapshot always stores the serializer-encoded form so comparisons are stable
        // regardless of how the server reordered jsonb keys.
        val canonical = syncJson.encodeToJsonElement(serializer, decoded).toString()
        val list = flow.value
        val idx = list.indexOfFirst { idOf(it) == record.recordId }
        if (idx < 0) {
            flow.value = if (prepend) listOf(decoded) + list else list + listOf(decoded)
            markSynced(key, canonical)
            return true
        }
        val existing = list[idx]
        if (existing == decoded) {
            markSynced(key, canonical)
            return false
        }
        val localEncoded = syncJson.encodeToJsonElement(serializer, existing).toString()
        val localDirty = syncSnapshot[key] != null && localEncoded != syncSnapshot[key]
        markSynced(key, canonical)
        if (localDirty) return false
        val mutable = list.toMutableList()
        mutable[idx] = decoded
        flow.value = mutable
        return true
    }

    private fun <T> mergeSingletonRecord(
        record: SyncPulledDto,
        serializer: KSerializer<T>,
        flow: MutableStateFlow<T>,
        name: String,
    ): Boolean {
        val key = "$name:main"
        val decoded = runCatching {
            syncJson.decodeFromJsonElement(serializer, record.data)
        }.getOrNull() ?: return false
        if (decoded == flow.value) {
            markSynced(key, syncJson.encodeToJsonElement(serializer, decoded).toString())
            return false
        }
        val localEncoded = syncJson.encodeToJsonElement(serializer, flow.value).toString()
        val localDirty = syncSnapshot[key] != null && localEncoded != syncSnapshot[key]
        markSynced(key, syncJson.encodeToJsonElement(serializer, decoded).toString())
        if (localDirty) return false
        flow.value = decoded
        return true
    }

    /** A user record was replaced by an anonymous tombstone on the server — the
     * account was deleted (admin-approved). Purge all local data of that user;
     * if it is the current user, log out. */
    private fun handleServerDeletedUser(userId: String) {
        val user = _users.value.firstOrNull { it.id == userId }
        if (user != null) purgeLocalUserData(user)
        if (_currentUser.value?.id == userId) _currentUser.value = null
    }

    /** Tracks brand-new orders arriving from the server so couriers get notified. */
    private fun handlePulledOrder(
        record: SyncPulledDto,
        applied: Boolean,
        bootstrap: Boolean,
        out: MutableList<Order>,
    ) {
        if (record.recordId in knownOrderIds) return
        knownOrderIds.add(record.recordId)
        if (bootstrap || !applied) return
        val order = runCatching {
            syncJson.decodeFromJsonElement(Order.serializer(), record.data)
        }.getOrNull() ?: return
        val cu = _currentUser.value
        if (order.status == OrderStatus.SEARCHING && cu != null && order.senderId != cu.id) {
            out.add(order)
        }
    }

    private fun markSynced(key: String, canonicalEncoded: String) {
        syncSnapshot[key] = canonicalEncoded
        seedKeys.remove(key)
    }

    // ---------- DERIVED HELPERS ----------

    fun couriers(): List<User> = _users.value.filter { it.role == Role.COURIER }
    fun activeOrders(): List<Order> = _orders.value.filter {
        !it.deleted && it.status !in listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED)
    }

    init {
        // The owner's dual account always restarts in sender mode (courier mode is per-session).
        _currentUser.value?.let { saved ->
            if (saved.role == Role.COURIER && normalizePhone(saved.phone) == DUAL_ACCOUNT_PHONE_DIGITS) {
                _users.value.firstOrNull { it.id == saved.id }?.let { _currentUser.value = it }
            }
        }

        // On a fresh install the local seed data must never be pushed over real
        // server data — protect it until the first pull decides otherwise.
        if (seededUsersAtStartup) _users.value.forEach { seedKeys.add("users:${it.id}") }
        if (initialMessagesRaw.isEmpty()) _messages.value.forEach { seedKeys.add("messages:${it.id}") }
        if (seedKeys.isNotEmpty()) AppStore.saveSyncSeedKeys(seedKeys)

        // No auto-assignment: orders stay in SEARCHING until a courier takes them manually.
        // Persist every state slice to AppStore whenever it changes (skip the initial emit
        // which is already loaded from disk). This guarantees created orders (and other
        // state) survive app restarts and re-logins.
        _users.drop(1).onEach { AppStore.saveUsers(it); requestSync() }.launchIn(viewModelScope)
        _orders.drop(1).onEach { AppStore.saveOrders(it); requestSync() }.launchIn(viewModelScope)
        _messages.drop(1).onEach { AppStore.saveMessages(it); requestSync() }.launchIn(viewModelScope)
        _topUps.drop(1).onEach { AppStore.saveTopUps(it); requestSync() }.launchIn(viewModelScope)
        _notifications.drop(1).onEach { AppStore.saveNotifications(it); requestSync() }.launchIn(viewModelScope)
        _orderChat.drop(1).onEach { AppStore.saveOrderChat(it); requestSync() }.launchIn(viewModelScope)
        _currentUser.drop(1).onEach { AppStore.saveCurrentUser(it); requestSync() }.launchIn(viewModelScope)
        _language.drop(1).onEach { AppStore.saveLanguage(it) }.launchIn(viewModelScope)
        _socialLinks.drop(1).onEach { AppStore.saveSocialLinks(it); requestSync() }.launchIn(viewModelScope)
        _paymentSettings.drop(1).onEach { AppStore.savePaymentSettings(it); requestSync() }.launchIn(viewModelScope)
        _transactions.drop(1).onEach { AppStore.saveTransactions(it); requestSync() }.launchIn(viewModelScope)
        _orderHistory.drop(1).onEach { AppStore.saveOrderHistory(it); requestSync() }.launchIn(viewModelScope)
        _multiOrders.drop(1).onEach { AppStore.saveMultiOrders(it); requestSync() }.launchIn(viewModelScope)
        _adminNotifications.drop(1).onEach { AppStore.saveAdminNotifications(it); requestSync() }.launchIn(viewModelScope)

        // Heartbeat: keep the current user (sender or courier) online while the app is alive.
        viewModelScope.launch {
            while (true) {
                delay(HEARTBEAT_MS)
                pulseUserActivity()
            }
        }
        // Sweep inactive senders and couriers every minute; mark offline if silent too long.
        viewModelScope.launch {
            while (true) {
                delay(SWEEP_MS)
                sweepInactiveUsers()
            }
        }

        // Cloud sync: bootstrap pull on start, then push+pull after every local
        // change (debounced) and periodically so orders from other devices appear live.
        registerConnectivityWatcher()
        runSync()
        viewModelScope.launch {
            while (true) {
                delay(SYNC_INTERVAL_MS)
                requestSync()
            }
        }

        // Firebase Cloud Messaging: keep this device's push token registered in
        // the cloud so the server can notify couriers about new orders.
        Fcm.ensureToken { requestSync() }
    }

    companion object {
        /** Fixed commission charged to the courier for every successfully completed order (somonis). */
        const val FIXED_COMMISSION = 2.5

        /** Maximum allowed debt for a courier (somonis). Cannot take new orders at -5.00 or below. */
        const val MAX_DEBT = 5.0

        /** Minimum payment amount a courier can submit to pay off debt (somonis). */
        const val MIN_PAYMENT = 5.0

        /** How often the active courier sends an activity heartbeat. */
        const val HEARTBEAT_MS = 30_000L

        /** How often the view model sweeps couriers and marks inactive ones offline. */
        const val SWEEP_MS = 60_000L

        /** Debounce for cloud sync after local changes. */
        const val SYNC_DEBOUNCE_MS = 3_000L

        /** Periodic cloud sync interval (keeps orders from other devices fresh). */
        const val SYNC_INTERVAL_MS = 30_000L

        /** Courier is considered offline if no heartbeat was received for this duration. */
        const val OFFLINE_THRESHOLD_MS = 120_000L

        /** Auto-block duration when a courier cancels 2 orders in the same day. */
        const val AUTO_BLOCK_DURATION_MS = 86_400_000L // 24 hours

        /** Reason set by the system when auto-blocking a courier after 2 daily cancellations. */
        const val AUTO_BLOCK_REASON = "Вы отменили 2 заказа за один день. Поэтому ваш профиль заблокирован на 24 часа."

        /** Phone digits of the owner's dual account (sender ↔ courier mode switching). */
        const val DUAL_ACCOUNT_PHONE_DIGITS = "777003955"

        private fun uid(): String = UUID.randomUUID().toString()

        private fun seedUsers(): List<User> = listOf(
            User(id = "admin-1", role = Role.ADMIN, name = "Администратор", phone = "+992554884242", passcode = "0000"),
            User(id = "sender-1", role = Role.SENDER, name = "Далер", phone = "900111111", passcode = "1111", language = Language.RU),
            User(
                id = "courier-1", role = Role.COURIER, name = "Фаррух Рахимов", phone = "900222222", passcode = "2222",
                age = 27, address = "ул. Рудаки 45", whatsapp = "+992900222222", telegram = "@farrukh",
                verification = VerificationStatus.APPROVED, online = true, balance = 340.0, debt = 0.0,
                transportType = TransportType.WALK,
            ),
            User(
                id = "courier-2", role = Role.COURIER, name = "Сино Каримов", phone = "900333333", passcode = "3333",
                age = 22, address = "пр. Исмоили Сомони 12", whatsapp = "+992900333333", telegram = "@sino",
                verification = VerificationStatus.PENDING, online = false, balance = 0.0, debt = 5.5,
                transportType = TransportType.WALK,
            ),
            User(
                id = "courier-real-1", role = Role.SENDER, name = "Аккаунт администратора", phone = "+992777003955", passcode = "",
                age = 30, address = "Душанбе", whatsapp = "+992777003955", telegram = "",
                verification = VerificationStatus.APPROVED, online = false, balance = 0.0, debt = 0.0,
                transportType = TransportType.WALK,
            ),
        )

        private fun seedMessages(): List<ChatMessage> = listOf(
            ChatMessage(id = "m1", threadId = "sender-1", fromAdmin = false, text = "Здравствуйте, когда придёт курьер?"),
            ChatMessage(id = "m2", threadId = "sender-1", fromAdmin = true, text = "Здравствуйте! Курьер уже в пути 🚀"),
        )
    }
}
