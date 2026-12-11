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
import com.gabrielifrim.signet.core.domain.CropMargins
import com.gabrielifrim.signet.core.domain.CropMode
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ScanEnhancement
import com.gabrielifrim.signet.core.domain.ScrollMode
import com.gabrielifrim.signet.core.ui.component.SignetBottomSheet
import com.gabrielifrim.signet.core.ui.component.SignetChoiceChip
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetPrimaryButton
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme
import kotlin.math.roundToInt

@Composable
fun PageThemesSheet(
    currentTheme: PageTheme,
    preservePhotosInDark: Boolean,
    scanEnhancement: ScanEnhancement,
    onSelectTheme: (PageTheme) -> Unit,
    onTogglePreservePhotos: (Boolean) -> Unit,
    onChangeScanEnhancement: (contrast: Float, gamma: Float) -> Unit,
    onResetScanEnhancement: () -> Unit,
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

            // Préservation sélective des photos en mode sombre / OLED (J3)
            if (currentTheme == PageTheme.SMART_DARK || currentTheme == PageTheme.OLED_BLACK) {
                Spacer(Modifier.height(SignetSpacing.xs))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SignetSpacing.minTouch)
                        .clip(SignetShapes.card)
                        .background(if (preservePhotosInDark) p.secondaryTint else p.background)
                        .border(
                            width = if (preservePhotosInDark) 1.5.dp else 1.dp,
                            color = if (preservePhotosInDark) p.accentSecondary else p.rule,
                            shape = SignetShapes.card,
                        )
                        .semantics { selected = preservePhotosInDark }
                        .clickable(role = Role.Switch) { onTogglePreservePhotos(!preservePhotosInDark) }
                        .padding(SignetSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = stringResource(R.string.page_theme_preserve_photos),
                            style = t.action.copy(
                                color = if (preservePhotosInDark) p.accentSecondary else p.text,
                            ),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = stringResource(R.string.page_theme_preserve_photos_desc),
                            style = t.caption.copy(color = p.textSecondary),
                        )
                    }
                    Spacer(Modifier.width(SignetSpacing.sm))
                    BasicText(
                        text = stringResource(
                            if (preservePhotosInDark) R.string.settings_keep_screen_on_yes else R.string.settings_keep_screen_on_no,
                        ),
                        style = t.folio.copy(
                            color = if (preservePhotosInDark) p.accentSecondary else p.textSecondary,
                        ),
                    )
                }
            }

            // Réglage contraste & gamma pour les PDF scannés (J3)
            Spacer(Modifier.height(SignetSpacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    text = stringResource(R.string.page_theme_scan_section),
                    style = t.section.copy(color = p.text),
                    modifier = Modifier.weight(1f),
                )
                if (!scanEnhancement.isDefault) {
                    SignetSecondaryButton(
                        label = stringResource(R.string.page_theme_scan_reset),
                        onClick = onResetScanEnhancement,
                    )
                }
            }

            SignetValueSliderRow(
                label = stringResource(R.string.page_theme_contrast_label),
                valueText = stringResource(R.string.page_theme_factor_value, scanEnhancement.contrast),
                sliderDescription = stringResource(R.string.page_theme_contrast_slider_desc),
                fraction = ((scanEnhancement.contrast - ScanEnhancement.MIN_CONTRAST) /
                    (ScanEnhancement.MAX_CONTRAST - ScanEnhancement.MIN_CONTRAST)).coerceIn(0f, 1f),
                active = !scanEnhancement.isDefault,
                onFractionChange = { f ->
                    val nextC = ScanEnhancement.MIN_CONTRAST +
                        f * (ScanEnhancement.MAX_CONTRAST - ScanEnhancement.MIN_CONTRAST)
                    onChangeScanEnhancement(nextC, scanEnhancement.gamma)
                },
            )

            SignetValueSliderRow(
                label = stringResource(R.string.page_theme_gamma_label),
                valueText = stringResource(R.string.page_theme_factor_value, scanEnhancement.gamma),
                sliderDescription = stringResource(R.string.page_theme_gamma_slider_desc),
                fraction = ((scanEnhancement.gamma - ScanEnhancement.MIN_GAMMA) /
                    (ScanEnhancement.MAX_GAMMA - ScanEnhancement.MIN_GAMMA)).coerceIn(0f, 1f),
                active = !scanEnhancement.isDefault,
                onFractionChange = { f ->
                    val nextG = ScanEnhancement.MIN_GAMMA +
                        f * (ScanEnhancement.MAX_GAMMA - ScanEnhancement.MIN_GAMMA)
                    onChangeScanEnhancement(scanEnhancement.contrast, nextG)
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropSheet(
    cropMode: CropMode,
    manualCrop: CropMargins,
    onSelectCropMode: (CropMode) -> Unit,
    onChangeManualCrop: (CropMargins) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type

    SignetBottomSheet(
        title = stringResource(R.string.crop_sheet_title),
        closeDescription = stringResource(R.string.sheet_close),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            BasicText(
                text = stringResource(R.string.crop_sheet_subtitle),
                style = t.caption.copy(color = p.textSecondary),
            )
            Spacer(Modifier.height(SignetSpacing.md))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.crop_mode_none),
                    isSelected = cropMode == CropMode.NONE,
                    onClick = { onSelectCropMode(CropMode.NONE) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.crop_mode_auto_uniform),
                    isSelected = cropMode == CropMode.AUTO_UNIFORM,
                    onClick = { onSelectCropMode(CropMode.AUTO_UNIFORM) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.crop_mode_auto_even_odd),
                    isSelected = cropMode == CropMode.AUTO_EVEN_ODD,
                    onClick = { onSelectCropMode(CropMode.AUTO_EVEN_ODD) },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.crop_mode_manual),
                    isSelected = cropMode == CropMode.MANUAL,
                    onClick = { onSelectCropMode(CropMode.MANUAL) },
                )
            }

            if (cropMode == CropMode.MANUAL) {
                Spacer(Modifier.height(SignetSpacing.lg))
                BasicText(
                    text = stringResource(R.string.crop_manual_section),
                    style = t.section.copy(color = p.text),
                )
                Spacer(Modifier.height(SignetSpacing.xs))

                val maxEdge = 0.35f
                val leftLbl = stringResource(R.string.crop_edge_left)
                val rightLbl = stringResource(R.string.crop_edge_right)
                val topLbl = stringResource(R.string.crop_edge_top)
                val bottomLbl = stringResource(R.string.crop_edge_bottom)

                SignetValueSliderRow(
                    label = leftLbl,
                    valueText = stringResource(R.string.crop_percent_value, (manualCrop.left * 100f).roundToInt()),
                    sliderDescription = stringResource(R.string.crop_slider_desc, leftLbl),
                    fraction = (manualCrop.left / maxEdge).coerceIn(0f, 1f),
                    active = true,
                    onFractionChange = { f -> onChangeManualCrop(manualCrop.copy(left = f * maxEdge)) },
                )
                SignetValueSliderRow(
                    label = rightLbl,
                    valueText = stringResource(R.string.crop_percent_value, (manualCrop.right * 100f).roundToInt()),
                    sliderDescription = stringResource(R.string.crop_slider_desc, rightLbl),
                    fraction = (manualCrop.right / maxEdge).coerceIn(0f, 1f),
                    active = true,
                    onFractionChange = { f -> onChangeManualCrop(manualCrop.copy(right = f * maxEdge)) },
                )
                SignetValueSliderRow(
                    label = topLbl,
                    valueText = stringResource(R.string.crop_percent_value, (manualCrop.top * 100f).roundToInt()),
                    sliderDescription = stringResource(R.string.crop_slider_desc, topLbl),
                    fraction = (manualCrop.top / maxEdge).coerceIn(0f, 1f),
                    active = true,
                    onFractionChange = { f -> onChangeManualCrop(manualCrop.copy(top = f * maxEdge)) },
                )
                SignetValueSliderRow(
                    label = bottomLbl,
                    valueText = stringResource(R.string.crop_percent_value, (manualCrop.bottom * 100f).roundToInt()),
                    sliderDescription = stringResource(R.string.crop_slider_desc, bottomLbl),
                    fraction = (manualCrop.bottom / maxEdge).coerceIn(0f, 1f),
                    active = true,
                    onFractionChange = { f -> onChangeManualCrop(manualCrop.copy(bottom = f * maxEdge)) },
                )
            }
        }
    }
}

