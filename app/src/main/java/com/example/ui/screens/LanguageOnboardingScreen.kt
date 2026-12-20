package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.LocaleHelper
import com.example.ui.theme.PixelQsThemeTokens

@Composable
fun LanguageOnboardingScreen(
    initialSelection: AppLanguage = AppLanguage.SYSTEM,
    onConfirm: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PixelQsThemeTokens.current
    var selected by remember { mutableStateOf(initialSelection) }
    val detectedLabel = remember { LocaleHelper.detectedSystemLanguageLabel() }

    val cardBrush = Brush.linearGradient(
        colors = listOf(tokens.surfaceCard, tokens.secondaryContainer)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.panelBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.lang_onboarding_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.lang_onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Top card: System default with detected language
            LanguageOptionCard(
                title = stringResource(R.string.lang_system_default_fmt, detectedLabel),
                subtitle = detectedLabel,
                badge = "AUTO",
                selected = selected == AppLanguage.SYSTEM,
                useHighlightGradient = true,
                onClick = { selected = AppLanguage.SYSTEM },
                testTag = "onboarding_lang_system"
            )

            Spacer(modifier = Modifier.height(12.dp))

            LanguageOptionCard(
                title = stringResource(R.string.lang_english),
                subtitle = "English (Default)",
                badge = "EN",
                selected = selected == AppLanguage.EN,
                useHighlightGradient = false,
                onClick = { selected = AppLanguage.EN },
                testTag = "onboarding_lang_en"
            )

            Spacer(modifier = Modifier.height(10.dp))

            LanguageOptionCard(
                title = stringResource(R.string.lang_portuguese),
                subtitle = "Português (Brasil / PT)",
                badge = "PT",
                selected = selected == AppLanguage.PT,
                useHighlightGradient = false,
                onClick = { selected = AppLanguage.PT },
                testTag = "onboarding_lang_pt"
            )

            Spacer(modifier = Modifier.height(10.dp))

            LanguageOptionCard(
                title = stringResource(R.string.lang_spanish),
                subtitle = "Español",
                badge = "ES",
                selected = selected == AppLanguage.ES,
                useHighlightGradient = false,
                onClick = { selected = AppLanguage.ES },
                testTag = "onboarding_lang_es"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { onConfirm(selected) },
            shape = RoundedCornerShape(32.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.accentPrimary,
                contentColor = tokens.onAccentPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(min = 58.dp)
                .testTag("onboarding_lang_confirm_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.lang_confirm_button),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
private fun LanguageOptionCard(
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    useHighlightGradient: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = PixelQsThemeTokens.current
    val bg by animateColorAsState(
        targetValue = if (selected) tokens.tileActive else tokens.surfaceCard,
        animationSpec = tween(200),
        label = "lang_card_bg"
    )
    val fg = if (selected) tokens.onTileActive else tokens.textPrimary
    val subFg = if (selected) tokens.onTileActive else tokens.textSecondary
    val shape = RoundedCornerShape(24.dp)

    val bgModifier = if (useHighlightGradient && !selected) {
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(tokens.surfaceCard, tokens.secondaryContainer)
            )
        )
    } else {
        Modifier.background(bg)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .then(bgModifier)
            .then(
                if (selected) Modifier.border(2.dp, tokens.accentPrimary, shape)
                else Modifier
            )
            .testTag(testTag)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) tokens.accentPrimary else tokens.tileInactive),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) tokens.onAccentPrimary else tokens.onTileInactive
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subFg
            )
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (selected) tokens.accentPrimary else tokens.tileInactive),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = tokens.onAccentPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
