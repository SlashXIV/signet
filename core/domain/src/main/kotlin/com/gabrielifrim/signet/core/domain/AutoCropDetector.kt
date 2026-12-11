package com.gabrielifrim.signet.core.domain

/**
 * Détection pure des marges blanches (auto-crop) sur un aperçu ARGB basse définition.
 * Ajoute une marge de respiration de sécurité et borne le rognage maximal afin
 * de ne jamais écraser une page peu remplie ou vierge.
 */
object AutoCropDetector {

    fun detectMargins(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        lumaThreshold: Int = 242,
        safetyPaddingFraction: Float = 0.015f,
        maxCropPerSide: Float = 0.35f,
    ): CropMargins {
        if (width < 16 || height < 16 || argbPixels.size < width * height) {
            return CropMargins.NONE
        }

        // Un bord est considéré « contenu » si au moins 2 pixels (ou 0,4 %) dépassent le seuil
        val minRowHits = (width * 0.004f).toInt().coerceAtLeast(2)
        val minColHits = (height * 0.004f).toInt().coerceAtLeast(2)

        var top = -1
        for (y in 0 until height) {
            var hits = 0
            val rowOff = y * width
            for (x in 0 until width) {
                if (isContentPixel(argbPixels[rowOff + x], lumaThreshold)) {
                    hits++
                    if (hits >= minRowHits) {
                        top = y
                        break
                    }
                }
            }
            if (top >= 0) break
        }
        if (top < 0) return CropMargins.NONE // page vierge

        var bottom = height - 1
        for (y in height - 1 downTo top) {
            var hits = 0
            val rowOff = y * width
            for (x in 0 until width) {
                if (isContentPixel(argbPixels[rowOff + x], lumaThreshold)) {
                    hits++
                    if (hits >= minRowHits) {
                        bottom = y
                        break
                    }
                }
            }
            if (hits >= minRowHits) break
        }

        var left = 0
        for (x in 0 until width) {
            var hits = 0
            for (y in top..bottom) {
                if (isContentPixel(argbPixels[y * width + x], lumaThreshold)) {
                    hits++
                    if (hits >= minColHits) {
                        left = x
                        break
                    }
                }
            }
            if (hits >= minColHits) break
        }

        var right = width - 1
        for (x in width - 1 downTo left) {
            var hits = 0
            for (y in top..bottom) {
                if (isContentPixel(argbPixels[y * width + x], lumaThreshold)) {
                    hits++
                    if (hits >= minColHits) {
                        right = x
                        break
                    }
                }
            }
            if (hits >= minColHits) break
        }

        if (right <= left || bottom <= top) return CropMargins.NONE

        val rawLeft = (left.toFloat() / width - safetyPaddingFraction).coerceIn(0f, maxCropPerSide)
        val rawRight = ((width - 1 - right).toFloat() / width - safetyPaddingFraction).coerceIn(0f, maxCropPerSide)
        val rawTop = (top.toFloat() / height - safetyPaddingFraction).coerceIn(0f, maxCropPerSide)
        val rawBottom = ((height - 1 - bottom).toFloat() / height - safetyPaddingFraction).coerceIn(0f, maxCropPerSide)

        val candidate = CropMargins(
            left = if (rawLeft < 0.015f) 0f else rawLeft,
            top = if (rawTop < 0.015f) 0f else rawTop,
            right = if (rawRight < 0.015f) 0f else rawRight,
            bottom = if (rawBottom < 0.015f) 0f else rawBottom,
        )
        return if (candidate.isActive) candidate else CropMargins.NONE
    }

    private fun isContentPixel(argb: Int, lumaThreshold: Int): Boolean {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        val luma = (299 * r + 587 * g + 114 * b) / 1000
        return luma < lumaThreshold
    }
}
