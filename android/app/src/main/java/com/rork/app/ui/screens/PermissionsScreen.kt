package com.rork.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.rork.app.i18n.LocalTranslator
import com.rork.app.ui.theme.Brand

/** One logical permission the app asks for: notifications, camera or location. */
private data class PermissionCard(
    val icon: ImageVector,
    val titleKey: String,
    val descKey: String,
    val permissions: List<String>,
)

/**
 * Post-login permissions gate for senders and couriers. Asks once for
 * notifications (new orders). Shown once per user; "Continue" always works,
 * and a permanently denied permission can be granted from the phone settings.
 */
@Composable
fun PermissionsScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val t = LocalTranslator.current

    val cards = remember {
        listOf(
            PermissionCard(
                Icons.Filled.Notifications,
                "permission_notifications_title",
                "permission_notifications_desc",
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    emptyList()
                },
            ),
        )
    }

    // Bump to re-evaluate permission states (after a request or returning from settings).
    var refreshKey by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshKey++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { refreshKey++ }
    // Which cards already showed the system dialog at least once.
    val requested = remember { mutableStateMapOf<String, Boolean>() }

    fun isGranted(permissions: List<String>): Boolean =
        permissions.isEmpty() || permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    // remember(refreshKey) makes the permission states re-evaluate whenever the
    // refresh key bumps (dialog result or ON_RESUME after returning from settings).
    // Without reading refreshKey here, Compose never recomposes and the screen
    // stays stale after the user grants the permission.
    val grantedStates = remember(refreshKey) { cards.map { isGranted(it.permissions) } }
    val allGranted = grantedStates.all { it }

    fun openAppSettings() {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        }
    }

    fun requestCard(card: PermissionCard) {
        val pending = card.permissions.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (pending.isEmpty()) return
        val activity = context as? android.app.Activity
        val showRationale = pending.any {
            activity?.shouldShowRequestPermissionRationale(it) == true
        }
        if (requested[card.titleKey] == true && !showRationale) {
            // System dialog is no longer shown for this permission — guide to settings.
            openAppSettings()
        } else {
            requested[card.titleKey] = true
            launcher.launch(pending.toTypedArray())
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brand.NavyDeep)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brand.Blue.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Security, null, tint = Brand.Blue, modifier = Modifier.size(28.dp)) }
        Spacer(Modifier.height(16.dp))
        Text(
            t["permissions_title"],
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            t["permissions_subtitle"],
            style = MaterialTheme.typography.bodyMedium,
            color = Brand.InkSoft,
        )
        Spacer(Modifier.height(24.dp))
        cards.forEachIndexed { index, card ->
            PermissionCardRow(
                card = card,
                granted = grantedStates[index],
                onAllow = { requestCard(card) },
            )
            Spacer(Modifier.height(12.dp))
        }
        if (!allGranted) {
            Spacer(Modifier.height(8.dp))
            Text(
                t["permission_warning"],
                style = MaterialTheme.typography.bodySmall,
                color = Brand.InkSoft,
            )
        }
        Spacer(Modifier.height(24.dp))
        // «Продолжить» активна только после выдачи уведомлений: пока не выдано —
        // серая и при нажатии подсказывает выдать разрешение. Сразу после
        // «Разрешить» в системном диалоге карточка показывает «Разрешено»,
        // предупреждение исчезает и кнопка становится синей и рабочей.
        Button(
            onClick = {
                if (allGranted) {
                    onDone()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        t["permission_continue_blocked"],
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (allGranted) Brand.Blue else Brand.InkMuted.copy(alpha = 0.4f),
            ),
        ) {
            Text(t["permission_continue"], fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PermissionCardRow(
    card: PermissionCard,
    granted: Boolean,
    onAllow: () -> Unit,
) {
    val t = LocalTranslator.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brand.NavyMist)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brand.Blue.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) { Icon(card.icon, null, tint = Brand.Blue, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t[card.titleKey],
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Text(
                t[card.descKey],
                style = MaterialTheme.typography.bodySmall,
                color = Brand.InkSoft,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.CheckCircle,
                    null,
                    tint = Brand.Success,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    t["permission_granted"],
                    style = MaterialTheme.typography.labelMedium,
                    color = Brand.Success,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            Button(
                onClick = onAllow,
                shape = RoundedCornerShape(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 14.dp,
                    vertical = 8.dp,
                ),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Blue),
            ) {
                Text(t["permission_allow"], style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
