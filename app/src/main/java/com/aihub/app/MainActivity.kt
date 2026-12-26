package com.aihub.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS).writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(70, TimeUnit.SECONDS).build()
}
private data class ChatMessage(val role: String, val content: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HubScreen(SecretStore(this)) }
    }
}

@Composable
private fun HubScreen(secrets: SecretStore) {
    val scope = rememberCoroutineScope()
    var apiKey by remember { mutableStateOf(secrets.read()) }
    var status by remember { mutableStateOf("Not tested") }
    var busy by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf("Overview") }
    var model by remember { mutableStateOf("kilo-auto/efficient") }
    var prompt by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var chatStatus by remember { mutableStateOf("Ready") }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold(bottomBar = {
            NavigationBar {
                listOf("Overview", "Chat", "Providers", "Commander").forEach { item ->
                    NavigationBarItem(
                        selected = page == item, onClick = { page = item },
                        icon = { Text(when(item) { "Overview" -> "⌂"; "Chat" -> "◉"; "Providers" -> "⚡"; else -> "◎" }) },
                        label = { Text(item) }
                    )
                }
            }
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("AI HUB", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(page, style = MaterialTheme.typography.headlineLarge)
                when(page) {
                    "Overview" -> {
                        Card { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Your AI workspace", style = MaterialTheme.typography.titleLarge)
                            Text("You are the Main Agent. AI Hub executes only actions you authorize.")
                            Text("Kilo provider: " + status)
                            Text("Chat: " + if (apiKey.isBlank()) "Needs API key" else "Ready to configure")
                        } }
                        Text("Connect Kilo, then open Chat to send a real request.")
                        Button(onClick = { page = "Providers" }, modifier = Modifier.fillMaxWidth()) { Text("Configure provider") }
                        OutlinedButton(onClick = { page = "Chat" }, modifier = Modifier.fillMaxWidth()) { Text("Open AI Chat") }
                    }
                    "Chat" -> {
                        Text("Provider: Kilo AI Gateway", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = model, onValueChange = { model = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Model ID") }, singleLine = true)
                        Text("Use a model ID available to your Kilo account.")
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (messages.isEmpty()) Text("Your conversation will appear here.")
                                messages.forEach { message ->
                                    Text(if (message.role == "user") "YOU" else "AI HUB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(message.content)
                                    HorizontalDivider()
                                }
                            }
                        }
                        OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Message") }, placeholder = { Text("Ask something...") }, minLines = 2, maxLines = 5)
                        Button(onClick = {
                            val question = prompt.trim()
                            if (apiKey.isBlank()) { chatStatus = "Add your Kilo API key in Providers first"; return@Button }
                            if (model.isBlank() || question.isBlank()) { chatStatus = "Enter a model ID and message"; return@Button }
                            val updatedHistory = messages + ChatMessage("user", question)
                            messages = updatedHistory
                            prompt = ""
                            busy = true
                            chatStatus = "Waiting for Kilo..."
                            scope.launch {
                                val result = withContext(Dispatchers.IO) { sendChat(apiKey, model.trim(), updatedHistory) }
                                if (result.first) {
                                    messages = messages + ChatMessage("assistant", result.second)
                                    chatStatus = "Response received"
                                } else chatStatus = result.second
                                busy = false
                            }
                        }, enabled = !busy && prompt.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                            Text(if (busy) "Sending..." else "Send message")
                        }
                        Text(chatStatus, color = MaterialTheme.colorScheme.secondary)
                        Text("Requests are sent only when you press Send. No automatic retry is performed.")
                    }
                    "Providers" -> {
                        Text("Kilo AI Gateway", style = MaterialTheme.typography.titleMedium)
                        Text("OpenAI-compatible API • Models endpoint test")
                        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Kilo API key") }, placeholder = { Text("Paste key here") }, singleLine = true)
                        Button(onClick = {
                            secrets.save(apiKey)
                            status = if (apiKey.isBlank()) "API key cleared" else "Key saved securely on this device"
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save API key") }
                        Button(onClick = {
                            if (apiKey.isBlank()) { status = "Enter an API key first"; return@Button }
                            busy = true
                            status = "Checking Kilo..."
                            scope.launch {
                                status = withContext(Dispatchers.IO) { testKilo(apiKey) }
                                busy = false
                            }
                        }, enabled = !busy && apiKey.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                            Text(if (busy) "Testing..." else "Test connection")
                        }
                        Text(status, color = MaterialTheme.colorScheme.secondary)
                        Text("Endpoint: https://ai-gateway.kilo.ai/api/v1/models")
                    }
                    else -> {
                        Text("ChatGPT Commander is an external controller connected through a secured HTTPS MCP bridge.")
                        Text("Bridge status: Not connected")
                        Text("No public bridge or pairing secret is configured yet.")
                    }
                }
            }
        }
    }
}

private fun testKilo(key: String): String = try {
    val request = Request.Builder().url("https://ai-gateway.kilo.ai/api/v1/models")
        .header("Authorization", "Bearer " + key).get().build()
    httpClient.newCall(request).execute().use { response ->
        when(response.code) {
            200 -> "Connected: Kilo models endpoint responded successfully."
            401, 403 -> "Authentication rejected (HTTP " + response.code + "). Check the API key."
            429 -> "Rate limited (HTTP 429). Wait before retrying."
            else -> "Kilo returned HTTP " + response.code + "."
        }
    }
} catch (e: Exception) { "Connection failed: " + (e.message ?: "network error") }

private fun sendChat(key: String, model: String, history: List<ChatMessage>): Pair<Boolean, String> = try {
    val messageArray = JSONArray()
    history.forEach { item -> messageArray.put(JSONObject().put("role", item.role).put("content", item.content)) }
    val payload = JSONObject().put("model", model).put("messages", messageArray).put("stream", false)
    val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    val request = Request.Builder().url("https://ai-gateway.kilo.ai/api/v1/chat/completions")
        .header("Authorization", "Bearer " + key).header("Content-Type", "application/json").post(body).build()
    httpClient.newCall(request).execute().use { response ->
        val responseText = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            val detail = try { JSONObject(responseText).optJSONObject("error")?.optString("message").orEmpty() } catch (_: Exception) { "" }
            val message = when(response.code) {
                401, 403 -> "Authentication rejected (HTTP " + response.code + "). Check the API key."
                429 -> "Rate limited (HTTP 429). Wait for the provider reset; no retry was attempted."
                else -> "Kilo request failed (HTTP " + response.code + "). " + detail.take(240)
            }
            return false to message
        }
        val answer = JSONObject(responseText).optJSONArray("choices")?.optJSONObject(0)
            ?.optJSONObject("message")?.optString("content").orEmpty()
        if (answer.isBlank()) false to "Kilo returned an empty response or unsupported response format."
        else true to answer
    }
} catch (e: Exception) { false to ("Request failed: " + (e.message ?: "network error")) }
