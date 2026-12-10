package com.gabrielifrim.signet.core.ui.theme

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Contrôle automatique des palettes Signet (DESIGN.md § 4 & docs/j0/check_palettes.py) :
 * - contraste WCAG 2.x : texte >= 7:1, texte secondaire et accents >= 4,5:1, bordures >= 3:1 ;
 * - daltonisme protan/deutan simulé (Machado 2009, sévérité 1), ΔE OKLab >= 8 ;
 * - distance ΔE OKLab >= 12 contre les 34 couleurs de la famille ;
 * - page PDF Original pur toujours #FFFFFF.
 */
class PaletteContrastTest {

    @Test
    fun allPalettesMeetWcagAndColorblindThresholds() {
        for (palette in SignetPalettes.all) {
            assertWithMessage("${palette.id}.pdfPage doit rester #FFFFFF")
                .that(palette.pdfPage)
                .isEqualTo(Color(0xFFFFFFFF))

            val pairs = listOf(
                "text" to (palette.text to 7.0),
                "textSecondary" to (palette.textSecondary to 4.5),
                "accent" to (palette.accent to 4.5),
                "accentSecondary" to (palette.accentSecondary to 4.5),
                "search" to (palette.search to 4.5),
                "border" to (palette.border to 3.0),
            )
            for ((name, pair) in pairs) {
                val (color, threshold) = pair
                assertWithMessage("${palette.id}.$name vs background")
                    .that(contrastRatio(color, palette.background))
                    .isAtLeast(threshold)
                assertWithMessage("${palette.id}.$name vs surface")
                    .that(contrastRatio(color, palette.surface))
                    .isAtLeast(threshold)
            }

            assertWithMessage("${palette.id}.onAccent vs accent")
                .that(contrastRatio(palette.onAccent, palette.accent))
                .isAtLeast(7.0)

            val dataColors = listOf(
                "accent" to palette.accent,
                "accentSecondary" to palette.accentSecondary,
                "search" to palette.search,
            )
            for (i in dataColors.indices) {
                for (j in i + 1 until dataColors.size) {
                    val (n1, c1) = dataColors[i]
                    val (n2, c2) = dataColors[j]
                    assertWithMessage("${palette.id} protan $n1 vs $n2")
                        .that(deltaEOkLab(simulateCvd(c1, PROTAN), simulateCvd(c2, PROTAN)))
                        .isAtLeast(8.0)
                    assertWithMessage("${palette.id} deutan $n1 vs $n2")
                        .that(deltaEOkLab(simulateCvd(c1, DEUTAN), simulateCvd(c2, DEUTAN)))
                        .isAtLeast(8.0)
                }
            }
        }
    }

    @Test
    fun accentsAndIconBackgroundStayDistinctFromFamily() {
        val signetColors = buildList {
            add("iconBackground" to SignetPalettes.IconBackground)
            SignetPalettes.all.forEach { p ->
                add("${p.id}.accent" to p.accent)
                add("${p.id}.accentSecondary" to p.accentSecondary)
                add("${p.id}.search" to p.search)
            }
        }
        for ((sName, sColor) in signetColors) {
            for ((fName, fColor) in FAMILY_COLORS) {
                val de = deltaEOkLab(toLinearRgb(sColor), toLinearRgb(fColor))
                assertWithMessage("$sName vs $fName (ΔE OKLab >= 12)")
                    .that(de)
                    .isAtLeast(12.0)
            }
        }
    }

    private fun srgbToLinear(c: Float): Double =
        if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun toLinearRgb(color: Color): DoubleArray = doubleArrayOf(
        srgbToLinear(color.red),
        srgbToLinear(color.green),
        srgbToLinear(color.blue),
    )

