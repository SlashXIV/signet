package com.gabrielifrim.signet.core.domain

import kotlin.math.max
import kotlin.math.min

/**
 * Détection heuristique sans dépendance des régions photographiques / illustrées
 * sur un aperçu ARGB basse définition de la page (J3 — préservation sélective des
 * photos en mode Sombre malin / Noir OLED, `pdfiumandroid:2.0.3` n'exposant pas
 * `FPDFPage_GetObject`).
 *
 * Principe :
 * 1. Découpe l'aperçu en grille 20 × 28 pour localiser les cœurs photographiques
 *    (composantes connexes denses en pixels colorés/demi-teintes).
 * 2. Rétrécit d'abord tout bord ne contenant pas de pixels photographiques (supprime
 *    marges blanches et légendes textuelles noires).
 * 3. Étend ensuite bord par bord jusqu'au vrai contour de la photographie (pour
 *    rattraper une bande de bord qui chevauchait une frontière de cellule), sans
 *    jamais absorber le texte voisin ni la page blanche.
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
                        if (chroma >= 24 && luma in 16..244) colorful++
                        if (luma in 35..220) midtone++
                    }
                }
                if (total > 0) {
                    val colorRatio = colorful.toFloat() / total
                    val midRatio = midtone.toFloat() / total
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

        val maxExpandX = (width / gridCols) + 4
        val maxExpandY = (height / gridRows) + 4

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

            if (count < 4) continue

            // Boîte initiale [left..right, top..bottom] en indices de pixels inclusifs
            var left = (minC * width) / gridCols
            var right = (((maxC + 1) * width) / gridCols - 1).coerceIn(left, width - 1)
            var top = (minR * height) / gridRows
            var bottom = (((maxR + 1) * height) / gridRows - 1).coerceIn(top, height - 1)

            // Phase 1 : rétrécit les marges blanches ou le texte noir éventuellement inclus
            while (top < bottom && rowPhotoRatio(argbPixels, width, top, left, right) < 0.25f) top++
            while (bottom > top && rowPhotoRatio(argbPixels, width, bottom, left, right) < 0.25f) bottom--
            while (left < right && colPhotoRatio(argbPixels, width, left, top, bottom) < 0.25f) left++
            while (right > left && colPhotoRatio(argbPixels, width, right, top, bottom) < 0.25f) right--

            if (right <= left || bottom <= top) continue

            // Phase 2 : étend chaque bord jusqu'à la vraie frontière de la photo (rattrape les cellules partielles)
            var expanded = 0
            while (left > 0 && expanded < maxExpandX &&
                colPhotoRatio(argbPixels, width, left - 1, top, bottom) >= 0.25f
            ) {
                left--
                expanded++
            }
            expanded = 0
            while (right < width - 1 && expanded < maxExpandX &&
                colPhotoRatio(argbPixels, width, right + 1, top, bottom) >= 0.25f
            ) {
                right++
                expanded++
            }
            expanded = 0
            while (top > 0 && expanded < maxExpandY &&
                rowPhotoRatio(argbPixels, width, top - 1, left, right) >= 0.25f
            ) {
                top--
                expanded++
            }
            expanded = 0
            while (bottom < height - 1 && expanded < maxExpandY &&
                rowPhotoRatio(argbPixels, width, bottom + 1, left, right) >= 0.25f
            ) {
                bottom++
                expanded++
            }

            // Bords arrondis vers l'intérieur : un pixel d'aperçu de bord mêle photo et papier blanc ;
            // l'inclure laisserait un liseré blanc non inversé à l'écran.
            val rect = NormalizedRect(
                left = (left + 1).toFloat() / width,
                top = (top + 1).toFloat() / height,
                right = right.toFloat() / width,
                bottom = bottom.toFloat() / height,
            )
            val area = rect.width * rect.height
            if (area >= minRegionAreaFraction && area <= 0.88f) {
                regions += rect
            }
        }
        return regions
    }

    /** Pixel coloré ou demi-teinte teintée : exclut le fond blanc pur et l'encre noire/grise du texte. */
    private fun isPhotoPixel(argb: Int): Boolean {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val chroma = maxC - minC
        val luma = (299 * r + 587 * g + 114 * b) / 1000
        return (chroma >= 20 && luma in 12..248) || (chroma >= 12 && luma in 35..220)
    }

    private fun rowPhotoRatio(pixels: IntArray, width: Int, y: Int, x0: Int, x1: Int): Float {
        val span = (x1 - x0 + 1).coerceAtLeast(1)
        val rowOff = y * width
        var hits = 0
        for (x in x0..x1) {
            if (isPhotoPixel(pixels[rowOff + x])) hits++
        }
        return hits.toFloat() / span
    }

    private fun colPhotoRatio(pixels: IntArray, width: Int, x: Int, y0: Int, y1: Int): Float {
        val span = (y1 - y0 + 1).coerceAtLeast(1)
        var hits = 0
        for (y in y0..y1) {
            if (isPhotoPixel(pixels[y * width + x])) hits++
        }
        return hits.toFloat() / span
    }
}
