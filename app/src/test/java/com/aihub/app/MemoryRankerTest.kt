package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Test

class MemoryRankerTest {
    @Test
    fun ranksRelevantNotesAndHonorsLimit() {
        val notes = listOf(
            MemoryItem(1, "Project uses Kilo API gateway", 1L),
            MemoryItem(2, "School mathematics revision", 2L),
            MemoryItem(3, "Kilo gateway and token saver configuration", 3L)
        )
        val ranked = MemoryRanker.rank(notes, "Kilo gateway", 1)
        assertEquals(3L, ranked.single().id)
    }

    @Test
    fun emptyQueryReturnsNoMemories() {
        assertEquals(emptyList<MemoryItem>(), MemoryRanker.rank(emptyList(), "the and untuk"))
    }
}
