package com.aihub.app

object ContextBuilder {
    private val stopWords = setOf(
        "yang", "dan", "atau", "untuk", "dari", "dengan", "pada", "dalam", "ini", "itu",
        "saya", "aku", "kamu", "dia", "kami", "kita", "mereka", "adalah", "akan", "bisa",
        "ada", "jadi", "ke", "di", "the", "and", "for", "from", "with", "this", "that",
        "you", "your", "are", "was", "were", "have", "has", "had", "what", "when", "where",
        "why", "how", "can", "could", "would", "should", "please", "about"
    )

    fun build(history: List<ChatMessage>, currentQuestion: String, maxTokens: Int): List<ChatMessage> {
        if (history.isEmpty()) return emptyList()
        val budget = maxTokens.coerceAtLeast(1000)
        if (estimate(history) <= budget) return history

        val selected = linkedSetOf<Int>()
        val charCaps = mutableMapOf<Int, Int>()
        var used = 0
        val recentBudget = (budget * 0.68).toInt()

        fun addWithinBudget(index: Int, limit: Int) {
            if (index !in history.indices || index in selected || used >= limit) return
            val remaining = limit - used
            val original = history[index].content
            val allowedTokens = minOf(tokens(original), remaining)
            if (allowedTokens <= 0) return
            selected.add(index)
            if (allowedTokens < tokens(original)) charCaps[index] = allowedTokens * 4
            used += allowedTokens
        }

        // Prioritise the newest turns; no messages are deleted from the saved archive.
        for (index in history.indices.reversed()) {
            if (used >= recentBudget) break
            addWithinBudget(index, recentBudget)
        }

        // Fill the remaining budget with older messages relevant to this question.
        val queryTerms = terms(currentQuestion)
        if (queryTerms.isNotEmpty()) {
            val candidates = history.indices
                .filter { it !in selected }
                .map { index -> index to relevance(history[index].content, queryTerms) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }

            for ((index, _) in candidates) {
                if (used >= budget) break
                // Include a neighbouring turn when possible so selected context keeps its meaning.
                listOf(index - 1, index, index + 1).forEach { candidate ->
                    addWithinBudget(candidate, budget)
                }
            }
        }

        return selected.sorted().map { index ->
            val message = history[index]
            val cap = charCaps[index]
            if (cap != null && message.content.length > cap) {
                // Keep the truncation marker inside the allocated token estimate.
                val marker = "…\\n"
                val tailChars = ((cap / 4) - 1).coerceAtLeast(0) * 4
                val compact = if (tailChars == 0) "…" else marker + message.content.takeLast(tailChars)
                message.copy(content = compact)
            } else message
        }
    }

    fun estimate(messages: List<ChatMessage>): Int = messages.sumOf { tokens(it.content) }

    private fun tokens(text: String): Int = ((text.length + 3) / 4).coerceAtLeast(1)

    private fun terms(text: String): Set<String> =
        Regex("[\\p{L}\\p{N}]{3,}")
            .findAll(text.lowercase())
            .map { it.value }
            .filter { it !in stopWords }
            .toSet()

    private fun relevance(text: String, queryTerms: Set<String>): Int {
        val messageTerms = terms(text)
        if (messageTerms.isEmpty()) return 0
        return queryTerms.count { it in messageTerms } * 3 +
            queryTerms.count { term -> text.lowercase().contains(term) }
    }
}
