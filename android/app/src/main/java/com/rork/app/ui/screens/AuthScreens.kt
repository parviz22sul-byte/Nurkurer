package com.rork.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.rork.app.R
import com.rork.app.data.AppViewModel
import com.rork.app.data.VerificationService
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.Language
import com.rork.app.ui.components.PrimaryButton
import com.rork.app.ui.components.NurTextField
import com.rork.app.ui.components.RussianTextField
import com.rork.app.ui.theme.Brand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed class AuthScreen {
    data object AuthSelection : AuthScreen()
    data class PhoneEntry(val mode: AuthMode) : AuthScreen()
    data class CodeEntry(
        val mode: AuthMode,
        val phone: String,
        val name: String,
        val botUrl: String,
        val sentToTelegram: Boolean = false,
    ) : AuthScreen()
    data class AdminSecondCode(val phone: String) : AuthScreen()
}

enum class AuthMode { LOGIN, REGISTER }

@Composable
fun AuthFlow(vm: AppViewModel) {
    var screen by remember { mutableStateOf<AuthScreen>(AuthScreen.AuthSelection) }
    var showOffer by remember { mutableStateOf(false) }
    val t = LocalTranslator.current

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Brand.NavyDeep, Brand.Navy, Brand.NavySoft)))
    ) {
        Box(
            Modifier
                .size(320.dp)
                .align(Alignment.TopEnd)
                .offset(x = 90.dp, y = (-90).dp)
                .background(Brush.radialGradient(listOf(Brand.Amber.copy(alpha = 0.12f), Color.Transparent))),
        )
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                (slideInHorizontally { it / 3 } + fadeIn(tween(250))) togetherWith
                    (slideOutHorizontally { -it / 3 } + fadeOut(tween(200)))
            },
            label = "auth",
        ) { target ->
            when (target) {
                is AuthScreen.AuthSelection -> AuthSelectionScreen(
                    onLogin = { screen = AuthScreen.PhoneEntry(AuthMode.LOGIN) },
                    onRegister = { screen = AuthScreen.PhoneEntry(AuthMode.REGISTER) },
                )
                is AuthScreen.PhoneEntry -> PhoneEntryScreen(
                    vm = vm,
                    mode = target.mode,
                    onBack = { screen = AuthScreen.AuthSelection },
                    onOpenOffer = { showOffer = true },
                    onCodeSent = { phone, name, botUrl, sentToTelegram ->
                        screen = AuthScreen.CodeEntry(target.mode, phone, name, botUrl, sentToTelegram)
                    },
                )
                is AuthScreen.CodeEntry -> CodeEntryScreen(
                    vm = vm,
                    mode = target.mode,
                    phone = target.phone,
                    botUrl = target.botUrl,
                    sentToTelegram = target.sentToTelegram,
                    onBack = { screen = AuthScreen.PhoneEntry(target.mode) },
                    onAdminSecondStep = { phone -> screen = AuthScreen.AdminSecondCode(phone) },
                    onVerified = {
                        if (target.mode == AuthMode.LOGIN) {
                            vm.loginByPhone(target.phone)
                        } else {
                            vm.registerSenderWithPhone(target.name, target.phone)
                        }
                    },
                )
                is AuthScreen.AdminSecondCode -> AdminSecondCodeScreen(
                    vm = vm,
                    phone = target.phone,
                    onBack = { screen = AuthScreen.CodeEntry(AuthMode.LOGIN, target.phone, "", "") },
                )
            }
        }

        // Переключатель языка — рисуем последним, чтобы он был поверх экрана
        // и его можно было нажать из любого места экрана входа.
        LanguageSelector(
            currentLanguage = t.language,
            onSelect = { vm.setLanguage(it) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp),
        )

        if (showOffer) {
            OfferAgreementScreen(onBack = { showOffer = false })
        }
    }
}

// ---------- Language Selector ----------

