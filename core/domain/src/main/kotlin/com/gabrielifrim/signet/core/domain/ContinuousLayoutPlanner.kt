package com.gabrielifrim.signet.core.domain

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

data class ContinuousPageSlot(
    val pageIndex: Int,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
) {
    val bottomPx: Float get() = topPx + heightPx
}

/**
 * Géométrie pure du défilement vertical continu multi-pages (1 000+ pages en O(log N))
 * et planification des tuiles 512 px stables lors d'un pan.
 */
object ContinuousLayoutPlanner {

    data class DocumentLayout(
        val slots: List<ContinuousPageSlot>,
        val totalHeightPx: Float,
        val maxPageWidthPx: Float,
    )

    fun buildLayout(
        pageSizes: List<PageSizePx>,
        viewportWidthPx: Float,
        zoom: Float,
        pageGapPx: Float,
        cropMargins: CropMargins = CropMargins.NONE,
        topPaddingPx: Float = 0f,
    ): DocumentLayout = buildLayoutWithPerPageCrop(
        pageSizes = pageSizes,
        viewportWidthPx = viewportWidthPx,
        zoom = zoom,
        pageGapPx = pageGapPx,
        cropForPage = { cropMargins },
        topPaddingPx = topPaddingPx,
    )

    fun buildLayoutWithPerPageCrop(
        pageSizes: List<PageSizePx>,
        viewportWidthPx: Float,
        zoom: Float,
        pageGapPx: Float,
        cropForPage: (Int) -> CropMargins,
        topPaddingPx: Float = 0f,
    ): DocumentLayout {
        if (pageSizes.isEmpty() || viewportWidthPx <= 0f) {
            return DocumentLayout(emptyList(), 0f, 0f)
        }
        val clampedZoom = zoom.coerceIn(ViewportMath.MIN_ZOOM, ViewportMath.MAX_ZOOM)
        val slots = ArrayList<ContinuousPageSlot>(pageSizes.size)
        var y = pageGapPx + topPaddingPx
        var maxW = 0f

        for (i in pageSizes.indices) {
            val size = pageSizes[i]
            val crop = cropForPage(i)
            val cropScaleX = 1f / crop.visibleWidthFraction
            // En défilement continu, zoom = 1x ajuste la largeur utile de la page à la largeur de l'écran.
            val fitWidthScale = viewportWidthPx / size.widthPx.toFloat()
            val drawW = size.widthPx * fitWidthScale * clampedZoom * cropScaleX
            val drawH = size.heightPx * fitWidthScale * clampedZoom * cropScaleX
            val visibleH = drawH * crop.visibleHeightFraction
            slots += ContinuousPageSlot(
                pageIndex = i,
                topPx = y,
                widthPx = drawW,
                heightPx = visibleH,
            )
            if (drawW > maxW) maxW = drawW
            y += visibleH + pageGapPx
        }
        return DocumentLayout(
            slots = slots,
            totalHeightPx = y,
            maxPageWidthPx = maxW,
        )
    }

    /** Recherche binaire O(log N) des pages qui intersectent [scrollY, scrollY + viewportHeightPx]. */
    fun visiblePages(
        layout: DocumentLayout,
        scrollY: Float,
        viewportHeightPx: Float,
        bufferPx: Float = 0f,
    ): List<ContinuousPageSlot> {
        val slots = layout.slots
        if (slots.isEmpty() || viewportHeightPx <= 0f) return emptyList()
        val minY = scrollY - bufferPx
        val maxY = scrollY + viewportHeightPx + bufferPx

        // Premier slot tel que bottomPx >= minY
        var lo = 0
        var hi = slots.size - 1
        var first = slots.size
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (slots[mid].bottomPx >= minY) {
                first = mid
                hi = mid - 1
            } else {
                lo = mid + 1
            }
        }
        if (first >= slots.size) return emptyList()

