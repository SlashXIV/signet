package com.gabrielifrim.signet.core.domain

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Courbe tonale contraste + gamma pour améliorer la lisibilité des PDF scannés
 * (encre pâle, fond grisâtre) sans altérer les documents natifs quand les
 * valeurs sont à 1,0 / 1,0.
 */
object ScanToneCurve {

    /** Table de correspondance exacte [0..255] -> [0..255] : y = clamp(((x/255)^gamma - 0.5)*contrast + 0.5). */
    fun buildLut(enhancement: ScanEnhancement): IntArray {
        val contrast = enhancement.contrast.coerceIn(ScanEnhancement.MIN_CONTRAST, ScanEnhancement.MAX_CONTRAST)
        val gamma = enhancement.gamma.coerceIn(ScanEnhancement.MIN_GAMMA, ScanEnhancement.MAX_GAMMA)
        return IntArray(256) { i ->
            val norm = i / 255.0
            val gammaApplied = norm.pow(gamma.toDouble())
            val contrasted = ((gammaApplied - 0.5) * contrast + 0.5).coerceIn(0.0, 1.0)
            (contrasted * 255.0).roundToInt().coerceIn(0, 255)
        }
    }

    /**
     * Approximation linéaire 4x5 (ColorMatrix Android/Compose, 20 floats) de la courbe
     * contraste + gamma pour le rendu GPU temps réel à 144 Hz (0 ms CPU).
     *
     * Calée par moindres carrés simplifiés sur la plage des tons moyens [0.2..0.8]
     * de [buildLut] afin que les glissières de réglage réagissent instantanément.
     */
    fun buildGpuColorMatrix(enhancement: ScanEnhancement): FloatArray {
        if (enhancement.isDefault) {
            return floatArrayOf(
                1f, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        }
        val lut = buildLut(enhancement)
        // Ajustement linéaire par moindres carrés sur l'ensemble de la LUT [0..255]
        var sumX = 0.0
        var sumY = 0.0
        var sumXX = 0.0
        var sumXY = 0.0
        val n = 256.0
        for (x in 0..255) {
            val y = lut[x].toDouble()
            sumX += x
            sumY += y
            sumXX += x * x
            sumXY += x * y
        }
        val denom = n * sumXX - sumX * sumX
        val slope = if (denom > 0.0) ((n * sumXY - sumX * sumY) / denom).toFloat() else 1f
        val intercept = ((sumY - slope * sumX) / n).toFloat()
        return floatArrayOf(
            slope, 0f, 0f, 0f, intercept,
            0f, slope, 0f, 0f, intercept,
            0f, 0f, slope, 0f, intercept,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /** Combine deux matrices 4x5 (B puis A : résultat = A * B) pour chaîner scan + thème de page. */
    fun multiply4x5(a: FloatArray, b: FloatArray): FloatArray {
        require(a.size == 20 && b.size == 20)
        val out = FloatArray(20)
        for (row in 0 until 4) {
            val r = row * 5
            for (col in 0 until 4) {
                out[r + col] =
                    a[r + 0] * b[0 + col] +
                    a[r + 1] * b[5 + col] +
                    a[r + 2] * b[10 + col] +
                    a[r + 3] * b[15 + col]
            }
            out[r + 4] =
                a[r + 0] * b[4] +
                a[r + 1] * b[9] +
                a[r + 2] * b[14] +
                a[r + 3] * b[19] +
                a[r + 4]
        }
        return out
    }
}
