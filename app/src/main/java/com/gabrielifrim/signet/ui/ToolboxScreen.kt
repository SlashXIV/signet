package com.gabrielifrim.signet.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.ToolboxExecutionState
import com.gabrielifrim.signet.core.domain.MultiRangeParseResult
import com.gabrielifrim.signet.core.domain.PageRangeError
import com.gabrielifrim.signet.core.domain.PageRangeParseResult
import com.gabrielifrim.signet.core.domain.PageRangeParser
import com.gabrielifrim.signet.core.pdfedit.PageImageFormat
import com.gabrielifrim.signet.core.ui.component.SignetChoiceChip
import com.gabrielifrim.signet.core.ui.component.SignetIcon
import com.gabrielifrim.signet.core.ui.component.SignetIconButton
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetPrimaryButton
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

enum class PdfToolboxTab {
    EXTRACT,
    DELETE,
    SPLIT,
    EXPORT_IMAGES,
    ORGANIZE,
    MERGE,
    SIGN,
}

data class PendingImageItem(
    val uri: Uri,
    val displayName: String,
)

/**
 * Écran plein écran de la boîte à outils PDF locale atomique (J4 sans fork) :
 * extraction, suppression, découpe par plages et export de pages en PNG / WebP.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfToolboxScreen(
    displayName: String,
    pageCount: Int,
    currentPageIndex: Int,
    executionState: ToolboxExecutionState,
    onRunExtract: (pagesZeroBased: List<Int>) -> Unit,
    onRunDelete: (pagesZeroBased: List<Int>) -> Unit,
    onRunSplit: (partsZeroBased: List<List<Int>>) -> Unit,
    onRunExportImages: (pagesZeroBased: List<Int>, format: PageImageFormat) -> Unit,
    onRunOrganize: (orderZeroBased: List<Int>, rotated: Set<Int>, quarterTurns: Int) -> Unit,
    onRunMerge: (List<Uri>) -> Unit,
    onRunSign: (pageIndex: Int, strokes: FloatArray) -> Unit,
    exports: List<File>,
    isExportOpenInTab: (File) -> Boolean,
    onRefreshExports: () -> Unit,
    onDeleteExport: (File) -> Unit,
    onCancelRunning: () -> Unit,
    onOpenResultPdf: (File) -> Unit,
    onSaveResultPdfAs: (File) -> Unit,
    onShareResultPdf: (File) -> Unit,
    onShareResultImages: (List<File>, PageImageFormat) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    var selectedTab by remember { mutableStateOf(PdfToolboxTab.EXTRACT) }
    var rangeText by remember(currentPageIndex) { mutableStateOf((currentPageIndex + 1).toString()) }
    var imageFormat by remember { mutableStateOf(PageImageFormat.WEBP) }

    val isRunning = executionState is ToolboxExecutionState.Running

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(p.background),
    ) {
        // Barre supérieure de l'atelier
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.surface)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = SignetSpacing.xs, vertical = SignetSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignetIconButton(
                    icon = SignetIconKind.Back,
                    description = stringResource(R.string.toolbox_back),
                    onClick = onBack,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = SignetSpacing.xs),
                ) {
                    BasicText(
                        text = stringResource(R.string.toolbox_title),
                        style = t.title.copy(color = p.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    BasicText(
                        text = stringResource(R.string.toolbox_doc_subtitle, displayName, pageCount),
                        style = t.folio.copy(color = p.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = SignetSpacing.lg, vertical = SignetSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SignetSpacing.md),
        ) {
            // Garantie atomique et non destructive
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.secondaryTint)
                    .border(1.dp, p.accentSecondary, SignetShapes.card)
                    .padding(SignetSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignetIcon(kind = SignetIconKind.Shield, tint = p.accentSecondary, size = 18.dp)
                Spacer(Modifier.width(SignetSpacing.sm))
                BasicText(
                    text = stringResource(R.string.toolbox_atomic_notice),
                    style = t.caption.copy(color = p.text),
                )
            }

            // Sélecteur d'opération
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                SignetChoiceChip(
                    label = stringResource(R.string.toolbox_tab_extract),
                    isSelected = selectedTab == PdfToolboxTab.EXTRACT,
                    onClick = { selectedTab = PdfToolboxTab.EXTRACT },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.toolbox_tab_delete),
                    isSelected = selectedTab == PdfToolboxTab.DELETE,
                    onClick = { selectedTab = PdfToolboxTab.DELETE },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.toolbox_tab_split),
                    isSelected = selectedTab == PdfToolboxTab.SPLIT,
                    onClick = { selectedTab = PdfToolboxTab.SPLIT },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.toolbox_tab_export_images),
                    isSelected = selectedTab == PdfToolboxTab.EXPORT_IMAGES,
                    onClick = { selectedTab = PdfToolboxTab.EXPORT_IMAGES },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.toolbox_tab_organize),
                    isSelected = selectedTab == PdfToolboxTab.ORGANIZE,
                    onClick = { selectedTab = PdfToolboxTab.ORGANIZE },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.toolbox_tab_merge),
                    isSelected = selectedTab == PdfToolboxTab.MERGE,
                    onClick = { selectedTab = PdfToolboxTab.MERGE },
                )
                SignetChoiceChip(
                    label = stringResource(R.string.toolbox_tab_sign),
                    isSelected = selectedTab == PdfToolboxTab.SIGN,
                    onClick = { selectedTab = PdfToolboxTab.SIGN },
                )
            }

            when (selectedTab) {
                PdfToolboxTab.ORGANIZE -> OrganizeSection(pageCount, isRunning, onRunOrganize)
                PdfToolboxTab.MERGE -> MergeSection(isRunning, onRunMerge)
                PdfToolboxTab.SIGN -> SignSection(pageCount, currentPageIndex, isRunning, onRunSign)
                else -> {
                // Champ de saisie des plages
                val rangeLabel = stringResource(
                    when (selectedTab) {
                        PdfToolboxTab.EXTRACT -> R.string.toolbox_range_label_extract
                        PdfToolboxTab.DELETE -> R.string.toolbox_range_label_delete
                        PdfToolboxTab.SPLIT -> R.string.toolbox_range_label_split
                        else -> R.string.toolbox_range_label_export
                    },
                )
                BasicText(
                    text = rangeLabel,
                    style = t.section.copy(color = p.text),
                )
                val rangeHint = stringResource(R.string.toolbox_range_hint)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SignetSpacing.minTouch)
                        .clip(SignetShapes.chip)
                        .background(p.surface)
                        .border(1.dp, p.border, SignetShapes.chip)
                        .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.md),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (rangeText.isEmpty()) {
                        BasicText(
                            text = rangeHint,
                            style = t.body.copy(color = p.textSecondary),
                        )
                    }
                    BasicTextField(
                        value = rangeText,
                        onValueChange = { rangeText = it },
                        singleLine = true,
                        textStyle = t.folio.copy(color = p.text),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = rangeLabel },
                    )
                }

                // Validation en direct de la saisie
                val singleParse = if (selectedTab != PdfToolboxTab.SPLIT) {
                    PageRangeParser.parseSingleSelection(rangeText, pageCount)
                } else {
                    null
                }
                val splitParse = if (selectedTab == PdfToolboxTab.SPLIT) {
                    PageRangeParser.parseSplitParts(rangeText, pageCount)
                } else {
                    null
                }

                val deleteAllInvalid = selectedTab == PdfToolboxTab.DELETE &&
                    singleParse is PageRangeParseResult.Valid &&
                    singleParse.zeroBasedPages.size >= pageCount

                val validationText: String?
                val validationError: Boolean
                when {
                    deleteAllInvalid -> {
                        validationText = stringResource(R.string.toolbox_error_all_deleted)
                        validationError = true
                    }
                    singleParse is PageRangeParseResult.Valid -> {
                        validationText = pluralStringResource(
                            R.plurals.toolbox_selection_preview,
                            singleParse.zeroBasedPages.size,
                            singleParse.zeroBasedPages.size,
                            singleParse.normalizedLabel,
                        )
                        validationError = false
                    }
                    singleParse is PageRangeParseResult.Invalid -> {
                        validationText = rangeErrorLabel(singleParse.error, pageCount)
                        validationError = true
                    }
                    splitParse is MultiRangeParseResult.Valid -> {
                        validationText = pluralStringResource(
                            R.plurals.toolbox_split_preview,
                            splitParse.parts.size,
                            splitParse.parts.size,
                        )
                        validationError = false
                    }
                    splitParse is MultiRangeParseResult.Invalid -> {
                        validationText = rangeErrorLabel(splitParse.error, pageCount)
                        validationError = true
                    }
                    else -> {
                        validationText = null
                        validationError = false
                    }
                }

                if (validationText != null) {
                    BasicText(
                        text = validationText,
                        style = t.caption.copy(color = if (validationError) p.accent else p.accentSecondary),
                    )
                }

                if (selectedTab == PdfToolboxTab.EXPORT_IMAGES) {
                    BasicText(
                        text = stringResource(R.string.toolbox_format_label),
                        style = t.section.copy(color = p.text),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                    ) {
                        SignetChoiceChip(
                            label = stringResource(R.string.toolbox_format_webp),
                            isSelected = imageFormat == PageImageFormat.WEBP,
                            onClick = { imageFormat = PageImageFormat.WEBP },
                        )
                        SignetChoiceChip(
                            label = stringResource(R.string.toolbox_format_png),
                            isSelected = imageFormat == PageImageFormat.PNG,
                            onClick = { imageFormat = PageImageFormat.PNG },
                        )
                    }
                }

                if (!isRunning) {
                    val actionLabel = stringResource(
                        when (selectedTab) {
                            PdfToolboxTab.EXTRACT -> R.string.toolbox_action_extract
                            PdfToolboxTab.DELETE -> R.string.toolbox_action_delete
                            PdfToolboxTab.SPLIT -> R.string.toolbox_action_split
                            else -> R.string.toolbox_action_export
                        },
                    )
                    val actionIcon = when (selectedTab) {
                        PdfToolboxTab.EXTRACT, PdfToolboxTab.SPLIT -> SignetIconKind.Scissors
                        PdfToolboxTab.DELETE -> SignetIconKind.Trash
                        else -> SignetIconKind.ExportImage
                    }
                    SignetPrimaryButton(
                        label = actionLabel,
                        icon = actionIcon,
                        onClick = {
                            when (selectedTab) {
                                PdfToolboxTab.EXTRACT -> {
                                    val v = singleParse as? PageRangeParseResult.Valid ?: return@SignetPrimaryButton
                                    onRunExtract(v.zeroBasedPages)
                                }
                                PdfToolboxTab.DELETE -> {
                                    val v = singleParse as? PageRangeParseResult.Valid ?: return@SignetPrimaryButton
                                    if (v.zeroBasedPages.size < pageCount) {
                                        onRunDelete(v.zeroBasedPages)
                                    }
                                }
                                PdfToolboxTab.SPLIT -> {
                                    val v = splitParse as? MultiRangeParseResult.Valid ?: return@SignetPrimaryButton
                                    onRunSplit(v.parts)
                                }
                                else -> {
                                    val v = singleParse as? PageRangeParseResult.Valid ?: return@SignetPrimaryButton
                                    onRunExportImages(v.zeroBasedPages, imageFormat)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                }
            }

            ToolboxExecutionCard(
                executionState = executionState,
                onCancel = onCancelRunning,
                onOpenPdf = onOpenResultPdf,
                onSavePdfAs = onSaveResultPdfAs,
                onSharePdf = onShareResultPdf,
                onShareImages = onShareResultImages,
            )

            LaunchedEffect(executionState) { onRefreshExports() }
            ExportsSection(
                exports = exports,
                isOpenInTab = isExportOpenInTab,
                onOpen = onOpenResultPdf,
                onShare = { file ->
                    val format = PageImageFormat.entries.firstOrNull { file.extension.equals(it.extension, true) }
                    if (format == null) onShareResultPdf(file) else onShareResultImages(listOf(file), format)
                },
                onDelete = onDeleteExport,
            )
        }
    }
}

/**
 * Écran plein écran Images -> PDF (accessible depuis l'accueil ou via partage Aves `ACTION_SEND`).
 */
