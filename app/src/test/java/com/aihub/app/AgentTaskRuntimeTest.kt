package com.aihub.app

import org.junit.Assert.*
import org.junit.Test

class AgentTaskRuntimeTest {
    @Test fun executesReadOnlyStepsInOrder() {
        val seen = mutableListOf<String>()
        val runtime = AgentTaskRuntime(AgentStepExecutor { seen += it.id; "ok:" + it.id })
        val result = runtime.run(listOf(
            AgentPlanStep("a", "Read local state", AgentStepKind.LOCAL_READ),
            AgentPlanStep("b", "Read MCP data", AgentStepKind.MCP_READ)
        ))
        assertEquals(AgentRunStatus.COMPLETED, result.status)
        assertEquals(listOf("a", "b"), seen)
        assertTrue(result.steps.all { it.status == AgentStepStatus.SUCCEEDED })
    }
    @Test fun blocksConsequentialActionsBeforeCallingAdapter() {
        var called = false
        val result = AgentTaskRuntime(AgentStepExecutor { called = true; "unexpected" })
            .run(listOf(AgentPlanStep("write", "Send message", AgentStepKind.EXTERNAL_WRITE)))
        assertEquals(AgentRunStatus.BLOCKED, result.status)
        assertFalse(called)
    }
    @Test fun requiresExplicitApprovalForFlaggedStep() {
        var called = false
        val runtime = AgentTaskRuntime(AgentStepExecutor { called = true; "read" })
        val step = AgentPlanStep("sensitive", "Read private data", AgentStepKind.LOCAL_READ, requiresApproval = true)
        assertEquals(AgentRunStatus.BLOCKED, runtime.run(listOf(step)).status)
        assertFalse(called)
        assertEquals(AgentRunStatus.COMPLETED, runtime.run(listOf(step), setOf(step.id)).status)
    }
    @Test fun retriesWithinTwoAttemptCap() {
        var attempts = 0
        val runtime = AgentTaskRuntime(AgentStepExecutor { attempts++; if (attempts < 2) error("temporary"); "done" })
        val result = runtime.run(listOf(AgentPlanStep("retry", "Retryable read", AgentStepKind.MCP_READ, maxAttempts = 9)))
        assertEquals(AgentRunStatus.COMPLETED, result.status)
        assertEquals(2, result.steps.single().attempts)
    }
    @Test fun cancellationStopsBeforeNextStep() {
        var calls = 0
        val runtime = AgentTaskRuntime(AgentStepExecutor { calls++; "ok" })
        val result = runtime.run(listOf(
            AgentPlanStep("one", "First", AgentStepKind.LOCAL_READ),
            AgentPlanStep("two", "Second", AgentStepKind.LOCAL_READ)
        ), isCancelled = { calls == 1 })
        assertEquals(AgentRunStatus.CANCELLED, result.status)
        assertEquals(1, calls)
    }
    @Test fun enforcesUniqueIdsAndBoundsOutput() {
        val runtime = AgentTaskRuntime(AgentStepExecutor { "x".repeat(100) }, outputLimit = 12, maxSteps = 1)
        assertEquals(12, runtime.run(listOf(AgentPlanStep("a", "Read", AgentStepKind.LOCAL_READ))).steps.single().output.length)
        try {
            runtime.run(listOf(AgentPlanStep("same", "One", AgentStepKind.LOCAL_READ), AgentPlanStep("same", "Two", AgentStepKind.LOCAL_READ)))
            fail("Duplicate IDs should be rejected")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun mcpExecutorCallsOnlyDiscoveredEligibleReadTool() {
        val tool = McpTool("search_docs", "Search docs", "{}", readOnly = true, destructive = false)
        var calledName = ""
        val executor = McpReadOnlyAgentStepExecutor(
            server = McpServerConfig("Test", "https://example.com/mcp", ""),
            sessionId = "session",
            protocol = "2025-03-26",
            availableTools = listOf(tool),
            callTool = { _, _, _, name, args -> calledName = name; args }
        )
        val output = executor.execute(AgentPlanStep("read", "Search", AgentStepKind.MCP_READ, toolName = "search_docs", argumentsJson = """{"q":"hub"}"""))
        assertEquals("search_docs", calledName)
        assertEquals("""{"q":"hub"}""", output)
    }

    @Test fun mcpExecutorRejectsUnlistedOrUnsafeToolBeforeNetworkCall() {
        val safe = McpTool("search_docs", "Search docs", "{}", readOnly = true, destructive = false)
        var calls = 0
        val executor = McpReadOnlyAgentStepExecutor(
            server = McpServerConfig("Test", "https://example.com/mcp", ""),
            sessionId = null, protocol = "2025-03-26", availableTools = listOf(safe),
            callTool = { _, _, _, _, _ -> calls++; "unexpected" }
        )
        try {
            executor.execute(AgentPlanStep("bad", "Write", AgentStepKind.MCP_READ, toolName = "write_file"))
            fail("Unlisted tool must be rejected")
        } catch (_: IllegalArgumentException) { }
        try {
            executor.execute(AgentPlanStep("bad2", "Unknown", AgentStepKind.MCP_READ, toolName = "unknown_tool"))
            fail("Unknown tool must be rejected")
        } catch (_: IllegalArgumentException) { }
        assertEquals(0, calls)
    }

    @Test fun mcpExecutorRejectsWrongStepKindAndInvalidArguments() {
        val tool = McpTool("search_docs", "Search docs", "{}", readOnly = true, destructive = false)
        val executor = McpReadOnlyAgentStepExecutor(
            server = McpServerConfig("Test", "https://example.com/mcp", ""),
            sessionId = null, protocol = "2025-03-26", availableTools = listOf(tool),
            callTool = { _, _, _, _, _ -> "unexpected" }
        )
        try {
            executor.execute(AgentPlanStep("device", "Tap", AgentStepKind.DEVICE_ACTION, toolName = "search_docs"))
            fail("Device action must be rejected")
        } catch (_: IllegalArgumentException) { }
        try {
            executor.execute(AgentPlanStep("json", "Search", AgentStepKind.MCP_READ, toolName = "search_docs", argumentsJson = "[]"))
            fail("Arguments must be a JSON object")
        } catch (_: Exception) { }
    }
}
