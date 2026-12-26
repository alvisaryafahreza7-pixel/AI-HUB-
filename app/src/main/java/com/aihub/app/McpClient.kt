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
    private const val MAX_RESPONSE_BYTES = 1_048_576L

    private val http = OkHttpClient.Builder()
        // Do not forward MCP bearer credentials through an untrusted redirect.
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    fun connectAndListTools(server: McpServerConfig): McpConnectionResult {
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
        require(argumentsJson.length <= McpToolPolicy.MAX_ARGUMENT_CHARS) { "Tool arguments exceed the safety limit." }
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
        return result.toString().take(McpToolPolicy.MAX_RESULT_CHARS)
    }

    private data class RpcResponse(val json: JSONObject, val sessionId: String?)

    private fun post(server: McpServerConfig, payload: JSONObject, sessionId: String?, protocol: String?): RpcResponse {
        validateEndpoint(server.endpoint)
        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val builder = Request.Builder().url(server.endpoint)
            .header("Accept", "application/json, text/event-stream")
            .header("Content-Type", "application/json").post(body)
        if (server.authToken.isNotBlank()) builder.header("Authorization", "Bearer " + server.authToken)
        if (!sessionId.isNullOrBlank()) builder.header("Mcp-Session-Id", sessionId)
        if (!protocol.isNullOrBlank()) builder.header("MCP-Protocol-Version", protocol)
        http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val errorText = response.body?.source()?.let { source ->
                    source.request(221L)
                    source.readUtf8(minOf(source.buffer.size, 220L))
                }.orEmpty()
                throw IllegalStateException("MCP server returned HTTP " + response.code + ": " + errorText)
            }
            val responseBody = response.body
                ?: throw IllegalStateException("MCP server returned an empty response body.")
            require(responseBody.contentLength() <= MAX_RESPONSE_BYTES || responseBody.contentLength() == -1L) {
                "MCP response exceeds the 1 MiB safety limit."
            }
            val source = responseBody.source()
            source.request(MAX_RESPONSE_BYTES + 1L)
            require(source.buffer.size <= MAX_RESPONSE_BYTES) {
                "MCP response exceeds the 1 MiB safety limit."
            }
            val responseText = source.readUtf8()
            val json = parseResponse(responseText)
            val error = rpcError(json)
            if (error != null) throw IllegalStateException("MCP error: " + error)
            return RpcResponse(json, response.header("Mcp-Session-Id") ?: sessionId)
        }
    }

    private fun validateEndpoint(endpoint: String) {
        val uri = URI(endpoint)
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        val localHost = host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "[::1]"
        require(uri.isAbsolute && host != null && uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null) {
            "Invalid MCP endpoint URL."
        }
        require(scheme == "https" || (scheme == "http" && localHost)) {
            "Use HTTPS, or HTTP only for localhost/127.0.0.1."
        }
    }

    private fun parseResponse(raw: String): JSONObject {
        if (raw.isBlank()) return JSONObject()
        if (!raw.trimStart().startsWith("data:") && !raw.contains("\ndata:")) return JSONObject(raw)
        val events = raw.split(Regex("\\r?\\n\\r?\\n"))
        for (event in events) {
            val data = event.lineSequence()
                .filter { it.startsWith("data:") }
                .joinToString("\n") { it.removePrefix("data:").trimStart() }
            if (data.isBlank() || data == "[DONE]") continue
            try {
                return JSONObject(data)
            } catch (_: Exception) {
                // Ignore non-JSON SSE events and inspect the next event.
            }
        }
        throw IllegalStateException("MCP server sent no valid JSON-RPC response event.")
    }

    private fun rpcError(json: JSONObject): String? {
        val error = json.optJSONObject("error") ?: return null
        return error.optString("message", "Unknown JSON-RPC error")
    }
}
