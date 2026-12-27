package com.rork.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Helpers for integrating with Yandex.Maps.
 *
 * Uses Yandex.Maps URI scheme `yandexmaps://` when available, falling back to
 * the HTTPS web version. Routes can be built with public transport (buses)
 * via `rtype=mt`, which matches the user's request to see buses between
 * courier and pickup/dropoff points.
 */
object YandexMaps {

    /** Opens Yandex.Maps centered on a single point with an optional label. */
    fun openPoint(context: Context, lat: Double, lng: Double, label: String? = null) {
        val text = if (label != null) "&text=${Uri.encode(label)}" else ""
        // Try native app first, then fall back to web.
        val native = Uri.parse("yandexmaps://maps.yandex.com/?pt=$lng,$lat&z=16$text")
        val web = Uri.parse("https://yandex.uz/maps/?ll=$lng%2C$lat&z=16$text")
        launch(context, native, web)
    }

    /**
     * Opens Yandex.Maps with a route from [fromLat],[fromLng] to [toLat],[toLng].
     * When [byPublicTransport] is true, Yandex.Maps builds a public transport
     * route (buses/trolleybuses) — the main way couriers move around Dushanbe.
     */
    fun openRoute(
        context: Context,
        fromLat: Double, fromLng: Double,
        toLat: Double, toLng: Double,
        byPublicTransport: Boolean = true,
    ) {
        val rtype = if (byPublicTransport) "mt" else "auto"
        val rtext = "$fromLat,$fromLng~$toLat,$toLng"
        val native = Uri.parse("yandexmaps://maps.yandex.com/?rtext=$rtext&rtype=$rtype")
        val web = Uri.parse("https://yandex.uz/maps/?rtext=$rtext&rtype=$rtype")
        launch(context, native, web)
    }

    /**
     * Opens Yandex.Maps focused on a searched text (address / place name) so the
     * user can pick a location visually. Used in the create-order flow.
     */
    fun openSearch(context: Context, query: String) {
        val q = Uri.encode(query)
        val native = Uri.parse("yandexmaps://maps.yandex.com/?text=$q")
        val web = Uri.parse("https://yandex.uz/maps/?text=$q")
        launch(context, native, web)
    }

    private fun launch(context: Context, primary: Uri, fallback: Uri) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, primary).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, fallback).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
        }
    }
}
