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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.ReaderErrorKind
import com.gabrielifrim.signet.ReaderUiState
import com.gabrielifrim.signet.core.domain.TileGridPlanner
import com.gabrielifrim.signet.core.domain.ViewportMath
import com.gabrielifrim.signet.core.domain.ViewportState
import com.gabrielifrim.signet.core.pdfrender.TileBitmapCache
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
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    state: ReaderUiState,
    tileCache: TileBitmapCache,
    onBackClick: () -> Unit,
    onOpenAnotherPdf: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onViewportChanged: (zoom: Float, normX: Float, normY: Float) -> Unit,
    onConsumeRestoredHint: () -> Unit,
    onToggleBars: () -> Unit,
    onOpenPageThemes: () -> Unit,
    onOpenSettings: () -> Unit,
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
                        text = when (state.kind) {
                            ReaderErrorKind.PASSWORD_REQUIRED -> stringResource(R.string.reader_error_password)
                            ReaderErrorKind.GENERIC -> stringResource(R.string.reader_error_generic)
                        },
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
                tileCache = tileCache,
                onBackClick = onBackClick,
                onGoToPage = onGoToPage,
                onViewportChanged = onViewportChanged,
                onConsumeRestoredHint = onConsumeRestoredHint,
                onToggleBars = onToggleBars,
                onOpenPageThemes = onOpenPageThemes,
                onOpenSettings = onOpenSettings,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun ReaderReadyContent(
    state: ReaderUiState.Ready,
    tileCache: TileBitmapCache,
    onBackClick: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onViewportChanged: (zoom: Float, normX: Float, normY: Float) -> Unit,
    onConsumeRestoredHint: () -> Unit,
    onToggleBars: () -> Unit,
    onOpenPageThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val motionLevel = LocalMotionLevel.current
    val haptics = rememberSignetHaptics()
    val scope = rememberCoroutineScope()

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var viewport by remember(state.documentKey, state.currentPageIndex) {
        mutableStateOf(ViewportState(zoom = 1f, offsetX = 0f, offsetY = 0f))
    }
    var baseBitmap by remember(state.documentKey, state.currentPageIndex) {
        mutableStateOf<Bitmap?>(tileCache.getBasePage(state.currentPageIndex))
    }
    var tileRenderRevision by remember { mutableIntStateOf(0) }
    var flingJob by remember { mutableStateOf<Job?>(null) }

    val pageW = state.currentPageSizePx.widthPx.toFloat()
    val pageH = state.currentPageSizePx.heightPx.toFloat()
    val vpW = viewportSize.width.toFloat()
    val vpH = viewportSize.height.toFloat()

    // Applique la reprise exacte (zoom + position normalisée) dès que la taille du viewport est connue
    LaunchedEffect(state.restoredHint, viewportSize, state.currentPageSizePx) {
        val hint = state.restoredHint ?: return@LaunchedEffect
        if (vpW <= 0f || vpH <= 0f) return@LaunchedEffect
        viewport = ViewportMath.fromNormalizedOffsets(
            zoom = hint.zoomScale,
            normalizedOffsetX = hint.normalizedOffsetX,
            normalizedOffsetY = hint.normalizedOffsetY,
            pageWidth = pageW,
            pageHeight = pageH,
            viewportWidth = vpW,
            viewportHeight = vpH,
        )
        onConsumeRestoredHint()
    }

    // Passe 1 : rendu rapide de la base basse définition (0,5x largeur écran)
    LaunchedEffect(state.documentKey, state.currentPageIndex, viewportSize) {
        if (vpW <= 0f || vpH <= 0f) return@LaunchedEffect
        val cached = tileCache.getBasePage(state.currentPageIndex)
        if (cached != null) {
            baseBitmap = cached
            return@LaunchedEffect
        }
        val baseW = (vpW * 0.55f).roundToInt().coerceIn(320, 760)
        val baseH = (baseW / state.currentPageSizePx.aspectRatio).roundToInt().coerceAtLeast(64)
        try {
            val rendered = state.session.renderFullPage(
                pageIndex = state.currentPageIndex,
                targetWidthPx = baseW,
                targetHeightPx = baseH,
            )
            if (rendered != null) {
                tileCache.putBasePage(state.currentPageIndex, rendered)
                baseBitmap = rendered
            }
        } catch (_: CancellationException) {
            // Changement de page : annulation normale
        }
    }

    val (scaledW, scaledH) = remember(pageW, pageH, vpW, vpH, viewport.zoom) {
        ViewportMath.scaledPageSize(pageW, pageH, vpW, vpH, viewport.zoom)
    }
    val targetSize = remember(scaledW, scaledH) {
        if (scaledW > 0f && scaledH > 0f) {
            TileGridPlanner.computeQuantizedTargetSize(scaledW, scaledH)
        } else {
            null
        }
    }

    // Passe 2 : rendu par tuiles 512 px à la densité réelle de l'écran, annulable
    LaunchedEffect(
        state.documentKey,
        state.currentPageIndex,
        targetSize,
        viewport.offsetX,
        viewport.offsetY,
        viewportSize,
    ) {
        val tSize = targetSize ?: return@LaunchedEffect
        if (vpW <= 0f || vpH <= 0f) return@LaunchedEffect
        val requests = TileGridPlanner.planVisibleTiles(
            pageIndex = state.currentPageIndex,
            targetSize = tSize,
            scaledPageWidthPx = scaledW,
            scaledPageHeightPx = scaledH,
            viewportWidthPx = vpW,
            viewportHeightPx = vpH,
            offsetX = viewport.offsetX,
            offsetY = viewport.offsetY,
            tileSizePx = TileGridPlanner.DEFAULT_TILE_SIZE_PX,
            prefetchRing = 1,
        )
        for (req in requests) {
            if (tileCache.getTile(req.coord) != null) continue
            try {
                val bmp = state.session.renderTile(
                    pageIndex = req.coord.pageIndex,
                    fullPageWidthPx = req.coord.targetWidthPx,
                    fullPageHeightPx = req.coord.targetHeightPx,
                    tileRect = req.rect,
                )
                if (bmp != null) {
                    tileCache.putTile(req.coord, bmp)
                    tileRenderRevision++
                }
            } catch (_: CancellationException) {
                break
            }
        }
    }

    val currentPageIndexState by rememberUpdatedState(state.currentPageIndex)
    val pageCountState by rememberUpdatedState(state.pageCount)
    val pageWState by rememberUpdatedState(pageW)
    val pageHState by rememberUpdatedState(pageH)
    val vpWState by rememberUpdatedState(vpW)
    val vpHState by rememberUpdatedState(vpH)

    fun notifyViewport(next: ViewportState) {
        viewport = next
        if (vpWState > 0f && vpHState > 0f) {
            val (nx, ny) = ViewportMath.toNormalizedOffsets(
                state = next,
                pageWidth = pageWState,
                pageHeight = pageHState,
                viewportWidth = vpWState,
                viewportHeight = vpHState,
            )
            onViewportChanged(next.zoom, nx, ny)
        }
    }

    val pageThemeStyle = remember(state.pageTheme) { PageThemeFilter.styleFor(state.pageTheme) }
    val canvasDescription = stringResource(
        R.string.reader_page_canvas_description,
        state.currentPageIndex + 1,
        state.pageCount,
        state.displayName,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.background),
    ) {
        // Surface de lecture PDF sur mesure (compose.foundation Canvas + pointerInput 144 Hz)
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

                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount > 1) multiTouchUsed = true

                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)

                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                totalPan += panChange
                                if (totalPan.getDistance() > 10f || abs(zoomChange - 1f) > 0.01f) {
                                    moved = true
                                }
                                if (multiTouchUsed || viewport.zoom > 1.02f) {
                                    val next = ViewportMath.applyTransform(
                                        current = viewport,
                                        zoomFactor = zoomChange,
                                        panX = panChange.x,
                                        panY = panChange.y,
                                        centroidX = centroid.x,
                                        centroidY = centroid.y,
                                        pageWidth = pageWState,
                                        pageHeight = pageHState,
                                        viewportWidth = vpWState,
                                        viewportHeight = vpHState,
                                    )
                                    notifyViewport(next)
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

                        val nowMs = System.currentTimeMillis()
                        if (!moved && !multiTouchUsed) {
                            val isDoubleTap = (nowMs - lastTapTimeMs) < 280L &&
                                (firstDown.position - lastTapPos).getDistance() < 90f
                            if (isDoubleTap) {
                                lastTapTimeMs = 0L
                                val next = ViewportMath.toggleDoubleTapZoom(
                                    current = viewport,
                                    tapX = firstDown.position.x,
                                    tapY = firstDown.position.y,
                                    pageWidth = pageWState,
                                    pageHeight = pageHState,
                                    viewportWidth = vpWState,
                                    viewportHeight = vpHState,
                                )
                                notifyViewport(next)
                                haptics.tick()
                            } else {
                                lastTapTimeMs = nowMs
                                lastTapPos = firstDown.position
                                onToggleBars()
                            }
                        } else if (!multiTouchUsed && viewport.zoom <= 1.02f && abs(totalPan.x) > 110f && abs(totalPan.x) > abs(totalPan.y) * 1.4f) {
                            // Balayage horizontal à zoom 1x : page suivante / précédente
                            if (totalPan.x < 0f && currentPageIndexState + 1 < pageCountState) {
                                haptics.tick()
                                onGoToPage(currentPageIndexState + 1)
                            } else if (totalPan.x > 0f && currentPageIndexState > 0) {
                                haptics.tick()
                                onGoToPage(currentPageIndexState - 1)
                            }
                        } else if (!multiTouchUsed && viewport.zoom > 1.02f) {
                            // Pan inertiel (fling 2D) calibré 144 Hz
                            val velocity = tracker.calculateVelocity()
                            val vx = velocity.x
                            val vy = velocity.y
                            if (abs(vx) > 80f || abs(vy) > 80f) {
                                val startOffset = Offset(viewport.offsetX, viewport.offsetY)
                                val anim = Animatable(startOffset, Offset.VectorConverter)
                                flingJob = scope.launch {
                                    var prev = startOffset
                                    anim.animateDecay(
                                        initialVelocity = Offset(vx, vy),
                                        animationSpec = exponentialDecay(frictionMultiplier = 2.4f),
                                    ) {
                                        val dx = value.x - prev.x
                                        val dy = value.y - prev.y
                                        prev = value
                                        val next = ViewportMath.applyPan(
                                            current = viewport,
                                            deltaX = dx,
                                            deltaY = dy,
                                            pageWidth = pageWState,
                                            pageHeight = pageHState,
                                            viewportWidth = vpWState,
                                            viewportHeight = vpHState,
                                        )
                                        notifyViewport(next)
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            // Lecture de tileRenderRevision pour déclencher le redessin à l'arrivée des tuiles
            @Suppress("UNUSED_EXPRESSION")
            tileRenderRevision

            if (scaledW <= 0f || scaledH <= 0f) return@Canvas

            val pageLeft = (size.width - scaledW) / 2f + viewport.offsetX
            val pageTop = (size.height - scaledH) / 2f + viewport.offsetY
            val dstOffset = IntOffset(pageLeft.roundToInt(), pageTop.roundToInt())
            val dstSize = IntSize(scaledW.roundToInt().coerceAtLeast(1), scaledH.roundToInt().coerceAtLeast(1))

            // 1. Fond de la page (#FFFFFF pur en Original pur, jamais teinté)
            drawRect(
                color = pageThemeStyle.pageBackground,
                topLeft = Offset(pageLeft, pageTop),
                size = Size(scaledW, scaledH),
            )

            // 2. Passe 1 : base basse définition immédiate
            val base = baseBitmap
            if (base != null && !base.isRecycled) {
                drawImage(
                    image = base.asImageBitmap(),
                    dstOffset = dstOffset,
                    dstSize = dstSize,
                    colorFilter = pageThemeStyle.colorFilter,
                    filterQuality = FilterQuality.Low,
                )
            }

            // 3. Passe 2 : tuiles 512 px nettes à la densité réelle
            val tSize = targetSize
            if (tSize != null) {
                val scaleX = scaledW / tSize.widthPx.toFloat()
                val scaleY = scaledH / tSize.heightPx.toFloat()
                val cachedTiles = tileCache.snapshotTilesFor(
                    pageIndex = state.currentPageIndex,
                    targetWidthPx = tSize.widthPx,
                    targetHeightPx = tSize.heightPx,
                )
                cachedTiles.forEach { (coord, bmp) ->
                    if (!bmp.isRecycled) {
                        val tileLeftPx = coord.col * TileGridPlanner.DEFAULT_TILE_SIZE_PX
                        val tileTopPx = coord.row * TileGridPlanner.DEFAULT_TILE_SIZE_PX
                        val drawLeft = pageLeft + tileLeftPx * scaleX
                        val drawTop = pageTop + tileTopPx * scaleY
                        val drawW = bmp.width * scaleX
                        val drawH = bmp.height * scaleY
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                            dstSize = IntSize(
                                (drawW + 0.5f).roundToInt().coerceAtLeast(1),
                                (drawH + 0.5f).roundToInt().coerceAtLeast(1),
                            ),
                            colorFilter = pageThemeStyle.colorFilter,
                            filterQuality = FilterQuality.Medium,
                        )
                    }
                }
            }

            // 4. Fin filet de découpe autour de la page sur l'établi
            drawRect(
                color = p.rule,
                topLeft = Offset(pageLeft, pageTop),
                size = Size(scaledW, scaledH),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Barre supérieure (repliable au tap)
        AnimatedVisibility(
            visible = state.barsVisible,
            enter = fadeIn(SignetMotion.panelFloatSpec(motionLevel)) + slideInVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { -it },
            exit = fadeOut(SignetMotion.panelFloatSpec(motionLevel)) + slideOutVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surface.copy(alpha = 0.96f))
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = SignetSpacing.sm, vertical = SignetSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SignetIconButton(
                        icon = SignetIconKind.Back,
                        description = stringResource(R.string.reader_back),
                        onClick = onBackClick,
                    )
                    Spacer(Modifier.width(SignetSpacing.xs))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = state.displayName,
                            style = t.title.copy(color = p.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                text = stringResource(
                                    R.string.reader_folio,
                                    state.currentPageIndex + 1,
                                    state.pageCount,
                                ),
                                style = t.folio.copy(color = p.textSecondary),
                            )
                            Spacer(Modifier.width(SignetSpacing.sm))
                            BasicText(
                                text = stringResource(R.string.reader_zoom_percent, state.zoomPercent),
                                style = t.folio.copy(color = p.accent),
                            )
                        }
                    }
                    SignetIconButton(
                        icon = SignetIconKind.PageTheme,
                        description = stringResource(R.string.reader_page_theme),
                        onClick = onOpenPageThemes,
                    )
                    SignetIconButton(
                        icon = SignetIconKind.Settings,
                        description = stringResource(R.string.reader_settings),
                        onClick = onOpenSettings,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(p.rule),
                )
            }
        }

        // Barre inférieure de navigation page + réinitialisation du zoom
        AnimatedVisibility(
            visible = state.barsVisible,
            enter = fadeIn(SignetMotion.panelFloatSpec(motionLevel)) + slideInVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { it },
            exit = fadeOut(SignetMotion.panelFloatSpec(motionLevel)) + slideOutVertically(SignetMotion.panelIntOffsetSpec(motionLevel)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surface.copy(alpha = 0.96f))
                    .navigationBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(p.rule),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SignetIconButton(
                        icon = SignetIconKind.ChevronPrev,
                        description = stringResource(R.string.reader_prev_page),
                        onClick = {
                            if (state.currentPageIndex > 0) {
                                haptics.tick()
                                onGoToPage(state.currentPageIndex - 1)
                            }
                        },
                    )
                    BasicText(
                        text = stringResource(
                            R.string.reader_folio,
                            state.currentPageIndex + 1,
                            state.pageCount,
                        ),
                        style = t.folio.copy(color = p.text),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SignetIconButton(
                            icon = SignetIconKind.ZoomReset,
                            description = stringResource(R.string.reader_zoom_reset),
                            onClick = {
                                haptics.confirm()
                                notifyViewport(ViewportState(zoom = 1f, offsetX = 0f, offsetY = 0f))
                            },
                            active = state.zoomPercent != 100,
                        )
                        Spacer(Modifier.width(SignetSpacing.xs))
                        SignetIconButton(
                            icon = SignetIconKind.ChevronNext,
                            description = stringResource(R.string.reader_next_page),
                            onClick = {
                                if (state.currentPageIndex + 1 < state.pageCount) {
                                    haptics.tick()
                                    onGoToPage(state.currentPageIndex + 1)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
