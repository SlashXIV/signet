package com.gabrielifrim.signet.core.pdfedit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument as PlatformPdfDocument
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gabrielifrim.signet.core.domain.AtomicFileWriter
import com.google.common.truth.Truth.assertThat
import io.legere.pdfiumandroid.PdfiumCore
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Tests instrumentés d'intégrité aller-retour du module `:core:pdf-edit` sur PDFium réel :
 * - extraction de pages -> réouverture PDFium (nombre de pages, texte d'une page témoin, source intacte) ;
 * - suppression de page -> réouverture PDFium (nombre de pages, source intacte) ;
 * - Images -> PDF (3 images) -> réouverture PDFium (3 pages) ;
 * - export de pages en WebP et PNG -> décodage valide, aucun `.tmp` résiduel.
 */
@RunWith(AndroidJUnit4::class)
class PdfToolboxIntegrityTest {

    private lateinit var context: Context
    private lateinit var engine: PdfToolboxEngine
    private lateinit var workDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        engine = PdfToolboxEngine(context)
        workDir = File(context.cacheDir, "pdf_toolbox_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        workDir.deleteRecursively()
    }

    @Test
    fun extractAndDeletePagesRoundTripPreserveSourceAndWitnessText() = runBlocking {
        val sourceFile = File(workDir, "source_20p.pdf")
        createTextPdf(sourceFile, pageCount = 20)
        val originalHash = sha256(sourceFile)
        val sourceUri = Uri.fromFile(sourceFile)

        // 1. Extraction des pages 10..15 (indices 0-based 9..14 => 6 pages)
        val extractedFile = File(workDir, "extrait_10_15.pdf")
        val extractRes = engine.extractPages(
            sourceUri = sourceUri,
            pagesToKeepZeroBased = (9..14).toSet(),
            outputFile = extractedFile,
        )
        assertThat(extractRes).isInstanceOf(PdfEditResult.Success::class.java)
        val extracted = (extractRes as PdfEditResult.Success).value
        assertThat(extracted.pageCount).isEqualTo(6)
        assertThat(extractedFile.exists()).isTrue()

        // Réouverture PDFium : 6 pages et page 5 de l'extrait = ancienne page 14 (« Page temoin 14 »)
        verifyWithPdfium(extractedFile) { doc ->
            assertThat(doc.getPageCount()).isEqualTo(6)
            val page = requireNotNull(doc.openPage(4))
            page.use { p ->
                p.openTextPage().use { tp ->
                    val text = tp.textPageGetText(0, tp.textPageCountChars()) ?: ""
                    assertThat(text).contains("Page temoin 14")
                }
            }
        }

        // 2. Suppression de la page 2 (index 1 => 19 pages restantes)
        val deletedFile = File(workDir, "sans_p2.pdf")
        val deleteRes = engine.deletePages(
            sourceUri = sourceUri,
            pagesToDeleteZeroBased = setOf(1),
            outputFile = deletedFile,
        )
        assertThat(deleteRes).isInstanceOf(PdfEditResult.Success::class.java)
        verifyWithPdfium(deletedFile) { doc ->
            assertThat(doc.getPageCount()).isEqualTo(19)
            val page = requireNotNull(doc.openPage(1))
            page.use { p ->
                p.openTextPage().use { tp ->
                    val text = tp.textPageGetText(0, tp.textPageCountChars()) ?: ""
                    // L'ancienne page 3 devient page 2
                    assertThat(text).contains("Page temoin 3")
                }
            }
        }

        // Le fichier source n'a jamais été modifié et aucun .tmp résiduel ne subsiste
        assertThat(sha256(sourceFile)).isEqualTo(originalHash)
        assertNoTempFiles(workDir)
    }

    @Test
    fun imagesToPdfAndExportPagesWebpPngProduceValidFiles() = runBlocking {
        // 3 images PNG couleur distinctes
        val imgFiles = listOf(Color.RED, Color.BLUE, Color.GREEN).mapIndexed { i, color ->
            File(workDir, "img_${i + 1}.png").also { f ->
                val bmp = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(color)
                FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
            }
        }
        val combinedPdf = File(workDir, "images_3p.pdf")
        val pdfRes = engine.imagesToPdf(
            imageUris = imgFiles.map { Uri.fromFile(it) },
            outputFile = combinedPdf,
        )
        assertThat(pdfRes).isInstanceOf(PdfEditResult.Success::class.java)
        verifyWithPdfium(combinedPdf) { doc ->
            assertThat(doc.getPageCount()).isEqualTo(3)
        }

        // Export des pages 1 et 2 en WebP et PNG
        val exportDir = File(workDir, "export_imgs").apply { mkdirs() }
        val webpRes = engine.exportPagesAsImages(
            sourceUri = Uri.fromFile(combinedPdf),
            pagesZeroBased = listOf(0, 1),
            format = PageImageFormat.WEBP,
            outputDir = exportDir,
            baseName = "images_3p",
            dpi = 120,
        )
        assertThat(webpRes).isInstanceOf(PdfEditResult.Success::class.java)
        val webpFiles = (webpRes as PdfEditResult.Success).value.files
        assertThat(webpFiles).hasSize(2)
        webpFiles.forEach { file ->
            assertThat(file.name).endsWith(".webp")
            val decoded = BitmapFactory.decodeFile(file.absolutePath)
            assertThat(decoded).isNotNull()
            assertThat(decoded!!.width).isGreaterThan(100)
            decoded.recycle()
        }

        val pngRes = engine.exportPagesAsImages(
            sourceUri = Uri.fromFile(combinedPdf),
            pagesZeroBased = listOf(2),
            format = PageImageFormat.PNG,
            outputDir = exportDir,
            baseName = "images_3p",
            dpi = 120,
        )
        assertThat(pngRes).isInstanceOf(PdfEditResult.Success::class.java)
        val pngFile = (pngRes as PdfEditResult.Success).value.files.single()
        assertThat(pngFile.name).endsWith(".png")
        val decodedPng = BitmapFactory.decodeFile(pngFile.absolutePath)
        assertThat(decodedPng).isNotNull()
        decodedPng!!.recycle()

        assertNoTempFiles(workDir)
        assertNoTempFiles(exportDir)
    }

    @Test
    fun cancelledExtractionLeavesNoCorruptFileOrTempFiles() = runBlocking {
        val sourceFile = File(workDir, "source_cancel.pdf")
        createTextPdf(sourceFile, pageCount = 40)
        val target = File(workDir, "cancelled.pdf")

        val job = launch {
            engine.extractPages(
                sourceUri = Uri.fromFile(sourceFile),
                pagesToKeepZeroBased = setOf(0, 1),
                outputFile = target,
                onProgress = { prog ->
                    if (prog.completedSteps >= 8) {
                        cancel("Annulation test")
                    }
                },
            )
        }
        job.join()

        assertThat(target.exists()).isFalse()
        assertNoTempFiles(workDir)
    }

    @Test
    fun composeMergesReordersRotatesAndKeepsSources() = runBlocking {
        val a = File(workDir, "a.pdf").also { createTextPdf(it, pageCount = 3) }
        val b = File(workDir, "b.pdf").also { createTextPdf(it, pageCount = 2) }
        val hashA = sha256(a)
        val out = File(workDir, "fusion.pdf")
        // b p.2, a p.1 tournée d'un quart, a p.3 ; a p.2 et b p.1 supprimées.
        val res = engine.compose(
            sources = listOf(PdfSource(Uri.fromFile(a)), PdfSource(Uri.fromFile(b))),
            plan = listOf(PagePlanEntry(1, 1), PagePlanEntry(0, 0, quarterTurns = 1), PagePlanEntry(0, 2)),
            outputFile = out,
        )
        assertThat(res).isInstanceOf(PdfEditResult.Success::class.java)
        assertThat((res as PdfEditResult.Success).value.pageCount).isEqualTo(3)
        verifyWithPdfium(out) { doc ->
            assertThat(doc.getPageCount()).isEqualTo(3)
            val expected = listOf("Page temoin 2", "Page temoin 1", "Page temoin 3")
            expected.forEachIndexed { i, witness ->
                requireNotNull(doc.openPage(i)).use { p ->
                    p.openTextPage().use { tp ->
                        assertThat(tp.textPageGetText(0, tp.textPageCountChars()) ?: "").contains(witness)
                    }
                    assertThat(p.getPageRotation()).isEqualTo(if (i == 1) 1 else 0)
                }
            }
        }
        assertThat(sha256(a)).isEqualTo(hashA)
        assertNoTempFiles(workDir)
    }

    @Test
    fun stampSignatureDrawsInkVisibleAfterReopening() = runBlocking {
        val src = File(workDir, "a_signer.pdf").also { createTextPdf(it, pageCount = 2) }
        val out = File(workDir, "signe.pdf")
        // Un trait horizontal épais dans le bas de la page, zone blanche à l'origine.
        val strokes = floatArrayOf(0.2f, 0.9f, 0.8f, 0.9f, Float.NaN, Float.NaN, 0.2f, 0.92f, 0.8f, 0.92f)
        val res = engine.stampSignature(PdfSource(Uri.fromFile(src)), pageIndex = 1, strokes = strokes, outputFile = out, widthPt = 6f)
        assertThat(res).isInstanceOf(PdfEditResult.Success::class.java)
        assertThat(darkPixelsInBottomBand(src, 1)).isEqualTo(0)
        assertThat(darkPixelsInBottomBand(out, 1)).isGreaterThan(100)
        assertThat(darkPixelsInBottomBand(out, 0)).isEqualTo(0)
    }

    private fun darkPixelsInBottomBand(file: File, pageIndex: Int): Int {
        var dark = 0
        verifyWithPdfium(file) { doc ->
            val bmp = Bitmap.createBitmap(298, 421, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
            requireNotNull(doc.openPage(pageIndex)).use { it.renderPageBitmap(bmp, 0, 0, 298, 421, false, false) }
            for (y in 360 until 400) for (x in 0 until 298) if (Color.red(bmp.getPixel(x, y)) < 128) dark++
            bmp.recycle()
        }
        return dark
    }

    private fun createTextPdf(dest: File, pageCount: Int) {
        val pdf = PlatformPdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 18f
        }
        for (i in 1..pageCount) {
            val pageInfo = PlatformPdfDocument.PageInfo.Builder(595, 842, i).create()
            val page = pdf.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            canvas.drawText("Page temoin $i — verification integrite Signet", 72f, 120f, paint)
            pdf.finishPage(page)
        }
        FileOutputStream(dest).use { pdf.writeTo(it) }
        pdf.close()
    }

    private fun verifyWithPdfium(file: File, block: (io.legere.pdfiumandroid.PdfDocument) -> Unit) {
        val core = PdfiumCore(context)
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            val doc = core.newDocument(pfd)
            try {
                block(doc)
            } finally {
                doc.close()
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun assertNoTempFiles(dir: File) {
        val tmps = dir.listFiles().orEmpty().filter { it.name.endsWith(AtomicFileWriter.TEMP_SUFFIX) }
        assertThat(tmps).isEmpty()
    }
}
