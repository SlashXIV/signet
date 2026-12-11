package com.gabrielifrim.signet.core.domain

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * Quatre thèmes de rendu de la page PDF (planche J0 et audit 01 § 2.3).
 * [ORIGINAL] ne teinte jamais la page : le fond reste #FFFFFF pur.
 */
enum class PageTheme {
    ORIGINAL,
    PAPER,
    SMART_DARK,
    OLED_BLACK,
}

enum class ScrollMode {
    CONTINUOUS_VERTICAL,
    SINGLE_PAGE,
}

data class PageSizePx(
    val widthPx: Int,
    val heightPx: Int,
) {
    init {
        require(widthPx > 0 && heightPx > 0) {
            "Dimensions de page invalides : ${widthPx}x$heightPx"
        }
    }

    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.toFloat()
}

/** Rectangle normalisé [0..1] dans l'espace visuel d'une page (origine haut-gauche). */
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val isValid: Boolean get() = right > left && bottom > top

    fun contains(nx: Float, ny: Float, pad: Float = 0f): Boolean =
        nx >= (left - pad) && nx <= (right + pad) && ny >= (top - pad) && ny <= (bottom + pad)
}

/** Marges blanches détectées (fractions [0..0.4] rognées sur chaque bord de la page). */
data class CropMargins(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
) {
    val visibleWidthFraction: Float get() = (1f - left - right).coerceIn(0.2f, 1f)
    val visibleHeightFraction: Float get() = (1f - top - bottom).coerceIn(0.2f, 1f)
    val isActive: Boolean get() = left > 0.005f || top > 0.005f || right > 0.005f || bottom > 0.005f

    companion object {
        val NONE = CropMargins()
    }
}

data class ReadingPosition(
    val documentKey: String,
    val displayName: String,
    val uriString: String,
    val pageIndex: Int,
    val pageCount: Int,
    val zoomScale: Float,
    val normalizedOffsetX: Float,
    val normalizedOffsetY: Float,
    val pageTheme: PageTheme,
    val scrollMode: ScrollMode = ScrollMode.CONTINUOUS_VERTICAL,
    val autoCropEnabled: Boolean = false,
    val horizontalLockEnabled: Boolean = false,
    val isFavorite: Boolean = false,
    val lastOpenedEpochMs: Long,
)

data class BookmarkEntry(
    val id: Long = 0L,
    val documentKey: String,
    val pageIndex: Int,
    val label: String,
    val createdAtEpochMs: Long,
)

data class OutlineItem(
    val title: String,
    val pageIndex: Int,
    val children: List<OutlineItem> = emptyList(),
)

data class FlatOutlineRow(
    val id: Int,
    val title: String,
    val pageIndex: Int,
    val depth: Int,
    val hasChildren: Boolean,
    val isExpanded: Boolean,
)

data class PdfLinkInfo(
    val bounds: NormalizedRect,
    val destinationPageIndex: Int?,
    val externalUri: String?,
)

data class SearchMatch(
    val pageIndex: Int,
    val startCharIndex: Int,
    val length: Int,
    val snippet: String,
    val matchStartInSnippet: Int,
    val matchLengthInSnippet: Int,
    val rects: List<NormalizedRect> = emptyList(),
)

data class TextSelection(
    val pageIndex: Int,
    val text: String,
    val rects: List<NormalizedRect>,
)

data class TileCoord(
    val pageIndex: Int,
    val col: Int,
    val row: Int,
    val targetWidthPx: Int,
    val targetHeightPx: Int,
)

data class TileRect(
    val leftPx: Int,
    val topPx: Int,
    val widthPx: Int,
    val heightPx: Int,
) {
    val rightPx: Int get() = leftPx + widthPx
    val bottomPx: Int get() = topPx + heightPx
}

data class TileRequest(
    val coord: TileCoord,
    val rect: TileRect,
    val priorityDistanceSq: Float,
)
