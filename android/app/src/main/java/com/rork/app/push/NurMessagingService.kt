package com.rork.app.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.rork.app.data.AppStore
import com.rork.app.data.NotificationHelper

/**
 * Receives Firebase Cloud Messaging pushes about new orders.
 *
 * The Supabase `sync` edge function sends a localized notification payload
 * whenever an order created on another device reaches the cloud, so couriers
 * hear about new orders even when the app is fully closed.
 */
class NurMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        // The service can be started by a push before any Activity exists —
        // make sure persistent storage is ready, then keep the fresh token.
        runCatching {
            AppStore.init(this)
            AppStore.saveFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val text = message.notification?.body ?: message.data["text"] ?: return
        runCatching {
            AppStore.init(this)
            NotificationHelper.notifyNewOrder(this, title, text)
        }
    }
}
