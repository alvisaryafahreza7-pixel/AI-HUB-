package com.aihub.app

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private data class LaunchableApp(
    val label: String,
    val packageName: String,
    val category: AppCategory
)

class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val apps = loadLaunchableApps()
        val preferences = getSharedPreferences("aihub_launcher", MODE_PRIVATE)
        setContent {
            var query by remember { mutableStateOf("") }
            var filter by remember { mutableStateOf("All") }
            var selectedCategory by remember { mutableStateOf("All apps") }
            var favorites by remember {
                mutableStateOf(preferences.getStringSet("favorite_packages", emptySet())?.toSet().orEmpty())
            }
            var recentPackages by remember {
                mutableStateOf(preferences.getString("recent_packages", "").orEmpty().split("|").filter { it.isNotBlank() }.take(12))
            }
            val categoryOptions = remember(apps) {
                listOf("All apps") + AppCategory.values()
                    .filter { category -> apps.any { it.category == category } }
                    .map { it.label }
            }
            val filtered = remember(query, filter, selectedCategory, apps, favorites, recentPackages) {
                apps.filter { app ->
                    app.label.contains(query, ignoreCase = true) &&
                        (selectedCategory == "All apps" || app.category.label == selectedCategory) &&
                        when (filter) {
                            "Favorites" -> app.packageName in favorites
                            "Recent" -> app.packageName in recentPackages
                            else -> true
                        }
                }.sortedWith(
                    compareByDescending<LaunchableApp> { it.packageName in favorites }
                        .thenBy { recentPackages.indexOf(it.packageName).let { index -> if (index < 0) Int.MAX_VALUE else index } }
                        .thenBy { it.label.lowercase() }
                )
            }
            MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("AI HUB", style = MaterialTheme.typography.headlineMedium)
                        Text("Home Launcher", style = MaterialTheme.typography.titleMedium)
                        Text("Find apps faster with automatic groups, favorites and recent apps.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Search apps") }
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${filtered.size} of ${apps.size} apps", style = MaterialTheme.typography.labelMedium)
                            if (recentPackages.isNotEmpty()) {
                                TextButton(onClick = {
                                    recentPackages = emptyList()
                                    preferences.edit().remove("recent_packages").apply()
                                }) { Text("Clear recent") }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "Favorites", "Recent").forEach { tab ->
                                FilterChip(
                                    selected = filter == tab,
                                    onClick = { filter = tab },
                                    label = { Text(tab) }
                                )
                            }
                        }
                        Text("App groups", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categoryOptions.forEach { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category) }
                                )
                            }
                        }
                        if (filtered.isEmpty()) {
                            Text("No apps found. Try another group or search term.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.packageName }) { app ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            if (openApp(app.packageName)) {
                                                val updated = (listOf(app.packageName) + recentPackages.filterNot { it == app.packageName }).take(12)
                                                recentPackages = updated
                                                preferences.edit().putString("recent_packages", updated.joinToString("|")).apply()
                                            }
                                        }.padding(10.dp),
                                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val appIcon = remember(app.packageName) {
                                            runCatching { packageManager.getApplicationIcon(app.packageName) }.getOrNull()
                                        }
                                        if (appIcon != null) {
                                            AndroidView(
                                                factory = { ImageView(it).apply {
                                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                                    setImageDrawable(appIcon)
                                                } },
                                                modifier = Modifier.size(44.dp),
                                                update = { it.setImageDrawable(appIcon) }
                                            )
                                        } else {
                                            Text("▣", style = MaterialTheme.typography.headlineMedium)
                                        }
                                        Text(app.label, style = MaterialTheme.typography.labelMedium, maxLines = 2)
                                        Text(app.category.label, style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                        TextButton(onClick = {
                                            val updated = favorites.toMutableSet().apply {
                                                if (!add(app.packageName)) remove(app.packageName)
                                            }.toSet()
                                            favorites = updated
                                            preferences.edit().putStringSet("favorite_packages", updated).apply()
                                        }) { Text(if (app.packageName in favorites) "★" else "☆") }
                                        TextButton(onClick = {
                                            runCatching {
                                                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    android.net.Uri.parse("package:${app.packageName}")))
                                            }
                                        }) { Text("Info") }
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
                val appInfo = info.activityInfo.applicationInfo
                LaunchableApp(
                    label = info.loadLabel(packageManager).toString(),
                    packageName = packageName,
                    category = AppCategoryClassifier.classify(appInfo.category, info.loadLabel(packageManager).toString(), packageName)
                )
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
