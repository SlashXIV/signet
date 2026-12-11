package com.gabrielifrim.signet.core.domain

data class ReflowParagraph(
    val text: String,
    val isHeading: Boolean,
)

/**
 * Recompose le texte brut extrait par PDFium en paragraphes fluides pour le
 * mode Texte / Reflow (lisible à 200 % de police sans défilement horizontal).
 *
 * - Recolle les mots coupés par trait d'union en fin de ligne (« archi-\ntecture » -> « architecture »).
 * - Fusionne les retours à la ligne de mise en page tout en préservant les vrais paragraphes.
 * - Repère les titres courts afin de leur appliquer la hiérarchie typographique serif.
 */
object ReflowTextFormatter {

    fun formatPageText(rawText: String): List<ReflowParagraph> {
        if (rawText.isBlank()) return emptyList()

        val normalized = sanitizePdfControlChars(rawText)
            .replace("\r\n", "\n")
            .replace('\r', '\n')
        val rawLines = normalized.split('\n')

        val paragraphs = ArrayList<ReflowParagraph>()
        val buffer = StringBuilder()

        fun flushBuffer() {
            val cleaned = buffer.toString()
                .replace(Regex("[ \t]+"), " ")
                .trim()
            buffer.setLength(0)
            if (cleaned.isNotEmpty()) {
                paragraphs += ReflowParagraph(
                    text = cleaned,
                    isHeading = looksLikeHeading(cleaned),
                )
            }
        }

        for (rawLine in rawLines) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                flushBuffer()
                continue
            }

            if (buffer.isEmpty()) {
                buffer.append(line)
                if (looksLikeHeading(line)) {
                    flushBuffer()
                }
            } else {
                val prev = buffer.toString()
                val endsWithHyphen = prev.length >= 2 &&
                    (prev.endsWith("-") || prev.endsWith("\u00AD")) &&
                    prev[prev.length - 2].isLetter() &&
                    line.first().isLowerCase()

                val startsNewParagraph = looksLikeHeading(line) ||
                    line.startsWith("•") ||
                    line.startsWith("- ") ||
                    line.startsWith("— ") ||
                    (prev.endsWith(".") && prev.length < 48)

                when {
                    endsWithHyphen -> {
                        buffer.setLength(buffer.length - 1)
                        buffer.append(line)
                    }
                    startsNewParagraph -> {
                        flushBuffer()
                        buffer.append(line)
                        if (looksLikeHeading(line)) {
                            flushBuffer()
                        }
                    }
                    else -> {
                        buffer.append(' ').append(line)
                    }
                }
            }
        }
        flushBuffer()
        return paragraphs
    }

    private fun looksLikeHeading(line: String): Boolean {
        if (line.length !in 3..84) return false
        if (line.endsWith('.') || line.endsWith(',') || line.endsWith(';')) return false
        val letters = line.filter { it.isLetter() }
        if (letters.isEmpty()) return false
        val uppercaseRatio = letters.count { it.isUpperCase() }.toFloat() / letters.length
        if (uppercaseRatio >= 0.72f) return true
        val startsNumbered = Regex("^([IVXLC]+\\.|\\d+(\\.\\d+)*|Chapitre|Section|Partie)\\s+.*", RegexOption.IGNORE_CASE)
            .matches(line)
        return startsNumbered && line.length <= 72
    }

    /**
     * PDFium émet U+0002 (STX) ou U+FFFE aux coupures de mots (soft hyphen interne)
     * ainsi que parfois d'autres caractères de contrôle ASCII qui rendent des glyphes
     * manquants et cassent la sérialisation XML d'accessibilité.
     */
    private fun sanitizePdfControlChars(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch == '\u0002' || ch == '\uFFFE' || ch == '\uFFFF' -> {
                    // Césure PDFium : si suivi d'un saut de ligne, convertit en trait d'union mou
                    val next = input.getOrNull(i + 1)
                    if (next == '\r' || next == '\n') {
                        sb.append('\u00AD')
                    }
                }
                ch == '\n' || ch == '\r' || ch == '\t' -> sb.append(ch)
                ch.code < 0x20 || ch.code == 0x7F -> Unit
                else -> sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }
}