@Composable
private fun SignetValueSliderRow(
    label: String,
    valueText: String,
    sliderDescription: String,
    fraction: Float,
    active: Boolean,
    onFractionChange: (Float) -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(text = label, style = t.caption.copy(color = p.text))
            BasicText(
                text = valueText,
                style = t.folio.copy(color = if (active) p.accent else p.textSecondary),
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(SignetSpacing.minTouch)
                .semantics { contentDescription = sliderDescription }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onFractionChange(f)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onFractionChange(f)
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
            val activeW = size.width * fraction.coerceIn(0f, 1f)
            val fillColor = if (active) p.accent else p.border
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(0f, cy - trackH / 2f),
                size = Size(activeW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
            )
            val r = 10.dp.toPx()
            drawCircle(
                color = fillColor,
                radius = r,
                center = Offset(activeW.coerceIn(r, (size.width - r).coerceAtLeast(r)), cy),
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
    coverPageAlone: Boolean,
    versionName: String,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectScrollMode: (ScrollMode) -> Unit,
    onSelectCoverPageAlone: (Boolean) -> Unit,
    onSelectKeepScreenOn: (Boolean) -> Unit,
    onChangeManualBrightness: (Float?) -> Unit,
    onSelectExpressiveMotion: (Boolean) -> Unit,
    onSelectHaptics: (Boolean) -> Unit,
    onOpenToolbox: () -> Unit,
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
                SignetPrimaryButton(
                    label = stringResource(R.string.reader_toolbox),
                    icon = SignetIconKind.Tools,
                    onClick = {
                        onDismiss()
                        onOpenToolbox()
                    },
                    modifier = Modifier.fillMaxWidth(),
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
                SignetChoiceChip(
                    label = stringResource(R.string.settings_scroll_double),
                    isSelected = activeScrollMode == ScrollMode.DOUBLE_PAGE_LANDSCAPE,
                    onClick = { onSelectScrollMode(ScrollMode.DOUBLE_PAGE_LANDSCAPE) },
                )
            }

            if (activeScrollMode == ScrollMode.DOUBLE_PAGE_LANDSCAPE) {
                Spacer(Modifier.height(SignetSpacing.md))
                BasicText(
                    text = stringResource(R.string.settings_cover_alone_label),
                    style = t.section.copy(color = p.text),
                )
                Spacer(Modifier.height(SignetSpacing.sm))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                ) {
                    SignetChoiceChip(
                        label = stringResource(R.string.settings_cover_alone_yes),
                        isSelected = coverPageAlone,
                        onClick = { onSelectCoverPageAlone(true) },
                    )
                    SignetChoiceChip(
                        label = stringResource(R.string.settings_cover_alone_no),
                        isSelected = !coverPageAlone,
                        onClick = { onSelectCoverPageAlone(false) },
                    )
                }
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
