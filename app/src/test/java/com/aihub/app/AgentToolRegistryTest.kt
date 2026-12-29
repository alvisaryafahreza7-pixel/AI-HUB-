package com.aihub.app

import org.junit.Assert.*
import org.junit.Test

class AgentToolRegistryTest {
    @Test fun internalCapabilitiesHaveUniqueStableIds() {
        val tools = AgentToolRegistry.internalTools()
        assertTrue(tools.isNotEmpty())
        assertEquals(tools.size, tools.map { it.id }.distinct().size)
        assertTrue(tools.all { it.source == AgentToolSource.INTERNAL })
    }

    @Test fun consequentialCapabilitiesAreNeverAutoExecutable() {
        val tools = AgentToolRegistry.internalTools()
        assertFalse(AgentToolRegistry.canAutoExecute(tools.first { it.id == "device.modify" }))
        assertFalse(AgentToolRegistry.canAutoExecute(tools.first { it.id == "external.write" }))
        assertFalse(AgentToolRegistry.canAutoExecute(tools.first { it.id == "memory.manage" }))
    }

    @Test fun externalRegistryOnlyIncludesPolicyEligibleReadOnlyMcpTools() {
        val safe = McpTool("search_docs", "Search documentation", """{"type":"object","properties":{}}""", true, false)
        val unsafe = McpTool("delete_record", "Delete a record", """{"type":"object","properties":{}}""", true, false)
        val notAnnotated = McpTool("list_records", "List records", """{"type":"object","properties":{}}""", false, false)

        val result = AgentToolRegistry.externalMcpTools(listOf(safe, unsafe, notAnnotated))

        assertEquals(listOf("mcp.search_docs"), result.map { it.id })
        assertTrue(result.all { AgentToolRegistry.canAutoExecute(it) })
    }

    @Test fun disconnectedToolsAreNotAutoExecutable() {
        val mcp = AgentToolRegistry.internalTools().first { it.id == "mcp.discover" }
        val device = AgentToolRegistry.internalTools().first { it.id == "device.diagnostics" }
        assertFalse(AgentToolRegistry.canAutoExecute(mcp))
        assertFalse(AgentToolRegistry.canAutoExecute(device))
    }
}
