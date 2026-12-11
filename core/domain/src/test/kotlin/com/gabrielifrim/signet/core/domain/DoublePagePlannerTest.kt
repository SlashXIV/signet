package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DoublePagePlannerTest {

    @Test
    fun coverPageAloneIsolatesFirstPageThenPairsRemainder() {
        val spreads = DoublePagePlanner.buildSpreads(pageCount = 5, coverPageAlone = true)
        assertThat(spreads.map { it.pages }).containsExactly(
            listOf(0),
            listOf(1, 2),
            listOf(3, 4),
        ).inOrder()
        assertThat(DoublePagePlanner.spreadIndexForPage(spreads, 0)).isEqualTo(0)
        assertThat(DoublePagePlanner.spreadIndexForPage(spreads, 2)).isEqualTo(1)
        assertThat(DoublePagePlanner.spreadIndexForPage(spreads, 4)).isEqualTo(2)
    }

    @Test
    fun withoutCoverPagePairsFromZero() {
        val spreads = DoublePagePlanner.buildSpreads(pageCount = 5, coverPageAlone = false)
        assertThat(spreads.map { it.pages }).containsExactly(
            listOf(0, 1),
            listOf(2, 3),
            listOf(4),
        ).inOrder()
    }

    @Test
    fun landscapeSpreadPlacesTwoPagesSideBySideInsideViewport() {
        val sizes = List(4) { PageSizePx(1000, 1400) }
        val spread = PageSpread(spreadIndex = 1, leftPageIndex = 1, rightPageIndex = 2)
        val rects = DoublePagePlanner.layoutSpread(
            spread = spread,
            pageSizes = sizes,
            viewportWidthPx = 2772f,
            viewportHeightPx = 1280f,
            zoom = 1f,
            offsetX = 0f,
            offsetY = 0f,
            gutterPx = 10f,
        )
        assertThat(rects).hasSize(2)
        assertThat(rects[0].leftPx + rects[0].widthPx).isLessThan(rects[1].leftPx)
        assertThat(rects[0].heightPx).isWithin(0.5f).of(rects[1].heightPx)
        assertThat(rects[1].leftPx + rects[1].widthPx).isAtMost(2772f + 1f)
    }
}
