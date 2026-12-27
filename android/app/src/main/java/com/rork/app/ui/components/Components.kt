package com.rork.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.toArgb
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.text.InputType
import android.os.Build
import android.os.LocaleList
import java.util.Locale
import com.rork.app.ui.theme.Brand

/** Premium dark-blue background with subtle radial glow. */
@Composable
fun NurBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brand.NavyDeep)
    ) {
        // Subtle top-right radial glow for premium atmosphere
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        color = Brand.Blue.copy(alpha = 0.07f),
                        radius = size.width * 0.85f,
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.15f)
                    )
                }
        )
        content()
    }
}

/** Brand gradients used for hero cards and primary surfaces. */
val BlueGradient = Brush.linearGradient(listOf(Brand.Blue, Brand.BlueGlow, Brand.BlueDeep))
val BlueGradientV = Brush.verticalGradient(listOf(Brand.Blue, Brand.BlueDeep))
val NavyGradient = Brush.linearGradient(listOf(Brand.Navy, Brand.NavySoft, Brand.NavyMist))
val NavyGradientV = Brush.verticalGradient(listOf(Brand.Navy, Brand.NavySoft))
val CyanGradient = Brush.linearGradient(listOf(Brand.Cyan, Brand.Blue))
val SuccessGradient = Brush.linearGradient(listOf(Brand.Success, Color(0xFF059669)))
val DangerGradient = Brush.linearGradient(listOf(Brand.Danger, Color(0xFFB91C1C)))
val WarningGradient = Brush.linearGradient(listOf(Brand.Warning, Color(0xFFD97706)))

// Legacy gradient aliases for existing screens.
val AmberGradient = BlueGradient
val AmberGradientV = BlueGradientV
val TealGradient = CyanGradient

/** Soft blue glow used behind hero elements. */
val BlueGlow = Brand.Blue.copy(alpha = 0.35f)

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    gradient: Brush = BlueGradient,
    textColor: Color = Color.White,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(140), label = "press")
    val elevation by animateFloatAsState(if (pressed) 4.dp.value else 12.dp.value, tween(140), label = "elev")
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.shadowElevation = elevation
                this.ambientShadowColor = Brand.Blue.copy(alpha = 0.25f)
                this.spotShadowColor = Brand.Blue.copy(alpha = 0.35f)
            }
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (enabled) gradient else Brush.linearGradient(listOf(Brand.NavyMist, Brand.NavySoft)))
            .clickableNoRipple(interaction, enabled && !loading, onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(color = textColor, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, null, tint = if (enabled) textColor else Brand.InkMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (enabled) textColor else Brand.InkMuted,
                )
            }
        }
    }
}

private fun Modifier.clickableNoRipple(
    interaction: MutableInteractionSource,
    enabled: Boolean,
    onClick: () -> Unit,
): Modifier = this.clickable(
    interactionSource = interaction,
    indication = null,
    enabled = enabled,
    onClick = onClick,
)

/** Premium white card with soft shadow and subtle blue-tinted border for dark backgrounds. */
@Composable
fun NurCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color.Black.copy(alpha = 0.15f),
                spotColor = Brand.Blue.copy(alpha = 0.08f),
            ),
        shape = RoundedCornerShape(24.dp),
        color = Brand.Surface,
        border = BorderStroke(1.dp, Brand.Line),
        shadowElevation = 0.dp,
        onClick = onClick ?: {},
        enabled = onClick != null,
    ) {
        Column(Modifier.padding(padding)) { content() }
    }
}

