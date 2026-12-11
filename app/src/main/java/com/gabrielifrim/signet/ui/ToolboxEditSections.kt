package com.gabrielifrim.signet.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.core.domain.PageRangeParseResult
import com.gabrielifrim.signet.core.domain.PageRangeParser
import com.gabrielifrim.signet.core.ui.component.SignetChoiceChip
import com.gabrielifrim.signet.core.ui.component.SignetIconButton
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetPrimaryButton
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme

/** Dernière signature tracée, réutilisable tant que l'app vit. */
private object SignatureMemory {
    val strokes = mutableStateListOf<List<Offset>>()
}

@Composable
private fun ToolField(label: String, value: String, hint: String, onValueChange: (String) -> Unit) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    BasicText(text = label, style = t.section.copy(color = p.text))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SignetSpacing.minTouch)
            .clip(SignetShapes.chip)
            .background(p.surface)
            .border(1.dp, p.border, SignetShapes.chip)
            .padding(SignetSpacing.md),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) BasicText(text = hint, style = t.body.copy(color = p.textSecondary))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = t.folio.copy(color = p.text),
            cursorBrush = SolidColor(p.accent),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        )
    }
}

@Composable
private fun ToolMessage(text: String, isError: Boolean) {
    val p = SignetTheme.palette
    BasicText(text = text, style = SignetTheme.type.caption.copy(color = if (isError) p.accent else p.textSecondary))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OrganizeSection(
    pageCount: Int,
    isRunning: Boolean,
    onRun: (orderZeroBased: List<Int>, rotated: Set<Int>, quarterTurns: Int) -> Unit,
) {
    var orderText by remember(pageCount) { mutableStateOf("1-$pageCount") }
    var rotateText by remember { mutableStateOf("") }
    var turns by remember { mutableIntStateOf(1) }
    ToolField(stringResource(R.string.toolbox_organize_order), orderText, stringResource(R.string.toolbox_organize_order_hint)) { orderText = it }
    val order = PageRangeParser.parseOrdered(orderText, pageCount)
    if (order == null) ToolMessage(stringResource(R.string.toolbox_organize_invalid, pageCount), isError = true)
    ToolField(stringResource(R.string.toolbox_organize_rotate), rotateText, stringResource(R.string.toolbox_organize_rotate_hint)) { rotateText = it }
    val rotated: Set<Int>? = if (rotateText.isBlank()) {
        emptySet()
    } else {
        (PageRangeParser.parseSingleSelection(rotateText, pageCount) as? PageRangeParseResult.Valid)?.zeroBasedPages?.toSet()
    }
    if (rotated == null) ToolMessage(stringResource(R.string.toolbox_organize_invalid, pageCount), isError = true)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm)) {
        listOf(1 to R.string.toolbox_rotate_90, 2 to R.string.toolbox_rotate_180, 3 to R.string.toolbox_rotate_270).forEach { (q, label) ->
            SignetChoiceChip(label = stringResource(label), isSelected = turns == q, onClick = { turns = q })
        }
    }
    if (!isRunning && order != null && rotated != null) {
        SignetPrimaryButton(
            label = stringResource(R.string.toolbox_action_organize),
            icon = SignetIconKind.PagesGrid,
            onClick = { onRun(order, rotated, turns) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun MergeSection(isRunning: Boolean, onRun: (List<Uri>) -> Unit) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val context = LocalContext.current
    val added = remember { mutableStateListOf<Pair<Uri, String>>() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        added += uris.map { uri ->
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            uri to (name ?: uri.lastPathSegment.orEmpty())
        }
    }
    ToolMessage(stringResource(R.string.toolbox_merge_explain), isError = false)
    added.forEachIndexed { i, (_, name) ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            BasicText(
                text = "${i + 2}. $name",
                style = t.body.copy(color = p.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            SignetIconButton(
                icon = SignetIconKind.Close,
                description = stringResource(R.string.toolbox_merge_remove, name),
                onClick = { added.removeAt(i) },
            )
        }
    }
    SignetSecondaryButton(
        label = stringResource(R.string.toolbox_merge_add),
        icon = SignetIconKind.Plus,
        onClick = { picker.launch(arrayOf("application/pdf")) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (!isRunning && added.isNotEmpty()) {
        SignetPrimaryButton(
            label = stringResource(R.string.toolbox_action_merge),
            icon = SignetIconKind.DoublePage,
            onClick = { onRun(added.map { it.first }) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SignSection(
    pageCount: Int,
    currentPageIndex: Int,
    isRunning: Boolean,
    onRun: (pageIndex: Int, strokes: FloatArray) -> Unit,
) {
    val p = SignetTheme.palette
    var pageText by remember(currentPageIndex) { mutableStateOf((currentPageIndex + 1).toString()) }
    var position by remember { mutableIntStateOf(2) }
    val strokes = SignatureMemory.strokes
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var padSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    ToolField(stringResource(R.string.toolbox_sign_page), pageText, "1") { pageText = it }
    val page = pageText.trim().toIntOrNull()?.takeIf { it in 1..pageCount }
    if (page == null) ToolMessage(stringResource(R.string.toolbox_organize_invalid, pageCount), isError = true)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm)) {
        listOf(R.string.toolbox_sign_left, R.string.toolbox_sign_center, R.string.toolbox_sign_right).forEachIndexed { i, label ->
            SignetChoiceChip(label = stringResource(label), isSelected = position == i, onClick = { position = i })
        }
    }
    ToolMessage(stringResource(R.string.toolbox_sign_pad), isError = false)
    val ink = Color(0xFF1A1A2E)
    val padDescription = stringResource(R.string.toolbox_sign_pad)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(3f)
            .clip(SignetShapes.card)
            // Le pavé imite le papier : blanc dans tous les thèmes, comme la page PDF.
            .background(Color.White)
            .border(1.dp, p.border, SignetShapes.card)
            .semantics { contentDescription = padDescription }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { current = listOf(it) },
                    onDrag = { change, _ -> current = current + change.position },
                    onDragEnd = {
                        if (current.size > 1) strokes += current
                        current = emptyList()
                    },
                )
            },
    ) {
        padSize = size
        (strokes + listOf(current)).filter { it.size > 1 }.forEach { pts ->
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, ink, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    SignetSecondaryButton(
        label = stringResource(R.string.toolbox_sign_clear),
        icon = SignetIconKind.Trash,
        onClick = { strokes.clear() },
        modifier = Modifier.fillMaxWidth(),
    )
    if (!isRunning && page != null && strokes.isNotEmpty() && padSize.width > 0f) {
        SignetPrimaryButton(
            label = stringResource(R.string.toolbox_action_sign),
            icon = SignetIconKind.Shield,
            onClick = { onRun(page - 1, signatureToPage(strokes, padSize.width, padSize.height, position)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Place le tracé du pavé (3:1) dans un cadre en bas de page : 36 % de la largeur, hauteur adaptée au A4.
 * shortcut: cadre calibré pour le A4 / Letter portrait ; sur un format très différent la signature s'étire un peu.
 */
internal fun signatureToPage(strokes: List<List<Offset>>, padW: Float, padH: Float, position: Int): FloatArray {
    val boxW = 0.36f
    val boxH = 0.085f
    val left = floatArrayOf(0.06f, 0.32f, 0.58f)[position]
    val top = 0.86f
    val out = ArrayList<Float>()
    strokes.forEachIndexed { i, pts ->
        if (i > 0) out += listOf(Float.NaN, Float.NaN)
        pts.forEach { o ->
            out += left + (o.x / padW).coerceIn(0f, 1f) * boxW
            out += top + (o.y / padH).coerceIn(0f, 1f) * boxH
        }
    }
    return out.toFloatArray()
}

/** « Mes exports » : ouvrir, partager, supprimer (avec confirmation, jamais un fichier ouvert dans un onglet). */
@Composable
internal fun ExportsSection(
    exports: List<java.io.File>,
    isOpenInTab: (java.io.File) -> Boolean,
    onOpen: (java.io.File) -> Unit,
    onShare: (java.io.File) -> Unit,
    onDelete: (java.io.File) -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    var confirming by remember { mutableStateOf<java.io.File?>(null) }
    BasicText(text = stringResource(R.string.toolbox_exports_title), style = t.section.copy(color = p.text))
    if (exports.isEmpty()) {
        ToolMessage(stringResource(R.string.toolbox_exports_empty), isError = false)
        return
    }
    exports.forEach { file ->
        val name = file.name
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            BasicText(
                text = name,
                style = t.caption.copy(color = p.text),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (name.endsWith(".pdf", ignoreCase = true)) {
                SignetIconButton(
                    icon = SignetIconKind.FolderOpen,
                    description = stringResource(R.string.toolbox_exports_open, name),
                    onClick = { onOpen(file) },
                )
            }
            SignetIconButton(
                icon = SignetIconKind.Share,
                description = stringResource(R.string.toolbox_exports_share, name),
                onClick = { onShare(file) },
            )
            if (!isOpenInTab(file)) {
                SignetIconButton(
                    icon = SignetIconKind.Trash,
                    description = stringResource(R.string.toolbox_exports_delete, name),
                    onClick = { confirming = file },
                )
            }
        }
        if (confirming == file) {
            Row(horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                SignetSecondaryButton(
                    label = stringResource(R.string.toolbox_exports_cancel),
                    onClick = { confirming = null },
                    modifier = Modifier.weight(1f),
                )
                SignetPrimaryButton(
                    label = stringResource(R.string.toolbox_exports_confirm),
                    icon = SignetIconKind.Trash,
                    onClick = {
                        confirming = null
                        onDelete(file)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
