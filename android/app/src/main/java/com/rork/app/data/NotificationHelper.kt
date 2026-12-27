package com.rork.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.rork.app.MainActivity
import com.rork.app.R
import com.rork.app.i18n.Translator
import com.rork.app.model.Language

/**
 * Posts system (push-style) notifications telling couriers that a new order
 * appeared in the app. Notifications are fired on the device where the order
 * is created and show up even when the app is in the background; tapping the
 * notification opens the app.
 */
object NotificationHelper {

    private const val CHANNEL_NEW_ORDERS = "new_orders"
    private const val NOTIFICATION_ID_NEW_ORDER = 1001

    /** Notifies that a new order is waiting in the app: "come in and pick it up". */
    fun notifyNewOrder(context: Context, language: Language) {
        val t = Translator(language)
        notifyNewOrder(context, t["push_new_order_title"], t["push_new_order_text"])
    }

    /** Posts a new-order notification with explicit (already localized) text — used by FCM pushes. */
    fun notifyNewOrder(context: Context, title: String, text: String) {
        if (!hasNotificationPermission(context)) return
        runCatching {
            createChannel(context, title)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_NEW_ORDERS)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_NEW_ORDER, notification)
        }
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

    private fun createChannel(context: Context, channelName: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_NEW_ORDERS) != null) return
        val channel = NotificationChannel(
            CHANNEL_NEW_ORDERS,
            channelName,
            NotificationManager.IMPORTANCE_HIGH,
        )
        manager.createNotificationChannel(channel)
    }
}
