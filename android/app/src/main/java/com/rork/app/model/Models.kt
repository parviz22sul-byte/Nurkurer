package com.rork.app.model

import kotlinx.serialization.Serializable
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Available user roles inside the app. */
@Serializable
enum class Role { SENDER, COURIER, ADMIN }

/** Supported languages. */
@Serializable
enum class Language(val code: String, val label: String) {
    RU("ru", "Русский"),
    TJ("tj", "Тоҷикӣ"),
    UZ("uz", "Oʻzbekcha"),
}

/** Delivery tariff chosen by the sender when creating an order. */
@Serializable
enum class Tariff(val price: Int) {
    WALK(25),
    AUTO(30),
}

/** Courier's transport type — chosen at registration, shown to the sender. */
@Serializable
enum class TransportType(val emoji: String) {
    WALK("🚶"),
    AUTO("🚗"),
}

/** Full lifecycle of an order. */
@Serializable
enum class OrderStatus {
    SEARCHING,     // Новый — заказ создан, курьер ещё не взял его
    FOUND,         // Принят курьером — курьер взял заказ
    GOING,         // Курьер едет к отправителю
    PICKED_UP,     // Заказ забран
    IN_TRANSIT,    // В пути — заказ доставляется получателю
    DELIVERED,     // Доставлен — заказ успешно завершён
    COMPLETED,     // Завершён (в архиве)
    CANCELLED,     // Отменён
}

@Serializable
enum class VerificationStatus {
    NOT_STARTED,   // Не пройдена
    PENDING,       // На проверке
    APPROVED,      // Подтверждена
    REJECTED,      // Отклонена
}

@Serializable
enum class CancelReason(val key: String) {
    ADDRESS("cancel_address"),
    OTHER("cancel_other"),
}

@Serializable
data class User(
    val id: String,
    val role: Role,
    val name: String,
    val phone: String,
    val passcode: String,
    val language: Language = Language.RU,
    // courier extras
    val age: Int? = null,
    val address: String? = null,
    val whatsapp: String? = null,
    val telegram: String? = null,
    val verification: VerificationStatus = VerificationStatus.NOT_STARTED,
    val online: Boolean = false,
    val lastActiveAt: Long = 0,
    val balance: Double = 0.0,
    val debt: Double = 0.0,
    val rating: Double = 5.0,
    val photoUrl: String? = null,
    val passportUrl: String? = null,
    val passportFrontUrl: String? = null,
    val passportBackUrl: String? = null,
    val selfieWithPassportUrl: String? = null,
    val transportType: TransportType? = null,
    val verificationSubmittedAt: Long? = null,
    val verificationRejectionReason: String? = null,
    // sender contact info required before first order
    val workPhone: String? = null,
    // temporary block (admin can block a courier for a period)
    val isBlocked: Boolean = false,
    val blockedUntil: Long = 0L,
    val blockReason: String? = null,
    val blockedAt: Long = 0L,
    // acceptance of the unified offer agreement (Договор-оферта)
    val offerAcceptedAt: Long? = null,
    val offerAcceptedVersion: String? = null,
    // account deletion request — the account itself is deleted only after the admin approves
    val deletionRequestedAt: Long? = null,
)

@Serializable
data class Order(
    val id: String,
    val number: String,
    val senderId: String,
    val senderName: String,
    val senderPhone: String,
    val recipientPhone: String = "",
    val fromAddress: String,
    val toAddress: String,
    val description: String,
    val weight: String,
    val tariff: Tariff,
    val note: String = "",
    val photoUrl: String? = null,
    val status: OrderStatus = OrderStatus.SEARCHING,
    val courierId: String? = null,
    val courierName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val takenAt: Long? = null,
    val cancelReason: CancelReason? = null,
    val cancelReasonText: String = "",
    val deleted: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val recipientName: String = "",
    // courier live position, 0f..1f progress along route
    val courierProgress: Float = 0f,
    // geo coordinates for Yandex.Maps integration (Dushanbe center by default)
    val fromLat: Double = DUSHANBE_LAT,
    val fromLng: Double = DUSHANBE_LNG,
    val toLat: Double = DUSHANBE_LAT,
    val toLng: Double = DUSHANBE_LNG,
    // optional courier live position (simulated from progress)
    val courierLat: Double = DUSHANBE_LAT,
    val courierLng: Double = DUSHANBE_LNG,
    // courier's starting position when they took the order (before heading to pickup)
    val courierStartLat: Double = DUSHANBE_LAT,
    val courierStartLng: Double = DUSHANBE_LNG,
    // timestamp when the courier manually completed the order (moved to archive)
    val completedAt: Long? = null,
    // timestamp when the courier cancelled the order (for daily cancellation counting)
    val courierCancelledAt: Long? = null,
    // if non-null, this order is part of a multi-order with this ID
    val multiOrderId: String? = null,
)

/** Default Dushanbe coordinates. */
const val DUSHANBE_LAT = 38.5357
const val DUSHANBE_LNG = 68.7791

/** Fixed price per delivery inside a multi-order (somonis). */
const val MULTI_ORDER_PRICE = 25

/** Lifecycle of a multi-order container. */
@Serializable
enum class MultiOrderStatus {
    SEARCHING,      // looking for courier
    IN_PROGRESS,    // courier assigned, delivering sub-orders
    COMPLETED,      // all sub-orders are delivered or cancelled
}

/** A multi-order groups several deliveries from the same pickup location.
 * One courier takes the entire multi-order and delivers each sub-order independently. */