@Composable
fun ImagesToPdfScreen(
    items: List<PendingImageItem>,
    executionState: ToolboxExecutionState,
    onAddImagesClick: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onCreatePdf: () -> Unit,
    onCancelRunning: () -> Unit,
    onOpenResultPdf: (File) -> Unit,
    onSaveResultPdfAs: (File) -> Unit,
    onShareResultPdf: (File) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val isRunning = executionState is ToolboxExecutionState.Running

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(p.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.surface)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = SignetSpacing.xs, vertical = SignetSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignetIconButton(
                    icon = SignetIconKind.Back,
                    description = stringResource(R.string.toolbox_back),
                    onClick = onBack,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = SignetSpacing.xs),
                ) {
                    BasicText(
                        text = stringResource(R.string.images_to_pdf_title),
                        style = t.title.copy(color = p.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    BasicText(
                        text = stringResource(R.string.images_to_pdf_subtitle),
                        style = t.caption.copy(color = p.textSecondary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = SignetSpacing.lg, vertical = SignetSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SignetSpacing.md),
        ) {
            SignetSecondaryButton(
                label = stringResource(R.string.images_to_pdf_add),
                icon = SignetIconKind.Plus,
                onClick = onAddImagesClick,
                modifier = Modifier.fillMaxWidth(),
            )

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SignetShapes.card)
                        .background(p.surface)
                        .border(1.dp, p.rule, SignetShapes.card)
                        .padding(SignetSpacing.lg),
                ) {
                    BasicText(
                        text = stringResource(R.string.images_to_pdf_empty),
                        style = t.body.copy(color = p.textSecondary),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(SignetSpacing.xs)) {
                    items.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SignetSpacing.minTouch)
                                .clip(SignetShapes.card)
                                .background(p.surface)
                                .border(1.dp, p.rule, SignetShapes.card)
                                .padding(start = SignetSpacing.md, end = SignetSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = stringResource(R.string.outline_page_num, idx + 1),
                                style = t.folio.copy(color = p.accent),
                            )
                            Spacer(Modifier.width(SignetSpacing.sm))
                            BasicText(
                                text = item.displayName,
                                style = t.body.copy(color = p.text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (idx > 0) {
                                SignetIconButton(
                                    icon = SignetIconKind.ChevronUp,
                                    description = stringResource(R.string.images_to_pdf_move_up, item.displayName),
                                    onClick = { onMoveUp(idx) },
                                )
                            }
                            if (idx + 1 < items.size) {
                                SignetIconButton(
                                    icon = SignetIconKind.ChevronDown,
                                    description = stringResource(R.string.images_to_pdf_move_down, item.displayName),
                                    onClick = { onMoveDown(idx) },
                                )
                            }
                            SignetIconButton(
                                icon = SignetIconKind.Close,
                                description = stringResource(R.string.images_to_pdf_remove, item.displayName),
                                onClick = { onRemove(idx) },
                            )
                        }
                    }
                }

                if (!isRunning) {
                    SignetPrimaryButton(
                        label = pluralStringResource(R.plurals.images_to_pdf_create, items.size, items.size),
                        icon = SignetIconKind.ExportImage,
                        onClick = onCreatePdf,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            ToolboxExecutionCard(
                executionState = executionState,
                onCancel = onCancelRunning,
                onOpenPdf = onOpenResultPdf,
                onSavePdfAs = onSaveResultPdfAs,
                onSharePdf = onShareResultPdf,
                onShareImages = { _, _ -> },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolboxExecutionCard(
    executionState: ToolboxExecutionState,
    onCancel: () -> Unit,
    onOpenPdf: (File) -> Unit,
    onSavePdfAs: (File) -> Unit,
    onSharePdf: (File) -> Unit,
    onShareImages: (List<File>, PageImageFormat) -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type

    when (executionState) {
        ToolboxExecutionState.Idle -> Unit
        is ToolboxExecutionState.Running -> {
            val pct = (executionState.progress.fraction * 100f).roundToInt().coerceIn(0, 100)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.dp, p.accent, SignetShapes.card)
                    .padding(SignetSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                BasicText(
                    text = stringResource(R.string.toolbox_running, pct),
                    style = t.action.copy(color = p.text),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(SignetShapes.page)
                        .background(p.rule),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(executionState.progress.fraction.coerceIn(0.05f, 1f))
                            .height(6.dp)
                            .clip(SignetShapes.page)
                            .background(p.accent),
                    )
                }
                SignetSecondaryButton(
                    label = stringResource(R.string.toolbox_cancel_job),
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        ToolboxExecutionState.Cancelled -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.dp, p.border, SignetShapes.card)
                    .padding(SignetSpacing.md),
            ) {
                BasicText(
                    text = stringResource(R.string.toolbox_cancelled),
                    style = t.body.copy(color = p.textSecondary),
                )
            }
        }
        is ToolboxExecutionState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.accentTint)
                    .border(1.dp, p.accent, SignetShapes.card)
                    .padding(SignetSpacing.md),
            ) {
                BasicText(
                    text = executionState.message,
                    style = t.body.copy(color = p.text),
                )
            }
        }
        is ToolboxExecutionState.PdfReady -> {
            val out = executionState.output
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.5.dp, p.accent, SignetShapes.card)
                    .padding(SignetSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                BasicText(
                    text = out.outputFile.name,
                    style = t.title.copy(color = p.text),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = pluralStringResource(
                        R.plurals.toolbox_result_pdf_meta,
                        out.pageCount,
                        out.pageCount,
                        formatBytes(out.sizeBytes),
                    ),
                    style = t.folio.copy(color = p.accent),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
                ) {
                    SignetPrimaryButton(
                        label = stringResource(R.string.toolbox_open_result),
                        icon = SignetIconKind.FolderOpen,
                        onClick = { onOpenPdf(out.outputFile) },
                    )
                    SignetSecondaryButton(
                        label = stringResource(R.string.toolbox_save_as),
                        onClick = { onSavePdfAs(out.outputFile) },
                    )
                    SignetSecondaryButton(
                        label = stringResource(R.string.toolbox_share_result),
                        icon = SignetIconKind.Share,
                        onClick = { onSharePdf(out.outputFile) },
                    )
                }
            }
        }
        is ToolboxExecutionState.SplitReady -> {
            val parts = executionState.output.files
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.5.dp, p.accent, SignetShapes.card)
                    .padding(SignetSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                BasicText(
                    text = pluralStringResource(R.plurals.toolbox_result_split_summary, parts.size, parts.size),
                    style = t.title.copy(color = p.text),
                )
                parts.forEach { part ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SignetShapes.card)
                            .background(p.background)
                            .border(1.dp, p.rule, SignetShapes.card)
                            .padding(SignetSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
                    ) {
                        BasicText(
                            text = part.outputFile.name,
                            style = t.action.copy(color = p.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        BasicText(
                            text = pluralStringResource(
                                R.plurals.toolbox_result_pdf_meta,
                                part.pageCount,
                                part.pageCount,
                                formatBytes(part.sizeBytes),
                            ),
                            style = t.folio.copy(color = p.textSecondary),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
                        ) {
                            SignetSecondaryButton(
                                label = stringResource(R.string.toolbox_open_result),
                                onClick = { onOpenPdf(part.outputFile) },
                            )
                            SignetSecondaryButton(
                                label = stringResource(R.string.toolbox_save_as),
                                onClick = { onSavePdfAs(part.outputFile) },
                            )
                        }
                    }
                }
            }
        }
        is ToolboxExecutionState.ImagesReady -> {
            val out = executionState.output
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.5.dp, p.accent, SignetShapes.card)
                    .padding(SignetSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                BasicText(
                    text = pluralStringResource(
                        R.plurals.toolbox_result_images_summary,
                        out.files.size,
                        out.files.size,
                        formatBytes(out.totalBytes),
                    ),
                    style = t.title.copy(color = p.text),
                )
                out.files.take(8).forEach { file ->
                    BasicText(
                        text = file.name,
                        style = t.folio.copy(color = p.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SignetPrimaryButton(
                    label = stringResource(R.string.toolbox_share_result),
                    icon = SignetIconKind.Share,
                    onClick = { onShareImages(out.files, executionState.format) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun rangeErrorLabel(error: PageRangeError, pageCount: Int): String = when (error) {
    PageRangeError.EMPTY -> stringResource(R.string.toolbox_error_empty)
    PageRangeError.SYNTAX -> stringResource(R.string.toolbox_error_syntax)
    PageRangeError.OUT_OF_BOUNDS -> stringResource(R.string.toolbox_error_bounds, pageCount)
    PageRangeError.REVERSED_RANGE -> stringResource(R.string.toolbox_error_reversed)
    PageRangeError.EMPTY_RESULT -> stringResource(R.string.toolbox_error_all_deleted)
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.FRANCE, "%.2f\u202FMio", bytes / (1024f * 1024f))
    bytes >= 1024L -> String.format(Locale.FRANCE, "%.1f\u202Fko", bytes / 1024f)
    else -> "$bytes\u202Fo"
}
