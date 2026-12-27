package com.aihub.app

import org.junit.Assert.*
import org.junit.Test

class EmbeddedAgentToolRuntimeTest {
    private fun tool(
        name: String,
        readOnly: Boolean = true,
        destructive: Boolean = false
    ) = McpTool(
        name = name,
        description = "Test tool",
        inputSchema = """{"type":"object","properties":{}}""",
        readOnly = readOnly,
        destructive = destructive
    )

    @Test fun exposesOnlyExplicitlyAnnotatedAllowlistedReadOnlyTools() {
        val eligible = EmbeddedAgentToolRuntime.eligibleTools(listOf(
            tool("search_docs"),
            tool("get_status"),
            tool("delete_record"),
            tool("write_file"),
            tool("read_private", readOnly = false),
            tool("fetch_data", destructive = true)
        ))
        assertEquals(listOf("search_docs", "get_status"), eligible.map { it.name })
    }

    @Test fun validatesToolNameAndArgumentsAgainstCurrentDiscovery() {
        val approved = listOf(tool("search_docs"))
        val valid = OpenAiToolCall("call-1", "search_docs", """{"query":"hello"}""")
        assertEquals("""{"query":"hello"}""", EmbeddedAgentToolRuntime.validateCall(valid, approved))

        val unapproved = OpenAiToolCall("call-2", "delete_record", """{}""")
        try {
            EmbeddedAgentToolRuntime.validateCall(unapproved, approved)
            fail("Unapproved tool must be rejected")
        } catch (_: IllegalArgumentException) { }

        val malformed = OpenAiToolCall("call-3", "search_docs", """[]""")
        try {
            EmbeddedAgentToolRuntime.validateCall(malformed, approved)
            fail("Non-object arguments must be rejected")
        } catch (_: Exception) { }
    }

    @Test fun enforcesArgumentAndIdentifierBounds() {
        val approved = listOf(tool("search_docs"))
        val oversized = OpenAiToolCall("call-4", "search_docs", "x".repeat(McpToolPolicy.MAX_ARGUMENT_CHARS + 1))
        try {
            EmbeddedAgentToolRuntime.validateCall(oversized, approved)
            fail("Oversized arguments must be rejected")
        } catch (_: IllegalArgumentException) { }

        val badId = OpenAiToolCall("", "search_docs", "{}")
        try {
            EmbeddedAgentToolRuntime.validateCall(badId, approved)
            fail("Blank IDs must be rejected")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun keepsEmbeddedCallBudgetBounded() {
        assertEquals(3, EmbeddedAgentToolRuntime.MAX_CALLS_PER_TURN)
        assertEquals(3, McpToolPolicy.allowedCallsForRound(9, 0))
        assertEquals(0, McpToolPolicy.allowedCallsForRound(1, McpToolPolicy.MAX_TOTAL_CALLS_PER_TURN))
    }
}
