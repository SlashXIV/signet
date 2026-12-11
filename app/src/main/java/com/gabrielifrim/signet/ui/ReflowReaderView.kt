package com.gabrielifrim.signet.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ReflowParagraph
import com.gabrielifrim.signet.core.domain.ReflowTextFormatter
import com.gabrielifrim.signet.core.pdfrender.PdfDocumentSession
import com.gabrielifrim.signet.core.ui.component.SignetIconButton
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme

/**
 * Mode Texte / Reflow accessible (J3) : recompose le texte extrait par PDFium
 * en paragraphes fluides, sans défilement horizontal même à 200 % de police système.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReflowReaderView(
    documentKey: String,
    displayName: String,
    session: PdfDocumentSession,
    currentPageIndex: Int,
    pageCount: Int,
    pageTheme: PageTheme,
    reflowFontScalePercent: Int,
    onChangeReflowScale: (Int) -> Unit,
    onNavigateToPage: (Int) -> Unit,
    onOpenPageThemes: () -> Unit,
    onExitReflow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val scrollState = rememberScrollState()
    var paragraphs by remember(documentKey, currentPageIndex) { mutableStateOf<List<ReflowParagraph>?>(null) }

    LaunchedEffect(documentKey, currentPageIndex) {
        val raw = session.getPagePlainText(currentPageIndex)
        paragraphs = ReflowTextFormatter.formatPageText(raw)
        scrollState.scrollTo(0)
    }

    val (paperBg, paperInk, paperMuted) = when (pageTheme) {
        PageTheme.ORIGINAL -> Triple(Color(0xFFFFFFFF), Color(0xFF19151E), Color(0xFF5A5263))
        PageTheme.PAPER -> Triple(Color(0xFFF6EFE0), Color(0xFF241F18), Color(0xFF5D5347))
        PageTheme.SMART_DARK -> Triple(Color(0xFF1C1822), Color(0xFFECE8F0), Color(0xFFB7AEC1))
        PageTheme.OLED_BLACK -> Triple(Color(0xFF000000), Color(0xFFE4E0EA), Color(0xFFAFA8B8))
    }

    val scaleFactor = (reflowFontScalePercent / 100f).coerceIn(0.8f, 2.0f)
    val bodyStyle = t.body.copy(
        color = paperInk,
        fontSize = t.body.fontSize * scaleFactor,
        lineHeight = t.body.lineHeight * scaleFactor,
    )
    val headingStyle = t.section.copy(
        color = paperInk,
        fontSize = t.section.fontSize * scaleFactor,
        lineHeight = t.section.lineHeight * scaleFactor,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(paperBg),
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
                    description = stringResource(R.string.reflow_back_to_pdf),
                    onClick = onExitReflow,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = SignetSpacing.xs),
                ) {
                    BasicText(
                        text = stringResource(R.string.reflow_title),
                        style = t.title.copy(color = p.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    BasicText(
                        text = displayName,
                        style = t.caption.copy(color = p.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SignetIconButton(
                    icon = SignetIconKind.PageTheme,
                    description = stringResource(R.string.reader_page_theme_desc),
                    onClick = onOpenPageThemes,
                )
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
        }

        // Corps recomposé fluide (jamais de défilement horizontal)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = SignetSpacing.lg, vertical = SignetSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SignetSpacing.md),
        ) {
            val loaded = paragraphs
            when {
                loaded == null -> {
                    BasicText(
                        text = stringResource(R.string.reader_loading),
                        style = bodyStyle.copy(color = paperMuted),
                    )
                }
                loaded.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, p.rule, SignetShapes.card)
                            .padding(SignetSpacing.lg),
                    ) {
                        BasicText(
                            text = stringResource(R.string.reflow_empty_page),
                            style = bodyStyle.copy(color = paperMuted),
                        )
                    }
                }
                else -> {
                    loaded.forEach { para ->
                        BasicText(
                            text = para.text,
                            style = if (para.isHeading) headingStyle else bodyStyle,
                            modifier = if (para.isHeading) Modifier.semantics { heading() } else Modifier,
                        )
                    }
                }
            }
            Spacer(Modifier.height(SignetSpacing.lg))
        }

        // Barre inférieure : taille de texte + navigation page précédente / suivante
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.surface)
                .navigationBarsPadding(),
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SignetSpacing.sm, vertical = SignetSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                SignetSecondaryButton(
                    label = stringResource(R.string.reflow_font_smaller),
                    onClick = { onChangeReflowScale((reflowFontScalePercent - 20).coerceAtLeast(80)) },
                )
                BasicText(
                    text = stringResource(R.string.reflow_scale_value, reflowFontScalePercent),
                    style = t.folio.copy(color = p.accent),
                    modifier = Modifier.padding(horizontal = SignetSpacing.xs),
                )
                SignetSecondaryButton(
                    label = stringResource(R.string.reflow_font_larger),
                    onClick = { onChangeReflowScale((reflowFontScalePercent + 20).coerceAtMost(200)) },
                )
                Spacer(Modifier.width(SignetSpacing.sm))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
                ) {
                    SignetIconButton(
                        icon = SignetIconKind.ChevronPrev,
                        description = stringResource(R.string.reflow_prev_page),
                        onClick = {
                            if (currentPageIndex > 0) onNavigateToPage(currentPageIndex - 1)
                        },
                    )
                    BasicText(
                        text = stringResource(R.string.reflow_page_counter, currentPageIndex + 1, pageCount),
                        style = t.folio.copy(color = p.text),
                    )
                    SignetIconButton(
                        icon = SignetIconKind.ChevronNext,
                        description = stringResource(R.string.reflow_next_page),
                        onClick = {
                            if (currentPageIndex + 1 < pageCount) onNavigateToPage(currentPageIndex + 1)
                        },
                    )
                }
            }
        }
    }
}