/** Dark glass card used on navy hero backgrounds. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .borderSoft(Color.White.copy(alpha = 0.14f)),
    ) { content() }
}

private fun Modifier.borderSoft(color: Color): Modifier =
    this.then(border(1.dp, color, RoundedCornerShape(24.dp)))

@Composable
fun NurTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    leadingIcon: ImageVector? = null,
    language: String = "ru",
    imeAction: ImeAction = ImeAction.Done,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Brand.InkMuted) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        shape = RoundedCornerShape(18.dp),
        leadingIcon = leadingIcon?.let { { Icon(it, null, tint = Brand.Blue) } },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            imeAction = imeAction,
            hintLocales = androidx.compose.ui.text.intl.LocaleList(
                androidx.compose.ui.text.intl.Locale(language),
                androidx.compose.ui.text.intl.Locale("ru"),
            ),
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
            onDone = { focusManager.clearFocus() },
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Brand.Surface,
            unfocusedContainerColor = Brand.Surface,
            focusedIndicatorColor = Brand.Blue,
            unfocusedIndicatorColor = Brand.Line,
            focusedLabelColor = Brand.Blue,
            unfocusedLabelColor = Brand.InkMuted,
            cursorColor = Brand.Blue,
            focusedTextColor = Brand.Ink,
            unfocusedTextColor = Brand.Ink,
        ),
    )
}

private fun PasswordVisualTransformation() = androidx.compose.ui.text.input.PasswordVisualTransformation()

/**
 * A text field that forces the keyboard to open in Russian/Cyrillic layout.
 *
 * It uses a native [EditText] wrapped in [AndroidView] so we can set
 * [EditText.setImeHintLocales] (and the legacy [EditText.setTextLocale] on older
 * devices). This makes Gboard/Samsung Keyboard open with the Russian layout by
 * default instead of English.
 *
 * Use this for address/name/search fields where the user should type in Russian,
 * Tajik or Uzbek (Cyrillic/Latin) and never start with English.
 */
@Composable
fun RussianTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    requestFocus: Boolean = false,
    onImeAction: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brand.Surface)
            .border(1.dp, Brand.Line, shape),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                EditText(ctx).apply {
                    setText(value)
                    setSelection(value.length)
                    setTextColor(Brand.Ink.toArgb())
                    setHintTextColor(Brand.InkMuted.toArgb())
                    background = null
                    textSize = 16f
                    hint = label
                    isSingleLine = singleLine
                    if (singleLine) {
                        maxLines = 1
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    } else {
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    }
                    val ruLocale = Locale("ru", "RU")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        setTextLocale(ruLocale)
                        @Suppress("NewApi")
                        imeHintLocales = LocaleList(ruLocale)
                    }
                    if (requestFocus) {
                        post {
                            requestFocus()
                            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                            imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                        }
                    }
                    setOnEditorActionListener { _, actionId, _ ->
                        if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH ||
                            actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                            onImeAction?.invoke()
                            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                                focusManager.clearFocus()
                            }
                            true
                        } else {
                            false
                        }
                    }
                    // Listener that keeps Compose state in sync.
                    addTextChangedListener(object : android.text.TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                        override fun afterTextChanged(s: android.text.Editable?) {
                            val newText = s?.toString() ?: ""
                            if (newText != value) onValueChange(newText)
                        }
                    })
                }
            },
            update = { editText ->
                if (editText.text.toString() != value) {
                    editText.setText(value)
                    editText.setSelection(value.length)
                }
                editText.hint = label
                editText.isSingleLine = singleLine
                editText.maxLines = if (singleLine) 1 else Int.MAX_VALUE
                editText.imeOptions = when (imeAction) {
                    ImeAction.Done -> android.view.inputmethod.EditorInfo.IME_ACTION_DONE
                    ImeAction.Search -> android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
                    ImeAction.Go -> android.view.inputmethod.EditorInfo.IME_ACTION_GO
                    ImeAction.Send -> android.view.inputmethod.EditorInfo.IME_ACTION_SEND
                    else -> android.view.inputmethod.EditorInfo.IME_ACTION_NEXT
                }
            },
        )
    }
}


@Composable
fun StatusChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, color: Color = Color.White) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = color,
        modifier = modifier,
    )
}

/** Soft glowing dot — used for live/online indicators. */
@Composable
fun GlowDot(color: Color, size: Int = 10, modifier: Modifier = Modifier) {
    Box(modifier.size(size.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size.dp)
                .drawBehind { drawCircle(color.copy(alpha = 0.4f)) }
        )
        Box(Modifier.size((size * 0.6f).dp).clip(CircleShape).background(color))
    }
}
