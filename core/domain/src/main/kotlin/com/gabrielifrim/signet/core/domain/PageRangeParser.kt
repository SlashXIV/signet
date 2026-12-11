package com.gabrielifrim.signet.core.domain

enum class PageRangeError {
    EMPTY,
    SYNTAX,
    OUT_OF_BOUNDS,
    REVERSED_RANGE,
    EMPTY_RESULT,
}

sealed interface PageRangeParseResult {
    data class Valid(
        /** Indices de pages 0-based triés sans doublon. */
        val zeroBasedPages: List<Int>,
        /** Résumé lisible 1-based (ex. « 140–145 »). */
        val normalizedLabel: String,
    ) : PageRangeParseResult

    data class Invalid(val error: PageRangeError) : PageRangeParseResult
}

sealed interface MultiRangeParseResult {
    data class Valid(val parts: List<List<Int>>) : MultiRangeParseResult
    data class Invalid(val error: PageRangeError) : MultiRangeParseResult
}

/**
 * Analyseur pur des plages de pages saisies par l'utilisateur (1-based) en indices
 * PDFium (0-based), pour l'extraction, la suppression et la découpe (J4).
 *
 * Exemples valides : « 140-145 », « 1, 3, 5–8 », « 42 ».
 */
object PageRangeParser {

    fun parseSingleSelection(raw: String, pageCount: Int): PageRangeParseResult {
        if (pageCount <= 0) return PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS)
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return PageRangeParseResult.Invalid(PageRangeError.EMPTY)

        val selected = LinkedHashSet<Int>()
        val tokens = trimmed.split(',')
        for (rawToken in tokens) {
            val token = rawToken.trim()
            if (token.isEmpty()) return PageRangeParseResult.Invalid(PageRangeError.SYNTAX)
            val normalizedToken = token.replace('–', '-').replace('—', '-')
            val parts = normalizedToken.split('-')
            when (parts.size) {
                1 -> {
                    val num = parts[0].trim().toIntOrNull()
                        ?: return PageRangeParseResult.Invalid(PageRangeError.SYNTAX)
                    if (num !in 1..pageCount) {
                        return PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS)
                    }
                    selected += (num - 1)
                }
                2 -> {
                    val start = parts[0].trim().toIntOrNull()
                        ?: return PageRangeParseResult.Invalid(PageRangeError.SYNTAX)
                    val end = parts[1].trim().toIntOrNull()
                        ?: return PageRangeParseResult.Invalid(PageRangeError.SYNTAX)
                    if (start > end) {
                        return PageRangeParseResult.Invalid(PageRangeError.REVERSED_RANGE)
                    }
                    if (start < 1 || end > pageCount) {
                        return PageRangeParseResult.Invalid(PageRangeError.OUT_OF_BOUNDS)
                    }
                    for (p in start..end) {
                        selected += (p - 1)
                    }
                }
                else -> return PageRangeParseResult.Invalid(PageRangeError.SYNTAX)
            }
        }
        val sorted = selected.sorted()
        return PageRangeParseResult.Valid(
            zeroBasedPages = sorted,
            normalizedLabel = formatZeroBasedRanges(sorted),
        )
    }

    /**
     * Ordre libre pour « Organiser » (ex. « 3, 1-2, 5 ») : l'ordre saisi est conservé, une page omise est
     * supprimée, une page répétée est dupliquée. Retourne `null` si la saisie est invalide.
     */
    fun parseOrdered(raw: String, pageCount: Int): List<Int>? {
        if (raw.isBlank()) return null
        val result = ArrayList<Int>()
        for (token in raw.split(',')) {
            val parsed = parseSingleSelection(token, pageCount) as? PageRangeParseResult.Valid ?: return null
            result += parsed.zeroBasedPages
        }
        return result
    }

    /**
     * Analyse une spécification de découpe en plusieurs fichiers séparés par « ; »
     * (ex. « 1-10 ; 11-20 »). Une saisie sans « ; » produit 1 seule partie.
     */
    fun parseSplitParts(raw: String, pageCount: Int): MultiRangeParseResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return MultiRangeParseResult.Invalid(PageRangeError.EMPTY)
        val rawParts = trimmed.split(';')
        val result = ArrayList<List<Int>>(rawParts.size)
        for (part in rawParts) {
            when (val parsed = parseSingleSelection(part, pageCount)) {
                is PageRangeParseResult.Invalid -> return MultiRangeParseResult.Invalid(parsed.error)
                is PageRangeParseResult.Valid -> result += parsed.zeroBasedPages
            }
        }
        return MultiRangeParseResult.Valid(result)
    }

    /**
     * Calcule la liste **décroissante** des indices 0-based à supprimer via
     * `PdfDocument.deletePage` pour ne conserver que [pagesToKeep].
     * Retourne `null` si la sélection est vide ou hors bornes.
     */
    fun pagesToDeleteForExtraction(pageCount: Int, pagesToKeep: Set<Int>): List<Int>? {
        if (pageCount <= 0 || pagesToKeep.isEmpty()) return null
        if (pagesToKeep.any { it !in 0 until pageCount }) return null
        val toDelete = ArrayList<Int>(pageCount - pagesToKeep.size)
        for (idx in (pageCount - 1) downTo 0) {
            if (idx !in pagesToKeep) {
                toDelete += idx
            }
        }
        return toDelete
    }

    /**
     * Calcule la liste **décroissante** des indices 0-based à supprimer.
     * Refuse de supprimer toutes les pages du document (un PDF valide garde >= 1 page).
     */
    fun pagesToDeleteForRemoval(pageCount: Int, pagesToRemove: Set<Int>): List<Int>? {
        if (pageCount <= 0 || pagesToRemove.isEmpty()) return null
        if (pagesToRemove.any { it !in 0 until pageCount }) return null
        if (pagesToRemove.size >= pageCount) return null
        return pagesToRemove.sortedDescending()
    }

    fun formatZeroBasedRanges(sortedZeroBased: List<Int>): String {
        if (sortedZeroBased.isEmpty()) return ""
        val segments = ArrayList<String>()
        var start = sortedZeroBased[0]
        var prev = start
        for (i in 1 until sortedZeroBased.size) {
            val cur = sortedZeroBased[i]
            if (cur == prev + 1) {
                prev = cur
            } else {
                segments += formatSegment(start, prev)
                start = cur
                prev = cur
            }
        }
        segments += formatSegment(start, prev)
        return segments.joinToString(", ")
    }

    private fun formatSegment(startZero: Int, endZero: Int): String =
        if (startZero == endZero) "${startZero + 1}" else "${startZero + 1}–${endZero + 1}"
}
