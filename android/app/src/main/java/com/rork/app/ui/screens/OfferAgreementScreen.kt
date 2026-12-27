package com.rork.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.rork.app.i18n.LocalTranslator
import com.rork.app.model.Language
import com.rork.app.model.OfferAgreement
import com.rork.app.ui.theme.Brand

/**
 * Full-screen viewer for the unified offer agreement (Договор-оферта).
 * Rendered on top of the current screen — both from the auth flow and
 * from the "start as courier" flow.
 */
@Composable
fun OfferAgreementScreen(onBack: () -> Unit) {
    val t = LocalTranslator.current

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Brand.NavyDeep, Brand.Navy, Brand.NavySoft))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Top bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t["back"], tint = Color.White) }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(t["offer_title"], style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        "${t["offer_version"]} ${OfferAgreement.VERSION} · ${OfferAgreement.DATE}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Brand.BlueGlow,
                    )
                }
            }

            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    OfferAgreement.TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    OfferAgreement.SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "${OfferAgreement.SERVICE}\n${OfferAgreement.CITY}\n${OfferAgreement.EFFECTIVE}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))

                if (t.language != Language.RU) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(12.dp),
                    ) {
                        Text(
                            t["offer_lang_note"],
                            style = MaterialTheme.typography.bodySmall,
                            color = Brand.InkSoft,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                OfferAgreement.sections.forEachIndexed { idx, section ->
                    Text(
                        "${idx + 1}. ${section.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Brand.BlueGlow,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    section.paragraphs.forEach { p ->
                        Text(
                            p,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Brand.InkSoft,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Spacer(Modifier.height(24.dp))
                Text(
                    OfferAgreement.SERVICE,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Mandatory offer acceptance checkbox: "I have read and accept the terms of
 * the Offer Agreement", where "Offer Agreement" is clickable and opens
 * [OfferAgreementScreen]. Works on dark backgrounds.
 */
@Composable
fun OfferAcceptCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onOpenOffer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = LocalTranslator.current
    val linkColor = Brand.BlueGlow

    val annotated = remember(t.language) {
        buildAnnotatedString {
            append(t["offer_accept_pre"])
            pushStringAnnotation("offer_link", t["offer_accept_link"])
            withStyle(
                SpanStyle(color = linkColor, fontWeight = FontWeight.Bold),
            ) { append(t["offer_accept_link"]) }
            pop()
            append(t["offer_accept_post"])
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = Brand.Blue,
                uncheckedColor = Brand.InkMuted,
                checkmarkColor = Color.White,
            ),
        )
        Spacer(Modifier.width(4.dp))
        ClickableText(
            text = annotated,
            style = MaterialTheme.typography.bodyMedium.copy(color = Brand.InkSoft),
            modifier = Modifier.padding(top = 12.dp),
            onClick = { offset ->
                annotated.getStringAnnotations("offer_link", offset, offset)
                    .firstOrNull()
                    ?.let { onOpenOffer() } ?: onCheckedChange(!checked)
            },
        )
    }
}
