package com.aihub.app

import org.json.JSONObject

/**
 * Shared policy boundary for Embedded Agent MCP access.
 * Only discovered, explicitly annotated, allowlisted read-only tools can be exposed or called.
 */
object EmbeddedAgentToolRuntime {
    const val MAX_CALLS_PER_TURN = McpToolPolicy.MAX_CALLS_PER_TURN

    fun eligibleTools(discovered: List<McpTool>): List<McpTool> =
        McpToolPolicy.eligibleTools(discovered)

    fun openAiTools(discovered: List<McpTool>) =
        McpToolPolicy.toOpenAiTools(eligibleTools(discovered))

    fun validateCall(call: OpenAiToolCall, discovered: List<McpTool>): String {
        require(call.id.isNotBlank() && call.id.length <= 128) {
            "Invalid tool-call identifier."
        }
        require(call.name.isNotBlank() && call.name.length <= 64) {
            "Invalid tool name."
        }
        require(call.arguments.length <= McpToolPolicy.MAX_ARGUMENT_CHARS) {
            "Tool arguments exceed the safety limit."
        }
        val tool = eligibleTools(discovered).firstOrNull { it.name == call.name }
            ?: throw IllegalArgumentException("Embedded Agent requested a tool that is not approved for read-only use.")
        require(McpToolPolicy.isEligible(tool)) {
            "This MCP tool is not approved for read-only use."
        }
        val arguments = JSONObject(call.arguments)
        return arguments.toString()
    }

    fun executeReadOnlyCall(
        server: McpServerConfig,
        sessionId: String?,
        protocolVersion: String,
        call: OpenAiToolCall,
        discovered: List<McpTool>
    ): String {
        val arguments = validateCall(call, discovered)
        return McpClient.callReadOnlyTool(
            server, sessionId, protocolVersion, call.name, arguments
        ).take(McpToolPolicy.MAX_RESULT_CHARS)
    }
}
