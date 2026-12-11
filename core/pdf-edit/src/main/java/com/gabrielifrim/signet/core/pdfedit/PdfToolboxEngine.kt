package com.gabrielifrim.signet.core.pdfedit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument as PlatformPdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.gabrielifrim.signet.core.domain.AtomicFileWriter
import com.gabrielifrim.signet.core.domain.PageRangeParser
import io.legere.pdfiumandroid.PdfDocument
import io.legere.pdfiumandroid.PdfiumCore
import io.legere.pdfiumandroid.api.PdfWriteCallback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Moteur local et atomique de manipulation PDF sans fork natif (J4 partie 1).
 *
 * - Extraction, suppression et découpe par plages via `PdfDocument.deletePage` + `saveAsCopy`
 *   de `io.legere:pdfiumandroid:2.0.3` sur un descripteur en lecture seule (le PDF d'origine
 *   n'est jamais ouvert en écriture ni altéré).
 * - Images → PDF via `android.graphics.pdf.PdfDocument` de la plateforme Android (zéro dépendance).
 * - Export de pages en PNG / WebP via rendu PDFium sRGB blanc #FFFFFF.
 * - Toute écriture passe par [AtomicFileWriter.writeAtomically] (`.tmp` → `fd.sync()` → `rename`)
 *   et supporte l'annulation coopérative sans fichier corrompu ni `.tmp` résiduel.
 */
class PdfToolboxEngine(private val context: Context) {

    private val pdfiumCore = PdfiumCore(context)

    suspend fun extractPages(
        sourceUri: Uri,
        pagesToKeepZeroBased: Set<Int>,
        outputFile: File,
        password: String? = null,
        onProgress: (EditProgress) -> Unit = {},
    ): PdfEditResult<PdfEditOutput> = withContext(Dispatchers.IO) {
        mutateByDeletingPages(
            sourceUri = sourceUri,
            outputFile = outputFile,
            password = password,
            computeDeletions = { count ->
                PageRangeParser.pagesToDeleteForExtraction(count, pagesToKeepZeroBased)
            },
            onProgress = onProgress,
        )
    }

    suspend fun deletePages(
        sourceUri: Uri,
        pagesToDeleteZeroBased: Set<Int>,
        outputFile: File,
        password: String? = null,
        onProgress: (EditProgress) -> Unit = {},
    ): PdfEditResult<PdfEditOutput> = withContext(Dispatchers.IO) {
        mutateByDeletingPages(
            sourceUri = sourceUri,
            outputFile = outputFile,
            password = password,
            computeDeletions = { count ->
                PageRangeParser.pagesToDeleteForRemoval(count, pagesToDeleteZeroBased)
            },
            onProgress = onProgress,
        )
    }

    suspend fun splitByRanges(
        sourceUri: Uri,
        partsZeroBased: List<List<Int>>,
        outputDir: File,
        baseName: String,
        password: String? = null,
        onProgress: (EditProgress) -> Unit = {},
    ): PdfEditResult<PdfSplitOutput> = withContext(Dispatchers.IO) {
        if (partsZeroBased.isEmpty()) {
            return@withContext PdfEditResult.Failure("Aucune plage de découpe spécifiée.")
        }
        val produced = ArrayList<PdfEditOutput>(partsZeroBased.size)
        val safeBase = sanitizeBaseName(baseName)
        try {
            for ((index, pages) in partsZeroBased.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress(EditProgress(index, partsZeroBased.size))
                val outFile = File(outputDir, "${safeBase}_partie_${index + 1}.pdf")
                when (
                    val res = extractPages(
                        sourceUri = sourceUri,
                        pagesToKeepZeroBased = pages.toSet(),
                        outputFile = outFile,
                        password = password,
                    )
                ) {
                    is PdfEditResult.Success -> produced += res.value
                    PdfEditResult.Cancelled -> {
                        produced.forEach { it.outputFile.delete() }
                        AtomicFileWriter.cleanupTempFiles(outputDir)
                        return@withContext PdfEditResult.Cancelled
                    }
                    is PdfEditResult.Failure -> {
                        produced.forEach { it.outputFile.delete() }
                        AtomicFileWriter.cleanupTempFiles(outputDir)
                        return@withContext res
                    }
                }
            }
            onProgress(EditProgress(partsZeroBased.size, partsZeroBased.size))
            PdfEditResult.Success(PdfSplitOutput(produced))
        } catch (_: CancellationException) {
            produced.forEach { it.outputFile.delete() }
            AtomicFileWriter.cleanupTempFiles(outputDir)
            PdfEditResult.Cancelled
        } catch (t: Throwable) {
            produced.forEach { it.outputFile.delete() }
            AtomicFileWriter.cleanupTempFiles(outputDir)
            PdfEditResult.Failure(t.message ?: "Échec de la découpe du PDF.", t)
        }
    }

    suspend fun imagesToPdf(
        imageUris: List<Uri>,
        outputFile: File,
        onProgress: (EditProgress) -> Unit = {},
    ): PdfEditResult<PdfEditOutput> = withContext(Dispatchers.IO) {
        if (imageUris.isEmpty()) {
            return@withContext PdfEditResult.Failure("Aucune image sélectionnée.")
        }
        val pdfDoc = PlatformPdfDocument()
        try {
            val total = imageUris.size
            for ((idx, uri) in imageUris.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress(EditProgress(idx, total))

                val bitmap = decodeBoundedBitmap(uri, maxLongEdgePx = 2200)
                    ?: throw IOException("Impossible de décoder l’image ${idx + 1}.")
                try {
                    // Format A4 (595 x 842 pt) orienté selon l'image avec marges propres de 24 pt
                    val isImageLandscape = bitmap.width > bitmap.height
                    val pageW = if (isImageLandscape) 842 else 595
                    val pageH = if (isImageLandscape) 595 else 842
                    val margin = 24f

                    val pageInfo = PlatformPdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
                    val page = pdfDoc.startPage(pageInfo)
                    val canvas: Canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    val availW = pageW - 2f * margin
                    val availH = pageH - 2f * margin
                    val scale = min(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
                    val drawW = bitmap.width * scale
                    val drawH = bitmap.height * scale
                    val left = (pageW - drawW) / 2f
                    val top = (pageH - drawH) / 2f
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), paint)
                    pdfDoc.finishPage(page)
                } finally {
                    bitmap.recycle()
                }
            }

            currentCoroutineContext().ensureActive()
            AtomicFileWriter.writeAtomically(outputFile) { fos ->
                pdfDoc.writeTo(fos)
            }
            onProgress(EditProgress(total, total))
            PdfEditResult.Success(
                PdfEditOutput(
                    outputFile = outputFile,
                    pageCount = total,
                    sizeBytes = outputFile.length(),
                ),
            )
        } catch (_: CancellationException) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            PdfEditResult.Cancelled
        } catch (t: Throwable) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            PdfEditResult.Failure(t.message ?: "Impossible de créer le PDF depuis ces images.", t)
        } finally {
            runCatching { pdfDoc.close() }
        }
    }

    suspend fun exportPagesAsImages(
        sourceUri: Uri,
        pagesZeroBased: List<Int>,
        format: PageImageFormat,
        outputDir: File,
        baseName: String,
        dpi: Int = 180,
        password: String? = null,
        onProgress: (EditProgress) -> Unit = {},
    ): PdfEditResult<PageImagesExportOutput> = withContext(Dispatchers.IO) {
        if (pagesZeroBased.isEmpty()) {
            return@withContext PdfEditResult.Failure("Aucune page à exporter.")
        }
        val opened = openReadOnlyPfd(sourceUri)
            ?: return@withContext PdfEditResult.Failure("Fichier PDF source inaccessible.")
        val safeBase = sanitizeBaseName(baseName)
        val writtenFiles = ArrayList<File>(pagesZeroBased.size)
        var doc: PdfDocument? = null
        try {
            doc = pdfiumCore.newDocument(opened.pfd, password)
            val totalPages = doc.getPageCount()
            val validPages = pagesZeroBased.filter { it in 0 until totalPages }
            if (validPages.isEmpty()) {
                return@withContext PdfEditResult.Failure("Plage de pages hors limites.")
            }

            val compressFormat = when (format) {
                PageImageFormat.PNG -> Bitmap.CompressFormat.PNG
                PageImageFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
            val quality = if (format == PageImageFormat.PNG) 100 else 90

            for ((idx, pageIndex) in validPages.withIndex()) {
                currentCoroutineContext().ensureActive()
                onProgress(EditProgress(idx, validPages.size))

                val size = doc.getPageSize(pageIndex, dpi)
                val rawW = size.width.coerceAtLeast(64)
                val rawH = size.height.coerceAtLeast(64)
                val maxEdge = 2200
                val scale = min(1f, maxEdge.toFloat() / maxOf(rawW, rawH).toFloat())
                val outW = (rawW * scale).roundToInt().coerceAtLeast(64)
                val outH = (rawH * scale).roundToInt().coerceAtLeast(64)

                val bitmap = Bitmap.createBitmap(
                    outW,
                    outH,
                    Bitmap.Config.ARGB_8888,
                    true,
                    ColorSpace.get(ColorSpace.Named.SRGB),
                )
                bitmap.eraseColor(Color.WHITE)
                try {
                    val page = doc.openPage(pageIndex)
                        ?: throw IOException("Impossible d’ouvrir la page ${pageIndex + 1}.")
                    page.use { openedPage ->
                        openedPage.renderPageBitmap(
                            bitmap = bitmap,
                            startX = 0,
                            startY = 0,
                            drawSizeX = outW,
                            drawSizeY = outH,
                            renderAnnot = true,
                        )
                    }
                    currentCoroutineContext().ensureActive()
                    val fileName = "${safeBase}_p${pageIndex + 1}.${format.extension}"
                    val target = File(outputDir, fileName)
                    AtomicFileWriter.writeAtomically(target) { fos ->
                        if (!bitmap.compress(compressFormat, quality, fos)) {
                            throw IOException("Échec de l’encodage ${format.name} de la page ${pageIndex + 1}.")
                        }
                    }
                    writtenFiles += target
                } finally {
                    bitmap.recycle()
                }
            }
            onProgress(EditProgress(validPages.size, validPages.size))
            val totalBytes = writtenFiles.sumOf { it.length() }
            PdfEditResult.Success(
                PageImagesExportOutput(
                    outputDir = outputDir,
                    files = writtenFiles,
                    totalBytes = totalBytes,
                ),
            )
        } catch (_: CancellationException) {
            writtenFiles.forEach { it.delete() }
            AtomicFileWriter.cleanupTempFiles(outputDir)
            PdfEditResult.Cancelled
        } catch (t: Throwable) {
            writtenFiles.forEach { it.delete() }
            AtomicFileWriter.cleanupTempFiles(outputDir)
            PdfEditResult.Failure(t.message ?: "Échec de l’export en images.", t)
        } finally {
            runCatching { doc?.close() }
            opened.close()
        }
    }

    /** Nombre de pages (et contrôle du mot de passe) ; initialise aussi PDFium avant tout appel natif. */
    suspend fun pageCount(sourceUri: Uri, password: String? = null): PdfEditResult<Int> = withContext(Dispatchers.IO) {
        val opened = openReadOnlyPfd(sourceUri)
            ?: return@withContext PdfEditResult.Failure("Fichier PDF source inaccessible.")
        try {
            PdfEditResult.Success(pdfiumCore.newDocument(opened.pfd, password).use { it.getPageCount() })
        } catch (t: Throwable) {
            PdfEditResult.Failure(t.message ?: "PDF illisible.", t)
        } finally {
            opened.close()
        }
    }

    /**
     * Fusion et organisation : assemble un nouveau PDF à partir de pages de [sources], dans l'ordre de [plan]
     * (une page absente du plan est supprimée), avec rotation par page. Vecteurs, polices et liens conservés.
     */
    suspend fun compose(
        sources: List<PdfSource>,
        plan: List<PagePlanEntry>,
        outputFile: File,
    ): PdfEditResult<PdfEditOutput> = withContext(Dispatchers.IO) {
        if (sources.isEmpty() || plan.isEmpty()) {
            return@withContext PdfEditResult.Failure("Document résultant vide.")
        }
        val opened = ArrayList<ReadOnlyPfd>(sources.size)
        // Ouverts par le wrapper (mot de passe vérifié, PDFium initialisé) ; les fermer ferme aussi les fd,
        // donc ils restent ouverts jusqu'à la fin de l'appel natif.
        val docs = ArrayList<PdfDocument>(sources.size)
        try {
            for (source in sources) {
                opened += openReadOnlyPfd(source.uri)
                    ?: return@withContext PdfEditResult.Failure("Fichier PDF source inaccessible.")
                docs += pdfiumCore.newDocument(opened.last().pfd, source.password)
            }
            val flat = IntArray(plan.size * 3)
            plan.forEachIndexed { i, e ->
                flat[i * 3] = e.source
                flat[i * 3 + 1] = e.page
                flat[i * 3 + 2] = e.quarterTurns
            }
            writeNative(outputFile, plan.size) { fd ->
                PdfiumEditNative.composeLocked(
                    opened.map { it.pfd.fd }.toIntArray(),
                    sources.map { it.password }.toTypedArray(),
                    flat,
                    fd,
                )
            }
        } catch (_: CancellationException) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            PdfEditResult.Cancelled
        } catch (t: Throwable) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            PdfEditResult.Failure(t.message ?: "Échec de l’assemblage du PDF.", t)
        } finally {
            docs.forEach { runCatching { it.close() } }
            opened.forEach { it.close() }
        }
    }

    /** Appose une signature manuscrite (traits normalisés, voir [PdfiumEditNative.stampInkLocked]) dans le contenu de la page. */
    suspend fun stampSignature(
        source: PdfSource,
        pageIndex: Int,
        strokes: FloatArray,
        outputFile: File,
        argb: Int = 0xFF1A1A2E.toInt(),
        widthPt: Float = 1.6f,
    ): PdfEditResult<PdfEditOutput> = withContext(Dispatchers.IO) {
        val opened = openReadOnlyPfd(source.uri)
            ?: return@withContext PdfEditResult.Failure("Fichier PDF source inaccessible.")
        try {
            val srcFd = opened.pfd.fd
            pdfiumCore.newDocument(opened.pfd, source.password).use { doc ->
                writeNative(outputFile, doc.getPageCount()) { fd ->
                    PdfiumEditNative.stampInkLocked(srcFd, source.password, pageIndex, strokes, argb, widthPt, fd)
                }
            }
        } catch (_: CancellationException) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            PdfEditResult.Cancelled
        } catch (t: Throwable) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            PdfEditResult.Failure(t.message ?: "Échec de la signature.", t)
        } finally {
            opened.close()
        }
    }

    private suspend fun writeNative(outputFile: File, pageCount: Int, call: (fd: Int) -> Int): PdfEditResult<PdfEditOutput> {
        currentCoroutineContext().ensureActive()
        var code = 0
        AtomicFileWriter.writeAtomically(outputFile) { fos ->
            ParcelFileDescriptor.dup(fos.fd).use { code = call(it.fd) }
            if (code < 0) throw IOException(PdfiumEditNative.errorMessage(code))
        }
        return PdfEditResult.Success(
            PdfEditOutput(outputFile = outputFile, pageCount = if (code > 0) code else pageCount, sizeBytes = outputFile.length()),
        )
    }

    private suspend fun mutateByDeletingPages(
        sourceUri: Uri,
        outputFile: File,
        password: String?,
        computeDeletions: (pageCount: Int) -> List<Int>?,
        onProgress: (EditProgress) -> Unit,
    ): PdfEditResult<PdfEditOutput> {
        val opened = openReadOnlyPfd(sourceUri)
            ?: return PdfEditResult.Failure("Fichier PDF source inaccessible.")
        var doc: PdfDocument? = null
        try {
            currentCoroutineContext().ensureActive()
            doc = pdfiumCore.newDocument(opened.pfd, password)
            val originalCount = doc.getPageCount()
            val toDelete = computeDeletions(originalCount)
                ?: return PdfEditResult.Failure("Sélection de pages invalide ou document résultant vide.")

            val keptCount = originalCount - toDelete.size
            val totalSteps = (toDelete.size + 1).coerceAtLeast(1)
            for ((step, idx) in toDelete.withIndex()) {
                if (step % 8 == 0) {
                    currentCoroutineContext().ensureActive()
                    onProgress(EditProgress(step, totalSteps))
                }
                doc.deletePage(idx)
            }

            currentCoroutineContext().ensureActive()
            val ctx = currentCoroutineContext()
            var cancelledDuringSave = false
            AtomicFileWriter.writeAtomically(outputFile) { fos ->
                val ok = doc.saveAsCopy(
                    callback = object : PdfWriteCallback {
                        override fun WriteBlock(data: ByteArray?): Int {
                            if (!ctx.isActive) {
                                cancelledDuringSave = true
                                return 0
                            }
                            if (data == null || data.isEmpty()) return 1
                            return try {
                                fos.write(data)
                                1
                            } catch (_: IOException) {
                                0
                            }
                        }
                    },
                    flags = PdfDocument.FPDF_NO_INCREMENTAL,
                )
                if (cancelledDuringSave || !ctx.isActive) {
                    throw CancellationException("Écriture PDF annulée par l'utilisateur")
                }
                if (!ok) {
                    throw IOException("PDFium n'a pas pu enregistrer la copie modifiée.")
                }
            }
            onProgress(EditProgress(totalSteps, totalSteps))
            return PdfEditResult.Success(
                PdfEditOutput(
                    outputFile = outputFile,
                    pageCount = keptCount,
                    sizeBytes = outputFile.length(),
                ),
            )
        } catch (_: CancellationException) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            return PdfEditResult.Cancelled
        } catch (t: Throwable) {
            outputFile.parentFile?.let { AtomicFileWriter.cleanupTempFiles(it) }
            return PdfEditResult.Failure(t.message ?: "Échec de la modification du PDF.", t)
        } finally {
            runCatching { doc?.close() }
            opened.close()
        }
    }

    private fun decodeBoundedBitmap(uri: Uri, maxLongEdgePx: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri) ?: return null
        boundsStream.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        var longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > maxLongEdgePx) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return raw
        }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) {
            raw.recycle()
        }
        return rotated
    }

    private data class ReadOnlyPfd(
        val pfd: ParcelFileDescriptor,
        val tempCopy: File?,
    ) {
        fun close() {
            runCatching { pfd.close() }
            runCatching { tempCopy?.delete() }
        }
    }

    private fun openReadOnlyPfd(uri: Uri): ReadOnlyPfd? {
        val resolver = context.contentResolver
        val direct = runCatching { resolver.openFileDescriptor(uri, "r") }.getOrNull()
        if (direct != null && direct.statSize > 0L && isSeekable(direct)) {
            return ReadOnlyPfd(direct, null)
        }
        direct?.close()
        val cacheDir = File(context.cacheDir, "pdf_edit_src").apply { mkdirs() }
        val copy = File(cacheDir, "src_${System.nanoTime()}.pdf")
        return try {
            val input = resolver.openInputStream(uri) ?: return null
            input.use { src ->
                FileOutputStream(copy).use { dst ->
                    src.copyTo(dst, bufferSize = 64 * 1024)
                }
            }
            val pfd = ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY)
            ReadOnlyPfd(pfd, copy)
        } catch (_: Throwable) {
            copy.delete()
            null
        }
    }

    private fun isSeekable(pfd: ParcelFileDescriptor): Boolean = runCatching {
        FileInputStream(pfd.fileDescriptor).channel.use { ch ->
            val pos = ch.position()
            ch.position(0L)
            ch.position(pos)
            true
        }
    }.getOrDefault(false)

    companion object {
        fun sanitizeBaseName(raw: String): String {
            val stripped = raw.removeSuffix(".pdf").removeSuffix(".PDF")
            val cleaned = stripped.replace(Regex("[^a-zA-Z0-9._-]"), "_").trim('_')
            return cleaned.ifEmpty { "document" }.take(48)
        }
    }
}
