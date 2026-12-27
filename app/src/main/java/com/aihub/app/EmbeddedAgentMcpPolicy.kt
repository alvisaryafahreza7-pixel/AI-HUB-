package com.aihub.app

import org.json.JSONObject

/**
 * Narrow policy boundary for the Embedded Agent's future MCP bridge.
 * A tool is never enabled merely because a server advertises it: the user
 * must opt in, a server must be connected, and the tool must pass the shared
 * read-only allowlist and server annotations.
 */
object EmbeddedAgentMcpPolicy {
    const val MAX_CALLS_PER_TURN = 3
    const val MAX_RESULT_CHARS = 3_000

    data class Access(
        val enabledByUser: Boolean,
        val connectedEndpoint: String?,
        val server: McpServerConfig?,
        val discoveredTools: List<McpTool>
    )

    fun eligibleTools(access: Access): List<McpTool> {
        if (!access.enabledByUser) return emptyList()
        val endpoint = access.connectedEndpoint?.takeIf { it.isNotBlank() } ?: return emptyList()
        val server = access.server ?: return emptyList()
        if (server.endpoint != endpoint) return emptyList()
        return McpToolPolicy.eligibleTools(access.discoveredTools)
    }

    fun authorizeCall(
        access: Access,
        toolName: String,
        argumentsJson: String,
        callsAlreadyMade: Int
    ): String? {
        if (eligibleTools(access).isEmpty()) return "Embedded Agent MCP access is disabled or no approved server is connected."
        if (callsAlreadyMade >= MAX_CALLS_PER_TURN) return "Embedded Agent MCP call limit reached."
        val tool = eligibleTools(access).firstOrNull { it.name == toolName }
            ?: return "Tool is not in the approved read-only discovery list."
        if (!McpToolPolicy.isEligible(tool)) return "Tool failed the read-only safety policy."
        if (argumentsJson.length > McpToolPolicy.MAX_ARGUMENT_CHARS) return "Tool arguments exceed the safety limit."
        return try {
            JSONObject(argumentsJson)
            null
        } catch (_: Exception) {
            "Tool arguments must be a valid JSON object."
        }
    }

    fun boundResult(result: String): String = result.take(MAX_RESULT_CHARS)
}
