package com.aihub.app

/** Executes exactly one explicitly selected, policy-eligible MCP read tool. */
class McpReadOnlyAgentStepExecutor(
    private val server: McpServerConfig,
    private val sessionId: String?,
    private val protocol: String,
    private val availableTools: List<McpTool>,
    private val callTool: (McpServerConfig, String?, String, String, String) -> String =
        { config, session, version, name, args -> McpClient.callReadOnlyTool(config, session, version, name, args) }
) : AgentStepExecutor {
    override fun execute(step: AgentPlanStep): String {
        require(step.kind == AgentStepKind.MCP_READ) { "Only MCP read steps are supported." }
        val name = step.toolName?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("An explicit MCP tool name is required.")
        val discovered = availableTools.firstOrNull { it.name == name }
            ?: throw IllegalArgumentException("The MCP tool is not in the connected server discovery list.")
        require(McpToolPolicy.isEligible(discovered)) { "The selected MCP tool is not approved for read-only execution." }
        require(step.argumentsJson.length <= McpToolPolicy.MAX_ARGUMENT_CHARS) { "MCP arguments exceed the safety limit." }
        org.json.JSONObject(step.argumentsJson)
        return callTool(server, sessionId, protocol, name, step.argumentsJson)
    }
}
