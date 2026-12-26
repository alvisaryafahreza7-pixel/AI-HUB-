package com.aihub.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class McpServerConfig(val name: String, val endpoint: String)
data class McpTool(val name: String, val description: String, val inputSchema: String)
data class McpConnectionResult(val tools: List<McpTool>, val protocolVersion: String, val sessionEstablished: Boolean)

class McpServerStore(context: Context) {
    private val prefs = context.getSharedPreferences("mcp_server_registry", Context.MODE_PRIVATE)

    fun all(): List<McpServerConfig> = try {
        val array = JSONArray(prefs.getString("servers", "[]"))
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("name").trim()
            val endpoint = item.optString("endpoint").trim()
            if (name.isBlank() || endpoint.isBlank()) null else McpServerConfig(name, endpoint)
        }
    } catch (_: Exception) { emptyList() }

    fun add(server: McpServerConfig) {
        val current = all().filterNot { it.endpoint == server.endpoint }.toMutableList()
        current.add(server)
        val array = JSONArray()
        current.forEach { array.put(JSONObject().put("name", it.name).put("endpoint", it.endpoint)) }
        prefs.edit().putString("servers", array.toString()).apply()
    }

    fun remove(endpoint: String) {
        val array = JSONArray()
        all().filterNot { it.endpoint == endpoint }.forEach {
            array.put(JSONObject().put("name", it.name).put("endpoint", it.endpoint))
        }
        prefs.edit().putString("servers", array.toString()).apply()
    }
}
