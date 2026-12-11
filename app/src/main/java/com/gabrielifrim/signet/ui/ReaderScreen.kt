package com.gabrielifrim.signet.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.ReaderUiState
import com.gabrielifrim.signet.core.domain.ColumnZoomMath
import com.gabrielifrim.signet.core.domain.ContinuousLayoutPlanner
import com.gabrielifrim.signet.core.domain.CropMargins
import com.gabrielifrim.signet.core.domain.DoublePagePlanner
import com.gabrielifrim.signet.core.domain.NormalizedRect
import com.gabrielifrim.signet.core.domain.OpenTabEntry
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ScrollMode
import com.gabrielifrim.signet.core.domain.SpreadSlotRect
import com.gabrielifrim.signet.core.domain.TextSelection
import com.gabrielifrim.signet.core.domain.TileCoord
import com.gabrielifrim.signet.core.domain.TileGridPlanner
import com.gabrielifrim.signet.core.domain.TileRect
import com.gabrielifrim.signet.core.domain.TileRequest
import com.gabrielifrim.signet.core.domain.ViewportMath
import com.gabrielifrim.signet.core.domain.ViewportState
import com.gabrielifrim.signet.core.pdfrender.ThumbnailDiskCache
import com.gabrielifrim.signet.core.pdfrender.TileBitmapCache
import com.gabrielifrim.signet.core.ui.component.SignetIcon
import com.gabrielifrim.signet.core.ui.component.SignetIconButton
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetPrimaryButton
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.motion.LocalMotionLevel
import com.gabrielifrim.signet.core.ui.motion.SignetMotion
import com.gabrielifrim.signet.core.ui.motion.rememberSignetHaptics
import com.gabrielifrim.signet.core.ui.theme.PageThemeFilter
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private val MarkerYellowHighlight = Color(0x99FFF176)

