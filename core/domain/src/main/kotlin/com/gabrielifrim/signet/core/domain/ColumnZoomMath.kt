package com.gabrielifrim.signet.core.domain

import kotlin.math.max
import kotlin.math.min

data class ColumnZoomTarget(
    val zoom: Float,
    val centerNormX: Float,
    val centerNormY: Float,
)

/**
 * Calcul du double-tap intelligent sur une colonne de texte (audit 01 § 3.1).
 * Regroupe les lignes de texte chevauchant horizontalement la ligne touchée afin
 * de zoomer exactement sur la largeur de la colonne (utile sur articles 2 colonnes).
 */
object ColumnZoomMath {
    const val MIN_COLUMN_ZOOM = 1.6f
    const val MAX_COLUMN_ZOOM = 4.5f

    fun computeColumnTarget(
        textRects: List<NormalizedRect>,
        tapNormX: Float,
        tapNormY: Float,
        columnPadding: Float = 0.04f,
    ): ColumnZoomTarget? {
        if (textRects.isEmpty()) return null

        val hit = textRects.firstOrNull { it.contains(tapNormX, tapNormY, pad = 0.025f) }
            ?: return null

        var colLeft = hit.left
        var colRight = hit.right
        // Regroupe les lignes appartenant à la même colonne verticale
        for (rect in textRects) {
            if (!rect.isValid) continue
            val overlap = min(rect.right, colRight) - max(rect.left, colLeft)
            val minW = min(rect.width, colRight - colLeft).coerceAtLeast(0.01f)
            val verticalNear = kotlin.math.abs(rect.top - hit.top) <= 0.35f
            if (verticalNear && overlap / minW >= 0.45f && rect.width <= 0.65f) {
                colLeft = min(colLeft, rect.left)
                colRight = max(colRight, rect.right)
            }
        }

        val colWidth = (colRight - colLeft).coerceIn(0.12f, 1f)
        // Si la ligne couvre déjà presque toute la largeur, on laisse le fallback 2,4x agir
        if (colWidth > 0.78f) return null

        val paddedWidth = (colWidth + columnPadding * 2f).coerceAtMost(1f)
        val targetZoom = (1f / paddedWidth).coerceIn(MIN_COLUMN_ZOOM, MAX_COLUMN_ZOOM)
        val centerX = ((colLeft + colRight) / 2f).coerceIn(0f, 1f)
        return ColumnZoomTarget(
            zoom = targetZoom,
            centerNormX = centerX,
            centerNormY = tapNormY.coerceIn(0f, 1f),
        )
    }
}