@Serializable
data class MultiOrder(
    val id: String,
    val number: String,
    val senderId: String,
    val senderName: String,
    val senderPhone: String,
    val fromAddress: String,
    val fromLat: Double = DUSHANBE_LAT,
    val fromLng: Double = DUSHANBE_LNG,
    val orderIds: List<String> = emptyList(),
    val pricePerOrder: Int = MULTI_ORDER_PRICE,
    val courierId: String? = null,
    val courierName: String? = null,
    val status: MultiOrderStatus = MultiOrderStatus.SEARCHING,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Payment method for an order. */
@Serializable
enum class PaymentMethod(val key: String) {
    CASH("payment_cash"),
    CARD("payment_card"),
}

/** A single entry in the order's action history timeline. */
@Serializable
data class OrderHistoryEntry(
    val id: String,
    val orderId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionKey: String,
    val details: String = "",
    val actorName: String = "",
    val actorRole: Role = Role.SENDER,
)

/** Popular Dushanbe locations for quick pickup/dropoff selection. */
val DUSHANBE_PLACES: List<Pair<String, Pair<Double, Double>>> = listOf(
    "Центр города (площадь Дусти)" to (38.5357 to 68.7791),
    "ТЦ Корвон" to (38.5703 to 68.7786),
    "ТЦ Садбарг" to (38.5619 to 68.7736),
    "ТЦ Пойтахт" to (38.5792 to 68.7864),
    "Рынок Корвон" to (38.5703 to 68.7867),
    "Рынок Султони Кабир" to (38.5336 to 68.7686),
    "Автовокзал Суғд" to (38.5579 to 68.7722),
    "Ж/Д Вокзал" to (38.5564 to 68.7756),
    "Аэропорт" to (38.5433 to 68.8250),
    "Университет (ТНУ)" to (38.5603 to 68.7636),
    "Парк Исмоили Сомони" to (38.5611 to 68.7792),
    "Больница Исмоили Сомони" to (38.5711 to 68.7811),
)

@Serializable
data class ChatMessage(
    val id: String,
    val threadId: String,   // userId of the sender/courier talking to support
    val fromAdmin: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val readByAdmin: Boolean = false,
)

/** A message in the per-order chat between the sender and the assigned courier. */
@Serializable
data class OrderChatMessage(
    val id: String,
    val orderId: String,
    val fromUserId: String,
    val fromRole: Role,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Serializable
enum class PaymentStatus {
    PENDING,   // На проверке
    APPROVED,  // Одобрено
    REJECTED,  // Отклонено
}

@Serializable
data class TopUp(
    val id: String,
    val courierId: String,
    val courierName: String,
    val amount: Double,
    val proofUrl: String?,
    val approved: Boolean = false,
    val status: PaymentStatus = PaymentStatus.PENDING,
    val approvedAmount: Double = 0.0,
    val rejectionReason: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
    val reviewedBy: String? = null,
)

@Serializable
data class AppNotification(
    val id: String,
    val userId: String,
    val titleKey: String,
    val timestamp: Long = System.currentTimeMillis(),
    val read: Boolean = false,
)

/** Type of admin notification, determines the icon and deep-link target. */
@Serializable
enum class AdminNotificationType {
    SUPPORT_COURIER,       // New support message from a courier
    SUPPORT_SENDER,        // New support message from a sender
    PAYMENT,               // New debt payment submitted by a courier
    VERIFICATION,          // New verification request from a courier
    ORDER_CREATED,         // New order created by a sender
    ORDER_TAKEN,           // Courier took an order
    ORDER_CANCELLED,       // Courier cancelled an order
    ORDER_DELIVERED,       // Order completed/delivered
    DELETE_REQUEST,        // Sender/courier asked to delete their account (admin must approve)
}

/** A unified notification shown to the admin. Each one is clickable and deep-links
 * to the relevant screen (payment detail, verification, order detail, support chat).
 * The `targetId` holds the entity to open: topUpId, courierId, orderId, or threadId. */
@Serializable
data class AdminNotification(
    val id: String,
    val type: AdminNotificationType,
    val titleKey: String,
    val body: String = "",
    val targetId: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val read: Boolean = false,
)

/** Social media links managed by admin, shown on sender and courier home screens.
 * Each role gets its own set of Instagram / Telegram / WhatsApp links.
 * Empty string means the link is not set — the corresponding button is hidden. */
@Serializable
data class SocialLinks(
    val senderInstagram: String = "",
    val senderTelegram: String = "",
    val senderWhatsapp: String = "",
    val courierInstagram: String = "",
    val courierTelegram: String = "",
    val courierWhatsapp: String = "",
)

/** Admin-managed payment details (card number + bank name) shown to couriers on the top-up screen. */
@Serializable
data class PaymentSettings(
    val cardNumber: String = "8600 1234 5678 9012",
    val bankName: String = "«Нур Доставка»",
)

/** Financial transaction record for courier balance history. */
@Serializable
data class Transaction(
    val id: String,
    val courierId: String,
    val type: TransactionType,
    val amount: Double,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

@Serializable
enum class TransactionType {
    TOPUP,          // Пополнение
    COMMISSION,     // Списание за заказ
    REJECTED,       // Отклонённый платёж
}

/** Great-circle distance between two geo points in kilometers. */
fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}

/** Estimated travel time in minutes for a given tariff.
 *  Walk courier ~4.5 km/h, auto courier ~22 km/h in Dushanbe traffic. */
fun estimateEtaMinutes(distanceKm: Double, tariff: Tariff): Int {
    val speedKmh = if (tariff == Tariff.WALK) 4.5 else 22.0
    return ((distanceKm / speedKmh) * 60).toInt().coerceAtLeast(1)
}
