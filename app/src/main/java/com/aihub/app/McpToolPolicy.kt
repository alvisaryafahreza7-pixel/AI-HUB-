package com.aihub.app

import org.json.JSONArray
import org.json.JSONObject

/** Strict allowlist and payload limits for optional automatic MCP read-only calls. */
object McpToolPolicy {
    const val MAX_TOOLS = 12
    const val MAX_CALLS_PER_TURN = 3
    const val MAX_TOOL_ROUNDS = 3
    const val MAX_TOTAL_CALLS_PER_TURN = 6
    const val MAX_ARGUMENT_CHARS = 8_000
    const val MAX_RESULT_CHARS = 5_000
    private const val MAX_SCHEMA_CHARS = 12_000

    private val safePrefix = Regex("^(search|list|get|read|fetch|query|lookup|status|info|describe)([._-].*)?$")
    private val blocked = Regex("(shell|exec|terminal|command|delete|remove|write|edit|update|create|upload|download|send|purchase|payment|device|adb|install|uninstall|run|launch|execute|control|input|press|tap|click)")

    fun allowedCallsForRound(requested: Int, completed: Int): Int {
        if (requested <= 0 || completed >= MAX_TOTAL_CALLS_PER_TURN) return 0
        return minOf(requested, MAX_CALLS_PER_TURN, MAX_TOTAL_CALLS_PER_TURN - completed)
    }

    fun isSafeReadOnlyName(name: String): Boolean {
        val normalized = name.lowercase()
        return normalized.length <= 64 && safePrefix.matches(normalized) && !blocked.containsMatchIn(normalized)
    }

    fun isEligible(tool: McpTool): Boolean =
        tool.readOnly && !tool.destructive &&
            tool.name.matches(Regex("[A-Za-z0-9_-]{1,64}")) &&
            isSafeReadOnlyName(tool.name) &&
            tool.inputSchema.length <= MAX_SCHEMA_CHARS

    fun eligibleTools(tools: List<McpTool>): List<McpTool> =
        tools.filter(::isEligible).distinctBy { it.name }.take(MAX_TOOLS)

    fun toOpenAiTools(tools: List<McpTool>): JSONArray {
        val result = JSONArray()
        eligibleTools(tools).forEach { tool ->
            val schema = try {
                JSONObject(tool.inputSchema).also {
                    require(it.optString("type") == "object" || it.has("properties")) {
                        "Tool input schema must describe an object."
                    }
                }
            } catch (_: Exception) {
                return@forEach
            }
            result.put(JSONObject()
                .put("type", "function")
                .put("function", JSONObject()
                    .put("name", tool.name)
                    .put("description", tool.description.take(500))
                    .put("parameters", schema)))
        }
        return result
    }
}
