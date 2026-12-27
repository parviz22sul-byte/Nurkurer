package com.rork.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.DUSHANBE_LAT
import com.rork.app.model.DUSHANBE_LNG
import com.rork.app.model.DUSHANBE_PLACES
import com.rork.app.ui.MapComingSoonBox
import com.rork.app.ui.components.AmberGradient
import com.rork.app.ui.components.RussianTextField
import com.rork.app.ui.theme.Brand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray

/**
 * Full-screen address picker — Yandex Go style.
 *
 * 1. User types a place name (e.g. "Корвон") into the search bar.
 * 2. Popular Dushanbe places + live geocoder results appear as a list.
 * 3. Tapping a place selects it; the bottom bar shows the chosen address.
 * 4. Green check button at the bottom confirms the selected point.
 *
 * Интерактивная карта временно отключена (по решению владельца): вместо неё
 * заглушка «Карта скоро будет работать», поиск адреса продолжает работать.
 */
@Composable
fun MapPickerScreen(
    title: String,
    initialQuery: String = "",
    initialLat: Double = DUSHANBE_LAT,
    initialLng: Double = DUSHANBE_LNG,
    onConfirm: (address: String, lat: Double, lng: Double) -> Unit,
    onBack: () -> Unit,
) {
    val t = LocalTranslator.current

    var query by remember { mutableStateOf(initialQuery) }
    var selectedName by remember { mutableStateOf(if (initialQuery.isNotBlank()) initialQuery else "") }
    var selectedLat by remember { mutableStateOf(initialLat) }
    var selectedLng by remember { mutableStateOf(initialLng) }
    var hasSelection by remember { mutableStateOf(initialQuery.isNotBlank()) }
    var listVisible by remember { mutableStateOf(false) }
    var isResolving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // RussianTextField handles auto-focus when initialQuery is blank.

    // Filtered popular places matching the query (case-insensitive, matches both ru names)
    val localPlaces = remember(query) {
        if (query.isBlank()) {
            emptyList()
        } else {
            DUSHANBE_PLACES.filter { (name, _) ->
                name.contains(query.trim(), ignoreCase = true)
            }.map { (name, coords) -> PlaceResult(name, coords.first, coords.second) }
        }
    }

    // Настоящий геокодер (OpenStreetMap, бесплатно): находит любые адреса,
    // например «рынок Корвон», с координатами. Debounce 500 мс между запросами.
    val remotePlaces by produceState<List<PlaceResult>>(emptyList(), query) {
        val q = query.trim()
        if (q.length < 3) {
            value = emptyList()
            return@produceState
        }
        delay(500)
        value = withContext(Dispatchers.IO) {
            runCatching { geocodeQuery(q) }.getOrDefault(emptyList())
        }
    }

    // Сначала популярные места, затем результаты поиска без дублей.
    val results = remember(localPlaces, remotePlaces) {
        (localPlaces + remotePlaces.filter { remote ->
            localPlaces.none { it.name.equals(remote.name, ignoreCase = true) }
        }).distinctBy { it.name.lowercase() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brand.Cloud)
            .imePadding(),
    ) {
        // Карта временно отключена — заглушка «скоро» на весь экран
        MapComingSoonBox(modifier = Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Search bar (floating over the map)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brand.Surface)
                    .border(1.dp, Brand.Line, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Brand.Ink, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(Brand.SurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    RussianTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            listVisible = it.isNotBlank()
                            hasSelection = false
                        },
                        label = title,
                        singleLine = true,
                        imeAction = ImeAction.Search,
                        requestFocus = initialQuery.isBlank(),
                        onImeAction = { listVisible = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Results list — popular places + live address search (floating over the map)
            AnimatedVisibility(visible = listVisible && results.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                LazyColumn(
                    Modifier
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brand.Surface)
                        .border(1.dp, Brand.Line, RoundedCornerShape(16.dp))
                        .padding(vertical = 6.dp),
                ) {
                    items(results) { place ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedName = place.name
                                    selectedLat = place.lat
                                    selectedLng = place.lng
                                    hasSelection = true
                                    query = place.name
                                    listVisible = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(CircleShape).background(Brand.Amber.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.LocationOn, null, tint = Brand.Amber, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(place.name, style = MaterialTheme.typography.bodyLarge, color = Brand.Ink, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))
        }

        // Bottom confirm bar — green check, shows selected address + confirms
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            if (hasSelection || query.isNotBlank()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brand.Surface)
                        .border(1.dp, Brand.Line, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.LocationOn, null, tint = Brand.Amber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (hasSelection) selectedName else query.trim(),
                        style = MaterialTheme.typography.titleSmall, color = Brand.Ink, fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val canConfirm = (hasSelection || query.isNotBlank()) && !isResolving
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (canConfirm) Brush.linearGradient(listOf(Brand.Success, Brand.Success.copy(alpha = 0.85f)))
                        else Brush.linearGradient(listOf(Brand.CloudDeep, Brand.CloudDeep)),
                    )
                    .clickable(enabled = canConfirm) {
                        if (hasSelection) {
                            onConfirm(selectedName.ifBlank { query }, selectedLat, selectedLng)
                        } else {
                            // Адрес набран, но не выбран из списка (поиск был внутри
                            // карты) — сами находим координаты и возвращаем результат.
                            val raw = query.trim()
                            isResolving = true
                            scope.launch {
                                val found = withContext(Dispatchers.IO) {
                                    geocodeQuery("$raw, Душанбе").firstOrNull()
                                        ?: geocodeQuery(raw).firstOrNull()
                                }
                                if (found != null) {
                                    onConfirm(found.name, found.lat, found.lng)
                                } else {
                                    val fallback = resolvePlaceCoordinates(raw)
                                    onConfirm(raw, fallback?.first ?: DUSHANBE_LAT, fallback?.second ?: DUSHANBE_LNG)
                                }
                                isResolving = false
                            }
                        }
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    if (isResolving) t["searching_address"] else t["confirm_point"],
                    style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Один выбираемый результат поиска на карте. */
private data class PlaceResult(val name: String, val lat: Double, val lng: Double)

/**
 * Бесплатный геокодер OpenStreetMap (Nominatim). Поиск смещён к Таджикистану
 * через viewbox, чтобы «Корвон» находил «Рынок Корвон, Душанбе». При любой
 * сетевой ошибке возвращается пустой список — локальный список мест работает.
 */
private fun geocodeQuery(query: String): List<PlaceResult> {
    val url = URL(
        "https://nominatim.openstreetmap.org/search?format=jsonv2&accept-language=ru&limit=8" +
            "&viewbox=66.8%2C40.8%2C75.2%2C36.4&q=" + URLEncoder.encode(query, "UTF-8"),
    )
    val conn = url.openConnection() as HttpURLConnection
    return try {
        conn.requestMethod = "GET"
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("User-Agent", "NurDostavka/1.1 (Android)")
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val arr = JSONArray(body)
        (0 until arr.length()).mapNotNull { i ->
            val item = arr.getJSONObject(i)
            val lat = item.optDouble("lat", Double.NaN)
            val lng = item.optDouble("lon", Double.NaN)
            if (lat.isNaN() || lng.isNaN()) {
                null
            } else {
                val short = item.optString("name").ifBlank {
                    item.optString("display_name").substringBefore(",")
                }
                PlaceResult(short, lat, lng)
            }
        }
    } finally {
        conn.disconnect()
    }
}
