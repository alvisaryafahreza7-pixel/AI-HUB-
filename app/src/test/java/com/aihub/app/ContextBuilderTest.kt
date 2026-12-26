package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextBuilderTest {
    @Test
    fun keepsAllMessagesWhenWithinBudget() {
        val history = listOf(ChatMessage("user", "Halo"), ChatMessage("assistant", "Hai"))
        assertEquals(history, ContextBuilder.build(history, "Halo", 12000))
    }

    @Test
    fun selectsContextWithoutMutatingOriginalArchive() {
        val history = (1..80).map { index ->
            ChatMessage(if (index % 2 == 0) "assistant" else "user", "Percakapan lama nomor $index membahas topik umum dan detail tambahan ".repeat(18))
        }
        val original = history.toList()
        val selected = ContextBuilder.build(history, "topik umum", 1000)
        assertTrue(selected.isNotEmpty())
        assertTrue(selected.size < history.size)
        assertEquals(original, history)
        assertEquals("Percakapan lama nomor 80 membahas topik umum dan detail tambahan ".repeat(18), history.last().content)
    }
}
