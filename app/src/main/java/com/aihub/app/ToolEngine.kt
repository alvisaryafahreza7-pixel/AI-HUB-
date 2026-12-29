package com.aihub.app

import org.json.JSONObject

/**
 * One bounded execution boundary for native and discovered MCP tools.
 * This engine deliberately executes only ready, read-only tools. Descriptors
 * are metadata; a handler must be explicitly registered before invocation.
 */
class ToolEngine(
    private val maxCallsPerTurn: Int = 6,
    private val maxArgumentChars: Int = 8_000,
    private val maxResultChars: Int = 5_000
) {
    fun interface Handler {
        fun execute(arguments: JSONObject): String
    }

    data class RegisteredTool(
        val descriptor: AgentToolDescriptor,
        internal val handler: Handler
    )

    sealed class InvocationResult {
        data class Success(val toolId: String, val output: String) : InvocationResult()
        data class Rejected(val toolId: String, val reason: String) : InvocationResult()
        data class Failure(val toolId: String, val reason: String) : InvocationResult()
    }

    private val tools = linkedMapOf<String, RegisteredTool>()
    private var callsThisTurn = 0

    init {
        require(maxCallsPerTurn > 0)
        require(maxArgumentChars > 0)
        require(maxResultChars > 0)
    }

    @Synchronized
    fun register(descriptor: AgentToolDescriptor, handler: Handler): Boolean {
        if (descriptor.id.isBlank() || descriptor.id.length > 128) return false
        if (descriptor.availability != AgentToolAvailability.READY) return false
        if (descriptor.risk != AgentToolRisk.READ_ONLY) return false
        if (tools.containsKey(descriptor.id)) return false
        tools[descriptor.id] = RegisteredTool(descriptor, handler)
        return true
    }

    @Synchronized
    fun unregister(toolId: String): Boolean = tools.remove(toolId) != null

    @Synchronized
    fun availableTools(): List<AgentToolDescriptor> = tools.values.map { it.descriptor }

    @Synchronized
    fun beginTurn() {
        callsThisTurn = 0
    }

    @Synchronized
    fun invoke(toolId: String, argumentsJson: String): InvocationResult {
        val tool = tools[toolId]
            ?: return InvocationResult.Rejected(toolId, "Tool is not registered or is not available.")
        if (!AgentToolRegistry.canAutoExecute(tool.descriptor)) {
            return InvocationResult.Rejected(toolId, "Only ready, read-only tools can run automatically.")
        }
        if (callsThisTurn >= maxCallsPerTurn) {
            return InvocationResult.Rejected(toolId, "Tool call limit reached for this turn.")
        }
        if (argumentsJson.length > maxArgumentChars) {
            return InvocationResult.Rejected(toolId, "Tool arguments exceed the safety limit.")
        }
        val arguments = try {
            JSONObject(argumentsJson)
        } catch (_: Exception) {
            return InvocationResult.Rejected(toolId, "Tool arguments must be a JSON object.")
        }
        callsThisTurn++
        return try {
            val output = tool.handler.execute(arguments)
            InvocationResult.Success(toolId, output.take(maxResultChars))
        } catch (error: Exception) {
            InvocationResult.Failure(toolId, (error.message ?: error.javaClass.simpleName).take(240))
        }
    }

    /**
     * Register only tools returned by the existing strict MCP read-only policy.
     * The user opt-in and connected endpoint must match the supplied server.
     */
    @Synchronized
    fun registerMcpServer(
        enabledByUser: Boolean,
        connectedEndpoint: String?,
        server: McpServerConfig,
        sessionId: String?,
        protocolVersion: String,
        discoveredTools: List<McpTool>,
        callTool: (McpServerConfig, String?, String, String, String) -> String =
            { config, session, version, name, args ->
                McpClient.callReadOnlyTool(config, session, version, name, args)
            }
    ): Int {
        if (!enabledByUser || connectedEndpoint != server.endpoint) return 0
        var registered = 0
        McpToolPolicy.eligibleTools(discoveredTools).forEach { mcpTool ->
            val descriptor = AgentToolDescriptor(
                id = "mcp.${mcpTool.name}",
                title = mcpTool.name,
                description = mcpTool.description.take(500),
                source = AgentToolSource.EXTERNAL_MCP,
                risk = AgentToolRisk.READ_ONLY,
                availability = AgentToolAvailability.READY
            )
            val handler = Handler { args ->
                callTool(server, sessionId, protocolVersion, mcpTool.name, args.toString())
            }
            if (register(descriptor, handler)) registered++
        }
        return registered
    }
}
