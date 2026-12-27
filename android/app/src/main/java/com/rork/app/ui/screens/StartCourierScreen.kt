package com.rork.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rork.app.data.AppViewModel
import com.rork.app.data.VerificationService
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.OfferAgreement
import com.rork.app.model.User
import com.rork.app.ui.components.NurTextField
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.ensurePhonePrefix
import com.rork.app.ui.theme.Brand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StartCourierScreen(vm: AppViewModel, user: User, onDone: () -> Unit) {
    val t = LocalTranslator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val phone = remember(user.phone) { ensurePhonePrefix(user.phone) }
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var codeRequested by remember { mutableStateOf(false) }
    var botUrl by remember { mutableStateOf("https://t.me/NurKod_bot?start=verify") }
    var sentToTelegram by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(false) }
    // The unified offer must be (re-)accepted before the courier code can be requested.
    var offerAccepted by remember(user.id, user.offerAcceptedVersion) {
        mutableStateOf(user.offerAcceptedVersion == OfferAgreement.VERSION)
    }
    var showOffer by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            t["start_courier_title"],
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(24.dp))

        NurTextField(
            value = phone,
            onValueChange = {},
            label = t["start_courier_phone_label"],
            keyboardType = KeyboardType.Phone,
            leadingIcon = Icons.Filled.Phone,
            imeAction = ImeAction.Done,
        )
        Spacer(Modifier.height(20.dp))

        if (!codeRequested) {
            Text(
                t["start_courier_subtitle"],
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.InkSoft.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            OfferAcceptCheckbox(
                checked = offerAccepted,
                onCheckedChange = { offerAccepted = it; error = null },
                onOpenOffer = { showOffer = true },
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = if (loading) t["auth_loading"] else t["start_courier_next"],
                enabled = !loading,
                leadingIcon = Icons.Filled.Send,
            ) {
                if (!offerAccepted) {
                    error = t["offer_accept_required"]
                    return@PrimaryButton
                }
                if (user.offerAcceptedVersion != OfferAgreement.VERSION) {
                    vm.recordOfferAcceptance(phone)
                }
                loading = true
                scope.launch {
                    val response = VerificationService.requestCode(phone)
                    loading = false
                    botUrl = response.botUrl ?: botUrl
                    sentToTelegram = response.sent == "telegram"
                    codeRequested = true
                }
            }
        } else {
            Text(
                if (sentToTelegram) t["code_sent_telegram"] else t["start_courier_code_info"],
                style = MaterialTheme.typography.bodyMedium,
                color = if (sentToTelegram) Brand.Success else Brand.InkSoft.copy(alpha = 0.8f),
                fontWeight = if (sentToTelegram) FontWeight.SemiBold else null,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            NurTextField(
                value = code,
                onValueChange = { code = it.filter { c -> c.isDigit() }.take(9); error = null; verified = false },
                label = t["start_courier_code_hint"],
                keyboardType = KeyboardType.Number,
                leadingIcon = Icons.Filled.Lock,
                imeAction = ImeAction.Done,
            )
            if (!sentToTelegram) {
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = t["auth_open_telegram"],
                    gradient = Brush.linearGradient(listOf(Color(0xFF0088CC), Color(0xFF00A8E8))),
                    leadingIcon = Icons.Filled.Send,
                ) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(botUrl))) }
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = if (loading) t["auth_loading"] else t["start_courier_verify"],
                enabled = !loading && !verified,
                leadingIcon = Icons.Filled.Lock,
            ) {
                if (code.length < 4) {
                    error = t["auth_code_wrong"]
                    return@PrimaryButton
                }
                loading = true
                scope.launch {
                    val response = VerificationService.verifyCode(phone, code)
                    loading = false
                    if (response.valid) {
                        verified = true
                    } else if (response.error == "not_found") {
                        error = t["auth_code_not_sent"]
                    } else {
                        error = t["auth_code_wrong"]
                    }
                }
            }
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                error!!,
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Danger,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (verified) {
            Spacer(Modifier.height(12.dp))
            Text(
                t["auth_code_correct"],
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Success,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            LaunchedEffect(Unit) {
                delay(800)
                vm.becomeCourier()
                onDone()
            }
        }

        Spacer(Modifier.height(24.dp))
    }
    if (showOffer) {
        OfferAgreementScreen(onBack = { showOffer = false })
    }
    }
}
