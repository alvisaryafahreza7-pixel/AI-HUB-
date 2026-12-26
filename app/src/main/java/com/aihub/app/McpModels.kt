package com.aihub.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

data class McpServerConfig(val name: String, val endpoint: String, val authToken: String = "")
data class McpTool(
    val name: String,
    val description: String,
    val inputSchema: String,
    val readOnly: Boolean,
    val destructive: Boolean
)
data class McpConnectionResult(
    val tools: List<McpTool>,
    val protocolVersion: String,
    val sessionId: String?
)

class McpServerStore(context: Context) {
    private val prefs = context.getSharedPreferences("mcp_server_registry", Context.MODE_PRIVATE)
    private val secrets = SecretStore(context)

    private fun secretNamespace(endpoint: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(endpoint.toByteArray())
        val shortHash = digest.take(12).joinToString("") { "%02x".format(it) }
        return "mcp_$shortHash"
    }

    fun all(): List<McpServerConfig> = try {
        val array = JSONArray(prefs.getString("servers", "[]"))
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("name").trim()
            val endpoint = item.optString("endpoint").trim()
            if (name.isBlank() || endpoint.isBlank()) null
            else McpServerConfig(name, endpoint, secrets.readSecret(secretNamespace(endpoint)))
        }
    } catch (_: Exception) { emptyList() }

    fun add(server: McpServerConfig) {
        val current = all().filterNot { it.endpoint == server.endpoint }.toMutableList()
        current.add(server.copy(authToken = ""))
        if (server.authToken.isNotBlank()) secrets.saveSecret(secretNamespace(server.endpoint), server.authToken)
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
        secrets.saveSecret(secretNamespace(endpoint), "")
    }
}
