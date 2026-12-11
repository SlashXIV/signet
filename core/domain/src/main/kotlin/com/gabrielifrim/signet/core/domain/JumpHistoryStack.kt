package com.gabrielifrim.signet.core.domain

data class JumpEntry(
    val pageIndex: Int,
    val zoomScale: Float = 1f,
    val normalizedOffsetX: Float = 0f,
    val normalizedOffsetY: Float = 0f,
)

/**
 * Pile d'historique des sauts internes (liens internes, recherche, sommaire, signet)
 * pour la puce flottante « Retour p. X ».
 */
data class JumpHistoryStack(
    val entries: List<JumpEntry> = emptyList(),
    val maxDepth: Int = 30,
) {
    val isEmpty: Boolean get() = entries.isEmpty()

    fun peek(): JumpEntry? = entries.lastOrNull()

    fun push(from: JumpEntry, destinationPageIndex: Int): JumpHistoryStack {
        if (from.pageIndex == destinationPageIndex) return this
        if (entries.lastOrNull()?.pageIndex == from.pageIndex) return this
        val next = (entries + from).takeLast(maxDepth.coerceAtLeast(1))
        return copy(entries = next)
    }

    fun pop(): Pair<JumpEntry?, JumpHistoryStack> {
        val last = entries.lastOrNull() ?: return null to this
        return last to copy(entries = entries.dropLast(1))
    }

    fun clear(): JumpHistoryStack = copy(entries = emptyList())
}
