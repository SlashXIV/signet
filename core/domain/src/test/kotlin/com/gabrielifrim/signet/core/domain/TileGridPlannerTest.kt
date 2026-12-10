package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TileGridPlannerTest {

    @Test
    fun visibleTilesCoverViewportAndSortCenterFirst() {
        val target = PageSizePx(widthPx = 2560, heightPx = 3600)
        val tiles = TileGridPlanner.planVisibleTiles(
            pageIndex = 0,
            targetSize = target,
            scaledPageWidthPx = 2560f,
            scaledPageHeightPx = 3600f,
            viewportWidthPx = 1280f,
            viewportHeightPx = 2400f,
            offsetX = 0f,
            offsetY = 0f,
            tileSizePx = 512,
        )
        assertThat(tiles).isNotEmpty()
        assertThat(tiles.size).isLessThan(5 * 8) // ne rend pas les bords hors écran
        for (i in 1 until tiles.size) {
            assertThat(tiles[i].priorityDistanceSq).isAtLeast(tiles[i - 1].priorityDistanceSq)
        }
        tiles.forEach { req ->
            assertThat(req.rect.widthPx).isAtMost(512)
            assertThat(req.rect.heightPx).isAtMost(512)
            assertThat(req.rect.rightPx).isAtMost(target.widthPx)
            assertThat(req.rect.bottomPx).isAtMost(target.heightPx)
        }
    }

    @Test
    fun quantizedTargetRespectsMaxSideCap() {
        val capped = TileGridPlanner.computeQuantizedTargetSize(
            scaledPageWidthPx = 30_000f,
            scaledPageHeightPx = 42_000f,
        )
        assertThat(capped.heightPx).isAtMost(TileGridPlanner.MAX_TARGET_SIDE_PX)
        assertThat(capped.widthPx).isAtMost(TileGridPlanner.MAX_TARGET_SIDE_PX)
    }

    @Test
    fun fingerprintIsDeterministicAndSensitiveToContent() {
        val h1 = DocumentFingerprint.compute(1024L, byteArrayOf(1, 2, 3), byteArrayOf(4, 5, 6))
        val h2 = DocumentFingerprint.compute(1024L, byteArrayOf(1, 2, 3), byteArrayOf(4, 5, 6))
        val h3 = DocumentFingerprint.compute(1025L, byteArrayOf(1, 2, 3), byteArrayOf(4, 5, 6))
        assertThat(h1).isEqualTo(h2)
        assertThat(h1).hasLength(64)
        assertThat(h1).isNotEqualTo(h3)
    }
}
