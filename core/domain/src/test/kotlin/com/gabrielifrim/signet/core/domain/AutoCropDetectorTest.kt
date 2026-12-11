package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AutoCropDetectorTest {

    private fun whiteCanvas(w: Int, h: Int): IntArray = IntArray(w * h) { 0xFFFFFFFF.toInt() }

    @Test
    fun detectsWideWhiteMarginsWithSafetyPadding() {
        val w = 200
        val h = 300
        val pixels = whiteCanvas(w, h)
        // Bloc noir centré : x in [40..159] (20 % gauche/droite), y in [60..239] (20 % haut/bas)
        for (y in 60 until 240) {
            for (x in 40 until 160) {
                pixels[y * w + x] = 0xFF19151E.toInt()
            }
        }
        val margins = AutoCropDetector.detectMargins(pixels, w, h)
        assertThat(margins.isActive).isTrue()
        assertThat(margins.left).isWithin(0.01f).of(0.185f)
        assertThat(margins.right).isWithin(0.01f).of(0.185f)
        assertThat(margins.top).isWithin(0.01f).of(0.185f)
        assertThat(margins.bottom).isWithin(0.01f).of(0.185f)
    }

    @Test
    fun returnsNoneForBlankOrFullBleedPage() {
        val blank = whiteCanvas(100, 140)
        assertThat(AutoCropDetector.detectMargins(blank, 100, 140)).isEqualTo(CropMargins.NONE)

        val full = IntArray(100 * 140) { 0xFF202020.toInt() }
        assertThat(AutoCropDetector.detectMargins(full, 100, 140)).isEqualTo(CropMargins.NONE)
    }

    @Test
    fun capsExtremeCropOnSmallCenteredContent() {
        val w = 200
        val h = 200
        val pixels = whiteCanvas(w, h)
        for (y in 90 until 110) {
            for (x in 90 until 110) {
                pixels[y * w + x] = 0xFF000000.toInt()
            }
        }
        val margins = AutoCropDetector.detectMargins(pixels, w, h, maxCropPerSide = 0.35f)
        assertThat(margins.left).isAtMost(0.35f)
        assertThat(margins.right).isAtMost(0.35f)
        assertThat(margins.top).isAtMost(0.35f)
        assertThat(margins.bottom).isAtMost(0.35f)
    }
}
