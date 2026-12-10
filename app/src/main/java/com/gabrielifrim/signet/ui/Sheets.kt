package com.gabrielifrim.signet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.ui.component.SignetBottomSheet
import com.gabrielifrim.signet.core.ui.component.SignetChoiceChip
import com.gabrielifrim.signet.core.ui.motion.AmbianceMode
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme
import com.gabrielifrim.signet.data.SignetSettings

@Composable
fun PageThemesSheet(
    currentTheme: PageTheme,
    onSelectTheme: (PageTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type

    SignetBottomSheet(
        title = stringResource(R.string.page_themes_title),
        closeDescription = stringResource(R.string.sheet_close),
        onDismiss = onDismiss,
    ) {
        BasicText(
            text = stringResource(R.string.page_themes_subtitle),
            style = t.caption.copy(color = p.textSecondary),
        )
        Spacer(Modifier.height(SignetSpacing.md))

        Column(
            modifier = Modifier.navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
        ) {
            PageThemeOptionCard(
                title = stringResource(R.string.page_theme_original_title),
                description = stringResource(R.string.page_theme_original_desc),
                swatchBg = Color(0xFFFFFFFF),
                swatchInk = Color(0xFF19151E),
                isSelected = currentTheme == PageTheme.ORIGINAL,
                onClick = { onSelectTheme(PageTheme.ORIGINAL) },
            )
            PageThemeOptionCard(
                title = stringResource(R.string.page_theme_paper_title),
                description = stringResource(R.string.page_theme_paper_desc),
                swatchBg = Color(0xFFF6EFE0),
                swatchInk = Color(0xFF241F18),
                isSelected = currentTheme == PageTheme.PAPER,
                onClick = { onSelectTheme(PageTheme.PAPER) },
            )
            PageThemeOptionCard(
                title = stringResource(R.string.page_theme_smart_dark_title),
                description = stringResource(R.string.page_theme_smart_dark_desc),
                swatchBg = Color(0xFF1C1822),
                swatchInk = Color(0xFFECE8F0),
                isSelected = currentTheme == PageTheme.SMART_DARK,
                onClick = { onSelectTheme(PageTheme.SMART_DARK) },
            )
            PageThemeOptionCard(
                title = stringResource(R.string.page_theme_oled_title),
                description = stringResource(R.string.page_theme_oled_desc),
                swatchBg = Color(0xFF000000),
                swatchInk = Color(0xFFD8D8D8),
                isSelected = currentTheme == PageTheme.OLED_BLACK,
                onClick = { onSelectTheme(PageTheme.OLED_BLACK) },
            )
        }
    }
}

@Composable
private fun PageThemeOptionCard(
    title: String,
    description: String,
    swatchBg: Color,
    swatchInk: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val bg = if (isSelected) p.accentTint else p.background
    val borderColor = if (isSelected) p.accent else p.rule

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SignetSpacing.minTouch)
            .clip(SignetShapes.card)
            .background(bg)
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, SignetShapes.card)
            .semantics { selected = isSelected }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(SignetSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Pastille d'aperçu fidèle du papier + encre
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 44.dp)
                .clip(SignetShapes.page)
                .background(swatchBg)
                .border(1.dp, p.border, SignetShapes.page)
                .padding(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(swatchInk),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(2.dp)
                        .background(swatchInk.copy(alpha = 0.7f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(2.dp)
                        .background(swatchInk.copy(alpha = 0.7f)),
                )
            }
        }
        Spacer(Modifier.width(SignetSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = t.action.copy(color = if (isSelected) p.accent else p.text),
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = description,
                style = t.caption.copy(color = p.textSecondary),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: SignetSettings,
    versionName: String,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAmbiance: (AmbianceMode) -> Unit,
    onSelectHaptics: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type

    SignetBottomSheet(
        title = stringResource(R.string.settings_title),
        closeDescription = stringResource(R.string.sheet_close),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            BasicText(
                text = stringResource(R.string.settings_appearance_label),
                style = t.section.copy(color = p.text),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.settings_theme_system),
                    isSelected = settings.themeMode == AppThemeMode.SYSTEM,
                    onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.settings_theme_light),
                    isSelected = settings.themeMode == AppThemeMode.LIGHT,
                    onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.settings_theme_dark),
                    isSelected = settings.themeMode == AppThemeMode.DARK,
                    onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                )
            }

            Spacer(Modifier.height(SignetSpacing.lg))

            BasicText(
                text = stringResource(R.string.settings_ambiance_label),
                style = t.section.copy(color = p.text),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.settings_ambiance_expressive),
                    isSelected = settings.ambianceMode == AmbianceMode.EXPRESSIVE,
                    onClick = { onSelectAmbiance(AmbianceMode.EXPRESSIVE) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.settings_ambiance_sober),
                    isSelected = settings.ambianceMode == AmbianceMode.SUBTLE,
                    onClick = { onSelectAmbiance(AmbianceMode.SUBTLE) },
                )
            }

            Spacer(Modifier.height(SignetSpacing.lg))

            BasicText(
                text = stringResource(R.string.settings_haptics_label),
                style = t.section.copy(color = p.text),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.settings_haptics_on),
                    isSelected = settings.hapticsEnabled,
                    onClick = { onSelectHaptics(true) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.settings_haptics_off),
                    isSelected = !settings.hapticsEnabled,
                    onClick = { onSelectHaptics(false) },
                )
            }

            Spacer(Modifier.height(SignetSpacing.xl))

            BasicText(
                text = stringResource(R.string.settings_about_footer, versionName),
                style = t.folio.copy(color = p.textSecondary),
            )
        }
    }
}
