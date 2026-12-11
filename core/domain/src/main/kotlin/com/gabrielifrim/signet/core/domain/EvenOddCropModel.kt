package com.gabrielifrim.signet.core.domain

import kotlin.math.min

/**
 * Gestion du recadrage uniforme, pair/impair (recto/verso d'un livre scanné)
 * et manuel (J3).
 *
 * Convention livre : pageIndex 0 = page 1 (impaire / recto),
 * pageIndex 1 = page 2 (paire / verso).
 */
data class EvenOddCropState(
    val uniformMargins: CropMargins = CropMargins.NONE,
    val oddMargins: CropMargins = CropMargins.NONE,
    val evenMargins: CropMargins = CropMargins.NONE,
    val manualMargins: CropMargins = CropMargins.NONE,
) {
    fun marginsForPage(pageIndex: Int, mode: CropMode): CropMargins = when (mode) {
        CropMode.NONE -> CropMargins.NONE
        CropMode.AUTO_UNIFORM -> uniformMargins
        CropMode.AUTO_EVEN_ODD -> if (pageIndex % 2 == 0) oddMargins else evenMargins
        CropMode.MANUAL -> manualMargins
    }

    companion object {
        /**
         * Fusionne plusieurs échantillons de marges de manière conservatrice
         * (minimum par bord) afin de ne jamais rogner le texte d'une page plus large.
         */
        fun mergeConservative(samples: List<CropMargins>): CropMargins {
            val valid = samples.filter { it.isActive }
            if (valid.isEmpty()) return CropMargins.NONE
            var left = valid[0].left
            var top = valid[0].top
            var right = valid[0].right
            var bottom = valid[0].bottom
            for (i in 1 until valid.size) {
                left = min(left, valid[i].left)
                top = min(top, valid[i].top)
                right = min(right, valid[i].right)
                bottom = min(bottom, valid[i].bottom)
            }
            val merged = CropMargins(left = left, top = top, right = right, bottom = bottom)
            return if (merged.isActive) merged else CropMargins.NONE
        }

        /** Sélectionne jusqu'à [maxSamplesPerParity] pages impaires et paires autour de [referencePage]. */
        fun pickSamplePages(
            pageCount: Int,
            referencePage: Int,
            maxSamplesPerParity: Int = 3,
        ): Pair<List<Int>, List<Int>> {
            if (pageCount <= 0) return emptyList<Int>() to emptyList()
            val ref = referencePage.coerceIn(0, pageCount - 1)
            val odd = ArrayList<Int>(maxSamplesPerParity)
            val even = ArrayList<Int>(maxSamplesPerParity)
            // Parcourt en étoile autour de la page courante (d'abord localement puis vers la suite)
            val candidates = ArrayList<Int>(min(pageCount, 24))
            candidates += ref
            var delta = 1
            while (candidates.size < min(pageCount, 24) && (ref + delta < pageCount || ref - delta >= 0)) {
                if (ref + delta < pageCount) candidates += (ref + delta)
                if (ref - delta >= 0) candidates += (ref - delta)
                delta++
            }
            for (idx in candidates) {
                if (idx % 2 == 0) {
                    if (odd.size < maxSamplesPerParity) odd += idx
                } else {
                    if (even.size < maxSamplesPerParity) even += idx
                }
                if (odd.size >= maxSamplesPerParity && even.size >= maxSamplesPerParity) break
            }
            return odd to even
        }
    }
}
