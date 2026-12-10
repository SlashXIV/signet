package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ViewportMathTest {

    @Test
    fun fitScaleFitsPortraitPageInPortraitViewport() {
        val fit = ViewportMath.computeFitScale(
            pageWidth = 600f,
            pageHeight = 850f,
            viewportWidth = 1280f,
            viewportHeight = 2500f,
        )
        assertThat(fit).isWithin(0.001f).of(1280f / 600f)
    }

    @Test
    fun offsetsStayZeroWhenPageSmallerThanViewport() {
        val next = ViewportMath.applyPan(
            current = ViewportState(zoom = 1f, offsetX = 0f, offsetY = 0f),
            deltaX = 300f,
            deltaY = -400f,
            pageWidth = 600f,
            pageHeight = 850f,
            viewportWidth = 1280f,
            viewportHeight = 2500f,
        )
        assertThat(next.offsetX).isEqualTo(0f)
        assertThat(next.offsetY).isEqualTo(0f)
    }

    @Test
    fun pinchZoomClampsToMaxAndPreservesBounds() {
        val zoomed = ViewportMath.applyTransform(
            current = ViewportState(zoom = 1f, offsetX = 0f, offsetY = 0f),
            zoomFactor = 20f,
            panX = 10_000f,
            panY = -10_000f,
            centroidX = 640f,
            centroidY = 1250f,
            pageWidth = 600f,
            pageHeight = 850f,
            viewportWidth = 1280f,
            viewportHeight = 2500f,
        )
        assertThat(zoomed.zoom).isEqualTo(ViewportMath.MAX_ZOOM)
        val (scaledW, scaledH) = ViewportMath.scaledPageSize(600f, 850f, 1280f, 2500f, zoomed.zoom)
        assertThat(zoomed.offsetX).isWithin(0.01f).of((scaledW - 1280f) / 2f)
        assertThat(zoomed.offsetY).isWithin(0.01f).of(-(scaledH - 2500f) / 2f)
    }

    @Test
    fun normalizedOffsetsRoundTripExactPosition() {
        val state = ViewportMath.applyTransform(
            current = ViewportState(zoom = 1f),
            zoomFactor = 3.2f,
            panX = -180f,
            panY = 240f,
            centroidX = 400f,
            centroidY = 900f,
            pageWidth = 600f,
            pageHeight = 850f,
            viewportWidth = 1280f,
            viewportHeight = 2500f,
        )
        val (nx, ny) = ViewportMath.toNormalizedOffsets(state, 600f, 850f, 1280f, 2500f)
        val restored = ViewportMath.fromNormalizedOffsets(
            zoom = state.zoom,
            normalizedOffsetX = nx,
            normalizedOffsetY = ny,
            pageWidth = 600f,
            pageHeight = 850f,
            viewportWidth = 1280f,
            viewportHeight = 2500f,
        )
        assertThat(restored.zoom).isWithin(0.001f).of(state.zoom)
        assertThat(restored.offsetX).isWithin(0.5f).of(state.offsetX)
        assertThat(restored.offsetY).isWithin(0.5f).of(state.offsetY)
    }

    @Test
    fun doubleTapTogglesBetweenZoomedAndFit() {
        val zoomed = ViewportMath.toggleDoubleTapZoom(
            current = ViewportState(zoom = 1f),
            tapX = 320f,
            tapY = 600f,
            pageWidth = 600f,
            pageHeight = 850f,
            viewportWidth = 1280f,
            viewportHeight = 2500f,
        )
        assertThat(zoomed.zoom).isWithin(0.01f).of(ViewportMath.DOUBLE_TAP_ZOOM)

        val reset = ViewportMath.toggleDoubleTapZoom(
            current = zoomed,
            tapX = 320f,
            tapY = 600f,
            pageWidth = 600f,
            pageHeight = 850f,
            viewportWidth = 1280f,
            viewportHeight = 2500f,
        )
        assertThat(reset).isEqualTo(ViewportState(zoom = 1f, offsetX = 0f, offsetY = 0f))
    }
}
