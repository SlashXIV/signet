package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ScanToneCurveTest {

    @Test
    fun defaultCurveIsExactIdentity() {
        val lut = ScanToneCurve.buildLut(ScanEnhancement.DEFAULT)
        for (i in 0..255) {
            assertThat(lut[i]).isEqualTo(i)
        }
        val matrix = ScanToneCurve.buildGpuColorMatrix(ScanEnhancement.DEFAULT)
        assertThat(matrix[0]).isEqualTo(1f)
        assertThat(matrix[4]).isEqualTo(0f)
    }

    @Test
    fun higherGammaDarkensPaleMidtonesAndHigherContrastExpandsRange() {
        val darker = ScanToneCurve.buildLut(ScanEnhancement(contrast = 1.0f, gamma = 1.8f))
        assertThat(darker[128]).isLessThan(128)
        assertThat(darker[0]).isEqualTo(0)
        assertThat(darker[255]).isEqualTo(255)

        val punchy = ScanToneCurve.buildLut(ScanEnhancement(contrast = 1.6f, gamma = 1.0f))
        assertThat(punchy[64]).isLessThan(64)
        assertThat(punchy[192]).isGreaterThan(192)
    }

    @Test
    fun gpuMatrixReflectsContrastSlopeAndGammaShift() {
        val m = ScanToneCurve.buildGpuColorMatrix(ScanEnhancement(contrast = 1.5f, gamma = 1.4f))
        assertThat(m[0]).isGreaterThan(1.0f)
        // Un ton moyen (128) doit ressortir plus sombre que 128 avec gamma = 1.4
        val mappedMid = m[0] * 128f + m[4]
        assertThat(mappedMid).isLessThan(128f)
    }
}
