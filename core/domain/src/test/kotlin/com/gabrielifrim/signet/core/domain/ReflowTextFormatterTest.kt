package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ReflowTextFormatterTest {

    @Test
    fun rejoinsHyphenatedWordsMergesLineWrapsAndDetectsHeadings() {
        val raw = """
            CHAPITRE IV — ARCHITECTURE
            Les tuiles de 512 px maintiennent une excel-
            lente netteté à 520 dpi sur grand écran.

            4.2 Rendu pyramidal
            Le mode texte s'adapte à une police à 200 %
            sans aucun défilement horizontal.
        """.trimIndent()

        val paras = ReflowTextFormatter.formatPageText(raw)
        assertThat(paras).hasSize(4)
        assertThat(paras[0].isHeading).isTrue()
        assertThat(paras[0].text).isEqualTo("CHAPITRE IV — ARCHITECTURE")
        assertThat(paras[1].isHeading).isFalse()
        assertThat(paras[1].text).contains("excellente netteté")
        assertThat(paras[2].isHeading).isTrue()
        assertThat(paras[2].text).isEqualTo("4.2 Rendu pyramidal")
        assertThat(paras[3].text).isEqualTo("Le mode texte s'adapte à une police à 200 % sans aucun défilement horizontal.")
    }

    @Test
    fun stripsPdfiumSoftHyphenControlCharsCleanly() {
        val raw = "Une archi\u0002\ntecture rigoureuse et une con\u0002ception sobre."
        val paras = ReflowTextFormatter.formatPageText(raw)
        assertThat(paras).hasSize(1)
        assertThat(paras[0].text).isEqualTo("Une architecture rigoureuse et une conception sobre.")
    }
}
