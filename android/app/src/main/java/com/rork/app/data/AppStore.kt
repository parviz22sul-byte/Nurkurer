package com.rork.app.data

import android.content.Context
import android.content.SharedPreferences
import com.rork.app.model.AdminNotification
import com.rork.app.model.AppNotification
import com.rork.app.model.ChatMessage
import com.rork.app.model.Language
import com.rork.app.model.MultiOrder
import com.rork.app.model.Order
import com.rork.app.model.OrderChatMessage
import com.rork.app.model.OrderHistoryEntry
import com.rork.app.model.PaymentSettings
import com.rork.app.model.SocialLinks
import com.rork.app.model.TopUp
import com.rork.app.model.Transaction
import com.rork.app.model.User
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Persistent on-device storage backed by SharedPreferences + kotlinx.serialization.
 *
 * Survives app restarts and re-logins so that previously created orders, users,
 * messages, top-ups and notifications remain available. Must be initialized once
 * via [init] from [com.rork.app.MainActivity] before any access.
 */
object AppStore {
    private const val PREFS_NAME = "nur_dostavka_prefs"
    private const val KEY_USERS = "users"
    private const val KEY_ORDERS = "orders"
    private const val KEY_MESSAGES = "messages"
    private const val KEY_TOPUPS = "topups"
    private const val KEY_NOTIFICATIONS = "notifications"
    private const val KEY_ORDER_CHAT = "order_chat"
    private const val KEY_SOCIAL_LINKS = "social_links"
    private const val KEY_PAYMENT_SETTINGS = "payment_settings"
    private const val KEY_TRANSACTIONS = "transactions"
    private const val KEY_ORDER_HISTORY = "order_history"
    private const val KEY_MULTI_ORDERS = "multi_orders"
    private const val KEY_ADMIN_NOTIFICATIONS = "admin_notifications"
    private const val KEY_CURRENT_USER = "current_user"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_PERMISSIONS_GATE_PREFIX = "permissions_gate_"
    private const val KEY_SYNC_VERSION = "sync_version"
    private const val KEY_SYNC_SNAPSHOT = "sync_snapshot"
    private const val KEY_SYNC_SEED_KEYS = "sync_seed_keys"
    private const val KEY_SYNC_INITIALIZED = "sync_initialized"
    private const val KEY_KNOWN_ORDER_IDS = "known_order_ids"
    private const val KEY_FCM_TOKEN = "fcm_token"

    private lateinit var prefs: SharedPreferences
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Volatile
    private var initialized = false

    @Volatile
    private var appContext: Context? = null

