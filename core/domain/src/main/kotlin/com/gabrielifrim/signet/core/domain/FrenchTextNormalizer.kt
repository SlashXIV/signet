package com.gabrielifrim.signet.core.domain

import java.text.Normalizer
import java.util.Locale

data class TextMatchSpan(
    val originalStart: Int,
    val originalLength: Int,
)

data class SnippetInfo(
    val text: String,
    val matchStart: Int,
    val matchLength: Int,
)

/**
 * Normalisation et recherche plein texte insensible à la casse, aux accents
 * français et aux ligatures (œ/æ), tout en conservant la correspondance exacte
 * vers les indices de caractères du texte PDF d'origine pour le surlignage.
 */
object FrenchTextNormalizer {

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (i in input.indices) {
            appendNormalizedChar(input[i], sb)
        }
        return sb.toString()
    }

    fun findAllMatches(originalText: String, query: String): List<TextMatchSpan> {
        val normQuery = normalize(query.trim())
        if (normQuery.isEmpty() || originalText.isEmpty()) return emptyList()

        // Construit la chaîne normalisée avec un tableau parallèle donnant l'indice source
        // de chaque caractère normalisé.
        val normChars = StringBuilder(originalText.length)
        val sourceIndices = IntArray(originalText.length * 2 + 16)
        var normLen = 0

        val tmp = StringBuilder(4)
        for (srcIdx in originalText.indices) {
            tmp.setLength(0)
            appendNormalizedChar(originalText[srcIdx], tmp)
            for (k in 0 until tmp.length) {
                if (normLen < sourceIndices.size) {
                    sourceIndices[normLen] = srcIdx
                }
                normChars.append(tmp[k])
                normLen++
            }
        }

        val normalizedText = normChars.toString()
        val matches = ArrayList<TextMatchSpan>()
        var searchFrom = 0
        while (searchFrom <= normalizedText.length - normQuery.length) {
            val found = normalizedText.indexOf(normQuery, startIndex = searchFrom)
            if (found < 0) break
            val startSrc = sourceIndices[found]
            val endNormIdx = found + normQuery.length - 1
            val endSrc = sourceIndices[endNormIdx]
            // Inclut d'éventuels diacritiques combinants rattachés au dernier caractère
            var exclusiveEnd = endSrc + 1
            while (exclusiveEnd < originalText.length &&
                Character.getType(originalText[exclusiveEnd]) == Character.NON_SPACING_MARK.toInt()
            ) {
                exclusiveEnd++
            }
            matches += TextMatchSpan(
                originalStart = startSrc,
                originalLength = (exclusiveEnd - startSrc).coerceAtLeast(1),
            )
            searchFrom = found + normQuery.length
        }
        return matches
    }

    fun extractSnippet(
        originalText: String,
        start: Int,
        length: Int,
        contextChars: Int = 34,
    ): SnippetInfo {
        if (originalText.isEmpty()) return SnippetInfo("", 0, 0)
        val safeStart = start.coerceIn(0, originalText.length)
        val safeEnd = (safeStart + length).coerceIn(safeStart, originalText.length)
        val rawFrom = (safeStart - contextChars).coerceAtLeast(0)
        val rawTo = (safeEnd + contextChars).coerceAtMost(originalText.length)

        val sb = StringBuilder(rawTo - rawFrom + 4)
        if (rawFrom > 0) sb.append('…')

        var mappedStart = sb.length
        var mappedEnd = sb.length
        var prevSpace = false

        for (i in rawFrom until rawTo) {
            if (i == safeStart) mappedStart = sb.length
            val ch = originalText[i]
            val normalizedWs = if (ch == '\r' || ch == '\n' || ch == '\t') ' ' else ch
            if (normalizedWs == ' ') {
                if (!prevSpace) {
                    sb.append(' ')
                    prevSpace = true
                }
            } else {
                sb.append(normalizedWs)
                prevSpace = false
            }
            if (i + 1 == safeEnd) mappedEnd = sb.length
        }
        if (rawTo < originalText.length) sb.append('…')

        val finalLen = (mappedEnd - mappedStart).coerceAtLeast(0)
        return SnippetInfo(
            text = sb.toString().trim(),
            matchStart = mappedStart.coerceAtMost(sb.length),
            matchLength = finalLen,
        )
    }

    private fun appendNormalizedChar(ch: Char, out: StringBuilder) {
        when (ch) {
            'œ', 'Œ' -> out.append("oe")
            'æ', 'Æ' -> out.append("ae")
            '\u2019', '\u2018', '`' -> out.append('\'')
            '\u00A0', '\u202F', '\t', '\r', '\n' -> out.append(' ')
            else -> {
                if (ch.code < 128) {
                    out.append(ch.lowercaseChar())
                } else {
                    val decomposed = Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
                    for (j in decomposed.indices) {
                        val dc = decomposed[j]
                        if (Character.getType(dc) != Character.NON_SPACING_MARK.toInt()) {
                            out.append(dc.toString().lowercase(Locale.ROOT))
                        }
                    }
                }
            }
        }
    }
}
