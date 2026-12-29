package com.aihub.app

/**
 * Single inventory for capabilities exposed by NEXA AI.
 *
 * This registry describes capabilities and their current execution boundary.
 * It does not grant permissions or make an adapter executable by itself.
 */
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
    /** Internal app capabilities backed by existing app stores or adapters. */
    fun internalTools(): List<AgentToolDescriptor> = listOf(
        AgentToolDescriptor("chat.stream", "AI chat", "Send prompts and receive streamed model responses.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.READY),
        AgentToolDescriptor("chat.history", "Chat history", "Read and manage conversations stored locally in the app.", AgentToolSource.INTERNAL, AgentToolRisk.LOCAL_WRITE, AgentToolAvailability.READY),
        AgentToolDescriptor("token.optimize", "Token saver", "Compact prompts and bound model context/output.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.READY),
        AgentToolDescriptor("memory.search", "Memory search", "Find relevant notes in the local NEXA workspace.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.READY),
        AgentToolDescriptor("memory.manage", "Memory management", "Add or remove locally stored memory notes.", AgentToolSource.INTERNAL, AgentToolRisk.LOCAL_WRITE, AgentToolAvailability.NEEDS_APPROVAL),
        AgentToolDescriptor("workspace.plans", "Workspace plans", "Create and review task plans in the local workspace.", AgentToolSource.INTERNAL, AgentToolRisk.LOCAL_WRITE, AgentToolAvailability.READY),
        AgentToolDescriptor("mcp.discover", "MCP discovery", "Connect to a configured MCP server and discover its tools.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.NEEDS_CONNECTION),
        AgentToolDescriptor("device.diagnostics", "Device diagnostics", "Read supported Shizuku, Dhizuku, and Termux integration status.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.NEEDS_CONNECTION),
        AgentToolDescriptor("a2a.discover", "Agent discovery", "Inspect a configured A2A agent card.", AgentToolSource.INTERNAL, AgentToolRisk.READ_ONLY, AgentToolAvailability.NEEDS_CONNECTION),
        AgentToolDescriptor("device.modify", "Device modification", "Change device settings or execute privileged operations.", AgentToolSource.INTERNAL, AgentToolRisk.DEVICE_CONTROL, AgentToolAvailability.NEEDS_APPROVAL),
        AgentToolDescriptor("external.write", "External write actions", "Send messages, change external data, or trigger billable actions.", AgentToolSource.INTERNAL, AgentToolRisk.EXTERNAL_ACTION, AgentToolAvailability.NEEDS_APPROVAL)
    )

    /** Only tools discovered from the connected server and accepted by the shared safety policy appear here. */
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
            tool.risk == AgentToolRisk.READ_ONLY &&
            (tool.source == AgentToolSource.INTERNAL || tool.source == AgentToolSource.EXTERNAL_MCP)
}
