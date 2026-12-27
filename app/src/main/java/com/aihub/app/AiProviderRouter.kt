package com.aihub.app

import java.net.URI

data class AiProviderEndpoint(
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String
)

/** Validates and orders OpenAI-compatible providers without exposing credentials in UI state. */
object AiProviderRouter {
    const val DEFAULT_BASE_URL = "https://ai-gateway.kilo.ai/api/v1"
    const val MAX_BASE_URL_CHARS = 512

    fun normalizeBaseUrl(raw: String): String? {
        val value = raw.trim().trimEnd('/')
        if (value.isBlank() || value.length > MAX_BASE_URL_CHARS) return null
        return try {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            val localHost = host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "[::1]"
            if (!uri.isAbsolute || host.isNullOrBlank() || uri.userInfo != null ||
                uri.rawQuery != null || uri.rawFragment != null ||
                (scheme != "https" && !(scheme == "http" && localHost)) ||
                uri.path.endsWith("/chat/completions") || uri.path.endsWith("/models")
            ) null else value
        } catch (_: Exception) {
            null
        }
    }

    fun candidates(primary: AiProviderEndpoint, fallback: AiProviderEndpoint?): List<AiProviderEndpoint> {
        val configured = listOfNotNull(primary, fallback)
        val accepted = configured.filter { provider ->
            normalizeBaseUrl(provider.baseUrl) != null &&
                provider.apiKey.isNotBlank() &&
                provider.model.isNotBlank()
        }
        return accepted.distinctBy { normalizeBaseUrl(it.baseUrl) + "|" + it.model + "|" + it.apiKey }
            .map { it.copy(baseUrl = normalizeBaseUrl(it.baseUrl)!!) }
            .take(2)
    }
}