        val result = ArrayList<ContinuousPageSlot>(4)
        var idx = first
        while (idx < slots.size && slots[idx].topPx <= maxY) {
            result += slots[idx]
            idx++
        }
        return result
    }

    fun currentPageIndex(
        layout: DocumentLayout,
        scrollY: Float,
        viewportHeightPx: Float,
    ): Int {
        val slots = layout.slots
        if (slots.isEmpty()) return 0
        val centerY = scrollY + viewportHeightPx / 2f
        var lo = 0
        var hi = slots.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val s = slots[mid]
            when {
                centerY < s.topPx -> hi = mid - 1
                centerY > s.bottomPx -> lo = mid + 1
                else -> return s.pageIndex
            }
        }
        return lo.coerceIn(0, slots.size - 1)
    }

    fun clampScrollY(
        layout: DocumentLayout,
        scrollY: Float,
        viewportHeightPx: Float,
    ): Float {
        val maxScroll = (layout.totalHeightPx - viewportHeightPx).coerceAtLeast(0f)
        return if (maxScroll <= 0.5f) 0f else scrollY.coerceIn(0f, maxScroll)
    }

    fun clampOffsetX(
        layout: DocumentLayout,
        offsetX: Float,
        viewportWidthPx: Float,
        cropMargins: CropMargins = CropMargins.NONE,
        horizontalLock: Boolean = false,
    ): Float {
        if (horizontalLock) return 0f
        val effectiveW = layout.maxPageWidthPx * cropMargins.visibleWidthFraction
        val maxX = ((effectiveW - viewportWidthPx) / 2f).coerceAtLeast(0f)
        return if (maxX <= 0.5f) 0f else offsetX.coerceIn(-maxX, maxX)
    }

    fun scrollYForPage(
        layout: DocumentLayout,
        pageIndex: Int,
        viewportHeightPx: Float,
        topPaddingPx: Float = 0f,
    ): Float {
        val slot = layout.slots.getOrNull(pageIndex) ?: return 0f
        return clampScrollY(layout, slot.topPx - topPaddingPx, viewportHeightPx)
    }

    /**
     * Planifie les tuiles 512 px visibles sur toutes les pages à l'écran.
     * L'ensemble des coordonnées [TileCoord] retournées reste identique tant
     * que le pan reste dans la même cellule de grille (correction J2).
     */
    fun planVisibleTiles(
        layout: DocumentLayout,
        scrollY: Float,
        offsetX: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        cropMargins: CropMargins = CropMargins.NONE,
        tileSizePx: Int = TileGridPlanner.DEFAULT_TILE_SIZE_PX,
        prefetchRing: Int = 1,
        cropForPage: ((Int) -> CropMargins)? = null,
    ): List<TileRequest> {
        val visible = visiblePages(layout, scrollY, viewportHeightPx, bufferPx = 0f)
        if (visible.isEmpty()) return emptyList()

        val all = ArrayList<TileRequest>(visible.size * 6)
        val screenCenterX = viewportWidthPx / 2f
        val screenCenterY = viewportHeightPx / 2f

        for (slot in visible) {
            val crop = cropForPage?.invoke(slot.pageIndex) ?: cropMargins
            val fullPageW = slot.widthPx
            val fullPageH = slot.heightPx / crop.visibleHeightFraction
            val targetSize = TileGridPlanner.computeQuantizedTargetSize(fullPageW, fullPageH)

            // Position écran du coin haut-gauche de la page complète (hors rognage)
            val croppedW = fullPageW * crop.visibleWidthFraction
            val croppedLeftScreen = (viewportWidthPx - croppedW) / 2f + offsetX
            val fullPageLeftScreen = croppedLeftScreen - fullPageW * crop.left
            val fullPageTopScreen = (slot.topPx - scrollY) - fullPageH * crop.top

            val scaleX = targetSize.widthPx / fullPageW
            val scaleY = targetSize.heightPx / fullPageH

            val clipScreenLeft = maxOf(0f, croppedLeftScreen)
            val clipScreenRight = minOf(viewportWidthPx, croppedLeftScreen + croppedW)
            val clipScreenTop = maxOf(0f, slot.topPx - scrollY)
            val clipScreenBottom = minOf(viewportHeightPx, slot.bottomPx - scrollY)

            val visLeft = ((clipScreenLeft - fullPageLeftScreen) * scaleX).coerceIn(0f, targetSize.widthPx.toFloat())
            val visRight = ((clipScreenRight - fullPageLeftScreen) * scaleX).coerceIn(0f, targetSize.widthPx.toFloat())
            val visTop = ((clipScreenTop - fullPageTopScreen) * scaleY).coerceIn(0f, targetSize.heightPx.toFloat())
            val visBottom = ((clipScreenBottom - fullPageTopScreen) * scaleY).coerceIn(0f, targetSize.heightPx.toFloat())
            if (visRight <= visLeft || visBottom <= visTop) continue

            val maxCol = ceil(targetSize.widthPx.toDouble() / tileSizePx).toInt() - 1
            val maxRow = ceil(targetSize.heightPx.toDouble() / tileSizePx).toInt() - 1
            val startCol = (floor(visLeft / tileSizePx).toInt() - prefetchRing).coerceIn(0, maxCol)
            val endCol = (ceil(visRight / tileSizePx).toInt() - 1 + prefetchRing).coerceIn(0, maxCol)
            val startRow = (floor(visTop / tileSizePx).toInt() - prefetchRing).coerceIn(0, maxRow)
            val endRow = (ceil(visBottom / tileSizePx).toInt() - 1 + prefetchRing).coerceIn(0, maxRow)

            for (row in startRow..endRow) {
                val top = row * tileSizePx
                val height = min(tileSizePx, targetSize.heightPx - top)
                val tileCenterScreenY = fullPageTopScreen + (top + height / 2f) / scaleY
                for (col in startCol..endCol) {
                    val left = col * tileSizePx
                    val width = min(tileSizePx, targetSize.widthPx - left)
                    val tileCenterScreenX = fullPageLeftScreen + (left + width / 2f) / scaleX
                    val dx = tileCenterScreenX - screenCenterX
                    val dy = tileCenterScreenY - screenCenterY
                    all += TileRequest(
                        coord = TileCoord(
                            pageIndex = slot.pageIndex,
                            col = col,
                            row = row,
                            targetWidthPx = targetSize.widthPx,
                            targetHeightPx = targetSize.heightPx,
                        ),
                        rect = TileRect(leftPx = left, topPx = top, widthPx = width, heightPx = height),
                        priorityDistanceSq = dx * dx + dy * dy,
                    )
                }
            }
        }
        all.sortBy { it.priorityDistanceSq }
        return all
    }
}
