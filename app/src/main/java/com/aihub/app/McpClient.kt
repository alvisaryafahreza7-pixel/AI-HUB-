package com.aihub.app

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

object McpClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    fun connectAndListTools(server: McpServerConfig): McpConnectionResult {
        val uri = URI(server.endpoint)
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        val localHost = host == "localhost" || host == "127.0.0.1" || host == "::1"
        require(scheme == "https" || (scheme == "http" && localHost)) {
            "Use HTTPS, or HTTP only for localhost/127.0.0.1."
        }
        require(host != null && uri.userInfo == null) { "Invalid MCP endpoint URL." }

        val initialize = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", "initialize")
            .put("params", JSONObject()
                .put("protocolVersion", "2025-03-26")
                .put("capabilities", JSONObject())
                .put("clientInfo", JSONObject().put("name", "AI Hub").put("version", "0.1.0")))
        val initResponse = post(server, initialize, null, null)
        val initResult = initResponse.json.optJSONObject("result")
            ?: throw IllegalStateException(rpcError(initResponse.json) ?: "MCP initialize response is missing result.")
        val protocol = initResult.optString("protocolVersion", "2025-03-26")
        val sessionId = initResponse.sessionId

        post(server, JSONObject().put("jsonrpc", "2.0").put("method", "notifications/initialized"), sessionId, protocol)

        val tools = mutableListOf<McpTool>()
        var cursor: String? = null
        var requestId = 2
        var pages = 0
        do {
            val params = JSONObject()
            if (!cursor.isNullOrBlank()) params.put("cursor", cursor)
            val listRequest = JSONObject().put("jsonrpc", "2.0").put("id", requestId++)
                .put("method", "tools/list").put("params", params)
            val response = post(server, listRequest, sessionId, protocol).json
            val result = response.optJSONObject("result")
                ?: throw IllegalStateException(rpcError(response) ?: "MCP tools/list response is missing result.")
            val items = result.optJSONArray("tools") ?: JSONArray()
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val annotations = item.optJSONObject("annotations")
                tools.add(McpTool(
                    name = item.optString("name", "Unnamed tool"),
                    description = item.optString("description", ""),
                    inputSchema = item.optJSONObject("inputSchema")?.toString() ?: "{}",
                    readOnly = annotations?.optBoolean("readOnlyHint", false) == true,
                    destructive = annotations?.optBoolean("destructiveHint", true) != false
                ))
            }
            cursor = result.optString("nextCursor").takeIf { it.isNotBlank() && it != "null" }
            pages++
        } while (cursor != null && pages < 20)

        return McpConnectionResult(tools, protocol, sessionId)
    }

    fun callReadOnlyTool(server: McpServerConfig, sessionId: String?, protocol: String, toolName: String, argumentsJson: String): String {
        require(McpToolPolicy.isSafeReadOnlyName(toolName)) { "This tool is outside the read-only allowlist." }
        val args = JSONObject(argumentsJson)
        val request = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 90)
            .put("method", "tools/call")
            .put("params", JSONObject().put("name", toolName).put("arguments", args))
        val response = post(server, request, sessionId, protocol).json
        val result = response.optJSONObject("result")
            ?: throw IllegalStateException(rpcError(response) ?: "MCP tool response is missing result.")
        if (result.optBoolean("isError", false)) throw IllegalStateException(result.toString().take(1200))
        return result.toString().take(6000)
    }

    private fun isAllowedReadOnlyTool(name: String): Boolean {
        val normalized = name.lowercase()
        val safePrefix = Regex("^(search|list|get|read|fetch|query|lookup|status|info|describe)([._-].*)?$")
        val blocked = Regex("(shell|exec|terminal|command|delete|remove|write|edit|update|create|upload|download|send|purchase|payment|device|adb|install|uninstall|run|launch|execute|control|input|press|tap|click)")
        return safePrefix.matches(normalized) && !blocked.containsMatchIn(normalized)
    }

    private data class RpcResponse(val json: JSONObject, val sessionId: String?)

    private fun post(server: McpServerConfig, payload: JSONObject, sessionId: String?, protocol: String?): RpcResponse {
        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val builder = Request.Builder().url(server.endpoint)
            .header("Accept", "application/json, text/event-stream")
            .header("Content-Type", "application/json").post(body)
        if (server.authToken.isNotBlank()) builder.header("Authorization", "Bearer " + server.authToken)
        if (!sessionId.isNullOrBlank()) builder.header("Mcp-Session-Id", sessionId)
        if (!protocol.isNullOrBlank()) builder.header("MCP-Protocol-Version", protocol)
        http.newCall(builder.build()).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("MCP server returned HTTP " + response.code + ": " + responseText.take(220))
            val json = parseResponse(responseText)
            val error = rpcError(json)
            if (error != null) throw IllegalStateException("MCP error: " + error)
            return RpcResponse(json, response.header("Mcp-Session-Id") ?: sessionId)
        }
    }

    private fun parseResponse(raw: String): JSONObject {
        val text = if (raw.trimStart().startsWith("data:") || raw.contains("\ndata:")) {
            raw.lineSequence().filter { it.startsWith("data:") }.joinToString("\n") { it.removePrefix("data:").trim() }
        } else raw
        if (text.isBlank()) return JSONObject()
        return JSONObject(text)
    }

    private fun rpcError(json: JSONObject): String? {
        val error = json.optJSONObject("error") ?: return null
        return error.optString("message", "Unknown JSON-RPC error")
    }
}
