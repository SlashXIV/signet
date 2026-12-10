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
    val lastOpenedEpochMs: Long,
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
