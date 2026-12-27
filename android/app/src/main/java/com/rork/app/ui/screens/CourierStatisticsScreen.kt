package com.rork.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.OrderStatus
import com.rork.app.model.User
import com.rork.app.ui.formatMoney
import com.rork.app.ui.components.NurCard
import com.rork.app.ui.theme.Brand
import java.util.concurrent.TimeUnit

@Composable
fun CourierStatisticsScreen(vm: AppViewModel, user: User) {
    val t = LocalTranslator.current
    val orders by vm.orders.collectAsStateSafe()
    val completed = orders.filter { it.courierId == user.id && it.status == OrderStatus.COMPLETED }

    val totalEarnings = completed.sumOf { it.tariff.price.toDouble() }
    val totalCommission = completed.size * AppViewModel.FIXED_COMMISSION
    val netIncome = totalEarnings - totalCommission
    val deliveriesCount = completed.size

    val now = System.currentTimeMillis()
    val oneDay = TimeUnit.DAYS.toMillis(1)
    val oneWeek = TimeUnit.DAYS.toMillis(7)
    val oneMonth = TimeUnit.DAYS.toMillis(30)

    val dayOrders = completed.filter { (it.completedAt ?: 0) >= now - oneDay }
    val weekOrders = completed.filter { (it.completedAt ?: 0) >= now - oneWeek }
    val monthOrders = completed.filter { (it.completedAt ?: 0) >= now - oneMonth }

    val dayIncome = dayOrders.sumOf { it.tariff.price.toDouble() } - dayOrders.size * AppViewModel.FIXED_COMMISSION
    val weekIncome = weekOrders.sumOf { it.tariff.price.toDouble() } - weekOrders.size * AppViewModel.FIXED_COMMISSION
    val monthIncome = monthOrders.sumOf { it.tariff.price.toDouble() } - monthOrders.size * AppViewModel.FIXED_COMMISSION

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(t["statistics"], style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "${t["deliveries_count"]}: $deliveriesCount",
            style = MaterialTheme.typography.bodyMedium,
            color = Brand.InkSoft,
        )
        Spacer(Modifier.height(16.dp))

        // Summary card
        NurCard {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatColumn(t["income"], formatMoney(totalEarnings), Brand.Success)
                    StatColumn(t["commission"], formatMoney(totalCommission), Brand.Danger)
                    StatColumn(t["net_income"], formatMoney(netIncome), Brand.Blue)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // Period stats
        Text(t["income_by_period"], style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBox(t["income_day"], formatMoney(dayIncome), Modifier.weight(1f))
            StatBox(t["income_week"], formatMoney(weekIncome), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatBox(t["income_month"], formatMoney(monthIncome), Modifier.weight(1f))
            StatBox(t["deliveries_count"], "$deliveriesCount", Modifier.weight(1f))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatColumn(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
    }
}
