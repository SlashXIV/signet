package com.gabrielifrim.signet.core.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FrenchTextNormalizerTest {

    @Test
    fun normalizesFrenchAccentsCaseLigaturesAndNbsp() {
        val raw = "L’ÉTABLI au cœur de l’été : 100\u202F% naïf, où çà ?"
        assertThat(FrenchTextNormalizer.normalize(raw))
            .isEqualTo("l'etabli au coeur de l'ete : 100 % naif, ou ca ?")
    }

    @Test
    fun findsAccentedAndLigatureMatchesWithExactOriginalSpans() {
        val text = "Le cœur de l’établi vérifie la netteté et l’éclat."
        val cœur = FrenchTextNormalizer.findAllMatches(text, "coeur")
        assertThat(cœur).hasSize(1)
        assertThat(text.substring(cœur[0].originalStart, cœur[0].originalStart + cœur[0].originalLength))
            .isEqualTo("cœur")

        val etabli = FrenchTextNormalizer.findAllMatches(text, "ETABLI")
        assertThat(etabli).hasSize(1)
        assertThat(text.substring(etabli[0].originalStart, etabli[0].originalStart + etabli[0].originalLength))
            .isEqualTo("établi")

        val nettete = FrenchTextNormalizer.findAllMatches(text, "nettete")
        assertThat(nettete).hasSize(1)
        assertThat(text.substring(nettete[0].originalStart, nettete[0].originalStart + nettete[0].originalLength))
            .isEqualTo("netteté")
    }

    @Test
    fun extractsReadableSingleLineSnippetWithMatchPosition() {
        val text = "Chapitre IV\nLes tuiles de 512 px maintiennent une netteté parfaite sur 1 000 pages."
        val span = FrenchTextNormalizer.findAllMatches(text, "nettete").single()
        val snippet = FrenchTextNormalizer.extractSnippet(text, span.originalStart, span.originalLength, contextChars = 15)
        assertThat(snippet.text).doesNotContain("\n")
        assertThat(snippet.text.substring(snippet.matchStart, snippet.matchStart + snippet.matchLength))
            .isEqualTo("netteté")
    }
}
