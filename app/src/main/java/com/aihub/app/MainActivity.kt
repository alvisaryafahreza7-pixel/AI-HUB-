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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val secrets = SecretStore(this)
        setContent { HubScreen(secrets) }
    }
}

@Composable
private fun HubScreen(secrets: SecretStore) {
    val scope = rememberCoroutineScope()
    var apiKey by remember { mutableStateOf(secrets.read()) }
    var status by remember { mutableStateOf("Not tested") }
    var busy by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf("Overview") }
    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold(bottomBar = {
            NavigationBar {
                listOf("Overview", "Providers", "Commander").forEach { item ->
                    NavigationBarItem(selected = page == item, onClick = { page = item },
                        icon = { Text(when(item) { "Overview" -> "⌂"; "Providers" -> "⚡"; else -> "◎" }) },
                        label = { Text(item) })
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("AI HUB", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(page, style = MaterialTheme.typography.headlineLarge)
                when(page) {
                    "Overview" -> {
                        Card { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Your AI workspace", style = MaterialTheme.typography.titleLarge)
                            Text("You are the Main Agent. AI Hub executes only actions you authorize.")
                            Text("Kilo provider: $status")
                        } }
                        Text("Configure a model provider to enable AI requests. Commander connectivity is separate.")
                        Button(onClick = { page = "Providers" }) { Text("Configure provider") }
                    }
                    "Providers" -> {
                        Text("Kilo AI Gateway", style = MaterialTheme.typography.titleMedium)
                        Text("OpenAI-compatible API • Models endpoint test")
                        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Kilo API key") }, placeholder = { Text("Paste key here") }, singleLine = true)
                        Button(onClick = { secrets.save(apiKey); status = "Key saved securely on this device" },
                            modifier = Modifier.fillMaxWidth()) { Text("Save API key") }
                        Button(onClick = {
                            if (apiKey.isBlank()) { status = "Enter an API key first"; return@Button }
                            busy = true; status = "Checking Kilo..."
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
    val client = OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build()
    val request = Request.Builder().url("https://ai-gateway.kilo.ai/api/v1/models")
        .header("Authorization", "Bearer $key").get().build()
    client.newCall(request).execute().use { response ->
        when(response.code) {
            200 -> "Connected: Kilo models endpoint responded successfully."
            401, 403 -> "Authentication rejected (HTTP ${response.code}). Check the API key."
            429 -> "Rate limited (HTTP 429). Wait before retrying."
            else -> "Kilo returned HTTP ${response.code}."
        }
    }
} catch (e: Exception) { "Connection failed: ${e.message ?: "network error"}" }
