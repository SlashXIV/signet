package com.gabrielifrim.signet.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ScanEnhancement
import com.gabrielifrim.signet.core.domain.ScanToneCurve

data class PageThemeStyle(
    val pageBackground: Color,
    val colorFilter: ColorFilter?,
    val photoColorFilter: ColorFilter?,
)

/**
 * Filtres colorimétriques GPU (coût ~0 ms à 144 Hz) pour les quatre thèmes de page,
 * chaînables avec le réglage contraste / gamma des scans (J3).
 * En mode [PageTheme.ORIGINAL] avec réglages par défaut, aucun filtre n'est appliqué
 * et le fond reste #FFFFFF pur.
 */
object PageThemeFilter {
    private const val LUMA_R = 0.2126f
    private const val LUMA_G = 0.7152f
    private const val LUMA_B = 0.0722f

    fun styleFor(
        theme: PageTheme,
        scanEnhancement: ScanEnhancement = ScanEnhancement.DEFAULT,
    ): PageThemeStyle {
        val scanMatrix = if (scanEnhancement.isDefault) {
            null
        } else {
            ScanToneCurve.buildGpuColorMatrix(scanEnhancement)
        }
        val photoFilter = scanMatrix?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }

        val themeMatrix = when (theme) {
            PageTheme.ORIGINAL -> null
            PageTheme.PAPER -> paperValues()
            PageTheme.SMART_DARK -> smartInvertValues(scale = 0.82f, blackR = 28f, blackG = 24f, blackB = 34f)
            PageTheme.OLED_BLACK -> smartInvertValues(scale = 216f / 255f, blackR = 0f, blackG = 0f, blackB = 0f)
        }

        val combinedValues = when {
            themeMatrix == null && scanMatrix == null -> null
            themeMatrix != null && scanMatrix == null -> themeMatrix
            themeMatrix == null && scanMatrix != null -> scanMatrix
            else -> ScanToneCurve.multiply4x5(themeMatrix!!, scanMatrix!!)
        }

        val bg = when (theme) {
            PageTheme.ORIGINAL -> Color(0xFFFFFFFF)
            PageTheme.PAPER -> Color(0xFFF6EFE0)
            PageTheme.SMART_DARK -> Color(0xFF1C1822)
            PageTheme.OLED_BLACK -> Color(0xFF000000)
        }

        return PageThemeStyle(
            pageBackground = bg,
            colorFilter = combinedValues?.let { ColorFilter.colorMatrix(ColorMatrix(it)) },
            photoColorFilter = photoFilter,
        )
    }

    private fun paperValues(): FloatArray = floatArrayOf(
        0.824f, 0f, 0f, 0f, 36f,
        0f, 0.816f, 0f, 0f, 31f,
        0f, 0f, 0.784f, 0f, 24f,
        0f, 0f, 0f, 1f, 0f,
    )

    private fun smartInvertValues(
        scale: Float,
        blackR: Float,
        blackG: Float,
        blackB: Float,
    ): FloatArray {
        val r0 = (1f - 2f * LUMA_R) * scale
        val r1 = (-2f * LUMA_G) * scale
        val r2 = (-2f * LUMA_B) * scale

        val g0 = (-2f * LUMA_R) * scale
        val g1 = (1f - 2f * LUMA_G) * scale
        val g2 = (-2f * LUMA_B) * scale

        val b0 = (-2f * LUMA_R) * scale
        val b1 = (-2f * LUMA_G) * scale
        val b2 = (1f - 2f * LUMA_B) * scale

        val offsetR = 255f * scale + blackR
        val offsetG = 255f * scale + blackG
        val offsetB = 255f * scale + blackB

        return floatArrayOf(
            r0, r1, r2, 0f, offsetR,
            g0, g1, g2, 0f, offsetG,
            b0, b1, b2, 0f, offsetB,
            0f, 0f, 0f, 1f, 0f,
        )
    }
}
