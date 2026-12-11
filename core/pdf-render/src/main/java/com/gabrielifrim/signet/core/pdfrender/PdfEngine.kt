package com.gabrielifrim.signet.core.pdfrender

import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.gabrielifrim.signet.core.domain.CropMargins
import com.gabrielifrim.signet.core.domain.EvenOddCropState
import com.gabrielifrim.signet.core.domain.NormalizedRect
import com.gabrielifrim.signet.core.domain.OutlineItem
import com.gabrielifrim.signet.core.domain.PageSizePx
import com.gabrielifrim.signet.core.domain.PdfLinkInfo
import com.gabrielifrim.signet.core.domain.SearchMatch
import com.gabrielifrim.signet.core.domain.TextSelection
import com.gabrielifrim.signet.core.domain.TileCoord
import com.gabrielifrim.signet.core.domain.TileRect
import kotlinx.coroutines.flow.Flow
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

/** Lot incrémental d'occurrences émises par la recherche plein texte en flux (sans recopie O(N²)). */
data class SearchBatch(
    val scannedPages: Int,
    val totalPages: Int,
    val newMatches: List<SearchMatch>,
    val isComplete: Boolean,
)

interface PdfDocumentSession : Closeable {
    val pageCount: Int

    /** Taille d'une page en pixels à la densité réelle de l'écran [dpi]. */
    suspend fun getPageSizePx(pageIndex: Int, dpi: Int): PageSizePx

    /** Tailles de toutes les pages du document en une passe native. */
    suspend fun getAllPageSizesPx(dpi: Int): List<PageSizePx>

    /**
     * Rend une page entière (passe 1 rapide ou miniature) dans un bitmap [ARGB_8888]
     * sur fond blanc pur #FFFFFF, espace sRGB.
     */
    suspend fun renderFullPage(
        pageIndex: Int,
        targetWidthPx: Int,
        targetHeightPx: Int,
        renderAnnotations: Boolean = true,
    ): Bitmap?

    /** Rend une miniature sur le descripteur d'arrière-plan (sans bloquer le rendu 144 Hz). */
    suspend fun renderThumbnail(
        pageIndex: Int,
        targetWidthPx: Int,
        targetHeightPx: Int,
    ): Bitmap?

    /**
     * Rend une tuile [tileRect] et la range TOUJOURS dans [cache] si le rendu natif
     * arrive à terme, même en cas d'annulation de la coroutine appelante entre-temps.
     */
    suspend fun renderTileIntoCache(
        coord: TileCoord,
        tileRect: TileRect,
        cache: TileBitmapCache,
        renderAnnotations: Boolean = true,
    ): Boolean

    /** Sommaire hiérarchique embarqué dans le PDF. */
    suspend fun getOutline(): List<OutlineItem>

    /** Liens internes et externes présents sur [pageIndex] en coordonnées normalisées [0..1]. */
    suspend fun getPageLinks(pageIndex: Int): List<PdfLinkInfo>

    /** Rectangles de texte normalisés [0..1] (utilisés par le double-tap colonne). */
    suspend fun getPageTextRects(pageIndex: Int): List<NormalizedRect>

    /** Texte brut d'une page pour le mode Texte / Reflow (J3). */
    suspend fun getPagePlainText(pageIndex: Int): String

    /** Sélectionne le mot ou segment de ligne sous le point normalisé ([normX], [normY]). */
    suspend fun selectTextAt(pageIndex: Int, normX: Float, normY: Float): TextSelection?

    /** Rectangles normalisés [0..1] d'une plage de caractères (surlignage recherche). */
    suspend fun getTextRangeRects(pageIndex: Int, startCharIndex: Int, length: Int): List<NormalizedRect>

    /** Détecte les marges blanches d'une page pour l'auto-crop. */
    suspend fun detectCropMargins(pageIndex: Int): CropMargins

    /** Détecte les marges uniformes et pair/impair sur un échantillon autour de [referencePageIndex]. */
    suspend fun detectEvenOddCropMargins(referencePageIndex: Int): EvenOddCropState

    /**
     * Détecte sans dépendance les régions photographiques d'une page sur son aperçu
     * afin de les préserver en mode Sombre malin / Noir OLED (J3).
     */
    suspend fun detectPhotoRegions(pageIndex: Int): List<NormalizedRect>

    /**
     * Recherche plein texte en flux, insensible à la casse et aux accents français,
     * en balayant à partir de [startPageIndex] puis en bouclant sur le début du document.
     */
    fun searchStreaming(query: String, startPageIndex: Int = 0): Flow<SearchBatch>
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