    /** Call once from the Application / Activity onCreate before any access. */
    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        initialized = true
    }

    /** Application context for system services (e.g. notifications). */
    fun requireContext(): Context =
        checkNotNull(appContext) { "AppStore.init(context) must be called first" }

    private fun requirePrefs(): SharedPreferences {
        check(initialized) { "AppStore.init(context) must be called first" }
        return prefs
    }

    // ---------- Collections ----------

    fun loadUsers(): List<User> = loadList(KEY_USERS, User.serializer())
    fun saveUsers(value: List<User>) = saveList(KEY_USERS, value, User.serializer())

    fun loadOrders(): List<Order> = loadList(KEY_ORDERS, Order.serializer())
    fun saveOrders(value: List<Order>) = saveList(KEY_ORDERS, value, Order.serializer())

    fun loadMessages(): List<ChatMessage> = loadList(KEY_MESSAGES, ChatMessage.serializer())
    fun saveMessages(value: List<ChatMessage>) = saveList(KEY_MESSAGES, value, ChatMessage.serializer())

    fun loadTopUps(): List<TopUp> = loadList(KEY_TOPUPS, TopUp.serializer())
    fun saveTopUps(value: List<TopUp>) = saveList(KEY_TOPUPS, value, TopUp.serializer())

    fun loadNotifications(): List<AppNotification> = loadList(KEY_NOTIFICATIONS, AppNotification.serializer())
    fun saveNotifications(value: List<AppNotification>) = saveList(KEY_NOTIFICATIONS, value, AppNotification.serializer())

    fun loadOrderChat(): List<OrderChatMessage> = loadList(KEY_ORDER_CHAT, OrderChatMessage.serializer())
    fun saveOrderChat(value: List<OrderChatMessage>) = saveList(KEY_ORDER_CHAT, value, OrderChatMessage.serializer())

    // ---------- Social Links ----------

    fun loadSocialLinks(): SocialLinks {
        val raw = requirePrefs().getString(KEY_SOCIAL_LINKS, null) ?: return SocialLinks()
        return runCatching { json.decodeFromString(SocialLinks.serializer(), raw) }.getOrDefault(SocialLinks())
    }

    fun saveSocialLinks(value: SocialLinks) {
        requirePrefs().edit()
            .putString(KEY_SOCIAL_LINKS, json.encodeToString(SocialLinks.serializer(), value))
            .apply()
    }

    fun loadPaymentSettings(): PaymentSettings {
        val raw = requirePrefs().getString(KEY_PAYMENT_SETTINGS, null) ?: return PaymentSettings()
        return runCatching { json.decodeFromString(PaymentSettings.serializer(), raw) }.getOrDefault(PaymentSettings())
    }

    fun savePaymentSettings(value: PaymentSettings) {
        requirePrefs().edit()
            .putString(KEY_PAYMENT_SETTINGS, json.encodeToString(PaymentSettings.serializer(), value))
            .apply()
    }

    fun loadTransactions(): List<Transaction> = loadList(KEY_TRANSACTIONS, Transaction.serializer())
    fun saveTransactions(value: List<Transaction>) = saveList(KEY_TRANSACTIONS, value, Transaction.serializer())

    fun loadOrderHistory(): List<OrderHistoryEntry> = loadList(KEY_ORDER_HISTORY, OrderHistoryEntry.serializer())
    fun saveOrderHistory(value: List<OrderHistoryEntry>) = saveList(KEY_ORDER_HISTORY, value, OrderHistoryEntry.serializer())

    fun loadMultiOrders(): List<MultiOrder> = loadList(KEY_MULTI_ORDERS, MultiOrder.serializer())
    fun saveMultiOrders(value: List<MultiOrder>) = saveList(KEY_MULTI_ORDERS, value, MultiOrder.serializer())

    fun loadAdminNotifications(): List<AdminNotification> = loadList(KEY_ADMIN_NOTIFICATIONS, AdminNotification.serializer())
    fun saveAdminNotifications(value: List<AdminNotification>) = saveList(KEY_ADMIN_NOTIFICATIONS, value, AdminNotification.serializer())

    // ---------- Singletons ----------

    fun loadCurrentUser(): User? = requirePrefs().getString(KEY_CURRENT_USER, null)?.let {
        runCatching { json.decodeFromString(User.serializer(), it) }.getOrNull()
    }

    fun saveCurrentUser(value: User?) {
        val editor = requirePrefs().edit()
        if (value == null) editor.remove(KEY_CURRENT_USER)
        else editor.putString(KEY_CURRENT_USER, json.encodeToString(User.serializer(), value))
        editor.apply()
    }

    fun loadLanguage(): Language? = requirePrefs().getString(KEY_LANGUAGE, null)?.let {
        runCatching { json.decodeFromString(Language.serializer(), it) }.getOrNull()
    }

    fun saveLanguage(value: Language) {
        requirePrefs().edit()
            .putString(KEY_LANGUAGE, json.encodeToString(Language.serializer(), value))
            .apply()
    }

    // ---------- Permissions gate ----------

    /** Whether the post-login permissions screen (notifications, photo, location) was already shown to this user. */
    fun isPermissionsGateShown(userId: String): Boolean =
        requirePrefs().getBoolean(KEY_PERMISSIONS_GATE_PREFIX + userId, false)

    fun markPermissionsGateShown(userId: String) {
        requirePrefs().edit().putBoolean(KEY_PERMISSIONS_GATE_PREFIX + userId, true).apply()
    }

    // ---------- Cloud sync state ----------

    /** Highest server version this device has pulled. */
    fun loadSyncVersion(): Long = requirePrefs().getLong(KEY_SYNC_VERSION, 0L)

    fun saveSyncVersion(value: Long) {
        requirePrefs().edit().putLong(KEY_SYNC_VERSION, value).apply()
    }

    /** Encoded JSON of every synced record at its last confirmed sync, keyed by "collection:recordId". */
    fun loadSyncSnapshot(): MutableMap<String, String> {
        val raw = requirePrefs().getString(KEY_SYNC_SNAPSHOT, null) ?: return mutableMapOf()
        return runCatching {
            json.decodeFromString(
                MapSerializer(String.serializer(), String.serializer()),
                raw,
            ).toMutableMap()
        }.getOrDefault(mutableMapOf())
    }

    fun saveSyncSnapshot(value: Map<String, String>) {
        requirePrefs().edit().putString(
            KEY_SYNC_SNAPSHOT,
            json.encodeToString(MapSerializer(String.serializer(), String.serializer()), value),
        ).apply()
    }

    /** Records that came from local seed data and must not be pushed over server data. */
    fun loadSyncSeedKeys(): Set<String> {
        val raw = requirePrefs().getString(KEY_SYNC_SEED_KEYS, null) ?: return emptySet()
        return runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), raw).toSet()
        }.getOrDefault(emptySet())
    }

    fun saveSyncSeedKeys(value: Set<String>) {
        requirePrefs().edit().putString(
            KEY_SYNC_SEED_KEYS,
            json.encodeToString(ListSerializer(String.serializer()), value.toList()),
        ).apply()
    }

    /** Whether the device completed its bootstrap pull from the server. */
    fun loadSyncInitialized(): Boolean = requirePrefs().getBoolean(KEY_SYNC_INITIALIZED, false)

    fun saveSyncInitialized(value: Boolean) {
        requirePrefs().edit().putBoolean(KEY_SYNC_INITIALIZED, value).apply()
    }

    /** Order ids already seen on this device — used to detect brand-new orders for notifications. */
    fun loadKnownOrderIds(): Set<String> {
        val raw = requirePrefs().getString(KEY_KNOWN_ORDER_IDS, null) ?: return emptySet()
        return runCatching {
            json.decodeFromString(ListSerializer(String.serializer()), raw).toSet()
        }.getOrDefault(emptySet())
    }

    fun saveKnownOrderIds(value: Set<String>) {
        requirePrefs().edit().putString(
            KEY_KNOWN_ORDER_IDS,
            json.encodeToString(ListSerializer(String.serializer()), value.toList()),
        ).apply()
    }

    // ---------- Firebase push token ----------

    /** This device's Firebase Cloud Messaging token (rotates rarely). */
    fun loadFcmToken(): String? = requirePrefs().getString(KEY_FCM_TOKEN, null)

    fun saveFcmToken(value: String) {
        requirePrefs().edit().putString(KEY_FCM_TOKEN, value).apply()
    }

    // ---------- Internals ----------

    private fun <T> loadList(key: String, serializer: kotlinx.serialization.KSerializer<T>): List<T> {
        val raw = requirePrefs().getString(key, null) ?: return emptyList()
        return runCatching { json.decodeFromString(ListSerializer(serializer), raw) }.getOrDefault(emptyList())
    }

    private fun <T> saveList(key: String, value: List<T>, serializer: kotlinx.serialization.KSerializer<T>) {
        requirePrefs().edit()
            .putString(key, json.encodeToString(ListSerializer(serializer), value))
            .apply()
    }
}
