package com.aihub.app

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class GitHubWorkflowArtifact(
    val id: Long,
    val name: String,
    val sizeInBytes: Long,
    val expired: Boolean,
    val archiveDownloadUrl: String,
    val createdAt: String
) {
    companion object {
        fun fromJson(item: JSONObject): GitHubWorkflowArtifact {
            val url = item.getString("archive_download_url")
            require(url.startsWith("https://api.github.com/")) { "Unexpected artifact download URL." }
            val size = item.optLong("size_in_bytes", -1L)
            require(size >= 0L) { "Invalid artifact size." }
            return GitHubWorkflowArtifact(
                id = item.getLong("id"),
                name = item.getString("name").take(120),
                sizeInBytes = size,
                expired = item.optBoolean("expired", false),
                archiveDownloadUrl = url,
                createdAt = item.optString("created_at")
            )
        }
    }
}

/** One-shot artifact metadata lookup; downloads are deliberately a separate, user-approved step. */
class GitHubActionsArtifactClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()
) {
    fun listArtifacts(repository: String, runId: Long, token: String): List<GitHubWorkflowArtifact> {
        require(repository.matches(Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))) { "Use owner/repository format." }
        require(runId > 0L) { "Invalid workflow run ID." }
        require(token.isNotBlank()) { "GitHub token is missing." }
        val url = "https://api.github.com/repos/$repository/actions/runs/$runId/artifacts"
            .toHttpUrl().newBuilder().addQueryParameter("per_page", "30").build()
        val request = Request.Builder().url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("Authorization", "Bearer $token").get().build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) error("GitHub rejected the token or its Actions read permission.")
            if (response.code == 404) error("Workflow run not found, or token cannot access it.")
            if (!response.isSuccessful) error("GitHub artifact lookup failed (HTTP ${response.code}).")
            val payload = response.body?.byteStream()?.use { readBounded(it, MAX_RESPONSE_BYTES) }
                ?: error("GitHub returned an empty response.")
            val items = JSONObject(payload).optJSONArray("artifacts")
                ?: error("GitHub response did not contain artifacts.")
            return (0 until items.length()).map { GitHubWorkflowArtifact.fromJson(items.getJSONObject(it)) }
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

    companion object { const val MAX_RESPONSE_BYTES = 64 * 1024 }
}
