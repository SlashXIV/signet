package com.gabrielifrim.signet.core.domain

import kotlin.math.min

data class ViewportState(
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
)

/**
 * Calculs purs de cadrage, zoom centré sur le point focal, bornage du pan
 * et conversion en coordonnées normalisées pour la reprise exacte.
 */
object ViewportMath {
    const val MIN_ZOOM: Float = 0.5f
    const val MAX_ZOOM: Float = 12f
    const val DOUBLE_TAP_ZOOM: Float = 2.4f

    fun computeFitScale(
        pageWidth: Float,
        pageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Float {
        if (pageWidth <= 0f || pageHeight <= 0f || viewportWidth <= 0f || viewportHeight <= 0f) {
            return 1f
        }
        return min(viewportWidth / pageWidth, viewportHeight / pageHeight)
    }

    fun scaledPageSize(
        pageWidth: Float,
        pageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        zoom: Float,
    ): Pair<Float, Float> {
        val fit = computeFitScale(pageWidth, pageHeight, viewportWidth, viewportHeight)
        val clampedZoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        return (pageWidth * fit * clampedZoom) to (pageHeight * fit * clampedZoom)
    }

    fun clampOffsets(
        offsetX: Float,
        offsetY: Float,
        scaledPageWidth: Float,
        scaledPageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Pair<Float, Float> {
        val maxX = ((scaledPageWidth - viewportWidth) / 2f).coerceAtLeast(0f)
        val maxY = ((scaledPageHeight - viewportHeight) / 2f).coerceAtLeast(0f)
        val clampedX = if (maxX <= 0.5f) 0f else offsetX.coerceIn(-maxX, maxX)
        val clampedY = if (maxY <= 0.5f) 0f else offsetY.coerceIn(-maxY, maxY)
        return clampedX to clampedY
    }

    /**
     * Applique un geste combiné pan + pinch-to-zoom ancré sur [centroidX]/[centroidY]
     * (en pixels dans le repère de la vue, origine en haut à gauche).
     */
    fun applyTransform(
        current: ViewportState,
        zoomFactor: Float,
        panX: Float,
        panY: Float,
        centroidX: Float,
        centroidY: Float,
        pageWidth: Float,
        pageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ViewportState {
        val nextZoom = (current.zoom * zoomFactor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val effectiveFactor = if (current.zoom > 0f) nextZoom / current.zoom else 1f

        val focalFromCenterX = centroidX - viewportWidth / 2f
        val focalFromCenterY = centroidY - viewportHeight / 2f

        val rawX = (current.offsetX - focalFromCenterX) * effectiveFactor + focalFromCenterX + panX
        val rawY = (current.offsetY - focalFromCenterY) * effectiveFactor + focalFromCenterY + panY

        val (scaledW, scaledH) = scaledPageSize(
            pageWidth = pageWidth,
            pageHeight = pageHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            zoom = nextZoom,
        )
        val (clampedX, clampedY) = clampOffsets(
            offsetX = rawX,
            offsetY = rawY,
            scaledPageWidth = scaledW,
            scaledPageHeight = scaledH,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
        )
        return ViewportState(
            zoom = nextZoom,
            offsetX = clampedX,
            offsetY = clampedY,
        )
    }

    fun applyPan(
        current: ViewportState,
        deltaX: Float,
        deltaY: Float,
        pageWidth: Float,
        pageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ViewportState {
        val (scaledW, scaledH) = scaledPageSize(
            pageWidth = pageWidth,
            pageHeight = pageHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            zoom = current.zoom,
        )
        val (clampedX, clampedY) = clampOffsets(
            offsetX = current.offsetX + deltaX,
            offsetY = current.offsetY + deltaY,
            scaledPageWidth = scaledW,
            scaledPageHeight = scaledH,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
        )
        return current.copy(offsetX = clampedX, offsetY = clampedY)
    }

    /**
     * Bascule entre zoom ajusté (1x) et zoom confortable centré sur le point touché.
     */
    fun toggleDoubleTapZoom(
        current: ViewportState,
        tapX: Float,
        tapY: Float,
        pageWidth: Float,
        pageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ViewportState {
        return if (current.zoom > 1.15f) {
            ViewportState(zoom = 1f, offsetX = 0f, offsetY = 0f)
        } else {
            applyTransform(
                current = current,
                zoomFactor = DOUBLE_TAP_ZOOM / current.zoom.coerceAtLeast(MIN_ZOOM),
                panX = 0f,
                panY = 0f,
                centroidX = tapX,
                centroidY = tapY,
                pageWidth = pageWidth,
                pageHeight = pageHeight,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
            )
        }
    }

    fun toNormalizedOffsets(
        state: ViewportState,
        pageWidth: Float,
        pageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Pair<Float, Float> {
        val (scaledW, scaledH) = scaledPageSize(
            pageWidth = pageWidth,
            pageHeight = pageHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            zoom = state.zoom,
        )
        val maxX = ((scaledW - viewportWidth) / 2f).coerceAtLeast(0f)
        val maxY = ((scaledH - viewportHeight) / 2f).coerceAtLeast(0f)
        val normX = if (maxX > 0f) (state.offsetX / maxX).coerceIn(-1f, 1f) else 0f
        val normY = if (maxY > 0f) (state.offsetY / maxY).coerceIn(-1f, 1f) else 0f
        return normX to normY
    }

    fun fromNormalizedOffsets(
        zoom: Float,
        normalizedOffsetX: Float,
        normalizedOffsetY: Float,
        pageWidth: Float,
        pageHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ViewportState {
        val clampedZoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val (scaledW, scaledH) = scaledPageSize(
            pageWidth = pageWidth,
            pageHeight = pageHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            zoom = clampedZoom,
        )
        val maxX = ((scaledW - viewportWidth) / 2f).coerceAtLeast(0f)
        val maxY = ((scaledH - viewportHeight) / 2f).coerceAtLeast(0f)
        return ViewportState(
            zoom = clampedZoom,
            offsetX = (normalizedOffsetX.coerceIn(-1f, 1f) * maxX),
            offsetY = (normalizedOffsetY.coerceIn(-1f, 1f) * maxY),
        )
    }
}