    private fun luminance(color: Color): Double {
        val rgb = toLinearRgb(color)
        return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun simulateCvd(color: Color, matrix: Array<DoubleArray>): DoubleArray {
        val rgb = toLinearRgb(color)
        return DoubleArray(3) { row ->
            (matrix[row][0] * rgb[0] + matrix[row][1] * rgb[1] + matrix[row][2] * rgb[2])
                .coerceIn(0.0, 1.0)
        }
    }

    private fun linearToOkLab(rgb: DoubleArray): DoubleArray {
        val l = 0.4122214708 * rgb[0] + 0.5363325363 * rgb[1] + 0.0514459929 * rgb[2]
        val m = 0.2119034982 * rgb[0] + 0.6806995451 * rgb[1] + 0.1073969566 * rgb[2]
        val s = 0.0883024619 * rgb[0] + 0.2817188376 * rgb[1] + 0.6299787005 * rgb[2]
        val l3 = sign(l) * abs(l).pow(1.0 / 3.0)
        val m3 = sign(m) * abs(m).pow(1.0 / 3.0)
        val s3 = sign(s) * abs(s).pow(1.0 / 3.0)
        return doubleArrayOf(
            0.2104542553 * l3 + 0.7936177850 * m3 - 0.0040720468 * s3,
            1.9779984951 * l3 - 2.4285922050 * m3 + 0.4505937099 * s3,
            0.0259040371 * l3 + 0.7827717662 * m3 - 0.8086757660 * s3,
        )
    }

    private fun deltaEOkLab(c1: DoubleArray, c2: DoubleArray): Double {
        val a = linearToOkLab(c1)
        val b = linearToOkLab(c2)
        val d0 = a[0] - b[0]
        val d1 = a[1] - b[1]
        val d2 = a[2] - b[2]
        return sqrt(d0 * d0 + d1 * d1 + d2 * d2) * 100.0
    }

    private companion object {
        val PROTAN = arrayOf(
            doubleArrayOf(0.152286, 1.052583, -0.204868),
            doubleArrayOf(0.114503, 0.786281, 0.099216),
            doubleArrayOf(-0.003882, -0.048116, 1.051998),
        )
        val DEUTAN = arrayOf(
            doubleArrayOf(0.367322, 0.860646, -0.227968),
            doubleArrayOf(0.280085, 0.672501, 0.047413),
            doubleArrayOf(-0.011820, 0.042940, 0.968881),
        )
        val FAMILY_COLORS = listOf(
            "Dromos corail" to Color(0xFFEE6055),
            "Dromos émeraude" to Color(0xFF60D394),
            "Dromos jasmin" to Color(0xFFFFD97D),
            "Dromos saumon" to Color(0xFFFF9B85),
            "Dromos icône" to Color(0xFF111315),
            "Topo orange clair" to Color(0xFF96490C),
            "Topo orange trait" to Color(0xFFC46A1C),
            "Topo orange sombre" to Color(0xFFF2A65A),
            "Topo icône" to Color(0xFFEEEAE0),
            "Brut ambre" to Color(0xFFFFB238),
            "Brut phosphore" to Color(0xFF2FC7A3),
            "Brut VU rouge" to Color(0xFFFF4B3E),
            "Brut icône" to Color(0xFF1A1714),
            "Kalos jade" to Color(0xFF3CCB98),
            "Kalos protéines" to Color(0xFF8A78EE),
            "Kalos glucides" to Color(0xFFBA841C),
            "Kalos lipides" to Color(0xFFD45A80),
            "Kalos icône" to Color(0xFF0F1113),
            "Popote safran" to Color(0xFFF2A516),
            "Popote aubergine" to Color(0xFF4B1F45),
            "FMHY cobalt clair" to Color(0xFF1A45B8),
            "FMHY cobalt sombre" to Color(0xFF76ACFF),
            "FMHY icône" to Color(0xFF101E38),
            "Socle pétrole clair" to Color(0xFF085A66),
            "Socle sarcelle" to Color(0xFF45CEDB),
            "Socle cramoisi clair" to Color(0xFFC9204D),
            "Socle cramoisi sombre" to Color(0xFFE85B7B),
            "Socle icône" to Color(0xFF0B2228),
            "Cale lichen" to Color(0xFFA6DC50),
            "Cale acier" to Color(0xFF5AC2EE),
            "Cale icône" to Color(0xFF11261B),
            "Hora Midi" to Color(0xFF2448A8),
            "Hora Nocturne" to Color(0xFF8FB8FF),
            "Hora icône" to Color(0xFF1D2B5C),
        )
    }
}
