package com.rork.app.ui

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * In-app Yandex Maps preview using a WebView that loads the real Yandex Maps
 * mobile page. This gives a Yandex-Taxi / Yandex-Dostavka style map inside
 * the app — with real streets, markers, and routes — without requiring an
 * API key or switching to an external app.
 *
 * The URL is built by [yandexMapUrl] helpers below.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppYandexMap(
    url: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val webViewRef = remember { WebView(context) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    mediaPlaybackRequiresUserGesture = false
                    // Use a generic Chrome desktop user agent so Yandex Maps serves the
                    // web map and does not try to redirect to the native yandexmaps:// app.
                    userAgentString =
                        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        val uri = request.url
                        return when {
                            // Stay in the WebView for normal https navigation.
                            uri.scheme == "https" || uri.scheme == "http" -> false
                            // Yandex sometimes redirects to intent:// to open the native app.
                            // Ignore the intent and try to load the fallback URL if present.
                            uri.scheme == "intent" -> {
                                val fallback = uri.getQueryParameter("S.browser_fallback_url")
                                if (!fallback.isNullOrBlank()) {
                                    view.loadUrl(fallback)
                                }
                                true
                            }
                            // For any other custom scheme, ignore it so the user stays in-app.
                            else -> true
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // Yandex Maps sometimes injects an intent redirect via JS/meta refresh.
                        // Try to strip any top-level intent navigation that may have been queued.
                        view?.evaluateJavascript(
                            """
                            (function() {
                                var metas = document.querySelectorAll('meta[http-equiv="refresh"]');
                                for (var i = 0; i < metas.length; i++) {
                                    var content = metas[i].getAttribute('content') || '';
                                    if (content.indexOf('intent://') !== -1 || content.indexOf('yandexmaps://') !== -1) {
                                        metas[i].remove();
                                    }
                                }
                                var links = document.querySelectorAll('a[href^="intent://"], a[href^="yandexmaps://"]');
                                for (var i = 0; i < links.length; i++) { links[i].remove(); }
                            })();
                            """.trimIndent(),
                            null,
                        )
                    }
                }
                webChromeClient = WebChromeClient()
                // Prevent the parent Compose scroll from stealing map gestures.
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE -> {
                            (v.parent as? ViewGroup)?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> {
                            (v.parent as? ViewGroup)?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }
                loadUrl(url)
            }
        },
        update = { web ->
            if (web.url != url) web.loadUrl(url)
        },
    )
}

/**
 * Build a Yandex Maps URL that shows a single point with a marker.
 * Yandex uses lng,lat order for `ll` and `pt` parameters.
 */
fun yandexPointUrl(lat: Double, lng: Double, label: String? = null, zoom: Int = 16): String {
    val pt = "$lng,$lat,pm2rdm"
    return "https://yandex.uz/maps/?ll=$lng%2C$lat&z=$zoom&pt=$pt&lang=ru_RU"
}

/**
 * Build a Yandex Maps URL showing two markers (start + end) with a route.
 * rtext uses lat,lng order. rtype=mt = public transport, auto = car.
 */
fun yandexRouteUrl(
    fromLat: Double, fromLng: Double,
    toLat: Double, toLng: Double,
    byPublicTransport: Boolean = true,
    zoom: Int = 13,
): String {
    val rtype = if (byPublicTransport) "mt" else "auto"
    // Center between the two points
    val centerLat = (fromLat + toLat) / 2
    val centerLng = (fromLng + toLng) / 2
    val pt = "$fromLng,$fromLat,pm2rdm~$toLng,$toLat,pm2gnm"
    return "https://yandex.uz/maps/?ll=$centerLng%2C$centerLat&z=$zoom&pt=$pt&rtext=$fromLat%2C$fromLng~$toLat%2C$toLng&rtype=$rtype&lang=ru_RU"
}

/**
 * Yandex Maps URL centered on Dushanbe with a search query pre-filled.
 * The user sees real Yandex search results inside the in-app WebView map.
 */
fun yandexSearchUrl(query: String, lat: Double = 38.5357, lng: Double = 68.7791, zoom: Int = 12): String {
    val q = android.net.Uri.encode(query)
    return "https://yandex.uz/maps/?ll=$lng%2C$lat&z=$zoom&text=$q&lang=ru_RU"
}

/**
 * Three markers: courier (live), pickup, dropoff — used in the sender's
 * tracking view so they can see the courier relative to both points.
 */
fun yandexTrackingUrl(
    courierLat: Double, courierLng: Double,
    fromLat: Double, fromLng: Double,
    toLat: Double, toLng: Double,
    zoom: Int = 13,
): String {
    val centerLat = (courierLat + fromLat + toLat) / 3
    val centerLng = (courierLng + fromLng + toLng) / 3
    // courier = orange person, pickup = red, dropoff = green
    val pt = "$courierLng,$courierLat,pm2orl~$fromLng,$fromLat,pm2rdm~$toLng,$toLat,pm2gnm"
    val rtext = "$courierLat,$courierLng~$fromLat,$fromLng~$toLat,$toLng"
    return "https://yandex.uz/maps/?ll=$centerLng%2C$centerLat&z=$zoom&pt=$pt&rtext=$rtext&rtype=auto&lang=ru_RU"
}
