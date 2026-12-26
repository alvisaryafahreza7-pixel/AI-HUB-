package com.aihub.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class McpToolPolicyTest {
    @Test fun allowsReadOnlySearchNames() {
        assertTrue(McpToolPolicy.isSafeReadOnlyName("search_web"))
        assertTrue(McpToolPolicy.isSafeReadOnlyName("get_weather"))
        assertTrue(McpToolPolicy.isSafeReadOnlyName("list_files"))
    }

    @Test fun rejectsActionAndDeviceNames() {
        assertFalse(McpToolPolicy.isSafeReadOnlyName("execute_command"))
        assertFalse(McpToolPolicy.isSafeReadOnlyName("read_then_delete"))
        assertFalse(McpToolPolicy.isSafeReadOnlyName("get_device_status"))
        assertFalse(McpToolPolicy.isSafeReadOnlyName("send_message"))
    }

    @Test fun requiresReadOnlyNonDestructiveAnnotations() {
        val safe = McpTool("search_web", "Search", """{"type":"object","properties":{}}""", true, false)
        val write = safe.copy(readOnly = false)
        val destructive = safe.copy(destructive = true)
        assertTrue(McpToolPolicy.isEligible(safe))
        assertFalse(McpToolPolicy.isEligible(write))
        assertFalse(McpToolPolicy.isEligible(destructive))
    }

    @Test fun capsToolsAndRejectsInvalidFunctionNames() {
        val tools = (0..20).map {
            McpTool("search_$it", "Search", """{"type":"object"}""", true, false)
        } + McpTool("search.bad", "Invalid OpenAI function name", """{"type":"object"}""", true, false)
        assertTrue(McpToolPolicy.eligibleTools(tools).size <= McpToolPolicy.MAX_TOOLS)
        assertFalse(McpToolPolicy.isEligible(tools.last()))
    }
    @Test fun boundsAgentToolRoundsAndTotalCalls() {
        assertTrue(McpToolPolicy.MAX_TOOL_ROUNDS == 3)
        assertTrue(McpToolPolicy.allowedCallsForRound(5, 0) == 3)
        assertTrue(McpToolPolicy.allowedCallsForRound(5, 3) == 3)
        assertTrue(McpToolPolicy.allowedCallsForRound(2, 5) == 1)
        assertTrue(McpToolPolicy.allowedCallsForRound(1, 6) == 0)
        assertTrue(McpToolPolicy.allowedCallsForRound(0, 0) == 0)
    }

}
