package com.gabrielifrim.signet.core.domain

/**
 * Mise à plat filtrable du sommaire hiérarchique PDF (insensible aux accents FR).
 */
object OutlineTreeFlattener {
    fun flatten(
        roots: List<OutlineItem>,
        expandedIds: Set<Int>,
        query: String = "",
    ): List<FlatOutlineRow> {
        val normQuery = FrenchTextNormalizer.normalize(query.trim())
        val rows = ArrayList<FlatOutlineRow>()
        var nextId = 0

        fun visit(items: List<OutlineItem>, depth: Int) {
            for (item in items) {
                val id = nextId++
                val hasKids = item.children.isNotEmpty()
                val expanded = normQuery.isNotEmpty() || id in expandedIds
                if (normQuery.isEmpty()) {
                    rows += FlatOutlineRow(
                        id = id,
                        title = item.title,
                        pageIndex = item.pageIndex,
                        depth = depth,
                        hasChildren = hasKids,
                        isExpanded = expanded,
                    )
                    if (hasKids && expanded) {
                        visit(item.children, depth + 1)
                    }
                } else {
                    val matchesSelf = FrenchTextNormalizer.normalize(item.title).contains(normQuery)
                    val beforeKids = rows.size
                    if (hasKids) visit(item.children, depth + 1)
                    val childMatched = rows.size > beforeKids
                    if (matchesSelf || childMatched) {
                        rows.add(
                            beforeKids,
                            FlatOutlineRow(
                                id = id,
                                title = item.title,
                                pageIndex = item.pageIndex,
                                depth = depth,
                                hasChildren = hasKids,
                                isExpanded = true,
                            ),
                        )
                    }
                }
            }
        }

        visit(roots, depth = 0)
        return rows
    }
}
