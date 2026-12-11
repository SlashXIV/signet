package com.gabrielifrim.signet.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.core.data.SignetUserSettings
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ScrollMode
import com.gabrielifrim.signet.core.ui.component.SignetBottomSheet
import com.gabrielifrim.signet.core.ui.component.SignetChoiceChip
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme
import kotlin.math.roundToInt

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
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 44.dp)
                .clip(SignetShapes.page)
                .background(swatchBg)
                .border(1.dp, p.border, SignetShapes.page)
                .padding(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(swatchInk))
                Box(modifier = Modifier.fillMaxWidth(0.75f).height(2.dp).background(swatchInk.copy(alpha = 0.7f)))
                Box(modifier = Modifier.fillMaxWidth(0.9f).height(2.dp).background(swatchInk.copy(alpha = 0.7f)))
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
    settings: SignetUserSettings,
    hasOpenDocument: Boolean,
    activeScrollMode: ScrollMode,
    versionName: String,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectScrollMode: (ScrollMode) -> Unit,
    onSelectKeepScreenOn: (Boolean) -> Unit,
    onChangeManualBrightness: (Float?) -> Unit,
    onSelectExpressiveMotion: (Boolean) -> Unit,
    onSelectHaptics: (Boolean) -> Unit,
    onSharePdf: () -> Unit,
    onPrintPdf: () -> Unit,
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
            if (hasOpenDocument) {
                BasicText(
                    text = stringResource(R.string.settings_document_actions_label),
                    style = t.section.copy(color = p.text),
                )
                Spacer(Modifier.height(SignetSpacing.sm))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                ) {
                    SignetSecondaryButton(
                        label = stringResource(R.string.reader_share),
                        icon = SignetIconKind.Share,
                        onClick = {
                            onDismiss()
                            onSharePdf()
                        },
                    )
                    SignetSecondaryButton(
                        label = stringResource(R.string.reader_print),
                        icon = SignetIconKind.Print,
                        onClick = {
                            onDismiss()
                            onPrintPdf()
                        },
                    )
                }
                Spacer(Modifier.height(SignetSpacing.lg))
            }

            BasicText(
                text = stringResource(R.string.settings_scroll_mode_label),
                style = t.section.copy(color = p.text),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.settings_scroll_continuous),
                    isSelected = activeScrollMode == ScrollMode.CONTINUOUS_VERTICAL,
                    onClick = { onSelectScrollMode(ScrollMode.CONTINUOUS_VERTICAL) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.settings_scroll_single),
                    isSelected = activeScrollMode == ScrollMode.SINGLE_PAGE,
                    onClick = { onSelectScrollMode(ScrollMode.SINGLE_PAGE) },
                )
            }

            Spacer(Modifier.height(SignetSpacing.lg))

            // Curseur de luminosité optionnel (BRIGHTNESS_OVERRIDE_NONE par défaut)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    text = stringResource(R.string.settings_brightness_label),
                    style = t.section.copy(color = p.text),
                )
                BasicText(
                    text = settings.manualBrightness?.let {
                        stringResource(R.string.settings_brightness_value, (it * 100f).roundToInt())
                    } ?: stringResource(R.string.settings_brightness_system),
                    style = t.folio.copy(color = p.accent),
                )
            }
            Spacer(Modifier.height(SignetSpacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.settings_brightness_system),
                    isSelected = settings.manualBrightness == null,
                    onClick = { onChangeManualBrightness(null) },
                )
                val sliderDesc = stringResource(R.string.settings_brightness_slider_desc)
                val fraction = (settings.manualBrightness ?: 0.5f).coerceIn(0.05f, 1f)
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(SignetSpacing.minTouch)
                        .semantics { contentDescription = sliderDesc }
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 1f)
                                onChangeManualBrightness(f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 1f)
                                onChangeManualBrightness(f)
                            }
                        },
                ) {
                    val cy = size.height / 2f
                    val trackH = 6.dp.toPx()
                    drawRoundRect(
                        color = p.rule,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(size.width, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                    )
                    val activeW = size.width * fraction
                    drawRoundRect(
                        color = if (settings.manualBrightness != null) p.accent else p.border,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(activeW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                    )
                    drawCircle(
                        color = if (settings.manualBrightness != null) p.accent else p.border,
                        radius = 10.dp.toPx(),
                        center = Offset(activeW.coerceIn(10.dp.toPx(), size.width - 10.dp.toPx()), cy),
                    )
                }
            }

            Spacer(Modifier.height(SignetSpacing.lg))

            BasicText(
                text = stringResource(R.string.settings_keep_screen_on_label),
                style = t.section.copy(color = p.text),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.settings_keep_screen_on_yes),
                    isSelected = settings.keepScreenOn,
                    onClick = { onSelectKeepScreenOn(true) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.settings_keep_screen_on_no),
                    isSelected = !settings.keepScreenOn,
                    onClick = { onSelectKeepScreenOn(false) },
                )
            }

            Spacer(Modifier.height(SignetSpacing.lg))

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
                    isSelected = settings.expressiveMotion,
                    onClick = { onSelectExpressiveMotion(true) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.settings_ambiance_sober),
                    isSelected = !settings.expressiveMotion,
                    onClick = { onSelectExpressiveMotion(false) },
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
