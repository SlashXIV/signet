package com.gabrielifrim.signet.core.domain

import kotlin.math.min

data class PageSpread(
    val spreadIndex: Int,
    val leftPageIndex: Int?,
    val rightPageIndex: Int?,
) {
    val pages: List<Int>
        get() = listOfNotNull(leftPageIndex, rightPageIndex)

    val isSinglePage: Boolean
        get() = leftPageIndex == null || rightPageIndex == null
}

data class SpreadSlotRect(
    val pageIndex: Int,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
)

/**
 * Disposition pure du mode double page (paysage) avec option « Page de couverture seule ».
 */
object DoublePagePlanner {

    fun buildSpreads(pageCount: Int, coverPageAlone: Boolean): List<PageSpread> {
        if (pageCount <= 0) return emptyList()
        val spreads = ArrayList<PageSpread>((pageCount + 2) / 2)
        var cursor = 0
        var idx = 0

        if (coverPageAlone) {
            spreads += PageSpread(spreadIndex = idx++, leftPageIndex = 0, rightPageIndex = null)
            cursor = 1
        }
        while (cursor < pageCount) {
            val left = cursor
            val right = (cursor + 1).takeIf { it < pageCount }
            spreads += PageSpread(spreadIndex = idx++, leftPageIndex = left, rightPageIndex = right)
            cursor += 2
        }
        return spreads
    }

    fun spreadIndexForPage(spreads: List<PageSpread>, pageIndex: Int): Int {
        if (spreads.isEmpty()) return 0
        val found = spreads.indexOfFirst { it.leftPageIndex == pageIndex || it.rightPageIndex == pageIndex }
        return if (found >= 0) found else 0
    }

    /**
     * Calcule la géométrie exacte d'une planche (1 ou 2 pages côte à côte) centrée
     * dans le viewport à un facteur [zoom] et un décalage [offsetX]/[offsetY].
     */
    fun layoutSpread(
        spread: PageSpread,
        pageSizes: List<PageSizePx>,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        zoom: Float,
        offsetX: Float,
        offsetY: Float,
        gutterPx: Float = 8f,
    ): List<SpreadSlotRect> {
        if (viewportWidthPx <= 0f || viewportHeightPx <= 0f) return emptyList()
        val clampedZoom = zoom.coerceIn(ViewportMath.MIN_ZOOM, ViewportMath.MAX_ZOOM)

        val leftIdx = spread.leftPageIndex
        val rightIdx = spread.rightPageIndex
        if (leftIdx != null && rightIdx == null) {
            val s = pageSizes.getOrElse(leftIdx) { PageSizePx(1280, 1810) }
            val fit = ViewportMath.computeFitScale(
                s.widthPx.toFloat(),
                s.heightPx.toFloat(),
                viewportWidthPx,
                viewportHeightPx,
            )
            val w = s.widthPx * fit * clampedZoom
            val h = s.heightPx * fit * clampedZoom
            return listOf(
                SpreadSlotRect(
                    pageIndex = leftIdx,
                    leftPx = (viewportWidthPx - w) / 2f + offsetX,
                    topPx = (viewportHeightPx - h) / 2f + offsetY,
                    widthPx = w,
                    heightPx = h,
                ),
            )
        }
        if (leftIdx == null || rightIdx == null) return emptyList()

        val lSize = pageSizes.getOrElse(leftIdx) { PageSizePx(1280, 1810) }
        val rSize = pageSizes.getOrElse(rightIdx) { PageSizePx(1280, 1810) }

        // Aligne les deux pages sur une hauteur commune normalisée avant ajustement au viewport
        val refH = maxOf(lSize.heightPx, rSize.heightPx).toFloat()
        val lNormW = lSize.widthPx.toFloat() * (refH / lSize.heightPx.toFloat())
        val rNormW = rSize.widthPx.toFloat() * (refH / rSize.heightPx.toFloat())
        val combinedW = lNormW + rNormW
        val availW = (viewportWidthPx - gutterPx).coerceAtLeast(1f)
        val fit = min(availW / combinedW, viewportHeightPx / refH)

        val drawH = refH * fit * clampedZoom
        val drawLW = lNormW * fit * clampedZoom
        val drawRW = rNormW * fit * clampedZoom
        val drawGutter = gutterPx * clampedZoom
        val totalW = drawLW + drawGutter + drawRW

        val startX = (viewportWidthPx - totalW) / 2f + offsetX
        val topY = (viewportHeightPx - drawH) / 2f + offsetY

        return listOf(
            SpreadSlotRect(
                pageIndex = leftIdx,
                leftPx = startX,
                topPx = topY,
                widthPx = drawLW,
                heightPx = drawH,
            ),
            SpreadSlotRect(
                pageIndex = rightIdx,
                leftPx = startX + drawLW + drawGutter,
                topPx = topY,
                widthPx = drawRW,
                heightPx = drawH,
            ),
        )
    }

    fun spreadCombinedSize(
        spread: PageSpread,
        pageSizes: List<PageSizePx>,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        zoom: Float,
        gutterPx: Float = 8f,
    ): Pair<Float, Float> {
        val rects = layoutSpread(spread, pageSizes, viewportWidthPx, viewportHeightPx, zoom, 0f, 0f, gutterPx)
        if (rects.isEmpty()) return 0f to 0f
        val minX = rects.minOf { it.leftPx }
        val maxX = rects.maxOf { it.leftPx + it.widthPx }
        val minY = rects.minOf { it.topPx }
        val maxY = rects.maxOf { it.topPx + it.heightPx }
        return (maxX - minX) to (maxY - minY)
    }
}
