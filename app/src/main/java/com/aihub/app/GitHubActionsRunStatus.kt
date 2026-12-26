package com.aihub.app

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class GitHubWorkflowRun(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val branch: String,
    val htmlUrl: String,
    val createdAt: String
) {
    fun displayState(): String = if (status == "completed") {
        conclusion ?: "completed"
    } else {
        status
    }

    companion object {
        fun fromJson(item: JSONObject): GitHubWorkflowRun {
            val id = item.getLong("id")
            val status = item.getString("status")
            require(status in setOf("queued", "in_progress", "completed", "waiting", "requested", "pending")) {
                "Unknown GitHub Actions run state."
            }
            val url = item.getString("html_url")
            require(url.startsWith("https://github.com/")) { "Unexpected workflow run URL." }
            return GitHubWorkflowRun(
                id = id,
                name = item.optString("name", "Workflow"),
                status = status,
                conclusion = item.optString("conclusion").takeIf { it.isNotBlank() && it != "null" },
                branch = item.optString("head_branch"),
                htmlUrl = url,
                createdAt = item.optString("created_at")
            )
        }
    }
}

/** One-shot status lookup. It never polls or creates a background service. */
class GitHubActionsRunStatusClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()
) {
    fun latestRun(repository: String, workflowFile: String, branch: String, token: String): GitHubWorkflowRun? {
        require(repository.matches(Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))) { "Use owner/repository format." }
        require(workflowFile.matches(Regex("[A-Za-z0-9_.-]+\\.yml"))) { "Invalid workflow filename." }
        require(branch.matches(Regex("[A-Za-z0-9_./-]{1,100}"))) { "Invalid branch name." }
        require(token.isNotBlank()) { "GitHub token is missing." }

        val url = "https://api.github.com/repos/$repository/actions/workflows/$workflowFile/runs"
            .toHttpUrl().newBuilder()
            .addQueryParameter("branch", branch)
            .addQueryParameter("per_page", "5")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("Authorization", "Bearer $token")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 404) error("Repository or workflow not found, or token cannot access it.")
            if (response.code == 401 || response.code == 403) error("GitHub rejected the token or its Actions read permission.")
            if (!response.isSuccessful) error("GitHub run lookup failed (HTTP ${response.code}).")
            val payload = response.body?.byteStream()?.use { readBounded(it, MAX_RESPONSE_BYTES) }
                ?: error("GitHub returned an empty response.")
            val runs = JSONObject(payload).optJSONArray("workflow_runs")
                ?: error("GitHub response did not contain workflow_runs.")
            if (runs.length() == 0) return null
            return GitHubWorkflowRun.fromJson(runs.getJSONObject(0))
        }
    }

    private fun readBounded(input: InputStream, limit: Int): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "GitHub response exceeded the size limit." }
            output.write(buffer, 0, count)
        }
        return output.toString(StandardCharsets.UTF_8.name())
    }

    companion object {
        const val MAX_RESPONSE_BYTES = 64 * 1024
    }
}
