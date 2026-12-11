package com.gabrielifrim.signet.core.pdfrender

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.RectF
import android.os.ParcelFileDescriptor
import com.gabrielifrim.signet.core.domain.AutoCropDetector
import com.gabrielifrim.signet.core.domain.CropMargins
import com.gabrielifrim.signet.core.domain.EvenOddCropState
import com.gabrielifrim.signet.core.domain.FrenchTextNormalizer
import com.gabrielifrim.signet.core.domain.NormalizedRect
import com.gabrielifrim.signet.core.domain.OutlineItem
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.PdfLinkInfo
import com.gabrielifrim.signet.core.domain.PhotoRegionDetector
import com.gabrielifrim.signet.core.domain.SearchBatchAccumulator
import com.gabrielifrim.signet.core.domain.SearchMatch
import com.gabrielifrim.signet.core.domain.TextSelection
import com.gabrielifrim.signet.core.domain.TileCoord
import com.gabrielifrim.signet.core.domain.TileRect
import io.legere.pdfiumandroid.PdfDocument
import io.legere.pdfiumandroid.PdfPage
import io.legere.pdfiumandroid.PdfiumCore
import io.legere.pdfiumandroid.api.Bookmark
import io.legere.pdfiumandroid.api.PdfPasswordException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max
import kotlin.math.min

