package com.aihub.app

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class LaunchableApp(val label: String, val packageName: String)

class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val apps = loadLaunchableApps()
        val preferences = getSharedPreferences("aihub_launcher", MODE_PRIVATE)
        setContent {
            var query by remember { mutableStateOf("") }
            var favorites by remember {
                mutableStateOf(preferences.getStringSet("favorite_packages", emptySet())?.toSet().orEmpty())
            }
            var recentPackages by remember {
                mutableStateOf(preferences.getString("recent_packages", "").orEmpty().split("|").filter { it.isNotBlank() }.take(12))
            }
            val filtered = remember(query, apps, favorites, recentPackages) {
                apps.filter { it.label.contains(query, ignoreCase = true) }
                    .sortedWith(compareByDescending<LaunchableApp> { it.packageName in favorites }
                        .thenBy { recentPackages.indexOf(it.packageName).let { index -> if (index < 0) Int.MAX_VALUE else index } }
                        .thenBy { it.label.lowercase() })
            }
            MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("AI HUB", style = MaterialTheme.typography.headlineMedium)
                        Text("Home Launcher", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Search apps") }
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${filtered.size} apps • ${favorites.size} favorites • ${recentPackages.size} recent",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (recentPackages.isNotEmpty()) {
                                TextButton(onClick = {
                                    recentPackages = emptyList()
                                    preferences.edit().remove("recent_packages").apply()
                                }) { Text("Clear recent") }
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filtered, key = { it.packageName }) { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        app.label,
                                        modifier = Modifier.weight(1f).clickable {
                                            if (openApp(app.packageName)) {
                                                val updated = (listOf(app.packageName) + recentPackages.filterNot { it == app.packageName }).take(12)
                                                recentPackages = updated
                                                preferences.edit().putString("recent_packages", updated.joinToString("|")).apply()
                                            }
                                        }.padding(vertical = 12.dp, horizontal = 8.dp),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    TextButton(onClick = {
                                        val updated = favorites.toMutableSet().apply {
                                            if (!add(app.packageName)) remove(app.packageName)
                                        }.toSet()
                                        favorites = updated
                                        preferences.edit().putStringSet("favorite_packages", updated).apply()
                                    }) {
                                        Text(if (app.packageName in favorites) "★" else "☆")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadLaunchableApps(): List<LaunchableApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                LaunchableApp(info.loadLabel(packageManager).toString(), packageName)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun openApp(packageName: String): Boolean {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { startActivity(launchIntent); true }.getOrDefault(false)
    }
}
