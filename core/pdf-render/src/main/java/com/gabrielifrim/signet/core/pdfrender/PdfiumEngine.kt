package com.gabrielifrim.signet.core.pdfrender

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorSpace
import android.os.ParcelFileDescriptor
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.TileRect
import io.legere.pdfiumandroid.PdfDocument
import io.legere.pdfiumandroid.PdfPage
import io.legere.pdfiumandroid.PdfiumCore
import io.legere.pdfiumandroid.api.PdfPasswordException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Implémentation [PdfEngine] adossée à io.legere:pdfiumandroid:2.0.3.
 * Tous les appels natifs PDFium passent par un dispatcher mono-thread dédié
 * (PDFium n'est pas thread-safe sur un même FPDF_DOCUMENT).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PdfiumEngine(
    private val context: Context,
    private val renderDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
) : PdfEngine {

    private val core: PdfiumCore by lazy { PdfiumCore(context) }

    override suspend fun open(
        pfd: ParcelFileDescriptor,
        password: String?,
    ): PdfOpenResult = withContext(renderDispatcher) {
        try {
            val doc = if (password == null) {
                core.newDocument(pfd)
            } else {
                core.newDocument(pfd, password)
            }
            val count = doc.getPageCount()
            if (count <= 0) {
                doc.close()
                PdfOpenResult.Error("Le document ne contient aucune page.")
            } else {
                PdfOpenResult.Success(
                    PdfiumDocumentSession(
                        document = doc,
                        pageCount = count,
                        dispatcher = renderDispatcher,
                    ),
                )
            }
        } catch (_: PdfPasswordException) {
            PdfOpenResult.PasswordRequired
        } catch (t: Throwable) {
            PdfOpenResult.Error(t.message ?: "Erreur d'ouverture PDFium", t)
        }
    }
}

private class PdfiumDocumentSession(
    private val document: PdfDocument,
    override val pageCount: Int,
    private val dispatcher: CoroutineDispatcher,
) : PdfDocumentSession {

    private val closed = AtomicBoolean(false)
    private val nativeLock = Any()
    private var openPageIndex: Int = -1
    private var openPage: PdfPage? = null
    private val sizeCache = HashMap<Long, PageSizePx>()

    override suspend fun getPageSizePx(pageIndex: Int, dpi: Int): PageSizePx =
        withContext(dispatcher) {
            synchronized(nativeLock) {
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

    override suspend fun renderFullPage(
        pageIndex: Int,
        targetWidthPx: Int,
        targetHeightPx: Int,
        renderAnnotations: Boolean,
    ): Bitmap? = withContext(dispatcher) {
        synchronized(nativeLock) {
            if (closed.get()) return@withContext null
            val w = targetWidthPx.coerceAtLeast(1)
            val h = targetHeightPx.coerceAtLeast(1)
            val page = ensurePageOpen(pageIndex) ?: return@withContext null
            val bitmap = createSrgbWhiteBitmap(w, h)
            try {
                page.renderPageBitmap(
                    bitmap = bitmap,
                    startX = 0,
                    startY = 0,
                    drawSizeX = w,
                    drawSizeY = h,
                    renderAnnot = renderAnnotations,
                    textMask = false,
                    canvasColor = Color.WHITE,
                    pageBackgroundColor = Color.WHITE,
                )
                bitmap
            } catch (t: Throwable) {
                bitmap.recycle()
                throw t
            }
        }
    }

    override suspend fun renderTile(
        pageIndex: Int,
        fullPageWidthPx: Int,
        fullPageHeightPx: Int,
        tileRect: TileRect,
        renderAnnotations: Boolean,
    ): Bitmap? = withContext(dispatcher) {
        synchronized(nativeLock) {
            if (closed.get()) return@withContext null
            if (tileRect.widthPx <= 0 || tileRect.heightPx <= 0) return@withContext null
            val page = ensurePageOpen(pageIndex) ?: return@withContext null
            val bitmap = createSrgbWhiteBitmap(tileRect.widthPx, tileRect.heightPx)
            try {
                page.renderPageBitmap(
                    bitmap = bitmap,
                    startX = -tileRect.leftPx,
                    startY = -tileRect.topPx,
                    drawSizeX = fullPageWidthPx,
                    drawSizeY = fullPageHeightPx,
                    renderAnnot = renderAnnotations,
                    textMask = false,
                    canvasColor = Color.WHITE,
                    pageBackgroundColor = Color.WHITE,
                )
                bitmap
            } catch (t: Throwable) {
                bitmap.recycle()
                throw t
            }
        }
    }

    private fun ensurePageOpen(pageIndex: Int): PdfPage? {
        if (closed.get()) return null
        val safeIndex = pageIndex.coerceIn(0, pageCount - 1)
        if (openPageIndex == safeIndex && openPage != null) {
            return openPage
        }
        runCatching { openPage?.close() }
        openPage = null
        openPageIndex = -1
        val next = document.openPage(safeIndex)
        openPage = next
        openPageIndex = safeIndex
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
        synchronized(nativeLock) {
            runCatching { openPage?.close() }
            openPage = null
            openPageIndex = -1
            runCatching { document.close() }
        }
    }
}
