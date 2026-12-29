package com.aihub.app

/** Single inventory of NEXA AI capabilities; descriptors do not grant permissions. */
enum class AgentToolSource { INTERNAL, EXTERNAL_MCP }
enum class AgentToolRisk { READ_ONLY, LOCAL_WRITE, EXTERNAL_ACTION, DEVICE_CONTROL }
enum class AgentToolAvailability { READY, NEEDS_CONNECTION, NEEDS_APPROVAL, NOT_IMPLEMENTED }

data class AgentToolDescriptor(
    val id: String,
    val title: String,
    val description: String,
    val source: AgentToolSource,
    val risk: AgentToolRisk,
    val availability: AgentToolAvailability
)

object AgentToolRegistry {
    fun internalTools(): List<AgentToolDescriptor> = listOf(
        AgentToolDescriptor("chat.stream", "AI chat", "Stream model responses.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.READY),
        AgentToolDescriptor("chat.history", "Chat history", "Read and manage local conversations.", AgentToolSource.INTERNAL, AgentToolRisk.LOCAL_WRITE, AgentToolAvailability.READY),
        AgentToolDescriptor("token.optimize", "Token saver", "Bound prompt context and output.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.READY),
        AgentToolDescriptor("memory.search", "Memory search", "Search local NEXA memory notes.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.READY),
        AgentToolDescriptor("memory.manage", "Memory management", "Change locally stored memory notes.", AgentToolSource.INTERNAL, AgentToolRisk.LOCAL_WRITE, AgentToolAvailability.NEEDS_APPROVAL),
        AgentToolDescriptor("workspace.plans", "Workspace plans", "Create and review local task plans.", AgentToolSource.INTERNAL, AgentToolRisk.LOCAL_WRITE, AgentToolAvailability.READY),
        AgentToolDescriptor("mcp.discover", "MCP discovery", "Discover tools from a configured MCP server.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.NEEDS_CONNECTION),
        AgentToolDescriptor("device.diagnostics", "Device diagnostics", "Inspect supported device integration status.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.NEEDS_CONNECTION),
        AgentToolDescriptor("a2a.discover", "Agent discovery", "Inspect a configured A2A agent card.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.NEEDS_CONNECTION),
        AgentToolDescriptor("device.modify", "Device modification", "Change device state or run privileged operations.", AgentToolSource.INTERNAL, AgentToolRisk.DEVICE_CONTROL, AgentToolAvailability.NEEDS_APPROVAL),
        AgentToolDescriptor("external.write", "External write actions", "Change data or trigger external/billable actions.", AgentToolSource.INTERNAL, AgentToolRisk.EXTERNAL_ACTION, AgentToolAvailability.NEEDS_APPROVAL)
    )

    fun externalMcpTools(discovered: List<McpTool>): List<AgentToolDescriptor> =
        McpToolPolicy.eligibleTools(discovered).map { tool ->
            AgentToolDescriptor(
                id = "mcp.${tool.name}",
                title = tool.name,
                description = tool.description.take(500),
                source = AgentToolSource.EXTERNAL_MCP,
                risk = AgentToolRisk.READ_ONLY,
                availability = AgentToolAvailability.READY
            )
        }

    fun all(discovered: List<McpTool> = emptyList()): List<AgentToolDescriptor> =
        internalTools() + externalMcpTools(discovered)

    fun canAutoExecute(tool: AgentToolDescriptor): Boolean =
        tool.availability == AgentToolAvailability.READY &&
            tool.risk == AgentToolRisk.READ_ONLY
}
