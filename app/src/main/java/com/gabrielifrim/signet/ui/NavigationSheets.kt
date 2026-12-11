package com.gabrielifrim.signet.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.core.domain.BookmarkEntry
import com.gabrielifrim.signet.core.domain.OutlineItem
import com.gabrielifrim.signet.core.domain.OutlineTreeFlattener
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.pdfrender.PdfDocumentSession
import com.gabrielifrim.signet.core.pdfrender.ThumbnailDiskCache
import com.gabrielifrim.signet.core.ui.component.SignetBottomSheet
import com.gabrielifrim.signet.core.ui.component.SignetIcon
import com.gabrielifrim.signet.core.ui.component.SignetIconButton
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetPrimaryButton
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme

@Composable
fun OutlineSheet(
    outline: List<OutlineItem>,
    currentPageIndex: Int,
    onSelectPage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    var query by remember { mutableStateOf("") }
    var expandedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    val rows = remember(outline, expandedIds, query) {
        OutlineTreeFlattener.flatten(outline, expandedIds, query)
    }

    SignetBottomSheet(
        title = stringResource(R.string.outline_title),
        closeDescription = stringResource(R.string.sheet_close),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
            if (outline.isEmpty()) {
                BasicText(
                    text = stringResource(R.string.outline_empty),
                    style = t.body.copy(color = p.textSecondary),
                    modifier = Modifier.padding(vertical = SignetSpacing.lg),
                )
            } else {
                // Champ de filtre hiérarchique insensible aux accents
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SignetSpacing.minTouch)
                        .clip(SignetShapes.chip)
                        .background(p.background)
                        .border(1.dp, p.border, SignetShapes.chip)
                        .padding(horizontal = SignetSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SignetIcon(kind = SignetIconKind.Search, tint = p.textSecondary, size = 18.dp)
                    Spacer(Modifier.width(SignetSpacing.sm))
                    val filterDesc = stringResource(R.string.outline_filter_hint)
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            BasicText(
                                text = filterDesc,
                                style = t.body.copy(color = p.textSecondary),
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = t.body.copy(color = p.text),
                            cursorBrush = SolidColor(p.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = filterDesc },
                        )
                    }
                }
                Spacer(Modifier.height(SignetSpacing.md))

                if (rows.isEmpty()) {
                    BasicText(
                        text = stringResource(R.string.outline_no_match),
                        style = t.body.copy(color = p.textSecondary),
                        modifier = Modifier.padding(vertical = SignetSpacing.md),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(SignetSpacing.xs)) {
                        rows.take(150).forEach { row ->
                            val isCurrent = row.pageIndex == currentPageIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = SignetSpacing.minTouch)
                                    .clip(SignetShapes.card)
                                    .background(if (isCurrent) p.accentTint else Color.Transparent)
                                    .clickable(role = Role.Button) {
                                        onSelectPage(row.pageIndex)
                                        onDismiss()
                                    }
                                    .padding(
                                        start = (SignetSpacing.sm + (row.depth.coerceAtMost(4) * 14).dp),
                                        end = SignetSpacing.sm,
                                        top = SignetSpacing.xs,
                                        bottom = SignetSpacing.xs,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (row.hasChildren && query.isBlank()) {
                                    SignetIconButton(
                                        icon = if (row.isExpanded) SignetIconKind.ChevronDown else SignetIconKind.ChevronNext,
                                        description = stringResource(
                                            if (row.isExpanded) R.string.outline_collapse else R.string.outline_expand,
                                        ),
                                        onClick = {
                                            expandedIds = if (row.id in expandedIds) {
                                                expandedIds - row.id
                                            } else {
                                                expandedIds + row.id
                                            }
                                        },
                                    )
                                } else if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = SignetSpacing.sm)
                                            .size(8.dp)
                                            .clip(SignetShapes.chip)
                                            .background(p.accent),
                                    )
                                }
                                BasicText(
                                    text = row.title,
                                    style = (if (row.depth == 0) t.action else t.body).copy(
                                        color = if (isCurrent) p.accent else p.text,
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(SignetSpacing.sm))
                                BasicText(
                                    text = stringResource(R.string.outline_page_num, row.pageIndex + 1),
                                    style = t.folio.copy(color = if (isCurrent) p.accent else p.textSecondary),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksSheet(
    bookmarks: List<BookmarkEntry>,
    currentPageIndex: Int,
    onToggleCurrentPage: () -> Unit,
    onSelectBookmark: (Int) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val isCurrentBookmarked = bookmarks.any { it.pageIndex == currentPageIndex }

    SignetBottomSheet(
        title = stringResource(R.string.bookmarks_title),
        closeDescription = stringResource(R.string.sheet_close),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            SignetPrimaryButton(
                label = stringResource(
                    if (isCurrentBookmarked) R.string.bookmarks_unmark_page else R.string.bookmarks_mark_page,
                    currentPageIndex + 1,
                ),
                icon = if (isCurrentBookmarked) SignetIconKind.RibbonFilled else SignetIconKind.RibbonOutline,
                onClick = onToggleCurrentPage,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(SignetSpacing.md))

            if (bookmarks.isEmpty()) {
                BasicText(
                    text = stringResource(R.string.bookmarks_empty),
                    style = t.body.copy(color = p.textSecondary),
                    modifier = Modifier.padding(vertical = SignetSpacing.md),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm)) {
                    bookmarks.forEach { bm ->
                        val active = bm.pageIndex == currentPageIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SignetSpacing.minTouch)
                                .clip(SignetShapes.card)
                                .background(if (active) p.accentTint else p.background)
                                .border(1.dp, if (active) p.accent else p.rule, SignetShapes.card)
                                .clickable(role = Role.Button) {
                                    onSelectBookmark(bm.pageIndex)
                                    onDismiss()
                                }
                                .padding(start = SignetSpacing.md, top = SignetSpacing.sm, bottom = SignetSpacing.sm, end = SignetSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(32.dp)
                                    .clip(SignetShapes.page)
                                    .background(p.accent),
                            )
                            Spacer(Modifier.width(SignetSpacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = bm.label,
                                    style = t.action.copy(color = if (active) p.accent else p.text),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicText(
                                text = stringResource(R.string.bookmarks_page_tag, bm.pageIndex + 1),
                                style = t.folio.copy(color = if (active) p.accent else p.textSecondary),
                            )
                            Spacer(Modifier.width(SignetSpacing.xs))
                            SignetIconButton(
                                icon = SignetIconKind.Trash,
                                description = stringResource(R.string.bookmarks_delete),
                                onClick = { onDeleteBookmark(bm.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThumbnailsOverlay(
    documentKey: String,
    session: PdfDocumentSession,
    thumbnailCache: ThumbnailDiskCache,
    pageCount: Int,
    pageSizes: List<PageSizePx>,
    currentPageIndex: Int,
    bookmarkedPages: Set<Int>,
    onSelectPage: (Int) -> Unit,
    onOpenJumpToPage: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = (currentPageIndex - 3).coerceAtLeast(0),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(p.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Barre supérieure fidèle à la planche : Retour, Pages + sous-titre, Aller à…
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.surface)
                .heightIn(min = 56.dp)
                .padding(horizontal = SignetSpacing.sm, vertical = SignetSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignetIconButton(
                icon = SignetIconKind.Back,
                description = stringResource(R.string.sheet_close),
                onClick = onDismiss,
            )
            Spacer(Modifier.width(SignetSpacing.xs))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = stringResource(R.string.thumbnails_title),
                    style = t.title.copy(color = p.text),
                    modifier = Modifier.semantics { heading() },
                )
                BasicText(
                    text = stringResource(R.string.thumbnails_subtitle, pageCount, bookmarkedPages.size),
                    style = t.folio.copy(color = p.textSecondary),
                )
            }
            SignetSecondaryButton(
                label = stringResource(R.string.reader_jump_to_page),
                onClick = onOpenJumpToPage,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(p.rule),
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = gridState,
            contentPadding = PaddingValues(SignetSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SignetSpacing.md),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(count = pageCount, key = { it }) { pageIdx ->
                val isCurrent = pageIdx == currentPageIndex
                val isBookmarked = pageIdx in bookmarkedPages
                val ratio = pageSizes.getOrNull(pageIdx)?.aspectRatio?.coerceIn(0.55f, 1.5f) ?: 0.707f
                ThumbnailCell(
                    documentKey = documentKey,
                    pageIndex = pageIdx,
                    aspectRatio = ratio,
                    session = session,
                    thumbnailCache = thumbnailCache,
                    isCurrent = isCurrent,
                    isBookmarked = isBookmarked,
                    onClick = {
                        onSelectPage(pageIdx)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun ThumbnailCell(
    documentKey: String,
    pageIndex: Int,
    aspectRatio: Float,
    session: PdfDocumentSession,
    thumbnailCache: ThumbnailDiskCache,
    isCurrent: Boolean,
    isBookmarked: Boolean,
    onClick: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    var bitmap by remember(documentKey, pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(documentKey, pageIndex) {
        val w = 220
        val h = (w / aspectRatio).toInt().coerceIn(140, 380)
        bitmap = thumbnailCache.getOrRender(
            documentKey = documentKey,
            pageIndex = pageIndex,
            widthPx = w,
            heightPx = h,
            render = { session.renderThumbnail(pageIndex, w, h) },
        )
    }

    val desc = stringResource(R.string.thumbnails_page_desc, pageIndex + 1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SignetShapes.card)
            .background(if (isCurrent) p.accentTint else p.surface)
            .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) p.accent else p.rule, SignetShapes.card)
            .semantics { contentDescription = desc }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(SignetSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(SignetShapes.page)
                .background(Color.White)
                .border(1.dp, p.rule, SignetShapes.page),
        ) {
            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (isBookmarked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp)
                        .size(width = 8.dp, height = 18.dp)
                        .background(p.accent),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = stringResource(R.string.outline_page_num, pageIndex + 1),
            style = t.folio.copy(color = if (isCurrent) p.accent else p.textSecondary),
        )
    }
}

@Composable
fun JumpToPageSheet(
    currentPageIndex: Int,
    pageCount: Int,
    onJump: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    var raw by remember { mutableStateOf((currentPageIndex + 1).toString()) }

    fun submit() {
        val parsed = raw.trim().toIntOrNull()
        if (parsed != null && parsed in 1..pageCount) {
            onJump(parsed - 1)
            onDismiss()
        }
    }

    SignetBottomSheet(
        title = stringResource(R.string.reader_jump_title),
        closeDescription = stringResource(R.string.sheet_close),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
            val jumpHint = stringResource(R.string.reader_jump_hint, pageCount)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SignetSpacing.minTouch)
                    .clip(SignetShapes.chip)
                    .background(p.background)
                    .border(1.dp, p.border, SignetShapes.chip)
                    .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.md),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (raw.isEmpty()) {
                    BasicText(
                        text = jumpHint,
                        style = t.body.copy(color = p.textSecondary),
                    )
                }
                BasicTextField(
                    value = raw,
                    onValueChange = { input -> raw = input.filter { it.isDigit() }.take(6) },
                    singleLine = true,
                    textStyle = t.folio.copy(color = p.text),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = jumpHint },
                )
            }
            Spacer(Modifier.height(SignetSpacing.md))
            SignetPrimaryButton(
                label = stringResource(R.string.reader_jump_confirm),
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun PasswordPromptScreen(
    displayName: String,
    wrongPassword: Boolean,
    onSubmitPassword: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    var password by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(SignetSpacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SignetShapes.card)
                .background(p.surface)
                .border(1.dp, p.rule, SignetShapes.card)
                .padding(SignetSpacing.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignetIcon(kind = SignetIconKind.Lock, tint = p.accent, size = 22.dp)
                Spacer(Modifier.width(SignetSpacing.sm))
                BasicText(
                    text = stringResource(R.string.password_title),
                    style = t.title.copy(color = p.text),
                    modifier = Modifier.semantics { heading() },
                )
            }
            Spacer(Modifier.height(SignetSpacing.xs))
            BasicText(
                text = displayName,
                style = t.folio.copy(color = p.textSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            BasicText(
                text = stringResource(R.string.password_body),
                style = t.body.copy(color = p.textSecondary),
            )
            if (wrongPassword) {
                Spacer(Modifier.height(SignetSpacing.sm))
                BasicText(
                    text = stringResource(R.string.password_wrong),
                    style = t.action.copy(color = p.accent),
                )
            }
            Spacer(Modifier.height(SignetSpacing.md))
            val pwdHint = stringResource(R.string.password_hint)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SignetSpacing.minTouch)
                    .clip(SignetShapes.chip)
                    .background(p.background)
                    .border(1.dp, p.border, SignetShapes.chip)
                    .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.md),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (password.isEmpty()) {
                    BasicText(
                        text = pwdHint,
                        style = t.body.copy(color = p.textSecondary),
                    )
                }
                BasicTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = t.body.copy(color = p.text),
                    cursorBrush = SolidColor(p.accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmitPassword(password) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = pwdHint },
                )
            }
            Spacer(Modifier.height(SignetSpacing.lg))
            SignetPrimaryButton(
                label = stringResource(R.string.password_unlock),
                onClick = { onSubmitPassword(password) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            SignetSecondaryButton(
                label = stringResource(R.string.password_cancel),
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ExternalLinkConfirmSheet(
    url: String,
    onConfirmOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type

    SignetBottomSheet(
        title = stringResource(R.string.external_link_title),
        closeDescription = stringResource(R.string.sheet_close),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            BasicText(
                text = stringResource(R.string.external_link_body),
                style = t.body.copy(color = p.textSecondary),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.background)
                    .border(1.dp, p.rule, SignetShapes.card)
                    .padding(SignetSpacing.md),
            ) {
                BasicText(
                    text = url,
                    style = t.folio.copy(color = p.text),
                )
            }
            Spacer(Modifier.height(SignetSpacing.md))
            SignetPrimaryButton(
                label = stringResource(R.string.external_link_open),
                icon = SignetIconKind.ExternalLink,
                onClick = onConfirmOpen,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            SignetSecondaryButton(
                label = stringResource(R.string.external_link_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