@Composable
private fun FlagCircle(language: Language, modifier: Modifier = Modifier, selected: Boolean = false) {
    Box(
        modifier
            .clip(CircleShape)
            .border(
                width = if (selected) 2.dp else 1.5.dp,
                color = if (selected) Brand.Amber else Color.White.copy(alpha = 0.25f),
                shape = CircleShape,
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bandH = h / 3f
            val colors = when (language) {
                Language.RU -> listOf(Color(0xFFFFFFFF), Color(0xFF0039A6), Color(0xFFD52B1E))
                Language.TJ -> listOf(Color(0xFFCC0000), Color(0xFFFFFFFF), Color(0xFF006600))
                Language.UZ -> listOf(Color(0xFF0099B5), Color(0xFFFFFFFF), Color(0xFF1EB53A))
            }
            drawRect(colors[0], topLeft = Offset(0f, 0f), size = Size(w, bandH))
            drawRect(colors[1], topLeft = Offset(0f, bandH), size = Size(w, bandH))
            drawRect(colors[2], topLeft = Offset(0f, bandH * 2), size = Size(w, bandH))
        }
    }
}

@Composable
internal fun LanguageSelector(
    currentLanguage: Language,
    onSelect: (Language) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Все три флага видны сразу — нажатие на флаг мгновенно меняет язык,
    // без выпадающего меню, которое могло не реагировать на нажатия.
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Language.entries.forEach { lang ->
            val selected = lang == currentLanguage
            Box(contentAlignment = Alignment.Center) {
                if (selected) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Brand.Amber.copy(alpha = 0.25f)),
                    )
                }
                FlagCircle(
                    language = lang,
                    selected = selected,
                    modifier = Modifier
                        .size(if (selected) 32.dp else 28.dp)
                        .clickable { onSelect(lang) },
                )
            }
        }
    }
}

// ---------- Brand Header ----------

@Composable
private fun BrandHeader(subtitle: String) {
    val t = LocalTranslator.current
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f, targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowAlpha",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Brand.Amber.copy(alpha = glowAlpha), Color.Transparent))),
            )
            Box(
                Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Brand.AmberGlow, Brand.Amber, Brand.AmberDeep)))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Send, null, tint = Brand.NavyDeep, modifier = Modifier.size(40.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(t["app_name"], style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.65f), textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
    }
}

// ---------- Auth Card Wrapper ----------

@Composable
private fun AuthCard(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val t = LocalTranslator.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(44.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t["back"], tint = Color.White) }
        }
        Spacer(Modifier.height(12.dp))
        BrandHeader(title)
        Spacer(Modifier.height(28.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Brand.Surface)
                .padding(24.dp),
        ) { content() }
    }
}

// ---------- Auth Selection Screen ----------

@Composable
private fun AuthSelectionScreen(onLogin: () -> Unit, onRegister: () -> Unit) {
    val t = LocalTranslator.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        BrandHeader(t["app_tagline"])
        Spacer(Modifier.height(16.dp))
        Image(
            painter = painterResource(id = R.drawable.hero_scooter_courier),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(160.dp),
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.height(24.dp))

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, Brand.Amber, RoundedCornerShape(18.dp))
                    .clickable(onClick = onLogin),
                contentAlignment = Alignment.Center,
            ) {
                Text(t["auth_login"], color = Brand.Amber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Brand.AmberGlow, Brand.Amber, Brand.AmberDeep)))
                    .clickable(onClick = onRegister),
                contentAlignment = Alignment.Center,
            ) {
                Text(t["auth_register"], color = Brand.NavyDeep, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(32.dp))
        Text(
            "Нур Доставка · Душанбе",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.4f),
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
        )
    }
}

// ---------- Phone Entry Screen (Login + Register) ----------

