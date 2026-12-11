package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PhotoRegionDetectorTest {

    @Test
    fun detectsColorfulPhotoBlockAndIgnoresBlackOnWhiteTextPage() {
        val w = 200
        val h = 280
        val textOnly = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        for (row in listOf(30, 50, 70, 90)) {
            for (x in 20 until 180) {
                textOnly[row * w + x] = 0xFF19151E.toInt()
            }
        }
        assertThat(PhotoRegionDetector.detect(textOnly, w, h)).isEmpty()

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
        assertThat(photo.left).isWithin(1f / w).of(30f / w)
        assertThat(photo.right).isWithin(1f / w).of(170f / w)
        assertThat(photo.top).isWithin(1f / h).of(120f / h)
        assertThat(photo.bottom).isWithin(1f / h).of(220f / h)
        // Jamais au-delà de la photo : sinon liseré blanc non inversé en Sombre malin.
        assertThat(photo.left * w).isAtLeast(30f)
        assertThat(photo.right * w).isAtMost(170f)
        assertThat(photo.top * h).isAtLeast(120f)
        assertThat(photo.bottom * h).isAtMost(220f)
    }

    @Test
    fun photoStraddlingCellBoundariesExpandsAndShrinksToExactPixelEdgesWithoutAbsorbingNeighborText() {
        val w = 200 // cellule = 10 px (20 colonnes)
        val h = 280 // cellule = 10 px (28 lignes)
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }

        // Photo à cheval sur les 4 frontières de cellules :
        // x in [37..163) -> 3 px dans la cellule [30..40) à gauche et 3 px dans [160..170) à droite (< 45 %)
        // y in [117..223) -> 3 px dans la cellule [110..120) en haut et 3 px dans [220..230) en bas (< 45 %)
        for (y in 117 until 223) {
            for (x in 37 until 163) {
                val r = if (y < 170) 40 else 190
                val g = if (y < 170) 140 else 100
                val b = if (y < 170) 225 else 55
                pixels[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        // Légende texte noire très proche (3 px au-dessus et 3 px en dessous) : ne doit pas être englobée
        for (y in listOf(113, 114, 226, 227)) {
            for (x in 35 until 165) {
                pixels[y * w + x] = 0xFF19151E.toInt()
            }
        }

        val regions = PhotoRegionDetector.detect(pixels, w, h)
        assertThat(regions).hasSize(1)
        val photo = regions.single()
        assertThat(photo.left * w).isWithin(1f).of(37f)
        assertThat(photo.right * w).isWithin(1f).of(163f)
        assertThat(photo.top * h).isWithin(1f).of(117f)
        assertThat(photo.bottom * h).isWithin(1f).of(223f)
    }
}
