package com.gabrielifrim.signet.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.gabrielifrim.signet.core.domain.PageTheme

data class PageThemeStyle(
    val pageBackground: Color,
    val colorFilter: ColorFilter?,
)

/**
 * Filtres colorimétriques GPU (coût ~0 ms à 144 Hz) pour les quatre thèmes de page.
 * En mode [PageTheme.ORIGINAL], aucun filtre n'est appliqué et le fond reste #FFFFFF pur.
 */
object PageThemeFilter {
    private const val LUMA_R = 0.2126f
    private const val LUMA_G = 0.7152f
    private const val LUMA_B = 0.0722f

    fun styleFor(theme: PageTheme): PageThemeStyle = when (theme) {
        PageTheme.ORIGINAL -> PageThemeStyle(
            pageBackground = Color(0xFFFFFFFF),
            colorFilter = null,
        )
        PageTheme.PAPER -> PageThemeStyle(
            pageBackground = Color(0xFFF6EFE0),
            colorFilter = ColorFilter.colorMatrix(paperMatrix()),
        )
        PageTheme.SMART_DARK -> PageThemeStyle(
            pageBackground = Color(0xFF1C1822),
            colorFilter = ColorFilter.colorMatrix(
                smartInvertMatrix(
                    scale = 0.82f,
                    blackR = 28f,
                    blackG = 24f,
                    blackB = 34f,
                ),
            ),
        )
        PageTheme.OLED_BLACK -> PageThemeStyle(
            pageBackground = Color(0xFF000000),
            colorFilter = ColorFilter.colorMatrix(
                smartInvertMatrix(
                    scale = 216f / 255f,
                    blackR = 0f,
                    blackG = 0f,
                    blackB = 0f,
                ),
            ),
        )
    }

    private fun paperMatrix(): ColorMatrix = ColorMatrix(
        floatArrayOf(
            0.824f, 0f, 0f, 0f, 36f,
            0f, 0.816f, 0f, 0f, 31f,
            0f, 0f, 0.784f, 0f, 24f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )

    /**
     * Inversion de luminance + rotation de teinte de 180° (Rec. 709) :
     * inverse noir et blanc tout en conservant les teintes (bleu reste bleu, rouge reste rouge).
     */
    private fun smartInvertMatrix(
        scale: Float,
        blackR: Float,
        blackG: Float,
        blackB: Float,
    ): ColorMatrix {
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

        return ColorMatrix(
            floatArrayOf(
                r0, r1, r2, 0f, offsetR,
                g0, g1, g2, 0f, offsetG,
                b0, b1, b2, 0f, offsetB,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }
}
