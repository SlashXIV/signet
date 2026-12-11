package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class EvenOddCropTest {

    @Test
    fun selectsOddOrEvenMarginsByPageParity() {
        val odd = CropMargins(left = 0.16f, top = 0.08f, right = 0.06f, bottom = 0.08f)
        val even = CropMargins(left = 0.06f, top = 0.08f, right = 0.16f, bottom = 0.08f)
        val manual = CropMargins(left = 0.10f, top = 0.05f, right = 0.10f, bottom = 0.05f)
        val state = EvenOddCropState(oddMargins = odd, evenMargins = even, manualMargins = manual)

        // pageIndex 0 = page 1 (impaire), pageIndex 1 = page 2 (paire)
        assertThat(state.marginsForPage(0, CropMode.AUTO_EVEN_ODD)).isEqualTo(odd)
        assertThat(state.marginsForPage(1, CropMode.AUTO_EVEN_ODD)).isEqualTo(even)
        assertThat(state.marginsForPage(2, CropMode.AUTO_EVEN_ODD)).isEqualTo(odd)
        assertThat(state.marginsForPage(1, CropMode.MANUAL)).isEqualTo(manual)
        assertThat(state.marginsForPage(0, CropMode.NONE)).isEqualTo(CropMargins.NONE)
    }

    @Test
    fun conservativeMergeTakesSmallestMarginPerEdgeToNeverClipContent() {
        val merged = EvenOddCropState.mergeConservative(
            listOf(
                CropMargins(left = 0.18f, top = 0.10f, right = 0.12f, bottom = 0.09f),
                CropMargins(left = 0.11f, top = 0.14f, right = 0.07f, bottom = 0.12f),
                CropMargins.NONE, // ignoré (page vierge)
            ),
        )
        assertThat(merged).isEqualTo(CropMargins(left = 0.11f, top = 0.10f, right = 0.07f, bottom = 0.09f))
    }

    @Test
    fun samplePickerFindsOddAndEvenPagesAroundReference() {
        val (odd, even) = EvenOddCropState.pickSamplePages(pageCount = 100, referencePage = 10, maxSamplesPerParity = 3)
        assertThat(odd).hasSize(3)
        assertThat(even).hasSize(3)
        assertThat(odd.all { it % 2 == 0 }).isTrue()
        assertThat(even.all { it % 2 == 1 }).isTrue()
    }
}
