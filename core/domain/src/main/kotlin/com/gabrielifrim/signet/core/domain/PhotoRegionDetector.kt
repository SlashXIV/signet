package com.gabrielifrim.signet.core.domain

import kotlin.math.max
import kotlin.math.min

/**
 * Détection heuristique sans dépendance des régions photographiques / illustrées
 * sur un aperçu ARGB basse définition de la page (J3 — préservation sélective des
 * photos en mode Sombre malin / Noir OLED, `pdfiumandroid:2.0.3` n'exposant pas
 * `FPDFPage_GetObject`).
 *
 * Principe : découpe l'aperçu en grille de cellules, repère les cellules denses en
 * pixels colorés ou demi-teintes continus (absents du texte noir sur fond blanc),
 * puis fusionne les composantes connexes en rectangles normalisés [0..1].
 */
object PhotoRegionDetector {

    fun detect(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        gridCols: Int = 20,
        gridRows: Int = 28,
        minRegionAreaFraction: Float = 0.035f,
    ): List<NormalizedRect> {
        if (width < 40 || height < 40 || argbPixels.size < width * height) {
            return emptyList()
        }

        val cellActive = BooleanArray(gridCols * gridRows)
        for (gr in 0 until gridRows) {
            val y0 = gr * height / gridRows
            val y1 = ((gr + 1) * height / gridRows).coerceAtLeast(y0 + 1)
            for (gc in 0 until gridCols) {
                val x0 = gc * width / gridCols
                val x1 = ((gc + 1) * width / gridCols).coerceAtLeast(x0 + 1)
                var total = 0
                var colorful = 0
                var midtone = 0
                for (y in y0 until y1) {
                    val rowOff = y * width
                    for (x in x0 until x1) {
                        val px = argbPixels[rowOff + x]
                        val r = (px ushr 16) and 0xFF
                        val g = (px ushr 8) and 0xFF
                        val b = px and 0xFF
                        val maxC = max(r, max(g, b))
                        val minC = min(r, min(g, b))
                        val chroma = maxC - minC
                        val luma = (299 * r + 587 * g + 114 * b) / 1000
                        total++
                        if (chroma >= 26 && luma in 18..244) colorful++
                        if (luma in 35..220) midtone++
                    }
                }
                if (total > 0) {
                    val colorRatio = colorful.toFloat() / total
                    val midRatio = midtone.toFloat() / total
                    // Une photo/illustration remplit sa cellule de teintes ou de demi-teintes continues
                    // (à la différence d'un texte noir sur blanc ou d'un simple filet coloré)
                    if (colorRatio >= 0.45f || (midRatio >= 0.68f && colorRatio >= 0.12f)) {
                        cellActive[gr * gridCols + gc] = true
                    }
                }
            }
        }

        // Composantes connexes (4-voisins)
        val visited = BooleanArray(gridCols * gridRows)
        val queue = IntArray(gridCols * gridRows)
        val regions = ArrayList<NormalizedRect>()

        for (start in cellActive.indices) {
            if (!cellActive[start] || visited[start]) continue
            var qHead = 0
            var qTail = 0
            queue[qTail++] = start
            visited[start] = true

            var minC = gridCols
            var maxC = 0
            var minR = gridRows
            var maxR = 0
            var count = 0

            while (qHead < qTail) {
                val cur = queue[qHead++]
                val r = cur / gridCols
                val c = cur % gridCols
                count++
                if (c < minC) minC = c
                if (c > maxC) maxC = c
                if (r < minR) minR = r
                if (r > maxR) maxR = r

                val neighbors = intArrayOf(
                    if (c > 0) cur - 1 else -1,
                    if (c + 1 < gridCols) cur + 1 else -1,
                    if (r > 0) cur - gridCols else -1,
                    if (r + 1 < gridRows) cur + gridCols else -1,
                )
                for (nb in neighbors) {
                    if (nb >= 0 && cellActive[nb] && !visited[nb]) {
                        visited[nb] = true
                        queue[qTail++] = nb
                    }
                }
            }

            val rawLeft = (minC * width) / gridCols
            val rawRight = (((maxC + 1) * width) / gridCols).coerceAtMost(width)
            val rawTop = (minR * height) / gridRows
            val rawBottom = (((maxR + 1) * height) / gridRows).coerceAtMost(height)

            // Affine les bords au pixel exact pour éviter tout liseré blanc autour de la photo
            var tightLeft = rawRight
            var tightRight = rawLeft
            var tightTop = rawBottom
            var tightBottom = rawTop
            for (py in rawTop until rawBottom) {
                val rowOff = py * width
                for (px in rawLeft until rawRight) {
                    val argb = argbPixels[rowOff + px]
                    val r = (argb ushr 16) and 0xFF
                    val g = (argb ushr 8) and 0xFF
                    val b = argb and 0xFF
                    val maxCh = maxOf(r, g, b)
                    val minCh = minOf(r, g, b)
                    if (maxCh - minCh >= 22 || maxCh < 238) {
                        if (px < tightLeft) tightLeft = px
                        if (px > tightRight) tightRight = px
                        if (py < tightTop) tightTop = py
                        if (py > tightBottom) tightBottom = py
                    }
                }
            }
            if (tightRight <= tightLeft || tightBottom <= tightTop) continue

            val rect = NormalizedRect(
                left = tightLeft.toFloat() / width,
                top = tightTop.toFloat() / height,
                right = (tightRight + 1).toFloat() / width,
                bottom = (tightBottom + 1).toFloat() / height,
            )
            val area = rect.width * rect.height
            // Exclut les micro-taches isolées (< 3,5 % de la page) et une page entièrement teintée (> 88 %)
            if (count >= 4 && area >= minRegionAreaFraction && area <= 0.88f) {
                regions += rect
            }
        }
        return regions
    }
}