@Composable
fun ReaderScreen(
    state: ReaderUiState,
    openTabs: List<OpenTabEntry>,
    preservePhotosInDark: Boolean,
    tileCache: TileBitmapCache,
    thumbnailCache: ThumbnailDiskCache,
    bookmarkedPages: Set<Int>,
    onBackClick: () -> Unit,
    onOpenAnotherPdf: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onSubmitPassword: (String) -> Unit,
    onNavigateToPage: (pageIndex: Int, recordJumpHistory: Boolean) -> Unit,
    onPopJumpHistory: () -> Unit,
    onViewportChanged: (pageIndex: Int, zoom: Float, normX: Float, normY: Float) -> Unit,
    onConsumeRestoredHint: () -> Unit,
    onToggleBars: () -> Unit,
    onOpenCropSheet: () -> Unit,
    onToggleHorizontalLock: () -> Unit,
    onToggleReflow: () -> Unit,
    onRequestPhotoRegions: (Int) -> Unit,
    onOpenOutline: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenThumbnails: () -> Unit,
    onOpenJumpToPage: () -> Unit,
    onOpenPageThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSearchMatch: (Int) -> Unit,
    onSetTextSelection: (TextSelection?) -> Unit,
    onCopyText: (String) -> Unit,
    onRequestExternalLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type

    when (state) {
        ReaderUiState.Idle -> Unit
        is ReaderUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(p.background)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        text = stringResource(R.string.reader_loading),
                        style = t.title.copy(color = p.text),
                    )
                    Spacer(Modifier.height(SignetSpacing.sm))
                    BasicText(
                        text = state.displayName,
                        style = t.caption.copy(color = p.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        is ReaderUiState.PasswordRequired -> {
            PasswordPromptScreen(
                displayName = state.displayName,
                wrongPassword = state.wrongPassword,
                onSubmitPassword = onSubmitPassword,
                onCancel = onBackClick,
                modifier = modifier,
            )
        }
        is ReaderUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(p.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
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
                    BasicText(
                        text = stringResource(R.string.reader_error_title),
                        style = t.title.copy(color = p.text),
                    )
                    Spacer(Modifier.height(SignetSpacing.sm))
                    BasicText(
                        text = stringResource(R.string.reader_error_generic),
                        style = t.body.copy(color = p.textSecondary),
                    )
                    Spacer(Modifier.height(SignetSpacing.lg))
                    SignetPrimaryButton(
                        label = stringResource(R.string.reader_retry_open),
                        icon = SignetIconKind.FolderOpen,
                        onClick = onOpenAnotherPdf,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(SignetSpacing.sm))
                    SignetSecondaryButton(
                        label = stringResource(R.string.reader_back),
                        onClick = onBackClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        is ReaderUiState.Ready -> {
            ReaderReadyContent(
                state = state,
                openTabs = openTabs,
                preservePhotosInDark = preservePhotosInDark,
                tileCache = tileCache,
                thumbnailCache = thumbnailCache,
                bookmarkedPages = bookmarkedPages,
                onBackClick = onBackClick,
                onOpenAnotherPdf = onOpenAnotherPdf,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onNavigateToPage = onNavigateToPage,
                onPopJumpHistory = onPopJumpHistory,
                onViewportChanged = onViewportChanged,
                onConsumeRestoredHint = onConsumeRestoredHint,
                onToggleBars = onToggleBars,
                onOpenCropSheet = onOpenCropSheet,
                onToggleHorizontalLock = onToggleHorizontalLock,
                onToggleReflow = onToggleReflow,
                onRequestPhotoRegions = onRequestPhotoRegions,
                onOpenOutline = onOpenOutline,
                onOpenBookmarks = onOpenBookmarks,
                onOpenThumbnails = onOpenThumbnails,
                onOpenJumpToPage = onOpenJumpToPage,
                onOpenPageThemes = onOpenPageThemes,
                onOpenSettings = onOpenSettings,
                onOpenSearch = onOpenSearch,
                onCloseSearch = onCloseSearch,
                onSearchQueryChange = onSearchQueryChange,
                onSelectSearchMatch = onSelectSearchMatch,
                onSetTextSelection = onSetTextSelection,
                onCopyText = onCopyText,
                onRequestExternalLink = onRequestExternalLink,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun ReaderReadyContent(
    state: ReaderUiState.Ready,
    openTabs: List<OpenTabEntry>,
    preservePhotosInDark: Boolean,
    tileCache: TileBitmapCache,
    thumbnailCache: ThumbnailDiskCache,
    bookmarkedPages: Set<Int>,
    onBackClick: () -> Unit,
    onOpenAnotherPdf: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNavigateToPage: (pageIndex: Int, recordJumpHistory: Boolean) -> Unit,
    onPopJumpHistory: () -> Unit,
    onViewportChanged: (pageIndex: Int, zoom: Float, normX: Float, normY: Float) -> Unit,
    onConsumeRestoredHint: () -> Unit,
    onToggleBars: () -> Unit,
    onOpenCropSheet: () -> Unit,
    onToggleHorizontalLock: () -> Unit,
    onToggleReflow: () -> Unit,
    onRequestPhotoRegions: (Int) -> Unit,
    onOpenOutline: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenThumbnails: () -> Unit,
    onOpenJumpToPage: () -> Unit,
    onOpenPageThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSearchMatch: (Int) -> Unit,
    onSetTextSelection: (TextSelection?) -> Unit,
    onCopyText: (String) -> Unit,
    onRequestExternalLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val motionLevel = LocalMotionLevel.current
    val haptics = rememberSignetHaptics()
    val scope = rememberCoroutineScope()

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()

    // État partagé de zoom/pan (continu vertical, page par page ou double page)
    var zoom by remember(state.documentKey) { mutableFloatStateOf(1f) }
    var scrollY by remember(state.documentKey) { mutableFloatStateOf(0f) }
    var offsetX by remember(state.documentKey) { mutableFloatStateOf(0f) }
    var singlePageOffsetY by remember(state.documentKey, state.currentPageIndex) { mutableFloatStateOf(0f) }

    var tileRenderRevision by remember { mutableIntStateOf(0) }
    var baseRenderRevision by remember { mutableIntStateOf(0) }
    var flingJob by remember { mutableStateOf<Job?>(null) }

    // Aperçu miniature pendant le glissement sur la barre rapide
    var scrubbingPageIndex by remember { mutableStateOf<Int?>(null) }
    var scrubPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val isLandscape = vpW > vpH && vpW > 0f
    val pageGapPx = 22f
    val topBarClearancePx = when {
        isLandscape -> (vpH * 0.16f).coerceIn(0f, 180f)
        openTabs.isNotEmpty() -> (vpH * 0.14f).coerceIn(0f, 380f)
        else -> (vpH * 0.11f).coerceIn(0f, 310f)
    }
    val currentPageSize = state.pageSizesPx.getOrElse(state.currentPageIndex) { PageSizePx(1280, 1810) }

    fun cropForPage(pageIndex: Int): CropMargins =
        state.evenOddCropState.marginsForPage(pageIndex, state.cropMode)

    val continuousLayout = remember(
        state.pageSizesPx,
        vpW,
        vpH,
        zoom,
        state.cropMode,
        state.evenOddCropState,
        topBarClearancePx,
    ) {
        ContinuousLayoutPlanner.buildLayoutWithPerPageCrop(
            pageSizes = state.pageSizesPx,
            viewportWidthPx = vpW,
            zoom = zoom,
            pageGapPx = pageGapPx,
            cropForPage = { idx -> state.evenOddCropState.marginsForPage(idx, state.cropMode) },
            topPaddingPx = topBarClearancePx,
        )
    }

    // Double page (paysage) : planches de 1 ou 2 pages avec option couverture seule
    val spreads = remember(state.pageCount, state.coverPageAlone) {
        DoublePagePlanner.buildSpreads(state.pageCount, state.coverPageAlone)
    }
    val currentSpreadIndex = remember(spreads, state.currentPageIndex) {
        DoublePagePlanner.spreadIndexForPage(spreads, state.currentPageIndex)
    }
    val currentSpread = spreads.getOrNull(currentSpreadIndex)
    val spreadSlots = remember(
        state.scrollMode,
        currentSpread,
        state.pageSizesPx,
        vpW,
        vpH,
        zoom,
        offsetX,
        singlePageOffsetY,
    ) {
        if (state.scrollMode == ScrollMode.DOUBLE_PAGE_LANDSCAPE && currentSpread != null && vpW > 0f && vpH > 0f) {
            DoublePagePlanner.layoutSpread(
                spread = currentSpread,
                pageSizes = state.pageSizesPx,
                viewportWidthPx = vpW,
                viewportHeightPx = vpH,
                zoom = zoom,
                offsetX = offsetX,
                offsetY = singlePageOffsetY,
            )
        } else {
            emptyList()
        }
    }

    // Reprise exacte ou saut programmé (sommaire, signet, lien interne, recherche, scrubber, Retour p. X)
    LaunchedEffect(
        state.documentKey,
        state.jumpRequestId,
        state.restoredHint,
        state.scrollMode,
        viewportSize,
    ) {
        if (vpW <= 0f || vpH <= 0f) return@LaunchedEffect
        val hint = state.restoredHint
        if (hint != null) {
            zoom = hint.zoomScale.coerceIn(ViewportMath.MIN_ZOOM, ViewportMath.MAX_ZOOM)
            val updatedLayout = ContinuousLayoutPlanner.buildLayoutWithPerPageCrop(
                pageSizes = state.pageSizesPx,
                viewportWidthPx = vpW,
                zoom = zoom,
                pageGapPx = pageGapPx,
                cropForPage = { idx -> state.evenOddCropState.marginsForPage(idx, state.cropMode) },
                topPaddingPx = topBarClearancePx,
            )
            when (state.scrollMode) {
                ScrollMode.CONTINUOUS_VERTICAL -> {
                    val baseTop = ContinuousLayoutPlanner.scrollYForPage(
                        layout = updatedLayout,
                        pageIndex = state.jumpTargetPageIndex,
                        viewportHeightPx = vpH,
                        topPaddingPx = vpH * 0.08f,
                    )
                    val slotH = updatedLayout.slots.getOrNull(state.jumpTargetPageIndex)?.heightPx ?: 0f
                    val extraY = hint.normalizedOffsetY.coerceIn(0f, 1f) * slotH * 0.5f
                    scrollY = ContinuousLayoutPlanner.clampScrollY(updatedLayout, baseTop + extraY, vpH)
                    val sampleCrop = cropForPage(state.jumpTargetPageIndex)
                    val maxX = ((updatedLayout.maxPageWidthPx * sampleCrop.visibleWidthFraction - vpW) / 2f)
                        .coerceAtLeast(0f)
                    offsetX = if (state.horizontalLockEnabled) 0f else hint.normalizedOffsetX.coerceIn(-1f, 1f) * maxX
                }
                ScrollMode.SINGLE_PAGE -> {
                    val restored = ViewportMath.fromNormalizedOffsets(
                        zoom = zoom,
                        normalizedOffsetX = hint.normalizedOffsetX,
                        normalizedOffsetY = hint.normalizedOffsetY,
                        pageWidth = currentPageSize.widthPx.toFloat(),
                        pageHeight = currentPageSize.heightPx.toFloat(),
                        viewportWidth = vpW,
                        viewportHeight = vpH,
                    )
                    offsetX = if (state.horizontalLockEnabled) 0f else restored.offsetX
                    singlePageOffsetY = restored.offsetY
                }
                ScrollMode.DOUBLE_PAGE_LANDSCAPE -> {
                    offsetX = 0f
                    singlePageOffsetY = 0f
                }
            }
            onConsumeRestoredHint()
        } else if (state.scrollMode == ScrollMode.CONTINUOUS_VERTICAL) {
            scrollY = ContinuousLayoutPlanner.scrollYForPage(
                layout = continuousLayout,
                pageIndex = state.jumpTargetPageIndex,
                viewportHeightPx = vpH,
                topPaddingPx = vpH * 0.08f,
            )
            offsetX = ContinuousLayoutPlanner.clampOffsetX(
                layout = continuousLayout,
                offsetX = offsetX,
                viewportWidthPx = vpW,
                cropMargins = cropForPage(state.jumpTargetPageIndex),
                horizontalLock = state.horizontalLockEnabled,
            )
        } else {
            singlePageOffsetY = 0f
            offsetX = 0f
        }
    }

    // Si l'utilisateur active le verrou horizontal, recentre immédiatement l'axe X
    LaunchedEffect(state.horizontalLockEnabled) {
        if (state.horizontalLockEnabled) {
            offsetX = 0f
        }
    }

    // Pages visibles (avec 1 page de préchargement au-dessus / en dessous pour le passe 1)
    val visibleSlots = remember(continuousLayout, scrollY, vpH, state.scrollMode) {
        if (state.scrollMode == ScrollMode.CONTINUOUS_VERTICAL) {
            ContinuousLayoutPlanner.visiblePages(continuousLayout, scrollY, vpH, bufferPx = vpH * 0.35f)
        } else {
            emptyList()
        }
    }

    val visiblePageIndices = remember(state.scrollMode, visibleSlots, currentSpread, state.currentPageIndex) {
        when (state.scrollMode) {
            ScrollMode.CONTINUOUS_VERTICAL -> visibleSlots.map { it.pageIndex }
            ScrollMode.DOUBLE_PAGE_LANDSCAPE -> currentSpread?.pages ?: listOf(state.currentPageIndex)
            ScrollMode.SINGLE_PAGE -> listOf(state.currentPageIndex)
        }
    }

    // Préservation sélective des photos : analyse paresseuse des pages visibles en mode sombre / OLED
    LaunchedEffect(state.documentKey, visiblePageIndices, state.pageTheme, preservePhotosInDark) {
        if ((state.pageTheme == PageTheme.SMART_DARK || state.pageTheme == PageTheme.OLED_BLACK) &&
            preservePhotosInDark
        ) {
            visiblePageIndices.forEach { idx -> onRequestPhotoRegions(idx) }
        }
    }

    val basePageIndices = remember(
        visibleSlots,
        state.scrollMode,
        state.currentPageIndex,
        state.pageCount,
        spreads,
        currentSpreadIndex,
    ) {
        when (state.scrollMode) {
            ScrollMode.CONTINUOUS_VERTICAL -> {
                val core = visibleSlots.map { it.pageIndex }
                val minP = ((core.minOrNull() ?: state.currentPageIndex) - 1).coerceAtLeast(0)
                val maxP = ((core.maxOrNull() ?: state.currentPageIndex) + 1).coerceAtMost(state.pageCount - 1)
                (minP..maxP).toList()
            }
            ScrollMode.DOUBLE_PAGE_LANDSCAPE -> {
                val list = ArrayList<Int>(6)
                spreads.getOrNull(currentSpreadIndex)?.pages?.let { list += it }
                spreads.getOrNull(currentSpreadIndex + 1)?.pages?.let { list += it }
                spreads.getOrNull(currentSpreadIndex - 1)?.pages?.let { list += it }
                list.distinct()
            }
            ScrollMode.SINGLE_PAGE -> {
                listOfNotNull(
                    state.currentPageIndex,
                    (state.currentPageIndex + 1).takeIf { it < state.pageCount },
                    (state.currentPageIndex - 1).takeIf { it >= 0 },
                )
            }
        }
    }

    // Passe 1 : rendu basse définition rapide des pages visibles + voisines
    LaunchedEffect(state.documentKey, basePageIndices, viewportSize) {
        if (vpW <= 0f || vpH <= 0f) return@LaunchedEffect
        val baseW = (vpW * 0.52f).roundToInt().coerceIn(300, 720)
        for (pageIdx in basePageIndices) {
            if (tileCache.getBasePage(pageIdx) != null) continue
            val pSize = state.pageSizesPx.getOrElse(pageIdx) { PageSizePx(1280, 1810) }
            val baseH = (baseW / pSize.aspectRatio).roundToInt().coerceAtLeast(64)
            try {
                val bmp = state.session.renderFullPage(pageIdx, baseW, baseH)
                if (bmp != null) {
                    tileCache.putBasePage(pageIdx, bmp)
                    baseRenderRevision++
                }
            } catch (_: CancellationException) {
                break
            }
        }
    }

    // Calcul des tuiles visibles (continu, page par page ou double page paysage)
    val plannedTiles: List<TileRequest> = remember(
        state.scrollMode,
        continuousLayout,
        spreadSlots,
        scrollY,
        offsetX,
        singlePageOffsetY,
        vpW,
        vpH,
        zoom,
        state.cropMode,
        state.evenOddCropState,
        state.currentPageIndex,
        currentPageSize,
    ) {
        if (vpW <= 0f || vpH <= 0f) {
            emptyList()
        } else {
            when (state.scrollMode) {
                ScrollMode.CONTINUOUS_VERTICAL -> ContinuousLayoutPlanner.planVisibleTiles(
                    layout = continuousLayout,
                    scrollY = scrollY,
                    offsetX = offsetX,
                    viewportWidthPx = vpW,
                    viewportHeightPx = vpH,
                    tileSizePx = TileGridPlanner.DEFAULT_TILE_SIZE_PX,
                    prefetchRing = 1,
                    cropForPage = { idx -> state.evenOddCropState.marginsForPage(idx, state.cropMode) },
                )
                ScrollMode.DOUBLE_PAGE_LANDSCAPE -> planSpreadTiles(
                    spreadSlots = spreadSlots,
                    viewportWidthPx = vpW,
                    viewportHeightPx = vpH,
                )
                ScrollMode.SINGLE_PAGE -> {
                    val (scaledW, scaledH) = ViewportMath.scaledPageSize(
                        pageWidth = currentPageSize.widthPx.toFloat(),
                        pageHeight = currentPageSize.heightPx.toFloat(),
                        viewportWidth = vpW,
                        viewportHeight = vpH,
                        zoom = zoom,
                    )
                    val tSize = TileGridPlanner.computeQuantizedTargetSize(scaledW, scaledH)
                    TileGridPlanner.planVisibleTiles(
                        pageIndex = state.currentPageIndex,
                        targetSize = tSize,
                        scaledPageWidthPx = scaledW,
                        scaledPageHeightPx = scaledH,
                        viewportWidthPx = vpW,
                        viewportHeightPx = vpH,
                        offsetX = offsetX,
                        offsetY = singlePageOffsetY,
                        tileSizePx = TileGridPlanner.DEFAULT_TILE_SIZE_PX,
                        prefetchRing = 1,
                    )
                }
            }
        }
    }

    // Clé = ensemble des TileCoord visibles (J2) : pas de redémarrage durant un pan dans la même cellule
    val visibleTileKeys: Set<TileCoord> = remember(plannedTiles) {
        plannedTiles.mapTo(LinkedHashSet(plannedTiles.size)) { it.coord }
    }
    val latestPlannedTiles by rememberUpdatedState(plannedTiles)

    LaunchedEffect(state.documentKey, visibleTileKeys) {
        val requests = latestPlannedTiles
        for (req in requests) {
            if (tileCache.getTile(req.coord) != null) continue
            try {
                val cached = state.session.renderTileIntoCache(
                    coord = req.coord,
                    tileRect = req.rect,
                    cache = tileCache,
                )
                if (cached) {
                    tileRenderRevision++
                }
            } catch (_: CancellationException) {
                tileRenderRevision++
                break
            }
        }
    }

    // Chargement de la miniature d'aperçu pendant le glissement sur la barre rapide
    LaunchedEffect(scrubbingPageIndex) {
        val idx = scrubbingPageIndex
        if (idx == null) {
            scrubPreviewBitmap = null
            return@LaunchedEffect
        }
        val ratio = state.pageSizesPx.getOrNull(idx)?.aspectRatio?.coerceIn(0.55f, 1.5f) ?: 0.707f
        val w = 180
        val h = (w / ratio).toInt().coerceIn(120, 320)
        scrubPreviewBitmap = thumbnailCache.getOrRender(
            documentKey = state.documentKey,
            pageIndex = idx,
            widthPx = w,
            heightPx = h,
            render = { state.session.renderThumbnail(idx, w, h) },
        )
    }

    // États frais pour le bloc pointerInput sans le redémarrer à chaque image
    val stateRef by rememberUpdatedState(state)
    val layoutRef by rememberUpdatedState(continuousLayout)
    val spreadsRef by rememberUpdatedState(spreads)
    val spreadIdxRef by rememberUpdatedState(currentSpreadIndex)
    val spreadSlotsRef by rememberUpdatedState(spreadSlots)
    val topClearanceRef by rememberUpdatedState(topBarClearancePx)
    val vpWRef by rememberUpdatedState(vpW)
    val vpHRef by rememberUpdatedState(vpH)

    fun publishViewport(newZoom: Float, newScrollY: Float, newOffsetX: Float, newSingleY: Float) {
        val cur = stateRef
        when (cur.scrollMode) {
            ScrollMode.CONTINUOUS_VERTICAL -> {
                val l = ContinuousLayoutPlanner.buildLayoutWithPerPageCrop(
                    pageSizes = cur.pageSizesPx,
                    viewportWidthPx = vpWRef,
                    zoom = newZoom,
                    pageGapPx = pageGapPx,
                    cropForPage = { idx -> cur.evenOddCropState.marginsForPage(idx, cur.cropMode) },
                    topPaddingPx = topClearanceRef,
                )
                val clampedY = ContinuousLayoutPlanner.clampScrollY(l, newScrollY, vpHRef)
                val page = ContinuousLayoutPlanner.currentPageIndex(l, clampedY, vpHRef)
                val pageCrop = cur.evenOddCropState.marginsForPage(page, cur.cropMode)
                val clampedX = ContinuousLayoutPlanner.clampOffsetX(
                    layout = l,
                    offsetX = newOffsetX,
                    viewportWidthPx = vpWRef,
                    cropMargins = pageCrop,
                    horizontalLock = cur.horizontalLockEnabled,
                )
                zoom = newZoom
                scrollY = clampedY
                offsetX = clampedX
                val maxX = ((l.maxPageWidthPx * pageCrop.visibleWidthFraction - vpWRef) / 2f).coerceAtLeast(0f)
                val normX = if (maxX > 0f) (clampedX / maxX).coerceIn(-1f, 1f) else 0f
                val slot = l.slots.getOrNull(page)
                val normY = if (slot != null && slot.heightPx > 0f) {
                    ((clampedY - slot.topPx) / slot.heightPx).coerceIn(0f, 1f)
                } else {
                    0f
                }
                onViewportChanged(page, newZoom, normX, normY)
            }
            ScrollMode.DOUBLE_PAGE_LANDSCAPE -> {
                val sp = spreadsRef.getOrNull(spreadIdxRef)
                val (sW, sH) = if (sp != null) {
                    DoublePagePlanner.spreadCombinedSize(sp, cur.pageSizesPx, vpWRef, vpHRef, newZoom)
                } else {
                    vpWRef to vpHRef
                }
                val (cx, cy) = ViewportMath.clampOffsets(
                    offsetX = if (cur.horizontalLockEnabled) 0f else newOffsetX,
                    offsetY = newSingleY,
                    scaledPageWidth = sW,
                    scaledPageHeight = sH,
                    viewportWidth = vpWRef,
                    viewportHeight = vpHRef,
                )
                zoom = newZoom
                offsetX = cx
                singlePageOffsetY = cy
                onViewportChanged(cur.currentPageIndex, newZoom, 0f, 0f)
            }
            ScrollMode.SINGLE_PAGE -> {
                val pSize = cur.pageSizesPx.getOrElse(cur.currentPageIndex) { PageSizePx(1280, 1810) }
                val (sW, sH) = ViewportMath.scaledPageSize(
                    pSize.widthPx.toFloat(),
                    pSize.heightPx.toFloat(),
                    vpWRef,
                    vpHRef,
                    newZoom,
                )
                val (cx, cy) = ViewportMath.clampOffsets(
                    offsetX = if (cur.horizontalLockEnabled) 0f else newOffsetX,
                    offsetY = newSingleY,
                    scaledPageWidth = sW,
                    scaledPageHeight = sH,
                    viewportWidth = vpWRef,
                    viewportHeight = vpHRef,
                )
                zoom = newZoom
                offsetX = cx
                singlePageOffsetY = cy
                val (nx, ny) = ViewportMath.toNormalizedOffsets(
                    ViewportState(newZoom, cx, cy),
                    pSize.widthPx.toFloat(),
                    pSize.heightPx.toFloat(),
                    vpWRef,
                    vpHRef,
                )
                onViewportChanged(cur.currentPageIndex, newZoom, nx, ny)
            }
        }
    }

    /** Convertit un point écran (px) en (pageIndex, normX [0..1], normY [0..1]). */
    fun screenPointToPageCoords(screenPos: Offset): Triple<Int, Float, Float>? {
        val cur = stateRef
        return when (cur.scrollMode) {
            ScrollMode.CONTINUOUS_VERTICAL -> {
                val l = layoutRef
                val docY = screenPos.y + scrollY
                val slot = l.slots.firstOrNull { docY in it.topPx..it.bottomPx } ?: return null
                val crop = cur.evenOddCropState.marginsForPage(slot.pageIndex, cur.cropMode)
                val fullW = slot.widthPx
                val fullH = slot.heightPx / crop.visibleHeightFraction
                val croppedW = fullW * crop.visibleWidthFraction
                val croppedLeft = (vpWRef - croppedW) / 2f + offsetX
                val fullLeft = croppedLeft - fullW * crop.left
                val fullTop = (slot.topPx - scrollY) - fullH * crop.top
                val nx = ((screenPos.x - fullLeft) / fullW).coerceIn(0f, 1f)
                val ny = ((screenPos.y - fullTop) / fullH).coerceIn(0f, 1f)
                Triple(slot.pageIndex, nx, ny)
            }
            ScrollMode.DOUBLE_PAGE_LANDSCAPE -> {
                val hit = spreadSlotsRef.firstOrNull { s ->
                    screenPos.x in s.leftPx..(s.leftPx + s.widthPx) &&
                        screenPos.y in s.topPx..(s.topPx + s.heightPx)
                } ?: return null
                val nx = ((screenPos.x - hit.leftPx) / hit.widthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val ny = ((screenPos.y - hit.topPx) / hit.heightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                Triple(hit.pageIndex, nx, ny)
            }
            ScrollMode.SINGLE_PAGE -> {
                val pSize = cur.pageSizesPx.getOrElse(cur.currentPageIndex) { PageSizePx(1280, 1810) }
                val (sW, sH) = ViewportMath.scaledPageSize(
                    pSize.widthPx.toFloat(),
                    pSize.heightPx.toFloat(),
                    vpWRef,
                    vpHRef,
                    zoom,
                )
                val pLeft = (vpWRef - sW) / 2f + offsetX
                val pTop = (vpHRef - sH) / 2f + singlePageOffsetY
                if (screenPos.x < pLeft || screenPos.x > pLeft + sW || screenPos.y < pTop || screenPos.y > pTop + sH) {
                    return null
                }
                val nx = ((screenPos.x - pLeft) / sW).coerceIn(0f, 1f)
                val ny = ((screenPos.y - pTop) / sH).coerceIn(0f, 1f)
                Triple(cur.currentPageIndex, nx, ny)
            }
        }
    }

    val pageThemeStyle = remember(state.pageTheme, state.scanEnhancement) {
        PageThemeFilter.styleFor(state.pageTheme, state.scanEnhancement)
    }
    val canvasDescription = stringResource(
        R.string.reader_page_canvas_description,
        state.currentPageIndex + 1,
        state.pageCount,
        state.displayName,
    )
    val matchesByPage = remember(state.search.matches) {
        state.search.matches.groupBy { it.pageIndex }
    }
    val activeSearchMatch = state.search.matches.getOrNull(state.search.activeIndex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.background),
    ) {
        // Surface de lecture PDF sur mesure 144 Hz
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = canvasDescription }
                .onSizeChanged { viewportSize = it }
                .pointerInput(state.documentKey) {
                    var lastTapTimeMs = 0L
                    var lastTapPos = Offset.Zero

                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        flingJob?.cancel()

                        val tracker = VelocityTracker()
                        tracker.addPosition(firstDown.uptimeMillis, firstDown.position)

                        var totalPan = Offset.Zero
                        var multiTouchUsed = false
                        var moved = false
                        var longPressTriggered = false

                        val longPressJob = scope.launch {
                            delay(440L)
                            if (!moved && !multiTouchUsed) {
                                val hit = screenPointToPageCoords(firstDown.position)
                                if (hit != null) {
                                    val sel = stateRef.session.selectTextAt(hit.first, hit.second, hit.third)
                                    if (sel != null) {
                                        longPressTriggered = true
                                        haptics.confirm()
                                        onSetTextSelection(sel)
                                    }
                                }
                            }
                        }

                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount > 1) {
                                multiTouchUsed = true
                                longPressJob.cancel()
                            }

                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)

                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                totalPan += panChange
                                if (totalPan.getDistance() > 14f || abs(zoomChange - 1f) > 0.01f) {
                                    moved = true
                                    longPressJob.cancel()
                                }
                                val cur = stateRef
                                when {
                                    cur.scrollMode == ScrollMode.CONTINUOUS_VERTICAL -> {
                                        val nextZoom = (zoom * zoomChange).coerceIn(ViewportMath.MIN_ZOOM, ViewportMath.MAX_ZOOM)
                                        val ratio = if (zoom > 0f) nextZoom / zoom else 1f
                                        val focalY = scrollY + centroid.y
                                        val nextScrollY = focalY * ratio - centroid.y - panChange.y
                                        val focalFromCenterX = centroid.x - vpWRef / 2f
                                        val nextOffX = if (cur.horizontalLockEnabled) {
                                            0f
                                        } else {
                                            (offsetX - focalFromCenterX) * ratio + focalFromCenterX + panChange.x
                                        }
                                        publishViewport(nextZoom, nextScrollY, nextOffX, 0f)
                                    }
                                    cur.scrollMode == ScrollMode.DOUBLE_PAGE_LANDSCAPE && (multiTouchUsed || zoom > 1.02f) -> {
                                        val nextZoom = (zoom * zoomChange).coerceIn(ViewportMath.MIN_ZOOM, ViewportMath.MAX_ZOOM)
                                        val ratio = if (zoom > 0f) nextZoom / zoom else 1f
                                        val fx = centroid.x - vpWRef / 2f
                                        val fy = centroid.y - vpHRef / 2f
                                        val nextOffX = if (cur.horizontalLockEnabled) {
                                            0f
                                        } else {
                                            (offsetX - fx) * ratio + fx + panChange.x
                                        }
                                        val nextOffY = (singlePageOffsetY - fy) * ratio + fy + panChange.y
                                        publishViewport(nextZoom, scrollY, nextOffX, nextOffY)
                                    }
                                    cur.scrollMode == ScrollMode.SINGLE_PAGE && (multiTouchUsed || zoom > 1.02f) -> {
                                        val pSize = cur.pageSizesPx.getOrElse(cur.currentPageIndex) { PageSizePx(1280, 1810) }
                                        val next = ViewportMath.applyTransform(
                                            current = ViewportState(zoom, offsetX, singlePageOffsetY),
                                            zoomFactor = zoomChange,
                                            panX = if (cur.horizontalLockEnabled) 0f else panChange.x,
                                            panY = panChange.y,
                                            centroidX = centroid.x,
                                            centroidY = centroid.y,
                                            pageWidth = pSize.widthPx.toFloat(),
                                            pageHeight = pSize.heightPx.toFloat(),
                                            viewportWidth = vpWRef,
                                            viewportHeight = vpHRef,
                                        )
                                        publishViewport(next.zoom, scrollY, next.offsetX, next.offsetY)
                                    }
                                }
                                event.changes.forEach { change ->
                                    if (change.positionChanged()) {
                                        if (pressedCount == 1) {
                                            tracker.addPosition(change.uptimeMillis, change.position)
                                        }
                                        change.consume()
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        longPressJob.cancel()
                        if (longPressTriggered) return@awaitEachGesture

                        val nowMs = System.currentTimeMillis()
                        val cur = stateRef
                        if (!moved && !multiTouchUsed) {
                            val isDoubleTap = (nowMs - lastTapTimeMs) < 280L &&
                                (firstDown.position - lastTapPos).getDistance() < 90f
                            if (isDoubleTap) {
                                lastTapTimeMs = 0L
                                haptics.tick()
                                if (zoom > 1.15f) {
                                    val ratio = 1f / zoom
                                    val nextY = (scrollY + firstDown.position.y) * ratio - firstDown.position.y
                                    publishViewport(1f, nextY, 0f, 0f)
                                } else {
                                    val hit = screenPointToPageCoords(firstDown.position)
                                    scope.launch {
                                        val colTarget = if (hit != null) {
                                            val rects = cur.session.getPageTextRects(hit.first)
                                            ColumnZoomMath.computeColumnTarget(rects, hit.second, hit.third)
                                        } else {
                                            null
                                        }
                                        val targetZoom = colTarget?.zoom ?: ViewportMath.DOUBLE_TAP_ZOOM
                                        val ratio = targetZoom / zoom
                                        val nextY = (scrollY + firstDown.position.y) * ratio - firstDown.position.y
                                        val targetOffsetX = if (colTarget != null && !cur.horizontalLockEnabled &&
                                            cur.scrollMode == ScrollMode.CONTINUOUS_VERTICAL
                                        ) {
                                            val pageWAtZoom = vpWRef * targetZoom
                                            (0.5f - colTarget.centerNormX) * pageWAtZoom
                                        } else {
                                            val focalX = firstDown.position.x - vpWRef / 2f
                                            (offsetX - focalX) * ratio + focalX
                                        }
                                        publishViewport(targetZoom, nextY, targetOffsetX, 0f)
                                    }
                                }
                            } else {
                                lastTapTimeMs = nowMs
                                lastTapPos = firstDown.position
                                val hit = screenPointToPageCoords(firstDown.position)
                                if (hit != null) {
                                    scope.launch {
                                        val links = cur.session.getPageLinks(hit.first)
                                        val link = links.firstOrNull {
                                            it.bounds.contains(hit.second, hit.third, pad = 0.015f)
                                        }
                                        when {
                                            link?.destinationPageIndex != null -> {
                                                haptics.tick()
                                                onNavigateToPage(link.destinationPageIndex!!, true)
                                            }
                                            link?.externalUri != null -> {
                                                haptics.tick()
                                                onRequestExternalLink(link.externalUri!!)
                                            }
                                            else -> onToggleBars()
                                        }
                                    }
                                } else {
                                    onToggleBars()
                                }
                            }
                        } else if (!multiTouchUsed && cur.scrollMode == ScrollMode.DOUBLE_PAGE_LANDSCAPE &&
                            zoom <= 1.02f && abs(totalPan.x) > 100f && abs(totalPan.x) > abs(totalPan.y) * 1.2f
                        ) {
                            val spList = spreadsRef
                            val idx = spreadIdxRef
                            if (totalPan.x < 0f && idx + 1 < spList.size) {
                                val nextPage = spList[idx + 1].leftPageIndex ?: cur.currentPageIndex
                                haptics.tick()
                                onNavigateToPage(nextPage, false)
                            } else if (totalPan.x > 0f && idx > 0) {
                                val prevPage = spList[idx - 1].leftPageIndex ?: 0
                                haptics.tick()
                                onNavigateToPage(prevPage, false)
                            }
                        } else if (!multiTouchUsed && cur.scrollMode == ScrollMode.SINGLE_PAGE &&
                            zoom <= 1.02f && abs(totalPan.x) > 110f && abs(totalPan.x) > abs(totalPan.y) * 1.4f
                        ) {
                            if (totalPan.x < 0f && cur.currentPageIndex + 1 < cur.pageCount) {
                                haptics.tick()
                                onNavigateToPage(cur.currentPageIndex + 1, false)
                            } else if (totalPan.x > 0f && cur.currentPageIndex > 0) {
                                haptics.tick()
                                onNavigateToPage(cur.currentPageIndex - 1, false)
                            }
                        } else if (!multiTouchUsed) {
                            val vel = tracker.calculateVelocity()
                            val vx = if (cur.horizontalLockEnabled) 0f else vel.x
                            val vy = vel.y
                            if (abs(vx) > 80f || abs(vy) > 80f) {
                                val start = Offset(
                                    offsetX,
                                    if (cur.scrollMode == ScrollMode.CONTINUOUS_VERTICAL) scrollY else singlePageOffsetY,
                                )
                                val anim = Animatable(start, Offset.VectorConverter)
                                flingJob = scope.launch {
                                    var prev = start
                                    anim.animateDecay(
                                        initialVelocity = Offset(
                                            vx,
                                            if (cur.scrollMode == ScrollMode.CONTINUOUS_VERTICAL) -vy else vy,
                                        ),
                                        animationSpec = exponentialDecay(frictionMultiplier = 1.9f),
                                    ) {
                                        val dx = value.x - prev.x
                                        val dy = value.y - prev.y
                                        prev = value
                                        if (cur.scrollMode == ScrollMode.CONTINUOUS_VERTICAL) {
                                            publishViewport(zoom, scrollY + dy, offsetX + dx, 0f)
                                        } else {
                                            publishViewport(zoom, scrollY, offsetX + dx, singlePageOffsetY + dy)
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            tileRenderRevision
            @Suppress("UNUSED_EXPRESSION")
            baseRenderRevision

            val preservePhotos = preservePhotosInDark &&
                (state.pageTheme == PageTheme.SMART_DARK || state.pageTheme == PageTheme.OLED_BLACK)

            when (state.scrollMode) {
                ScrollMode.CONTINUOUS_VERTICAL -> {
                    for (slot in visibleSlots) {
                        val crop = cropForPage(slot.pageIndex)
                        val fullW = slot.widthPx
                        val fullH = slot.heightPx / crop.visibleHeightFraction
                        val croppedW = fullW * crop.visibleWidthFraction
                        val croppedLeft = (size.width - croppedW) / 2f + offsetX
                        val slotTopScreen = slot.topPx - scrollY
                        val fullLeft = croppedLeft - fullW * crop.left
                        val fullTop = slotTopScreen - fullH * crop.top
                        val tSize = TileGridPlanner.computeQuantizedTargetSize(fullW, fullH)

                        clipRect(
                            left = croppedLeft,
                            top = slotTopScreen,
                            right = croppedLeft + croppedW,
                            bottom = slotTopScreen + slot.heightPx,
                        ) {
                            drawPdfPage(
                                pageIndex = slot.pageIndex,
                                fullLeft = fullLeft,
                                fullTop = fullTop,
                                fullW = fullW,
                                fullH = fullH,
                                targetSize = tSize,
                                tileCache = tileCache,
                                pageBackground = pageThemeStyle.pageBackground,
                                colorFilter = pageThemeStyle.colorFilter,
                                photoColorFilter = pageThemeStyle.photoColorFilter,
                                photoRegions = if (preservePhotos) {
                                    state.photoRegionsByPage[slot.pageIndex].orEmpty()
                                } else {
                                    emptyList()
                                },
                                pageMatches = matchesByPage[slot.pageIndex].orEmpty(),
                                activeMatch = activeSearchMatch,
                                selection = state.textSelection?.takeIf { it.pageIndex == slot.pageIndex },
                                accentColor = p.accent,
                                isBookmarked = slot.pageIndex in bookmarkedPages,
                            )
                        }
                        drawRect(
                            color = p.rule,
                            topLeft = Offset(croppedLeft, slotTopScreen),
                            size = Size(croppedW, slot.heightPx),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
                ScrollMode.DOUBLE_PAGE_LANDSCAPE -> {
                    for (slot in spreadSlots) {
                        val tSize = TileGridPlanner.computeQuantizedTargetSize(slot.widthPx, slot.heightPx)
                        drawPdfPage(
                            pageIndex = slot.pageIndex,
                            fullLeft = slot.leftPx,
                            fullTop = slot.topPx,
                            fullW = slot.widthPx,
                            fullH = slot.heightPx,
                            targetSize = tSize,
                            tileCache = tileCache,
                            pageBackground = pageThemeStyle.pageBackground,
                            colorFilter = pageThemeStyle.colorFilter,
                            photoColorFilter = pageThemeStyle.photoColorFilter,
                            photoRegions = if (preservePhotos) {
                                state.photoRegionsByPage[slot.pageIndex].orEmpty()
                            } else {
                                emptyList()
                            },
                            pageMatches = matchesByPage[slot.pageIndex].orEmpty(),
                            activeMatch = activeSearchMatch,
                            selection = state.textSelection?.takeIf { it.pageIndex == slot.pageIndex },
                            accentColor = p.accent,
                            isBookmarked = slot.pageIndex in bookmarkedPages,
                        )
                        drawRect(
                            color = p.rule,
                            topLeft = Offset(slot.leftPx, slot.topPx),
                            size = Size(slot.widthPx, slot.heightPx),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
                ScrollMode.SINGLE_PAGE -> {
                    val (sW, sH) = ViewportMath.scaledPageSize(
                        currentPageSize.widthPx.toFloat(),
                        currentPageSize.heightPx.toFloat(),
                        size.width,
                        size.height,
                        zoom,
                    )
                    if (sW > 0f && sH > 0f) {
                        val pLeft = (size.width - sW) / 2f + offsetX
                        val pTop = (size.height - sH) / 2f + singlePageOffsetY
                        val tSize = TileGridPlanner.computeQuantizedTargetSize(sW, sH)
                        drawPdfPage(
                            pageIndex = state.currentPageIndex,
                            fullLeft = pLeft,
                            fullTop = pTop,
                            fullW = sW,
                            fullH = sH,
                            targetSize = tSize,
                            tileCache = tileCache,
                            pageBackground = pageThemeStyle.pageBackground,
                            colorFilter = pageThemeStyle.colorFilter,
                            photoColorFilter = pageThemeStyle.photoColorFilter,
                            photoRegions = if (preservePhotos) {
                                state.photoRegionsByPage[state.currentPageIndex].orEmpty()
                            } else {
                                emptyList()
                            },
                            pageMatches = matchesByPage[state.currentPageIndex].orEmpty(),
                            activeMatch = activeSearchMatch,
                            selection = state.textSelection?.takeIf { it.pageIndex == state.currentPageIndex },
                            accentColor = p.accent,
                            isBookmarked = state.currentPageIndex in bookmarkedPages,
                        )
                        drawRect(
                            color = p.rule,
                            topLeft = Offset(pLeft, pTop),
                            size = Size(sW, sH),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
            }
        }

        // Barre supérieure : mode normal (+ bande d'onglets persistés J3) ou barre de recherche
        AnimatedVisibility(
            visible = state.barsVisible || state.search.isActive,
            enter = fadeIn(SignetMotion.panelFloatSpec(motionLevel)) + slideInVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { -it },
            exit = fadeOut(SignetMotion.panelFloatSpec(motionLevel)) + slideOutVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            if (state.search.isActive) {
                SearchTopBar(
                    query = state.search.query,
                    matchCount = state.search.matches.size,
                    activeIndex = state.search.activeIndex,
                    onQueryChange = onSearchQueryChange,
                    onPrev = { onSelectSearchMatch(state.search.activeIndex - 1) },
                    onNext = { onSelectSearchMatch(state.search.activeIndex + 1) },
                    onClose = onCloseSearch,
                )
            } else {
                val isBookmarked = state.currentPageIndex in bookmarkedPages
                val folioText = if (state.scrollMode == ScrollMode.DOUBLE_PAGE_LANDSCAPE &&
                    currentSpread != null &&
                    currentSpread.leftPageIndex != null &&
                    currentSpread.rightPageIndex != null
                ) {
                    stringResource(
                        R.string.reader_spread_folio,
                        currentSpread.leftPageIndex!! + 1,
                        currentSpread.rightPageIndex!! + 1,
                        state.pageCount,
                        state.zoomPercent,
                    )
                } else {
                    stringResource(
                        R.string.reader_folio_zoom,
                        state.currentPageIndex + 1,
                        state.pageCount,
                        state.zoomPercent,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(p.surface)
                        .statusBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (isLandscape) 48.dp else 56.dp)
                            .padding(horizontal = SignetSpacing.xs, vertical = if (isLandscape) 2.dp else SignetSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SignetIconButton(
                            icon = SignetIconKind.Back,
                            description = stringResource(R.string.reader_back),
                            onClick = onBackClick,
                        )
                        Column(
                            modifier = Modifier
                                .then(
                                    if (isLandscape && openTabs.isNotEmpty()) {
                                        Modifier.widthIn(max = 200.dp)
                                    } else {
                                        Modifier.weight(1f)
                                    },
                                )
                                .heightIn(min = SignetSpacing.minTouch)
                                .clip(SignetShapes.chip)
                                .clickable(role = Role.Button, onClick = onOpenJumpToPage)
                                .padding(horizontal = SignetSpacing.xs, vertical = 2.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            BasicText(
                                text = state.displayName,
                                style = (if (isLandscape) t.action else t.title).copy(color = p.text),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                text = folioText,
                                style = t.folio.copy(color = p.textSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isLandscape && openTabs.isNotEmpty()) {
                            OpenTabsInlineRow(
                                tabs = openTabs,
                                activeDocumentKey = state.documentKey,
                                onSelectTab = onSelectTab,
                                onCloseTab = onCloseTab,
                                onAddTab = onOpenAnotherPdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = SignetSpacing.xs),
                            )
                        }
                        SignetIconButton(
                            icon = if (isBookmarked) SignetIconKind.RibbonFilled else SignetIconKind.RibbonOutline,
                            description = stringResource(R.string.reader_bookmarks),
                            onClick = onOpenBookmarks,
                            active = isBookmarked,
                        )
                        SignetIconButton(
                            icon = SignetIconKind.Search,
                            description = stringResource(R.string.reader_search),
                            onClick = onOpenSearch,
                        )
                        SignetIconButton(
                            icon = SignetIconKind.Settings,
                            description = stringResource(R.string.reader_settings),
                            onClick = onOpenSettings,
                        )
                    }
                    if (!isLandscape && openTabs.isNotEmpty()) {
                        OpenTabsStrip(
                            tabs = openTabs,
                            activeDocumentKey = state.documentKey,
                            onSelectTab = onSelectTab,
                            onCloseTab = onCloseTab,
                            onAddTab = onOpenAnotherPdf,
                        )
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
                }
            }
        }

        // Barre flottante de sélection de texte (Copier / Effacer)
        val selection = state.textSelection
        if (selection != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (state.barsVisible) (if (isLandscape) 64.dp else 142.dp) else 32.dp)
                    .navigationBarsPadding()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.dp, p.accent, SignetShapes.card)
                    .padding(horizontal = SignetSpacing.sm, vertical = SignetSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
            ) {
                SignetPrimaryButton(
                    label = stringResource(R.string.selection_copy),
                    icon = SignetIconKind.Copy,
                    onClick = {
                        haptics.confirm()
                        onCopyText(selection.text)
                        onSetTextSelection(null)
                    },
                )
                SignetIconButton(
                    icon = SignetIconKind.Close,
                    description = stringResource(R.string.selection_close),
                    onClick = { onSetTextSelection(null) },
                )
            }
        }

        // Puce flottante « Retour p. X » (pile d'historique des sauts internes)
        val jumpBackEntry = state.jumpHistory.peek()
        if (jumpBackEntry != null && !state.search.isActive && selection == null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = SignetSpacing.md, bottom = if (state.barsVisible) (if (isLandscape) 62.dp else 136.dp) else 28.dp)
                    .navigationBarsPadding()
                    .heightIn(min = SignetSpacing.minTouch)
                    .clip(SignetShapes.chip)
                    .background(p.accent)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onPopJumpHistory()
                    }
                    .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SignetIcon(kind = SignetIconKind.ReturnJump, tint = p.onAccent, size = 16.dp)
                Spacer(Modifier.width(SignetSpacing.xs))
                BasicText(
                    text = stringResource(R.string.reader_return_to_page, jumpBackEntry.pageIndex + 1),
                    style = t.action.copy(color = p.onAccent),
                )
            }
        }

        // Aperçu miniature flottant pendant le glissement sur la barre rapide
        val previewIdx = scrubbingPageIndex
        if (previewIdx != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (isLandscape) 64.dp else 148.dp)
                    .navigationBarsPadding()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.5.dp, p.accent, SignetShapes.card)
                    .padding(SignetSpacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 86.dp, height = 118.dp)
                        .clip(SignetShapes.page)
                        .background(Color.White)
                        .border(1.dp, p.rule, SignetShapes.page),
                ) {
                    val bmp = scrubPreviewBitmap
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = stringResource(R.string.reader_scrubber_preview, previewIdx + 1),
                    style = t.folio.copy(color = p.accent),
                )
            }
        }

        // Tiroir bas : résultats de recherche en flux OU dock bas (scrubber + 6 outils)
        AnimatedVisibility(
            visible = state.barsVisible || state.search.isActive,
            enter = fadeIn(SignetMotion.panelFloatSpec(motionLevel)) + slideInVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { it },
            exit = fadeOut(SignetMotion.panelFloatSpec(motionLevel)) + slideOutVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            if (state.search.isActive) {
                SearchResultsDrawer(
                    search = state.search,
                    onSelectMatch = onSelectSearchMatch,
                )
            } else {
                ReaderBottomDock(
                    isLandscape = isLandscape,
                    currentPageIndex = state.currentPageIndex,
                    pageCount = state.pageCount,
                    cropActive = state.isCropActive,
                    horizontalLockEnabled = state.horizontalLockEnabled,
                    reflowEnabled = state.reflowEnabled,
                    onScrubPreview = { idx -> scrubbingPageIndex = idx },
                    onScrubCommit = { idx ->
                        scrubbingPageIndex = null
                        haptics.tick()
                        onNavigateToPage(idx, false)
                    },
                    onOpenOutline = onOpenOutline,
                    onOpenThumbnails = onOpenThumbnails,
                    onOpenCropSheet = onOpenCropSheet,
                    onToggleHorizontalLock = {
                        haptics.tick()
                        onToggleHorizontalLock()
                    },
                    onToggleReflow = {
                        haptics.tick()
                        onToggleReflow()
                    },
                    onOpenPageThemes = onOpenPageThemes,
                )
            }
        }
    }
}

/** Bandeau horizontal des onglets ouverts persistés (J3). */
@Composable
private fun OpenTabsStrip(
    tabs: List<OpenTabEntry>,
    activeDocumentKey: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: () -> Unit,
) {
    val p = SignetTheme.palette
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
    OpenTabsInlineRow(
        tabs = tabs,
        activeDocumentKey = activeDocumentKey,
        onSelectTab = onSelectTab,
        onCloseTab = onCloseTab,
        onAddTab = onAddTab,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SignetSpacing.xs, vertical = 4.dp),
    )
}

@Composable
private fun OpenTabsInlineRow(
    tabs: List<OpenTabEntry>,
    activeDocumentKey: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onAddTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    // Garde l'onglet actif visible à l'ouverture et à chaque bascule.
    val activeTabRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(activeDocumentKey, tabs.size) { activeTabRequester.bringIntoView() }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val isActive = tab.documentKey == activeDocumentKey
            Row(
                modifier = Modifier
                    .then(if (isActive) Modifier.bringIntoViewRequester(activeTabRequester) else Modifier)
                    .heightIn(min = SignetSpacing.minTouch)
                    .widthIn(max = 220.dp)
                    .clip(SignetShapes.chip)
                    .background(if (isActive) p.accentTint else p.background)
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) p.accent else p.rule,
                        shape = SignetShapes.chip,
                    )
                    .clickable(role = Role.Tab) { onSelectTab(tab.documentKey) }
                    .padding(start = SignetSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = tab.displayName,
                    style = t.caption.copy(color = if (isActive) p.accent else p.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 152.dp),
                )
                SignetIconButton(
                    icon = SignetIconKind.Close,
                    description = stringResource(R.string.reader_tab_close, tab.displayName),
                    onClick = { onCloseTab(tab.documentKey) },
                )
            }
        }
        SignetIconButton(
            icon = SignetIconKind.Plus,
            description = stringResource(R.string.reader_tab_add),
            onClick = onAddTab,
        )
    }
}

private fun planSpreadTiles(
    spreadSlots: List<SpreadSlotRect>,
    viewportWidthPx: Float,
    viewportHeightPx: Float,
    tileSizePx: Int = TileGridPlanner.DEFAULT_TILE_SIZE_PX,
    prefetchRing: Int = 1,
): List<TileRequest> {
    if (spreadSlots.isEmpty() || viewportWidthPx <= 0f || viewportHeightPx <= 0f) return emptyList()
    val all = ArrayList<TileRequest>(spreadSlots.size * 6)
    val screenCenterX = viewportWidthPx / 2f
    val screenCenterY = viewportHeightPx / 2f

    for (slot in spreadSlots) {
        if (slot.widthPx <= 0f || slot.heightPx <= 0f) continue
        val targetSize = TileGridPlanner.computeQuantizedTargetSize(slot.widthPx, slot.heightPx)
        val scaleX = targetSize.widthPx / slot.widthPx
        val scaleY = targetSize.heightPx / slot.heightPx

        val clipLeft = maxOf(0f, slot.leftPx)
        val clipRight = minOf(viewportWidthPx, slot.leftPx + slot.widthPx)
        val clipTop = maxOf(0f, slot.topPx)
        val clipBottom = minOf(viewportHeightPx, slot.topPx + slot.heightPx)
        if (clipRight <= clipLeft || clipBottom <= clipTop) continue

        val visLeft = ((clipLeft - slot.leftPx) * scaleX).coerceIn(0f, targetSize.widthPx.toFloat())
        val visRight = ((clipRight - slot.leftPx) * scaleX).coerceIn(0f, targetSize.widthPx.toFloat())
        val visTop = ((clipTop - slot.topPx) * scaleY).coerceIn(0f, targetSize.heightPx.toFloat())
        val visBottom = ((clipBottom - slot.topPx) * scaleY).coerceIn(0f, targetSize.heightPx.toFloat())

        val maxCol = ceil(targetSize.widthPx.toDouble() / tileSizePx).toInt() - 1
        val maxRow = ceil(targetSize.heightPx.toDouble() / tileSizePx).toInt() - 1
        val startCol = (floor(visLeft / tileSizePx).toInt() - prefetchRing).coerceIn(0, maxCol)
        val endCol = (ceil(visRight / tileSizePx).toInt() - 1 + prefetchRing).coerceIn(0, maxCol)
        val startRow = (floor(visTop / tileSizePx).toInt() - prefetchRing).coerceIn(0, maxRow)
        val endRow = (ceil(visBottom / tileSizePx).toInt() - 1 + prefetchRing).coerceIn(0, maxRow)

        for (row in startRow..endRow) {
            val top = row * tileSizePx
            val height = min(tileSizePx, targetSize.heightPx - top)
            val cy = slot.topPx + (top + height / 2f) / scaleY
            for (col in startCol..endCol) {
                val left = col * tileSizePx
                val width = min(tileSizePx, targetSize.widthPx - left)
                val cx = slot.leftPx + (left + width / 2f) / scaleX
                val dx = cx - screenCenterX
                val dy = cy - screenCenterY
                all += TileRequest(
                    coord = TileCoord(
                        pageIndex = slot.pageIndex,
                        col = col,
                        row = row,
                        targetWidthPx = targetSize.widthPx,
                        targetHeightPx = targetSize.heightPx,
                    ),
                    rect = TileRect(leftPx = left, topPx = top, widthPx = width, heightPx = height),
                    priorityDistanceSq = dx * dx + dy * dy,
                )
            }
        }
    }
    all.sortBy { it.priorityDistanceSq }
    return all
}

private fun DrawScope.drawPdfPage(
    pageIndex: Int,
    fullLeft: Float,
    fullTop: Float,
    fullW: Float,
    fullH: Float,
    targetSize: PageSizePx,
    tileCache: TileBitmapCache,
    pageBackground: Color,
    colorFilter: ColorFilter?,
    photoColorFilter: ColorFilter?,
    photoRegions: List<NormalizedRect>,
    pageMatches: List<com.gabrielifrim.signet.core.domain.SearchMatch>,
    activeMatch: com.gabrielifrim.signet.core.domain.SearchMatch?,
    selection: TextSelection?,
    accentColor: Color,
    isBookmarked: Boolean,
) {
    // 1. Fond de la page (#FFFFFF pur en Original pur, jamais teinté)
    drawRect(
        color = pageBackground,
        topLeft = Offset(fullLeft, fullTop),
        size = Size(fullW, fullH),
    )

    val base = tileCache.getBasePage(pageIndex)
    val cachedTiles = tileCache.snapshotTilesFor(
        pageIndex = pageIndex,
        targetWidthPx = targetSize.widthPx,
        targetHeightPx = targetSize.heightPx,
    )

    // 2 & 3. Passe 1 (base) + Passe 2 (tuiles 512 px nettes) avec le thème de page
    drawPageLayers(
        base = base,
        cachedTiles = cachedTiles,
        fullLeft = fullLeft,
        fullTop = fullTop,
        fullW = fullW,
        fullH = fullH,
        targetSize = targetSize,
        colorFilter = colorFilter,
    )

    // 3 bis. Préservation sélective des photographies en mode Sombre malin / Noir OLED (J3)
    if (colorFilter != null && photoRegions.isNotEmpty()) {
        for (region in photoRegions) {
            val rl = fullLeft + region.left * fullW
            val rt = fullTop + region.top * fullH
            val rr = fullLeft + region.right * fullW
            val rb = fullTop + region.bottom * fullH
            clipRect(left = rl, top = rt, right = rr, bottom = rb) {
                drawPageLayers(
                    base = base,
                    cachedTiles = cachedTiles,
                    fullLeft = fullLeft,
                    fullTop = fullTop,
                    fullW = fullW,
                    fullH = fullH,
                    targetSize = targetSize,
                    colorFilter = photoColorFilter,
                )
            }
        }
    }

    // 4. Surlignages recherche (jaune marqueur sur les occurrences, prune sur l'active)
    for (match in pageMatches) {
        val isActive = match == activeMatch
        val fillColor = if (isActive) accentColor.copy(alpha = 0.34f) else MarkerYellowHighlight
        for (rect in match.rects) {
            drawNormalizedHighlight(rect, fullLeft, fullTop, fullW, fullH, fillColor, if (isActive) accentColor else null)
        }
    }

    // 5. Surlignage de sélection de texte
    if (selection != null) {
        for (rect in selection.rects) {
            drawNormalizedHighlight(rect, fullLeft, fullTop, fullW, fullH, accentColor.copy(alpha = 0.28f), accentColor)
        }
    }

    // 6. Ruban signet vertical en tête de page si la page est marquée (planche J0)
    if (isBookmarked) {
        val rw = 14.dp.toPx()
        val rh = 30.dp.toPx()
        val rx = fullLeft + fullW - rw - 16.dp.toPx()
        val ry = fullTop
        val ribbon = Path().apply {
            moveTo(rx, ry)
            lineTo(rx + rw, ry)
            lineTo(rx + rw, ry + rh)
            lineTo(rx + rw / 2f, ry + rh - 6.dp.toPx())
            lineTo(rx, ry + rh)
            close()
        }
        drawPath(ribbon, color = accentColor)
    }
}

private fun DrawScope.drawPageLayers(
    base: Bitmap?,
    cachedTiles: Map<TileCoord, Bitmap>,
    fullLeft: Float,
    fullTop: Float,
    fullW: Float,
    fullH: Float,
    targetSize: PageSizePx,
    colorFilter: ColorFilter?,
) {
    if (base != null && !base.isRecycled) {
        drawImage(
            image = base.asImageBitmap(),
            dstOffset = IntOffset(fullLeft.roundToInt(), fullTop.roundToInt()),
            dstSize = IntSize(fullW.roundToInt().coerceAtLeast(1), fullH.roundToInt().coerceAtLeast(1)),
            colorFilter = colorFilter,
            filterQuality = FilterQuality.Low,
        )
    }
    val scaleX = fullW / targetSize.widthPx.toFloat()
    val scaleY = fullH / targetSize.heightPx.toFloat()
    cachedTiles.forEach { (coord, bmp) ->
        if (!bmp.isRecycled) {
            val tileLeftPx = coord.col * TileGridPlanner.DEFAULT_TILE_SIZE_PX
            val tileTopPx = coord.row * TileGridPlanner.DEFAULT_TILE_SIZE_PX
            val drawLeft = fullLeft + tileLeftPx * scaleX
            val drawTop = fullTop + tileTopPx * scaleY
            val drawW = bmp.width * scaleX
            val drawH = bmp.height * scaleY
            drawImage(
                image = bmp.asImageBitmap(),
                dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                dstSize = IntSize(
                    (drawW + 0.5f).roundToInt().coerceAtLeast(1),
                    (drawH + 0.5f).roundToInt().coerceAtLeast(1),
                ),
                colorFilter = colorFilter,
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

private fun DrawScope.drawNormalizedHighlight(
    rect: NormalizedRect,
    pageLeft: Float,
    pageTop: Float,
    pageW: Float,
    pageH: Float,
    fillColor: Color,
    strokeColor: Color?,
) {
    val l = pageLeft + rect.left * pageW
    val t = pageTop + rect.top * pageH
    val w = (rect.width * pageW).coerceAtLeast(4f)
    val h = (rect.height * pageH).coerceAtLeast(4f)
    drawRect(color = fillColor, topLeft = Offset(l, t), size = Size(w, h))
    if (strokeColor != null) {
        drawRect(color = strokeColor, topLeft = Offset(l, t), size = Size(w, h), style = Stroke(width = 1.5.dp.toPx()))
    }
}

@Composable
private fun ReaderBottomDock(
    isLandscape: Boolean,
    currentPageIndex: Int,
    pageCount: Int,
    cropActive: Boolean,
    horizontalLockEnabled: Boolean,
    reflowEnabled: Boolean,
    onScrubPreview: (Int) -> Unit,
    onScrubCommit: (Int) -> Unit,
    onOpenOutline: () -> Unit,
    onOpenThumbnails: () -> Unit,
    onOpenCropSheet: () -> Unit,
    onToggleHorizontalLock: () -> Unit,
    onToggleReflow: () -> Unit,
    onOpenPageThemes: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val displayPageIndex = dragFraction?.let { f ->
        (f * (pageCount - 1).coerceAtLeast(0)).roundToInt().coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    } ?: currentPageIndex
    val progress = if (pageCount > 1) {
        displayPageIndex.toFloat() / (pageCount - 1).toFloat()
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.surface)
            .navigationBarsPadding(),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))

        val scrubberDesc = stringResource(R.string.reader_scrubber_description)
        if (isLandscape) {
            // Mode paysage compact : barre rapide et 6 outils sur une seule ligne (>= 60 % pour la page)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = SignetSpacing.sm, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.xs),
            ) {
                BasicText(
                    text = stringResource(R.string.outline_page_num, displayPageIndex + 1),
                    style = t.folio.copy(color = p.accent),
                )
                ScrubberCanvas(
                    pageCount = pageCount,
                    progress = progress,
                    description = scrubberDesc,
                    onDragFractionChange = { f -> dragFraction = f },
                    onScrubPreview = onScrubPreview,
                    onScrubCommit = { idx ->
                        dragFraction = null
                        onScrubCommit(idx)
                    },
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    text = stringResource(R.string.outline_page_num, pageCount),
                    style = t.folio.copy(color = p.textSecondary),
                )
                Spacer(Modifier.width(SignetSpacing.xs))
                SignetIconButton(
                    icon = SignetIconKind.Outline,
                    description = stringResource(R.string.reader_outline),
                    onClick = onOpenOutline,
                )
                SignetIconButton(
                    icon = SignetIconKind.PagesGrid,
                    description = stringResource(R.string.reader_pages),
                    onClick = onOpenThumbnails,
                )
                SignetIconButton(
                    icon = SignetIconKind.CropMargins,
                    description = stringResource(R.string.reader_crop_desc),
                    active = cropActive,
                    onClick = onOpenCropSheet,
                )
                SignetIconButton(
                    icon = SignetIconKind.AxisLock,
                    description = stringResource(R.string.reader_axis_lock_desc),
                    active = horizontalLockEnabled,
                    onClick = onToggleHorizontalLock,
                )
                SignetIconButton(
                    icon = SignetIconKind.TextReflow,
                    description = stringResource(R.string.reader_reflow_desc),
                    active = reflowEnabled,
                    onClick = onToggleReflow,
                )
                SignetIconButton(
                    icon = SignetIconKind.PageTheme,
                    description = stringResource(R.string.reader_page_theme_desc),
                    onClick = onOpenPageThemes,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SignetSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            ) {
                BasicText(
                    text = stringResource(R.string.outline_page_num, displayPageIndex + 1),
                    style = t.folio.copy(color = p.accent),
                )
                ScrubberCanvas(
                    pageCount = pageCount,
                    progress = progress,
                    description = scrubberDesc,
                    onDragFractionChange = { f -> dragFraction = f },
                    onScrubPreview = onScrubPreview,
                    onScrubCommit = { idx ->
                        dragFraction = null
                        onScrubCommit(idx)
                    },
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    text = stringResource(R.string.outline_page_num, pageCount),
                    style = t.folio.copy(color = p.textSecondary),
                )
            }

            // 6 outils visibles à police 1,0 en portrait ; défilement visible (bord coupé) à 2,0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = SignetSpacing.xs, vertical = SignetSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockToolButton(
                    icon = SignetIconKind.Outline,
                    label = stringResource(R.string.reader_outline),
                    description = stringResource(R.string.reader_outline),
                    active = false,
                    onClick = onOpenOutline,
                )
                DockToolButton(
                    icon = SignetIconKind.PagesGrid,
                    label = stringResource(R.string.reader_pages),
                    description = stringResource(R.string.reader_pages),
                    active = false,
                    onClick = onOpenThumbnails,
                )
                DockToolButton(
                    icon = SignetIconKind.CropMargins,
                    label = stringResource(R.string.reader_crop),
                    description = stringResource(R.string.reader_crop_desc),
                    active = cropActive,
                    useSecondaryAccent = true,
                    onClick = onOpenCropSheet,
                )
                DockToolButton(
                    icon = SignetIconKind.AxisLock,
                    label = stringResource(R.string.reader_axis_lock),
                    description = stringResource(R.string.reader_axis_lock_desc),
                    active = horizontalLockEnabled,
                    useSecondaryAccent = true,
                    onClick = onToggleHorizontalLock,
                )
                DockToolButton(
                    icon = SignetIconKind.TextReflow,
                    label = stringResource(R.string.reader_reflow),
                    description = stringResource(R.string.reader_reflow_desc),
                    active = reflowEnabled,
                    useSecondaryAccent = true,
                    onClick = onToggleReflow,
                )
                DockToolButton(
                    icon = SignetIconKind.PageTheme,
                    label = stringResource(R.string.reader_page_theme),
                    description = stringResource(R.string.reader_page_theme_desc),
                    active = false,
                    onClick = onOpenPageThemes,
                )
            }
        }
    }
}

@Composable
private fun ScrubberCanvas(
    pageCount: Int,
    progress: Float,
    description: String,
    onDragFractionChange: (Float?) -> Unit,
    onScrubPreview: (Int) -> Unit,
    onScrubCommit: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    var lastFraction by remember { mutableStateOf<Float?>(null) }
    Canvas(
        modifier = modifier
            .height(SignetSpacing.minTouch)
            .semantics { contentDescription = description }
            .pointerInput(pageCount) {
                detectTapGestures { pos ->
                    val f = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val target = (f * (pageCount - 1).coerceAtLeast(0)).roundToInt()
                    onScrubCommit(target)
                }
            }
            .pointerInput(pageCount) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val f = lastFraction ?: return@detectHorizontalDragGestures
                        val target = (f * (pageCount - 1).coerceAtLeast(0)).roundToInt()
                        lastFraction = null
                        onDragFractionChange(null)
                        onScrubCommit(target)
                    },
                    onDragCancel = {
                        lastFraction = null
                        onDragFractionChange(null)
                    },
                ) { change, _ ->
                    val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    lastFraction = f
                    onDragFractionChange(f)
                    val target = (f * (pageCount - 1).coerceAtLeast(0)).roundToInt()
                    onScrubPreview(target)
                }
            },
    ) {
        val cy = size.height / 2f
        val trackH = 5.dp.toPx()
        drawRoundRect(
            color = p.rule,
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(size.width, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
        )
        val fillW = size.width * progress.coerceIn(0f, 1f)
        drawRoundRect(
            color = p.accent,
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(fillW, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
        )
        val thumbR = 9.dp.toPx()
        drawCircle(
            color = p.accent,
            radius = thumbR,
            center = Offset(fillW.coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR)), cy),
        )
    }
}

@Composable
private fun DockToolButton(
    icon: SignetIconKind,
    label: String,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useSecondaryAccent: Boolean = false,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val tint = when {
        active && useSecondaryAccent -> p.accentSecondary
        active -> p.accent
        else -> p.text
    }
    val bg = when {
        active && useSecondaryAccent -> p.secondaryTint
        active -> p.accentTint
        else -> Color.Transparent
    }
    Column(
        modifier = modifier
            .sizeIn(minWidth = 58.dp, minHeight = SignetSpacing.minTouch)
            .clip(SignetShapes.chip)
            .background(bg)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        SignetIcon(kind = icon, tint = tint, size = 18.dp)
        Spacer(Modifier.height(2.dp))
        BasicText(
            text = label,
            style = t.caption.copy(color = tint),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    matchCount: Int,
    activeIndex: Int,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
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
                description = stringResource(R.string.search_close),
                onClick = onClose,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = SignetSpacing.minTouch)
                    .clip(SignetShapes.chip)
                    .background(p.background)
                    .border(1.dp, p.border, SignetShapes.chip)
                    .padding(horizontal = SignetSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val searchHint = stringResource(R.string.search_hint)
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        BasicText(
                            text = searchHint,
                            style = t.body.copy(color = p.textSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = t.body.copy(color = p.text),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = searchHint },
                    )
                }
                if (matchCount > 0) {
                    Spacer(Modifier.width(SignetSpacing.xs))
                    BasicText(
                        text = stringResource(R.string.search_badge, activeIndex + 1, matchCount),
                        style = t.folio.copy(color = p.accent),
                    )
                }
            }
            SignetIconButton(
                icon = SignetIconKind.ChevronUp,
                description = stringResource(R.string.search_prev),
                onClick = onPrev,
            )
            SignetIconButton(
                icon = SignetIconKind.ChevronDown,
                description = stringResource(R.string.search_next),
                onClick = onNext,
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
    }
}

@Composable
private fun SearchResultsDrawer(
    search: com.gabrielifrim.signet.SearchUiState,
    onSelectMatch: (Int) -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val pct = if (search.totalPages > 0) {
        ((search.scannedPages * 100) / search.totalPages).coerceIn(0, 100)
    } else {
        100
    }
    val totalCount = maxOf(search.totalMatchCount, search.matches.size)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.surface)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.rule))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(
                text = if (search.isComplete) {
                    pluralStringResource(R.plurals.search_summary_done, totalCount, totalCount)
                } else {
                    pluralStringResource(R.plurals.search_summary_running, totalCount, totalCount, pct)
                },
                style = t.eyebrow.copy(color = p.textSecondary),
                modifier = Modifier.weight(1f),
            )
            BasicText(
                text = stringResource(R.string.reader_zoom_percent, pct),
                style = t.folio.copy(color = p.accent),
            )
        }

        if (search.isCapped) {
            BasicText(
                text = stringResource(R.string.search_capped_notice, search.matches.size, totalCount),
                style = t.caption.copy(color = p.accentSecondary),
                modifier = Modifier.padding(horizontal = SignetSpacing.md, vertical = 2.dp),
            )
        }

        if (search.query.trim().length >= 2 && search.matches.isEmpty() && search.isComplete) {
            BasicText(
                text = stringResource(R.string.search_empty),
                style = t.body.copy(color = p.textSecondary),
                modifier = Modifier.padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.md),
            )
        } else if (search.matches.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
            ) {
                itemsIndexed(search.matches) { idx, match ->
                    val isActive = idx == search.activeIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = SignetSpacing.minTouch)
                            .background(if (isActive) p.accentTint else Color.Transparent)
                            .clickable(role = Role.Button) { onSelectMatch(idx) }
                            .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = stringResource(R.string.search_page_tag, match.pageIndex + 1),
                            style = t.folio.copy(color = if (isActive) p.accent else p.textSecondary),
                        )
                        Spacer(Modifier.width(SignetSpacing.sm))
                        val annotated = buildAnnotatedString {
                            append(match.snippet)
                            val s = match.matchStartInSnippet.coerceIn(0, match.snippet.length)
                            val e = (s + match.matchLengthInSnippet).coerceIn(s, match.snippet.length)
                            if (e > s) {
                                addStyle(
                                    SpanStyle(
                                        color = p.search,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    start = s,
                                    end = e,
                                )
                            }
                        }
                        BasicText(
                            text = annotated,
                            style = t.caption.copy(color = p.text),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