@Composable
private fun PhoneEntryScreen(
    vm: AppViewModel,
    mode: AuthMode,
    onBack: () -> Unit,
    onOpenOffer: () -> Unit,
    onCodeSent: (phone: String, name: String, botUrl: String, sentToTelegram: Boolean) -> Unit,
) {
    val t = LocalTranslator.current
    val scope = rememberCoroutineScope()
    var phone by remember { mutableStateOf("+992") }
    // Имя обязательно только при регистрации; при входе не спрашиваем.
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var offerAccepted by remember { mutableStateOf(false) }

    // The offer checkbox is mandatory for registration; for login it only
    // appears when the registered user has not accepted the current offer version yet.
    val needsOffer = mode == AuthMode.REGISTER || !vm.hasAcceptedCurrentOffer(phone)

    val title = if (mode == AuthMode.LOGIN) t["auth_login"] else t["auth_register"]
    val buttonText = if (mode == AuthMode.LOGIN) t["sign_in"] else t["continue"]

    AuthCard(title = title, onBack = onBack) {
        NurTextField(
            phone,
            { newValue ->
                phone = if (newValue.startsWith("+992")) newValue else "+992"
                error = null
            },
            t["phone"],
            keyboardType = KeyboardType.Phone,
            leadingIcon = Icons.Filled.Phone,
            imeAction = ImeAction.Next,
        )

        if (mode == AuthMode.REGISTER) {
            Spacer(Modifier.height(16.dp))
            RussianTextField(
                name,
                { name = it; error = null },
                t["name"],
                imeAction = ImeAction.Done,
            )
        }

        if (needsOffer) {
            Spacer(Modifier.height(16.dp))
            OfferAcceptCheckbox(
                checked = offerAccepted,
                onCheckedChange = { offerAccepted = it; error = null },
                onOpenOffer = onOpenOffer,
            )
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(error!!)
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(if (loading) t["auth_loading"] else buttonText) {
            if (loading) return@PrimaryButton
            if (phone.filter { it.isDigit() }.length < 12) {
                error = t["auth_phone_invalid"]
                return@PrimaryButton
            }

            val isAdminPhone = vm.isAdminPhone(phone)
            if (mode == AuthMode.REGISTER && name.trim().length < 2) {
                error = t["auth_enter_name"]
                return@PrimaryButton
            }
            if (mode == AuthMode.LOGIN && !isAdminPhone && !vm.isPhoneRegistered(phone)) {
                error = t["auth_account_not_found"]
                return@PrimaryButton
            }
            if (mode == AuthMode.REGISTER && !isAdminPhone && vm.isPhoneRegistered(phone)) {
                error = t["auth_account_exists"]
                return@PrimaryButton
            }

            if (needsOffer && !offerAccepted) {
                error = t["offer_accept_required"]
                return@PrimaryButton
            }
            if (needsOffer) vm.recordOfferAcceptance(phone)

            loading = true
            scope.launch {
                val response = VerificationService.requestCode(phone)
                loading = false
                // Always proceed to code entry — master code 0009 works locally.
                // Если чат Телеграм для номера уже известен — код отправлен
                // автоматически; иначе deep link открывает бота один раз.
                val botUrl = response.botUrl ?: "https://t.me/NurKod_bot?start=verify"
                onCodeSent(phone, name.trim(), botUrl, response.sent == "telegram")
            }
        }
    }
}

// ---------- Code Entry Screen ----------

@Composable
private fun CodeEntryScreen(
    vm: AppViewModel,
    mode: AuthMode,
    phone: String,
    botUrl: String,
    sentToTelegram: Boolean,
    onBack: () -> Unit,
    onAdminSecondStep: (String) -> Unit,
    onVerified: () -> Unit,
) {
    val t = LocalTranslator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(false) }

    AuthCard(title = t["auth_code_title"], onBack = onBack) {
        NurTextField(
            code,
            { code = it.filter { c -> c.isDigit() }.take(9); error = null; verified = false },
            t["auth_code_title"],
            keyboardType = KeyboardType.Number,
            leadingIcon = Icons.Filled.Lock,
            imeAction = ImeAction.Done,
        )

        Spacer(Modifier.height(16.dp))
        Text(
            if (sentToTelegram) t["code_sent_telegram"] else t["auth_code_hint"],
            style = MaterialTheme.typography.bodyMedium,
            color = if (sentToTelegram) Brand.Success else Brand.InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        if (!sentToTelegram) {
            Spacer(Modifier.height(16.dp))
            TelegramButton {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(botUrl))) }
            }
        }

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(error!!)
        }

        if (verified) {
            Spacer(Modifier.height(12.dp))
            SuccessBanner(t["auth_code_correct"])
            LaunchedEffect(Unit) {
                delay(1000)
                onVerified()
            }
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(if (loading) t["auth_loading"] else t["auth_verify"]) {
            if (loading || verified) return@PrimaryButton
            if (code.length < 4) {
                error = t["auth_code_wrong"]
                return@PrimaryButton
            }

            loading = true
            scope.launch {
                // Admin two-step flow: first code 777003955, then master code 0009.
                if (vm.isAdminPhone(phone)) {
                    loading = false
                    if (vm.verifyAdminFirstCode(code)) {
                        onAdminSecondStep(phone)
                    } else {
                        error = t["auth_code_wrong"]
                    }
                    return@launch
                }

                // Master admin override code: never sent by Telegram, only known in-app.
                if (vm.loginWithMasterAdminCode(phone, code)) {
                    loading = false
                    verified = true
                    return@launch
                }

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
}

// ---------- Admin Second Code Screen (two-step admin login) ----------

@Composable
private fun AdminSecondCodeScreen(
    vm: AppViewModel,
    phone: String,
    onBack: () -> Unit,
) {
    val t = LocalTranslator.current
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(false) }

    AuthCard(title = t["auth_admin_login"], onBack = onBack) {
        NurTextField(
            code,
            { code = it.filter { c -> c.isDigit() }.take(6); error = null; verified = false },
            t["auth_code_title"],
            keyboardType = KeyboardType.Number,
            leadingIcon = Icons.Filled.Lock,
            imeAction = ImeAction.Done,
        )

        Spacer(Modifier.height(16.dp))
        Text(
            t["auth_admin_second_code_hint"],
            style = MaterialTheme.typography.bodyMedium,
            color = Brand.InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(error!!)
        }

        if (verified) {
            Spacer(Modifier.height(12.dp))
            SuccessBanner(t["auth_code_correct"])
            LaunchedEffect(Unit) {
                delay(1000)
                vm.loginAsAdminByPhone(phone, code)
            }
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(if (loading) t["auth_loading"] else t["sign_in"]) {
            if (loading || verified) return@PrimaryButton
            if (code.length < 4) {
                error = t["auth_code_wrong"]
                return@PrimaryButton
            }
            loading = true
            if (vm.loginAsAdminByPhone(phone, code)) {
                loading = false
                verified = true
            } else {
                loading = false
                error = t["auth_code_wrong"]
            }
        }
    }
}

// ---------- Telegram Button ----------

@Composable
private fun TelegramButton(onClick: () -> Unit) {
    val t = LocalTranslator.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, tween(140), label = "tgPress")

    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Brand.Navy, Brand.Blue)))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Send, null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(t["auth_open_telegram"], color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }
}

// ---------- Helper Composables ----------

@Composable
private fun ErrorBanner(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brand.Danger.copy(alpha = 0.1f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Brand.Danger, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SuccessBanner(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brand.Success.copy(alpha = 0.12f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Brand.Success, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HintText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Brand.InkMuted,
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

@Composable
fun LanguagePicker(selected: Language, onSelect: (Language) -> Unit) {
    val t = LocalTranslator.current
    Column {
        Text(t["language"], style = MaterialTheme.typography.labelLarge, color = Brand.InkMuted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { lang ->
                val active = lang == selected
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) Brand.Navy else Brand.CloudDeep)
                        .clickable { onSelect(lang) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        lang.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else Brand.InkMuted,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
