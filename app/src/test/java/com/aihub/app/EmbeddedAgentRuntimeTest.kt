package com.aihub.app

import org.junit.Assert.*
import org.junit.Test

class EmbeddedAgentRuntimeTest {
    @Test fun rejectsBlankAndOversizedPrompts() {
        assertNotNull(EmbeddedAgentRuntime.validatePrompt("  "))
        assertNotNull(EmbeddedAgentRuntime.validatePrompt("x".repeat(EmbeddedAgentRuntime.MAX_PROMPT_CHARS + 1)))
        assertNull(EmbeddedAgentRuntime.validatePrompt("Summarize my notes"))
    }

    @Test fun buildsRequestWithCommanderHierarchyAndHonestToolLimits() {
        val request = EmbeddedAgentRuntime.buildRequest(
            listOf(ChatMessage("user", "Earlier context"), ChatMessage("user", "Plan a study session")),
            "Plan a study session"
        )
        assertEquals("system", request.first().role)
        assertTrue(request.first().content.contains("top-level planning"))
        assertTrue(request[1].content.contains("native AI HUB Embedded Agent"))
        assertTrue(request[1].content.contains("no device-control"))
        assertTrue(request.any { it.content == "Plan a study session" })
    }


    @Test fun suppliesOnlyApprovedToolNamesAndBoundedMemoryAsReferenceContext() {
        val request = EmbeddedAgentRuntime.buildRequest(
            listOf(ChatMessage("user", "Find the saved project note")),
            "Find the saved project note",
            availableReadOnlyTools = listOf("search_docs", "run_shell", "read_status"),
            memoryNotes = listOf("Project uses a local SQLite archive.")
        )
        assertTrue(request.first().content.contains("- search_docs"))
        assertTrue(request.first().content.contains("- read_status"))
        assertFalse(request.first().content.contains("- run_shell"))
        assertTrue(request.any { it.content.contains("local SQLite archive") })
        assertTrue(request.any { it.content.contains("reference only") })
    }

    @Test fun boundsPromptAndContextPolicy() {
        assertEquals(10_000, EmbeddedAgentRuntime.MAX_PROMPT_CHARS)
        assertEquals(8_000, EmbeddedAgentRuntime.CONTEXT_TOKEN_BUDGET)
    }
}
