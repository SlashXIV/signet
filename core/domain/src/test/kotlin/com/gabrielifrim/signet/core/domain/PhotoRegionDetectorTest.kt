package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PhotoRegionDetectorTest {

    @Test
    fun detectsColorfulPhotoBlockAndIgnoresBlackOnWhiteTextPage() {
        val w = 200
        val h = 280
        val textOnly = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        // Quelques lignes noires (texte)
        for (row in listOf(30, 50, 70, 90)) {
            for (x in 20 until 180) {
                textOnly[row * w + x] = 0xFF19151E.toInt()
            }
        }
        assertThat(PhotoRegionDetector.detect(textOnly, w, h)).isEmpty()

        // Ajoute une photo couleur (ciel bleu + coucher de soleil orange) dans [30..170, 120..220]
        val withPhoto = textOnly.copyOf()
        for (y in 120 until 220) {
            for (x in 30 until 170) {
                val r = if (y < 170) 50 else 220
                val g = if (y < 170) 130 else 110
                val b = if (y < 170) 215 else 45
                withPhoto[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val regions = PhotoRegionDetector.detect(withPhoto, w, h)
        assertThat(regions).hasSize(1)
        val photo = regions.single()
        assertThat(photo.left).isWithin(0.08f).of(30f / w)
        assertThat(photo.right).isWithin(0.08f).of(170f / w)
        assertThat(photo.top).isWithin(0.08f).of(120f / h)
        assertThat(photo.bottom).isWithin(0.08f).of(220f / h)
    }
}
