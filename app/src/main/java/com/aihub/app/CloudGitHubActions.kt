package com.aihub.app

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GitHubWorkflowDispatchResult(val accepted: Boolean, val message: String)

interface GitHubActionsTransport {
    fun dispatch(repository: String, workflowFile: String, branch: String, token: String): GitHubWorkflowDispatchResult
}

/** Explicit, on-demand dispatch only. No polling loop or background worker is created. */
class OkHttpGitHubActionsTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()
) : GitHubActionsTransport {
    override fun dispatch(
        repository: String,
        workflowFile: String,
        branch: String,
        token: String
    ): GitHubWorkflowDispatchResult {
        require(repository.matches(Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))) { "Use owner/repository format." }
        require(workflowFile.matches(Regex("[A-Za-z0-9_.-]+\\.yml"))) { "Invalid workflow filename." }
        require(branch.matches(Regex("[A-Za-z0-9_./-]{1,100}"))) { "Invalid branch name." }
        require(token.isNotBlank()) { "GitHub token is missing." }

        val url = "https://api.github.com/repos/$repository/actions/workflows/$workflowFile/dispatches"
        val body = JSONObject().put("ref", branch).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("Authorization", "Bearer $token")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val detail = response.body?.string()?.take(2048).orEmpty()
            return when (response.code) {
                204 -> GitHubWorkflowDispatchResult(true, "GitHub accepted the workflow dispatch. Check Actions for its run status.")
                401, 403 -> GitHubWorkflowDispatchResult(false, "GitHub rejected the token or its Actions permission (HTTP ${response.code}).")
                404 -> GitHubWorkflowDispatchResult(false, "Repository or workflow was not found, or the token cannot access it (HTTP 404).")
                else -> GitHubWorkflowDispatchResult(false, "GitHub workflow dispatch failed (HTTP ${response.code}). " + detail.take(500))
            }
        }
    }
}

object GitHubActionsPolicy {
    fun mayDispatch(repository: String, workflowFile: String, branch: String, tokenAvailable: Boolean): Boolean =
        tokenAvailable &&
            repository.matches(Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")) &&
            workflowFile.matches(Regex("[A-Za-z0-9_.-]+\\.yml")) &&
            branch.matches(Regex("[A-Za-z0-9_./-]{1,100}"))
}
