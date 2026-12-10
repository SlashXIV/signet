package com.gabrielifrim.signet.core.domain

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Découpe une page PDF en tuiles carrées de 512 px à la résolution réelle
 * de l'écran, en ne rendant que les tuiles visibles (+ marge de préchargement)
 * triées du centre de l'écran vers les bords.
 */
object TileGridPlanner {
    const val DEFAULT_TILE_SIZE_PX: Int = 512
    const val MAX_TARGET_SIDE_PX: Int = 16_384

    fun shouldUseTiles(
        targetWidthPx: Int,
        targetHeightPx: Int,
        tileSizePx: Int = DEFAULT_TILE_SIZE_PX,
    ): Boolean = targetWidthPx > tileSizePx || targetHeightPx > tileSizePx

    /**
     * Quantifie la taille cible du bitmap de page par pas de 64 px afin
     * d'éviter d'invalider tout le cache de tuiles lors d'un micro-zoom.
     */
    fun computeQuantizedTargetSize(
        scaledPageWidthPx: Float,
        scaledPageHeightPx: Float,
        stepPx: Int = 64,
    ): PageSizePx {
        val aspect = if (scaledPageHeightPx > 0f) scaledPageWidthPx / scaledPageHeightPx else 1f
        val maxRaw = maxOf(scaledPageWidthPx, scaledPageHeightPx)
        val clampedW: Int
        val clampedH: Int
        if (maxRaw >= MAX_TARGET_SIDE_PX) {
            if (scaledPageWidthPx >= scaledPageHeightPx) {
                clampedW = MAX_TARGET_SIDE_PX
                clampedH = (MAX_TARGET_SIDE_PX / aspect).roundToInt().coerceIn(64, MAX_TARGET_SIDE_PX)
            } else {
                clampedH = MAX_TARGET_SIDE_PX
                clampedW = (MAX_TARGET_SIDE_PX * aspect).roundToInt().coerceIn(64, MAX_TARGET_SIDE_PX)
            }
        } else {
            val rawW = scaledPageWidthPx.roundToInt().coerceIn(64, MAX_TARGET_SIDE_PX)
            val qW = (((rawW + stepPx / 2) / stepPx) * stepPx).coerceIn(64, MAX_TARGET_SIDE_PX)
            clampedW = qW
            clampedH = (qW / aspect).roundToInt().coerceIn(64, MAX_TARGET_SIDE_PX)
        }
        return PageSizePx(widthPx = clampedW, heightPx = clampedH)
    }

    fun planVisibleTiles(
        pageIndex: Int,
        targetSize: PageSizePx,
        scaledPageWidthPx: Float,
        scaledPageHeightPx: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        offsetX: Float,
        offsetY: Float,
        tileSizePx: Int = DEFAULT_TILE_SIZE_PX,
        prefetchRing: Int = 0,
    ): List<TileRequest> {
        if (scaledPageWidthPx <= 0f || scaledPageHeightPx <= 0f ||
            viewportWidthPx <= 0f || viewportHeightPx <= 0f
        ) {
            return emptyList()
        }

        // Coin supérieur gauche de la page dans le repère de la vue (px écran)
        val pageLeftScreen = (viewportWidthPx - scaledPageWidthPx) / 2f + offsetX
        val pageTopScreen = (viewportHeightPx - scaledPageHeightPx) / 2f + offsetY

        // Zone visible convertie dans le repère du bitmap cible [0..targetWidth, 0..targetHeight]
        val scaleX = targetSize.widthPx / scaledPageWidthPx
        val scaleY = targetSize.heightPx / scaledPageHeightPx

        val visLeft = ((0f - pageLeftScreen) * scaleX).coerceIn(0f, targetSize.widthPx.toFloat())
        val visTop = ((0f - pageTopScreen) * scaleY).coerceIn(0f, targetSize.heightPx.toFloat())
        val visRight = ((viewportWidthPx - pageLeftScreen) * scaleX).coerceIn(0f, targetSize.widthPx.toFloat())
        val visBottom = ((viewportHeightPx - pageTopScreen) * scaleY).coerceIn(0f, targetSize.heightPx.toFloat())

        if (visRight <= visLeft || visBottom <= visTop) {
            return emptyList()
        }

        val maxCol = ceil(targetSize.widthPx.toDouble() / tileSizePx).toInt() - 1
        val maxRow = ceil(targetSize.heightPx.toDouble() / tileSizePx).toInt() - 1

        val startCol = (floor(visLeft / tileSizePx).toInt() - prefetchRing).coerceIn(0, maxCol)
        val endCol = (ceil(visRight / tileSizePx).toInt() - 1 + prefetchRing).coerceIn(0, maxCol)
        val startRow = (floor(visTop / tileSizePx).toInt() - prefetchRing).coerceIn(0, maxRow)
        val endRow = (ceil(visBottom / tileSizePx).toInt() - 1 + prefetchRing).coerceIn(0, maxRow)

        val centerX = (visLeft + visRight) / 2f
        val centerY = (visTop + visBottom) / 2f

        val result = ArrayList<TileRequest>((endCol - startCol + 1) * (endRow - startRow + 1))
        for (row in startRow..endRow) {
            val top = row * tileSizePx
            val height = min(tileSizePx, targetSize.heightPx - top)
            for (col in startCol..endCol) {
                val left = col * tileSizePx
                val width = min(tileSizePx, targetSize.widthPx - left)
                val dx = (left + width / 2f) - centerX
                val dy = (top + height / 2f) - centerY
                result += TileRequest(
                    coord = TileCoord(
                        pageIndex = pageIndex,
                        col = col,
                        row = row,
                        targetWidthPx = targetSize.widthPx,
                        targetHeightPx = targetSize.heightPx,
                    ),
                    rect = TileRect(
                        leftPx = left,
                        topPx = top,
                        widthPx = width,
                        heightPx = height,
                    ),
                    priorityDistanceSq = dx * dx + dy * dy,
                )
            }
        }
        result.sortBy { it.priorityDistanceSq }
        return result
    }
}
