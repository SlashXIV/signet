package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SearchBatchAccumulatorTest {

    private fun dummyMatch(page: Int, idx: Int = 0) = SearchMatch(
        pageIndex = page,
        startCharIndex = idx,
        length = 4,
        snippet = "page $page",
        matchStartInSnippet = 0,
        matchLengthInSnippet = 4,
    )

    @Test
    fun pageScanOrderStartsAtCurrentPageAndWrapsCleanly() {
        val order = SearchBatchAccumulator.pageScanOrder(pageCount = 5, startPageIndex = 3)
        assertThat(order).containsExactly(3, 4, 0, 1, 2).inOrder()
    }

    @Test
    fun firstJumpTargetsFirstMatchFromCurrentPageNotPageZero() {
        val acc = SearchBatchAccumulator(startPageIndex = 141, maxDisplayed = 500)
        // Avec scan circulaire à partir de p. 141, les résultats de p. 142 arrivent en premier
        val u1 = acc.appendBatch(listOf(dummyMatch(142), dummyMatch(145)))
        assertThat(u1.firstJumpMatchIndex).isEqualTo(0)
        assertThat(u1.displayedMatches[0].pageIndex).isEqualTo(142)

        // Les lots suivants ne déclenchent plus de saut automatique
        val u2 = acc.appendBatch(listOf(dummyMatch(0), dummyMatch(5)))
        assertThat(u2.firstJumpMatchIndex).isNull()
        assertThat(u2.totalMatchCount).isEqualTo(4)
    }

    @Test
    fun capsDisplayedMatchesWhileKeepingExactTotalCountOn25000Hits() {
        val acc = SearchBatchAccumulator(startPageIndex = 0, maxDisplayed = 500)
        var lastUpdate: SearchBatchAccumulator.BatchUpdate? = null
        repeat(1_000) { page ->
            val batch = List(25) { i -> dummyMatch(page, i) }
            lastUpdate = acc.appendBatch(batch)
        }
        assertThat(lastUpdate!!.totalMatchCount).isEqualTo(25_000)
        assertThat(lastUpdate!!.displayedMatches).hasSize(500)
        assertThat(lastUpdate!!.isCapped).isTrue()
    }
}
