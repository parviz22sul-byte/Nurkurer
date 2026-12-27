package com.rork.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rork.app.i18n.LocalTranslator
import com.rork.app.ui.theme.Brand

/**
 * Заглушка вместо интерактивной карты (владелец отключил карту до появления
 * рабочей версии): везде, где раньше была карта, показывается «Карта скоро
 * будет работать». Поиск адреса при этом продолжает работать.
 */
@Composable
fun MapComingSoonBox(modifier: Modifier = Modifier, showHint: Boolean = true) {
    val t = LocalTranslator.current
    Box(
        modifier
            // Тонкий синий свет по краям: мягкое внешнее свечение + яркая линия
            .border(6.dp, Brand.Blue.copy(alpha = 0.10f))
            .border(1.dp, Brand.Blue.copy(alpha = 0.55f))
            .background(
                Brush.linearGradient(
                    listOf(Brand.NavyDeep, Brand.NavyDeep.copy(alpha = 0.92f)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(Brand.Amber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.LocationOn, null, tint = Brand.Amber, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                t["map_coming_soon"],
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            if (showHint) {
                Spacer(Modifier.height(4.dp))
                Text(
                    t["map_coming_soon_sub"],
                    style = MaterialTheme.typography.bodySmall,
                    color = Brand.InkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
