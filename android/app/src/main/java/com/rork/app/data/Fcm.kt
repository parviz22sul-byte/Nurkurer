package com.rork.app.data

import com.google.firebase.messaging.FirebaseMessaging

/**
 * Thin wrapper around Firebase Cloud Messaging so the rest of the app builds
 * and runs even before the Firebase project (google-services.json) is
 * connected: every Firebase call is guarded and silently does nothing then.
 */
object Fcm {

    /**
     * Fetches the device push token in the background. Calls [onChanged] when
     * the token is new or rotated so the caller can push it to the cloud.
     */
    fun ensureToken(onChanged: () -> Unit) {
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                runCatching {
                    if (token.isNotBlank() && token != AppStore.loadFcmToken()) {
                        AppStore.saveFcmToken(token)
                        onChanged()
                    }
                }
            }
        }
    }
}
