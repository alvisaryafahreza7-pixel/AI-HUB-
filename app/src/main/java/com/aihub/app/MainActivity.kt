package com.aihub.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AIHubApp() }
    }
}

@Composable
private fun AIHubApp() {
    var selected by remember { mutableStateOf("Overview") }
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF8B9CFF), background = Color(0xFF0B1020), surface = Color(0xFF151D32))) {
        Scaffold(containerColor = Color(0xFF0B1020)) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.width(76.dp).fillMaxHeight().background(Color(0xFF10182B)).padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text("AI", color = Color(0xFF9DABFF), fontSize = 22.sp, fontWeight = FontWeight.Black)
                    listOf("Overview", "Chat", "Agents", "Tools", "Settings").forEach {
                        NavigationRailItem(selected = selected == it, onClick = { selected = it }, icon = { Text(when(it) { "Overview" -> "⌂"; "Chat" -> "✧"; "Agents" -> "◎"; "Tools" -> "⌘"; else -> "⚙" }) }, label = { Text(it.take(1)) }, alwaysShowLabel = false)
                    }
                }
                LazyColumn(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item { Spacer(Modifier.height(12.dp)); Text("AI HUB", color = Color(0xFF9DABFF), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    item { Text(selected, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF192440)), shape = RoundedCornerShape(22.dp)) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("COMMAND CENTER", color = Color(0xFF9DABFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Your AI workspace", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                                Text("You remain the Main Agent. Connect an external Commander to coordinate approved tools and agents.", color = Color(0xFFB8C2D9), fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { StatusPill("Local app", "Ready"); StatusPill("Commander", "Not connected") }
                            }
                        }
                    }
                    item { SectionCard("Commander connection", "Pair this app with your hosted HTTPS MCP bridge, then add that bridge as a custom connector in ChatGPT.") }
                    item { SectionCard("Model providers", "Configure Kilo or another OpenAI-compatible provider. Secure local API-key storage is planned.") }
                    item { SectionCard("Agent runtime", "Agent orchestration is not active yet. Actions will require explicit permissions and approval.") }
                    item { SectionCard("MCP tools", "No remote MCP server is paired. Arbitrary shell and unrestricted device access are intentionally unavailable.") }
                    item { Spacer(Modifier.height(24.dp)); Text("AI Hub 0.1.0 • Foundation build", color = Color(0xFF71809E), fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(title: String, value: String) {
    Surface(color = Color(0xFF263453), shape = RoundedCornerShape(50)) {
        Text("$title · $value", Modifier.padding(horizontal = 10.dp, vertical = 7.dp), color = Color(0xFFDCE4FF), fontSize = 10.sp)
    }
}

@Composable
private fun SectionCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151D32)), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(body, color = Color(0xFFACB8D0), fontSize = 13.sp)
        }
    }
}
