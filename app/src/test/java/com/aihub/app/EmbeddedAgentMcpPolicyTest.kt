package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedAgentMcpPolicyTest {
    private val safeTool = McpTool(
        "search_docs", "Search documentation",
        """{"type":"object","properties":{"query":{"type":"string"}}}""",
        readOnly = true, destructive = false
    )
    private val server = McpServerConfig("Docs MCP", "https://mcp.example.test/mcp")

    private fun access(
        enabled: Boolean = true,
        endpoint: String? = server.endpoint,
        configuredServer: McpServerConfig? = server,
        tools: List<McpTool> = listOf(safeTool)
    ) = EmbeddedAgentMcpPolicy.Access(enabled, endpoint, configuredServer, tools)

    @Test fun requiresExplicitOptIn() {
        assertTrue(EmbeddedAgentMcpPolicy.eligibleTools(access(enabled = false)).isEmpty())
    }

    @Test fun requiresExactConnectedServerMatch() {
        assertTrue(EmbeddedAgentMcpPolicy.eligibleTools(access(endpoint = "https://other.example/mcp")).isEmpty())
        assertTrue(EmbeddedAgentMcpPolicy.eligibleTools(access(configuredServer = null)).isEmpty())
    }

    @Test fun exposesOnlySharedReadOnlyEligibleTools() {
        val unsafe = safeTool.copy(name = "delete_docs", readOnly = false)
        val tools = EmbeddedAgentMcpPolicy.eligibleTools(access(tools = listOf(safeTool, unsafe)))
        assertEquals(listOf("search_docs"), tools.map { it.name })
    }

    @Test fun authorizesOnlyDiscoveredReadOnlyToolAndObjectArguments() {
        assertNull(EmbeddedAgentMcpPolicy.authorizeCall(access(), "search_docs", """{"query":"guide"}""", 0))
        assertFalse(EmbeddedAgentMcpPolicy.authorizeCall(access(), "delete_docs", "{}", 0) == null)
        assertFalse(EmbeddedAgentMcpPolicy.authorizeCall(access(), "search_docs", "[]", 0) == null)
    }

    @Test fun blocksCallsWhenDisabledOrLimitReached() {
        assertFalse(EmbeddedAgentMcpPolicy.authorizeCall(access(enabled = false), "search_docs", "{}", 0) == null)
        assertFalse(EmbeddedAgentMcpPolicy.authorizeCall(access(), "search_docs", "{}", 3) == null)
    }

    @Test fun enforcesArgumentAndResultBounds() {
        assertFalse(EmbeddedAgentMcpPolicy.authorizeCall(access(), "search_docs", "{\"large\":\"" + "x".repeat(9_000) + "\"}", 0) == null)
        assertEquals(EmbeddedAgentMcpPolicy.MAX_RESULT_CHARS,
            EmbeddedAgentMcpPolicy.boundResult("x".repeat(5_000)).length)
    }
}
