package com.gabrielifrim.signet.core.domain

/**
 * Accumulateur incrémental des résultats de recherche plein texte (correction J2).
 *
 * - Évite toute recopie O(N²) de la liste complète sur les requêtes très fréquentes
 *   (ex. 25 000 occurrences sur 1 000 pages) en plafonnant la liste affichée à [maxDisplayed].
 * - Conserve le compteur exact [totalMatchCount] pour le bandeau de synthèse.
 * - Garantit que le premier saut cible toujours la première occurrence à partir de
 *   [startPageIndex] (puis boucle au début du document s'il n'y en a aucune après).
 */
class SearchBatchAccumulator(
    val startPageIndex: Int,
    val maxDisplayed: Int = DEFAULT_MAX_DISPLAYED,
) {
    private val displayed = ArrayList<SearchMatch>(minOf(maxDisplayed, 128))
    private var totalCount: Int = 0
    private var hasAutoJumped: Boolean = false

    val totalMatchCount: Int get() = totalCount
    val isCapped: Boolean get() = totalCount > displayed.size

    data class BatchUpdate(
        val displayedMatches: List<SearchMatch>,
        val totalMatchCount: Int,
        val isCapped: Boolean,
        val firstJumpMatchIndex: Int?,
    )

    /**
     * Intègre un lot incrémental d'occurrences (issues d'une ou plusieurs pages).
     * Retourne une snapshot prête pour l'état UI ainsi que l'indice de premier saut
     * dès la première occurrence trouvée.
     */
    fun appendBatch(newMatches: List<SearchMatch>): BatchUpdate {
        if (newMatches.isEmpty()) {
            return BatchUpdate(
                displayedMatches = displayed.toList(),
                totalMatchCount = totalCount,
                isCapped = isCapped,
                firstJumpMatchIndex = null,
            )
        }

        totalCount += newMatches.size
        val remainingSlots = (maxDisplayed - displayed.size).coerceAtLeast(0)
        if (remainingSlots > 0) {
            if (newMatches.size <= remainingSlots) {
                displayed.addAll(newMatches)
            } else {
                displayed.addAll(newMatches.subList(0, remainingSlots))
            }
        }

        val jumpIndex = if (!hasAutoJumped && displayed.isNotEmpty()) {
            hasAutoJumped = true
            firstIndexFromPage(displayed, startPageIndex)
        } else {
            null
        }

        return BatchUpdate(
            displayedMatches = displayed.toList(),
            totalMatchCount = totalCount,
            isCapped = isCapped,
            firstJumpMatchIndex = jumpIndex,
        )
    }

    companion object {
        const val DEFAULT_MAX_DISPLAYED = 500

        /**
         * Ordre circulaire des pages à scanner : de [startPageIndex] à [pageCount - 1],
         * puis de 0 à [startPageIndex - 1]. Ainsi la première occurrence trouvée est
         * naturellement la plus proche à partir de la page lue.
         */
        fun pageScanOrder(pageCount: Int, startPageIndex: Int): List<Int> {
            if (pageCount <= 0) return emptyList()
            val start = startPageIndex.coerceIn(0, pageCount - 1)
            val order = ArrayList<Int>(pageCount)
            for (p in start until pageCount) order += p
            for (p in 0 until start) order += p
            return order
        }

        fun firstIndexFromPage(matches: List<SearchMatch>, currentPageIndex: Int): Int {
            if (matches.isEmpty()) return 0
            val idx = matches.indexOfFirst { it.pageIndex >= currentPageIndex }
            return if (idx >= 0) idx else 0
        }
    }
}