/**
 * Implémentation [PdfEngine] adossée à io.legere:pdfiumandroid:2.0.3.
 * Utilise un descripteur prioritaire pour le rendu interactif 144 Hz et un second
 * descripteur en lecture seule (via pfd.dup()) pour la recherche en flux et les
 * miniatures afin de ne jamais figer le défilement.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PdfiumEngine(
    private val context: Context,
    private val renderDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
    private val backgroundDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) : PdfEngine {

    private val core: PdfiumCore by lazy { PdfiumCore(context) }

    override suspend fun open(
        pfd: ParcelFileDescriptor,
        password: String?,
    ): PdfOpenResult = withContext(renderDispatcher) {
        try {
            val primaryDoc = if (password == null) {
                core.newDocument(pfd)
            } else {
                core.newDocument(pfd, password)
            }
            val count = primaryDoc.getPageCount()
            if (count <= 0) {
                primaryDoc.close()
                return@withContext PdfOpenResult.Error("Le document ne contient aucune page.")
            }

            // Ouvre un second descripteur lecture seule pour la recherche et les miniatures
            val bgPfd = runCatching { pfd.dup() }.getOrNull()
            val bgDoc = if (bgPfd != null) {
                runCatching {
                    if (password == null) core.newDocument(bgPfd) else core.newDocument(bgPfd, password)
                }.getOrNull()
            } else {
                null
            }
            if (bgDoc == null) {
                runCatching { bgPfd?.close() }
            }

            PdfOpenResult.Success(
                PdfiumDocumentSession(
                    document = primaryDoc,
                    backgroundDocument = bgDoc,
                    backgroundPfd = if (bgDoc != null) bgPfd else null,
                    pageCount = count,
                    renderDispatcher = renderDispatcher,
                    backgroundDispatcher = backgroundDispatcher,
                ),
            )
        } catch (_: PdfPasswordException) {
            PdfOpenResult.PasswordRequired
        } catch (t: Throwable) {
            PdfOpenResult.Error(t.message ?: "Erreur d'ouverture PDFium", t)
        }
    }
}

private class PdfiumDocumentSession(
    private val document: PdfDocument,
    private val backgroundDocument: PdfDocument?,
    private val backgroundPfd: ParcelFileDescriptor?,
    override val pageCount: Int,
    private val renderDispatcher: CoroutineDispatcher,
    private val backgroundDispatcher: CoroutineDispatcher,
) : PdfDocumentSession {

    private val closed = AtomicBoolean(false)
    private val primaryLock = Any()
    private val bgLock = Any()

    // Petit cache de 4 pages ouvertes simultanément pour le défilement continu et la double page
    private val openPages = LinkedHashMap<Int, PdfPage>(6, 0.75f, true)
    private val sizeCache = ConcurrentHashMap<Long, PageSizePx>()
    private val linksCache = ConcurrentHashMap<Int, List<PdfLinkInfo>>()
    private val cropCache = ConcurrentHashMap<Int, CropMargins>()
    private val photoRegionCache = ConcurrentHashMap<Int, List<NormalizedRect>>()
    private val plainTextCache = ConcurrentHashMap<Int, String>()
    @Volatile
    private var cachedOutline: List<OutlineItem>? = null

    override suspend fun getPageSizePx(pageIndex: Int, dpi: Int): PageSizePx =
        withContext(renderDispatcher) {
            synchronized(primaryLock) {
                if (closed.get()) return@withContext PageSizePx(1, 1)
                val key = (pageIndex.toLong() shl 32) or (dpi.toLong() and 0xFFFF_FFFFL)
                sizeCache[key]?.let { return@withContext it }
                val safeIndex = pageIndex.coerceIn(0, pageCount - 1)
                val size = document.getPageSize(safeIndex, dpi)
                val px = PageSizePx(
                    widthPx = size.width.coerceAtLeast(1),
                    heightPx = size.height.coerceAtLeast(1),
                )
                sizeCache[key] = px
                px
            }
        }

    override suspend fun getAllPageSizesPx(dpi: Int): List<PageSizePx> =
        withContext(renderDispatcher) {
            synchronized(primaryLock) {
                if (closed.get()) return@withContext emptyList()
                val raw = document.getPageSizes(dpi)
                val out = ArrayList<PageSizePx>(raw.size)
                for (i in raw.indices) {
                    val s = raw[i]
                    val px = PageSizePx(
                        widthPx = s.width.coerceAtLeast(1),
                        heightPx = s.height.coerceAtLeast(1),
                    )
                    sizeCache[(i.toLong() shl 32) or (dpi.toLong() and 0xFFFF_FFFFL)] = px
                    out += px
                }
                out
            }
        }

    override suspend fun renderFullPage(
        pageIndex: Int,
        targetWidthPx: Int,
        targetHeightPx: Int,
        renderAnnotations: Boolean,
    ): Bitmap? = withContext(renderDispatcher) {
        synchronized(primaryLock) {
            if (closed.get()) return@withContext null
            val w = targetWidthPx.coerceAtLeast(1)
            val h = targetHeightPx.coerceAtLeast(1)
            val page = ensurePageOpen(pageIndex) ?: return@withContext null
            renderBitmap(page, w, h, startX = 0, startY = 0, drawW = w, drawH = h, renderAnnotations)
        }
    }

    override suspend fun renderThumbnail(
        pageIndex: Int,
        targetWidthPx: Int,
        targetHeightPx: Int,
    ): Bitmap? {
        val bgDoc = backgroundDocument
        if (bgDoc != null) {
            return withContext(backgroundDispatcher) {
                synchronized(bgLock) {
                    if (closed.get()) return@withContext null
                    val w = targetWidthPx.coerceAtLeast(1)
                    val h = targetHeightPx.coerceAtLeast(1)
                    val safe = pageIndex.coerceIn(0, pageCount - 1)
                    bgDoc.openPage(safe)?.use { page ->
                        renderBitmap(page, w, h, 0, 0, w, h, renderAnnotations = true)
                    }
                }
            }
        }
        return renderFullPage(pageIndex, targetWidthPx, targetHeightPx, renderAnnotations = true)
    }

    override suspend fun renderTileIntoCache(
        coord: TileCoord,
        tileRect: TileRect,
        cache: TileBitmapCache,
        renderAnnotations: Boolean,
    ): Boolean {
        if (tileRect.widthPx <= 0 || tileRect.heightPx <= 0) return false
        if (cache.getTile(coord) != null) return false
        currentCoroutineContext().ensureActive()

        return withContext(renderDispatcher) {
            currentCoroutineContext().ensureActive()
            if (cache.getTile(coord) != null) return@withContext false

            withContext(NonCancellable) {
                val bitmap = synchronized(primaryLock) {
                    if (closed.get()) return@synchronized null
                    val page = ensurePageOpen(coord.pageIndex) ?: return@synchronized null
                    renderBitmap(
                        page = page,
                        bmpW = tileRect.widthPx,
                        bmpH = tileRect.heightPx,
                        startX = -tileRect.leftPx,
                        startY = -tileRect.topPx,
                        drawW = coord.targetWidthPx,
                        drawH = coord.targetHeightPx,
                        renderAnnotations = renderAnnotations,
                    )
                } ?: return@withContext false

                cache.putTile(coord, bitmap)
                true
            }
        }
    }

    override suspend fun getOutline(): List<OutlineItem> {
        cachedOutline?.let { return it }
        return withContext(backgroundDispatcher) {
            val doc = backgroundDocument ?: document
            val lock = if (backgroundDocument != null) bgLock else primaryLock
            synchronized(lock) {
                if (closed.get()) return@withContext emptyList()
                val raw = runCatching { doc.getTableOfContents() }.getOrDefault(emptyList())
                val mapped = raw.map { mapBookmark(it) }
                cachedOutline = mapped
                mapped
            }
        }
    }

    override suspend fun getPageLinks(pageIndex: Int): List<PdfLinkInfo> {
        linksCache[pageIndex]?.let { return it }
        return withContext(backgroundDispatcher) {
            val doc = backgroundDocument ?: document
            val lock = if (backgroundDocument != null) bgLock else primaryLock
            synchronized(lock) {
                if (closed.get()) return@withContext emptyList()
                linksCache[pageIndex]?.let { return@withContext it }
                val safe = pageIndex.coerceIn(0, pageCount - 1)
                val links = doc.openPage(safe)?.use { page ->
                    val raw = runCatching { page.getPageLinks() }.getOrDefault(emptyList())
                    raw.mapNotNull { link ->
                        val rect = pdfRectToNormalized(page, link.bounds) ?: return@mapNotNull null
                        val dest = link.destPageIdx?.takeIf { it in 0 until pageCount }
                        val uri = link.uri?.takeIf { it.isNotBlank() }
                        if (dest == null && uri == null) {
                            null
                        } else {
                            PdfLinkInfo(bounds = rect, destinationPageIndex = dest, externalUri = uri)
                        }
                    }
                }.orEmpty()
                linksCache[pageIndex] = links
                links
            }
        }
    }

    override suspend fun getPageTextRects(pageIndex: Int): List<NormalizedRect> =
        withContext(backgroundDispatcher) {
            val doc = backgroundDocument ?: document
            val lock = if (backgroundDocument != null) bgLock else primaryLock
            synchronized(lock) {
                if (closed.get()) return@withContext emptyList()
                val safe = pageIndex.coerceIn(0, pageCount - 1)
                doc.openPage(safe)?.use { page ->
                    page.openTextPage().use { textPage ->
                        val count = textPage.textPageCountChars()
                        if (count <= 0) return@use emptyList()
                        val rectCount = textPage.textPageCountRects(0, count).coerceAtMost(400)
                        val out = ArrayList<NormalizedRect>(rectCount)
                        for (i in 0 until rectCount) {
                            val r = textPage.textPageGetRect(i) ?: continue
                            pdfRectToNormalized(page, r)?.let { out += it }
                        }
                        out
                    }
                }.orEmpty()
            }
        }

    override suspend fun getPagePlainText(pageIndex: Int): String {
        plainTextCache[pageIndex]?.let { return it }
        return withContext(backgroundDispatcher) {
            val doc = backgroundDocument ?: document
            val lock = if (backgroundDocument != null) bgLock else primaryLock
            synchronized(lock) {
                if (closed.get()) return@withContext ""
                plainTextCache[pageIndex]?.let { return@withContext it }
                val safe = pageIndex.coerceIn(0, pageCount - 1)
                val text = doc.openPage(safe)?.use { page ->
                    page.openTextPage().use { textPage ->
                        val count = textPage.textPageCountChars()
                        if (count <= 0) "" else textPage.textPageGetText(0, count).orEmpty()
                    }
                }.orEmpty()
                if (plainTextCache.size > 24) plainTextCache.clear()
                plainTextCache[safe] = text
                text
            }
        }
    }

    override suspend fun selectTextAt(pageIndex: Int, normX: Float, normY: Float): TextSelection? =
        withContext(backgroundDispatcher) {
            val doc = backgroundDocument ?: document
            val lock = if (backgroundDocument != null) bgLock else primaryLock
            synchronized(lock) {
                if (closed.get()) return@withContext null
                val safe = pageIndex.coerceIn(0, pageCount - 1)
                doc.openPage(safe)?.use { page ->
                    val pdfPt = page.mapDeviceCoordsToPage(
                        startX = 0,
                        startY = 0,
                        sizeX = NORM_GRID,
                        sizeY = NORM_GRID,
                        rotate = 0,
                        deviceX = (normX.coerceIn(0f, 1f) * NORM_GRID).toInt(),
                        deviceY = (normY.coerceIn(0f, 1f) * NORM_GRID).toInt(),
                    )
                    page.openTextPage().use { textPage ->
                        val totalChars = textPage.textPageCountChars()
                        if (totalChars <= 0) return@use null
                        val hitIndex = textPage.textPageGetCharIndexAtPos(
                            x = pdfPt.x.toDouble(),
                            y = pdfPt.y.toDouble(),
                            xTolerance = 22.0,
                            yTolerance = 22.0,
                        )
                        if (hitIndex < 0 || hitIndex >= totalChars) return@use null
                        val fullText = textPage.textPageGetText(0, totalChars).orEmpty()
                        if (fullText.isEmpty() || hitIndex >= fullText.length) return@use null

                        var start = hitIndex
                        while (start > 0 && fullText[start - 1] != '\n' && fullText[start - 1] != '\r' &&
                            (hitIndex - start) < 90
                        ) {
                            start--
                        }
                        var end = hitIndex + 1
                        while (end < fullText.length && fullText[end] != '\n' && fullText[end] != '\r' &&
                            (end - start) < 180
                        ) {
                            end++
                        }
                        while (start < end && fullText[start].isWhitespace()) start++
                        while (end > start && fullText[end - 1].isWhitespace()) end--
                        if (end <= start) return@use null

                        val selected = fullText.substring(start, end)
                        val rectCount = textPage.textPageCountRects(start, end - start).coerceAtMost(40)
                        val rects = ArrayList<NormalizedRect>(rectCount)
                        for (i in 0 until rectCount) {
                            val r = textPage.textPageGetRect(i) ?: continue
                            pdfRectToNormalized(page, r)?.let { rects += it }
                        }
                        TextSelection(pageIndex = safe, text = selected, rects = rects)
                    }
                }
            }
        }

    override suspend fun getTextRangeRects(
        pageIndex: Int,
        startCharIndex: Int,
        length: Int,
    ): List<NormalizedRect> = withContext(backgroundDispatcher) {
        if (length <= 0) return@withContext emptyList()
        val doc = backgroundDocument ?: document
        val lock = if (backgroundDocument != null) bgLock else primaryLock
        synchronized(lock) {
            if (closed.get()) return@withContext emptyList()
            val safe = pageIndex.coerceIn(0, pageCount - 1)
            doc.openPage(safe)?.use { page ->
                page.openTextPage().use { textPage ->
                    val rectCount = textPage.textPageCountRects(startCharIndex, length).coerceAtMost(24)
                    val out = ArrayList<NormalizedRect>(rectCount)
                    for (i in 0 until rectCount) {
                        val r = textPage.textPageGetRect(i) ?: continue
                        pdfRectToNormalized(page, r)?.let { out += it }
                    }
                    out
                }
            }.orEmpty()
        }
    }

    override suspend fun detectCropMargins(pageIndex: Int): CropMargins {
        cropCache[pageIndex]?.let { return it }
        val size = getPageSizePx(pageIndex, dpi = 160)
        val probeW = 180
        val probeH = (probeW / size.aspectRatio).toInt().coerceIn(64, 360)
        val bmp = renderThumbnail(pageIndex, probeW, probeH) ?: return CropMargins.NONE
        return try {
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val margins = AutoCropDetector.detectMargins(pixels, bmp.width, bmp.height)
            cropCache[pageIndex] = margins
            margins
        } finally {
            bmp.recycle()
        }
    }

    override suspend fun detectEvenOddCropMargins(referencePageIndex: Int): EvenOddCropState {
        val (oddPages, evenPages) = EvenOddCropState.pickSamplePages(
            pageCount = pageCount,
            referencePage = referencePageIndex,
            maxSamplesPerParity = 3,
        )
        val oddSamples = oddPages.map { detectCropMargins(it) }
        val evenSamples = evenPages.map { detectCropMargins(it) }
        val oddMerged = EvenOddCropState.mergeConservative(oddSamples)
        val evenMerged = EvenOddCropState.mergeConservative(evenSamples).let {
            if (it.isActive) it else oddMerged
        }
        val uniformMerged = EvenOddCropState.mergeConservative(oddSamples + evenSamples)
        return EvenOddCropState(
            uniformMargins = uniformMerged,
            oddMargins = oddMerged,
            evenMargins = evenMerged,
        )
    }

    override suspend fun detectPhotoRegions(pageIndex: Int): List<NormalizedRect> {
        photoRegionCache[pageIndex]?.let { return it }
        val size = getPageSizePx(pageIndex, dpi = 160)
        val probeW = 180
        val probeH = (probeW / size.aspectRatio).toInt().coerceIn(64, 360)
        val bmp = renderThumbnail(pageIndex, probeW, probeH) ?: return emptyList()
        return try {
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val regions = PhotoRegionDetector.detect(pixels, bmp.width, bmp.height)
            photoRegionCache[pageIndex] = regions
            regions
        } finally {
            bmp.recycle()
        }
    }

    override fun searchStreaming(query: String, startPageIndex: Int): Flow<SearchBatch> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(SearchBatch(0, pageCount, emptyList(), isComplete = true))
            return@flow
        }
        val doc = backgroundDocument ?: document
        val lock = if (backgroundDocument != null) bgLock else primaryLock
        val order = SearchBatchAccumulator.pageScanOrder(pageCount, startPageIndex)
        val pendingBatch = ArrayList<SearchMatch>(32)
        var totalFoundSoFar = 0

        for (step in order.indices) {
            currentCoroutineContext().ensureActive()
            val p = order[step]
            val pageMatches = synchronized(lock) {
                if (closed.get()) return@synchronized emptyList()
                doc.openPage(p)?.use { page ->
                    page.openTextPage().use { textPage ->
                        val count = textPage.textPageCountChars()
                        if (count <= 0) return@use emptyList()
                        val raw = textPage.textPageGetText(0, count).orEmpty()
                        val spans = FrenchTextNormalizer.findAllMatches(raw, trimmed)
                        if (spans.isEmpty()) return@use emptyList()
                        // Ne calcule les rectangles natifs que tant que le plafond affiché n'est pas dépassé
                        val needRects = totalFoundSoFar < SearchBatchAccumulator.DEFAULT_MAX_DISPLAYED + 64
                        spans.map { span ->
                            val snip = if (needRects) {
                                FrenchTextNormalizer.extractSnippet(raw, span.originalStart, span.originalLength)
                            } else {
                                null
                            }
                            val rects = if (needRects) {
                                val rectCount = textPage.textPageCountRects(
                                    span.originalStart,
                                    span.originalLength,
                                ).coerceAtMost(8)
                                val out = ArrayList<NormalizedRect>(rectCount)
                                for (rIdx in 0 until rectCount) {
                                    val r = textPage.textPageGetRect(rIdx) ?: continue
                                    pdfRectToNormalized(page, r)?.let { out += it }
                                }
                                out
                            } else {
                                emptyList()
                            }
                            SearchMatch(
                                pageIndex = p,
                                startCharIndex = span.originalStart,
                                length = span.originalLength,
                                snippet = snip?.text.orEmpty(),
                                matchStartInSnippet = snip?.matchStart ?: 0,
                                matchLengthInSnippet = snip?.matchLength ?: 0,
                                rects = rects,
                            )
                        }
                    }
                }.orEmpty()
            }

            if (pageMatches.isNotEmpty()) {
                totalFoundSoFar += pageMatches.size
                pendingBatch.addAll(pageMatches)
            }

            val scanned = step + 1
            val isLast = scanned == order.size
            val isFirstHit = totalFoundSoFar > 0 && totalFoundSoFar == pageMatches.size
            val shouldFlush = isLast || isFirstHit || pendingBatch.size >= 24 || scanned % 16 == 0
            if (shouldFlush) {
                val delta = if (pendingBatch.isEmpty()) emptyList() else pendingBatch.toList()
                pendingBatch.clear()
                emit(
                    SearchBatch(
                        scannedPages = scanned,
                        totalPages = pageCount,
                        newMatches = delta,
                        isComplete = isLast,
                    ),
                )
            }
        }
    }.flowOn(backgroundDispatcher)

    private fun mapBookmark(bm: Bookmark): OutlineItem = OutlineItem(
        title = bm.title?.trim().orEmpty().ifEmpty { "Section" },
        pageIndex = bm.pageIdx.toInt().coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
        children = bm.children.map { mapBookmark(it) },
    )

    private fun pdfRectToNormalized(page: PdfPage, pdfRect: RectF): NormalizedRect? {
        val dev = page.mapRectToDevice(
            startX = 0,
            startY = 0,
            sizeX = NORM_GRID,
            sizeY = NORM_GRID,
            rotate = 0,
            coords = pdfRect,
        )
        val l = (min(dev.left, dev.right) / NORM_GRID.toFloat()).coerceIn(0f, 1f)
        val r = (max(dev.left, dev.right) / NORM_GRID.toFloat()).coerceIn(0f, 1f)
        val t = (min(dev.top, dev.bottom) / NORM_GRID.toFloat()).coerceIn(0f, 1f)
        val b = (max(dev.top, dev.bottom) / NORM_GRID.toFloat()).coerceIn(0f, 1f)
        val nr = NormalizedRect(left = l, top = t, right = r, bottom = b)
        return if (nr.isValid) nr else null
    }

    private fun renderBitmap(
        page: PdfPage,
        bmpW: Int,
        bmpH: Int,
        startX: Int,
        startY: Int,
        drawW: Int,
        drawH: Int,
        renderAnnotations: Boolean,
    ): Bitmap {
        val bitmap = createSrgbWhiteBitmap(bmpW, bmpH)
        try {
            page.renderPageBitmap(
                bitmap = bitmap,
                startX = startX,
                startY = startY,
                drawSizeX = drawW,
                drawSizeY = drawH,
                renderAnnot = renderAnnotations,
                textMask = false,
                canvasColor = Color.WHITE,
                pageBackgroundColor = Color.WHITE,
            )
            return bitmap
        } catch (t: Throwable) {
            bitmap.recycle()
            throw t
        }
    }

    private fun ensurePageOpen(pageIndex: Int): PdfPage? {
        if (closed.get()) return null
        val safeIndex = pageIndex.coerceIn(0, pageCount - 1)
        openPages[safeIndex]?.let { return it }
        if (openPages.size >= MAX_OPEN_PAGES) {
            val eldestKey = openPages.entries.first().key
            val eldest = openPages.remove(eldestKey)
            runCatching { eldest?.close() }
        }
        val next = document.openPage(safeIndex) ?: return null
        openPages[safeIndex] = next
        return next
    }

    private fun createSrgbWhiteBitmap(widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(
            widthPx,
            heightPx,
            Bitmap.Config.ARGB_8888,
            true,
            ColorSpace.get(ColorSpace.Named.SRGB),
        )
        bitmap.eraseColor(Color.WHITE)
        return bitmap
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        synchronized(primaryLock) {
            openPages.values.forEach { runCatching { it.close() } }
            openPages.clear()
            runCatching { document.close() }
        }
        synchronized(bgLock) {
            runCatching { backgroundDocument?.close() }
            runCatching { backgroundPfd?.close() }
        }
    }

    private companion object {
        const val MAX_OPEN_PAGES = 4
        const val NORM_GRID = 10_000
    }
}
