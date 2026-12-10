package com.gabrielifrim.signet.core.pdfrender

import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.TileRect
import java.io.Closeable

/**
 * Abstraction interne du moteur PDF (audit 01 § 1.2).
 * Tout appel natif passe par cette interface afin de pouvoir basculer
 * sur un fork local ou un pont JNI maison sans toucher au reste de l'app.
 */
interface PdfEngine {
    suspend fun open(
        pfd: ParcelFileDescriptor,
        password: String? = null,
    ): PdfOpenResult
}

sealed interface PdfOpenResult {
    data class Success(val document: PdfDocumentSession) : PdfOpenResult
    data object PasswordRequired : PdfOpenResult
    data class Error(val message: String, val cause: Throwable? = null) : PdfOpenResult
}

interface PdfDocumentSession : Closeable {
    val pageCount: Int

    /** Taille d'une page en pixels à la densité réelle de l'écran [dpi]. */
    suspend fun getPageSizePx(pageIndex: Int, dpi: Int): PageSizePx

    /**
     * Rend une page entière (passe 1 rapide) dans un bitmap [ARGB_8888]
     * sur fond blanc pur #FFFFFF, espace sRGB.
     */
    suspend fun renderFullPage(
        pageIndex: Int,
        targetWidthPx: Int,
        targetHeightPx: Int,
        renderAnnotations: Boolean = true,
    ): Bitmap?

    /**
     * Rend une tuile [tileRect] (ex. 512 x 512 px) d'une page rasterisée
     * à la taille cible [fullPageWidthPx] x [fullPageHeightPx].
     */
    suspend fun renderTile(
        pageIndex: Int,
        fullPageWidthPx: Int,
        fullPageHeightPx: Int,
        tileRect: TileRect,
        renderAnnotations: Boolean = true,
    ): Bitmap?
}

data class OpenedPdfSource(
    val pfd: ParcelFileDescriptor,
    val documentKey: String,
    val displayName: String,
    val uriString: String,
    val isPersistableUri: Boolean,
    val tempFilePath: String? = null,
) : Closeable {
    override fun close() {
        runCatching { pfd.close() }
    }

    companion object {
        fun safeDisplayName(uri: Uri, queriedName: String?): String {
            if (!queriedName.isNullOrBlank()) return queriedName
            val last = uri.lastPathSegment?.substringAfterLast('/')
            return if (!last.isNullOrBlank()) last else "document.pdf"
        }
    }
}
