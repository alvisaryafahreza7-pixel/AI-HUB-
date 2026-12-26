package com.aihub.app

object MemoryRanker {
    private val stopWords = setOf("yang", "dan", "atau", "untuk", "dari", "dengan", "ini", "itu", "the", "and", "for", "with", "you", "your")
    fun rank(items: List<MemoryItem>, query: String, limit: Int = 5): List<MemoryItem> {
        if (limit <= 0) return emptyList()
        val terms = Regex("[\\p{L}\\p{N}]{3,}").findAll(query.lowercase())
            .map { it.value }.filterNot { it in stopWords }.toSet()
        if (terms.isEmpty()) return emptyList()
        return items.map { item ->
            val content = item.content.lowercase()
            val score = terms.sumOf { term -> if (content.contains(term)) 1 + Regex(Regex.escape(term)).findAll(content).count() else 0 }
            item to score
        }.filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<MemoryItem, Int>> { it.second }.thenByDescending { it.first.createdAt })
            .take(limit).map { it.first }
    }
}
