package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolEngineTest {
    private fun descriptor(
        id: String = "local.search",
        risk: AgentToolRisk = AgentToolRisk.READ_ONLY,
        availability: AgentToolAvailability = AgentToolAvailability.READY
    ) = AgentToolDescriptor(id, "Search", "Search data", AgentToolSource.INTERNAL, risk, availability)

    @Test fun registersAndInvokesOnlyRegisteredReadyReadTools() {
        val engine = ToolEngine()
        var received = ""
        assertTrue(engine.register(descriptor()) { args -> received = args.optString("query"); "found" })
        assertEquals("found", (engine.invoke("local.search", """{"query":"nexa"}""") as ToolEngine.InvocationResult.Success).output)
        assertEquals("nexa", received)
    }

    @Test fun rejectsDuplicateAndNonReadOnlyOrUnavailableTools() {
        val engine = ToolEngine()
        assertTrue(engine.register(descriptor()) { "ok" })
        assertFalse(engine.register(descriptor()) { "duplicate" })
        assertFalse(engine.register(descriptor("device.change", AgentToolRisk.DEVICE_CONTROL)) { "unsafe" })
        assertFalse(engine.register(descriptor("mcp.offline", availability = AgentToolAvailability.NEEDS_CONNECTION)) { "offline" })
    }

    @Test fun validatesArgumentsAndBoundsCallsPerTurn() {
        val engine = ToolEngine(maxCallsPerTurn = 1)
        engine.register(descriptor()) { "x".repeat(8_000) }
        assertTrue(engine.invoke("local.search", "[]") is ToolEngine.InvocationResult.Rejected)
        val success = engine.invoke("local.search", "{}") as ToolEngine.InvocationResult.Success
        assertEquals(5_000, success.output.length)
        assertTrue(engine.invoke("local.search", "{}") is ToolEngine.InvocationResult.Rejected)
        engine.beginTurn()
        assertTrue(engine.invoke("local.search", "{}") is ToolEngine.InvocationResult.Success)
    }

    @Test fun reportsHandlerFailuresWithoutCrashingTheCaller() {
        val engine = ToolEngine()
        engine.register(descriptor()) { throw IllegalStateException("provider offline") }
        val result = engine.invoke("local.search", "{}")
        assertTrue(result is ToolEngine.InvocationResult.Failure)
        assertEquals("provider offline", (result as ToolEngine.InvocationResult.Failure).reason)
    }

    @Test fun registersOnlyOptedInConnectedMcpReadTools() {
        val engine = ToolEngine()
        val server = McpServerConfig("Docs", "https://example.test/mcp")
        val tools = listOf(
            McpTool("search_docs", "Search docs", """{"type":"object","properties":{}}""", true, false),
            McpTool("execute_command", "Run command", """{"type":"object"}""", true, false),
            McpTool("delete_docs", "Delete docs", """{"type":"object"}""", false, true)
        )
        assertEquals(0, engine.registerMcpServer(false, server.endpoint, server, null, "2025-03-26", tools))
        assertEquals(0, engine.registerMcpServer(true, "https://other.test/mcp", server, null, "2025-03-26", tools))
        assertEquals(1, engine.registerMcpServer(true, server.endpoint, server, "s1", "2025-03-26", tools) { _, _, _, name, _ -> name })
        val result = engine.invoke("mcp.search_docs", "{}") as ToolEngine.InvocationResult.Success
        assertEquals("search_docs", result.output)
        assertEquals(listOf("mcp.search_docs"), engine.availableTools().map { it.id })
    }
}
