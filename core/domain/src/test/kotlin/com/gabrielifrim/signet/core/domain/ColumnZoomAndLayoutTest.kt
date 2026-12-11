package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ColumnZoomAndLayoutTest {

    @Test
    fun doubleTapOnTwoColumnArticleTargetsTappedColumn() {
        val rects = listOf(
            // Colonne gauche : x 0.06..0.46
            NormalizedRect(0.06f, 0.20f, 0.46f, 0.23f),
            NormalizedRect(0.06f, 0.24f, 0.45f, 0.27f),
            NormalizedRect(0.06f, 0.28f, 0.46f, 0.31f),
            // Colonne droite : x 0.54..0.94
            NormalizedRect(0.54f, 0.20f, 0.94f, 0.23f),
            NormalizedRect(0.54f, 0.24f, 0.93f, 0.27f),
        )
        val target = ColumnZoomMath.computeColumnTarget(rects, tapNormX = 0.70f, tapNormY = 0.22f)
        assertThat(target).isNotNull()
        assertThat(target!!.centerNormX).isWithin(0.02f).of(0.74f)
        assertThat(target.zoom).isWithin(0.15f).of(1f / (0.40f + 0.08f))
    }

    @Test
    fun smallPanWithinSameTileGridProducesIdenticalTileCoordSet() {
        // Test exigé pour la correction J2 : un petit déplacement dans la même cellule
        // de grille 512 px doit produire exactement le même ensemble de TileCoord.
        val target = PageSizePx(widthPx = 2560, heightPx = 3600)
        val tilesA = TileGridPlanner.planVisibleTiles(
            pageIndex = 0,
            targetSize = target,
            scaledPageWidthPx = 2560f,
            scaledPageHeightPx = 3600f,
            viewportWidthPx = 1280f,
            viewportHeightPx = 2400f,
            offsetX = 10f,
            offsetY = 10f,
            tileSizePx = 512,
            prefetchRing = 1,
        ).map { it.coord }.toSet()

        val tilesB = TileGridPlanner.planVisibleTiles(
            pageIndex = 0,
            targetSize = target,
            scaledPageWidthPx = 2560f,
            scaledPageHeightPx = 3600f,
            viewportWidthPx = 1280f,
            viewportHeightPx = 2400f,
            offsetX = 45f,
            offsetY = 38f,
            tileSizePx = 512,
            prefetchRing = 1,
        ).map { it.coord }.toSet()

        assertThat(tilesB).isEqualTo(tilesA)

        // Même propriété en défilement continu multi-pages
        val pages = List(1000) { PageSizePx(1280, 1810) }
        val layout = ContinuousLayoutPlanner.buildLayout(
            pageSizes = pages,
            viewportWidthPx = 1280f,
            zoom = 2.0f,
            pageGapPx = 24f,
        )
        val contA = ContinuousLayoutPlanner.planVisibleTiles(
            layout = layout,
            scrollY = 5_000f,
            offsetX = 20f,
            viewportWidthPx = 1280f,
            viewportHeightPx = 2500f,
        ).map { it.coord }.toSet()
        val contB = ContinuousLayoutPlanner.planVisibleTiles(
            layout = layout,
            scrollY = 5_060f,
            offsetX = 55f,
            viewportWidthPx = 1280f,
            viewportHeightPx = 2500f,
        ).map { it.coord }.toSet()

        assertThat(contB).isEqualTo(contA)
    }

    @Test
    fun continuousLayoutLocatesVisiblePagesAndClampsHorizontalLockOn1000Pages() {
        val pages = List(1000) { PageSizePx(1280, 1810) }
        val layout = ContinuousLayoutPlanner.buildLayout(
            pageSizes = pages,
            viewportWidthPx = 1280f,
            zoom = 1.5f,
            pageGapPx = 24f,
        )
        val y500 = ContinuousLayoutPlanner.scrollYForPage(layout, pageIndex = 500, viewportHeightPx = 2500f)
        val visible = ContinuousLayoutPlanner.visiblePages(layout, y500, viewportHeightPx = 2500f)
        assertThat(visible.map { it.pageIndex }).contains(500)
        assertThat(ContinuousLayoutPlanner.currentPageIndex(layout, y500, viewportHeightPx = 2500f))
            .isEqualTo(500)

        val lockedX = ContinuousLayoutPlanner.clampOffsetX(
            layout = layout,
            offsetX = 250f,
            viewportWidthPx = 1280f,
            horizontalLock = true,
        )
        assertThat(lockedX).isEqualTo(0f)
    }

    @Test
    fun outlineFlattenerFiltersAccentInsensitiveAndExpandsMatches() {
        val tree = listOf(
            OutlineItem(
                title = "I. Principes généraux",
                pageIndex = 0,
                children = listOf(
                    OutlineItem("1.1 Écran et netteté", pageIndex = 4),
                    OutlineItem("1.2 Cache mémoire", pageIndex = 8),
                ),
            ),
            OutlineItem(title = "II. Annexes", pageIndex = 20),
        )
        val collapsed = OutlineTreeFlattener.flatten(tree, expandedIds = emptySet(), query = "")
        assertThat(collapsed).hasSize(2)

        val filtered = OutlineTreeFlattener.flatten(tree, expandedIds = emptySet(), query = "nettete")
        assertThat(filtered.map { it.title }).containsExactly("I. Principes généraux", "1.1 Écran et netteté").inOrder()
    }
}
