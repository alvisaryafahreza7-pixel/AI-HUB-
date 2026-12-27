package com.aihub.app

import okhttp3.OkHttpClient
import okhttp3.Dns
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.InetAddress
import java.util.UUID
import java.util.concurrent.TimeUnit

data class A2AAgentSkill(val id: String, val name: String, val description: String)
data class A2AAgentCard(
    val name: String,
    val description: String,
    val endpoint: String,
    val protocolVersion: String,
    val supportsStreaming: Boolean,
    val skills: List<A2AAgentSkill>
)
data class A2ATaskResult(
    val taskId: String?,
    val state: String,
    val text: String
)

/** Minimal A2A 1.0 JSON-RPC client. Remote task submission is always an explicit UI action. */
object A2AClient {
    const val PROTOCOL_VERSION = "1.0"
    const val MAX_TASK_CHARS = 10_000
    const val MAX_RESPONSE_CHARS = 20_000
    private const val MAX_RESPONSE_BYTES = 1_048_576L

    private val http = OkHttpClient.Builder()
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val addresses = Dns.SYSTEM.lookup(hostname)
                val normalized = hostname.removePrefix("[").removeSuffix("]").lowercase()
                val explicitLoopback = normalized == "localhost" || normalized == "127.0.0.1" || normalized == "::1"
                require(explicitLoopback || addresses.none(::isNonPublicAddress)) {
                    "A2A host resolves to a private or reserved network address."
                }
                return addresses
            }
        })
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(70, TimeUnit.SECONDS)
        .build()

    fun normalizeHttpsUrl(raw: String): String? {
        val value = raw.trim()
        if (value.isBlank() || value.length > 2_048) return null
        return try {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            val localHost = host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "[::1]"
            val allowedSchemeAndHost =
                (scheme == "https" && !isNonPublicHost(host.orEmpty())) ||
                    (scheme == "http" && localHost)
            if (!uri.isAbsolute || host.isNullOrBlank() || uri.userInfo != null ||
                uri.rawQuery != null || uri.rawFragment != null || !allowedSchemeAndHost
            ) null else value
        } catch (_: Exception) { null }
    }

    /** Reject literal private/reserved IPs and local-only DNS suffixes for remote A2A endpoints. */
    private fun isNonPublicHost(rawHost: String): Boolean {
        val host = rawHost.removePrefix("[").removeSuffix("]").lowercase()
        if (host == "localhost" || host.endsWith(".localhost") ||
            host.endsWith(".local") || host.endsWith(".internal") ||
            host.endsWith(".home.arpa")
        ) return true

        if (host.matches(Regex("""[0-9]{1,3}([.][0-9]{1,3}){3}"""))) {
            val octets = host.split(".").map { it.toIntOrNull() ?: return true }
            if (octets.any { it !in 0..255 }) return true
            return isNonPublicIpv4(octets)
        }
        // Reject ambiguous numeric IPv4 spellings (for example 127.1 or integer-form IPs).
        if (host.matches(Regex("""[0-9.]+""")) || host.matches(Regex("""0x[0-9a-f]+"""))) return true

        if (host.contains(":")) {
            val bytes = InetAddress.getByName(host).address
            if (bytes.size == 4) return isNonPublicIpv4(bytes.map { it.toInt() and 0xff })
            if (bytes.size == 16) {
                val first = bytes[0].toInt() and 0xff
                if (first == 0xfc || first == 0xfd) return true // IPv6 unique-local
                if (bytes.take(10).all { it == 0.toByte() } &&
                    bytes[10] == 0xff.toByte() && bytes[11] == 0xff.toByte()
                ) return isNonPublicIpv4(bytes.takeLast(4).map { it.toInt() and 0xff })
            }
            val address = InetAddress.getByAddress(bytes)
            return address.isAnyLocalAddress || address.isLoopbackAddress ||
                address.isLinkLocalAddress || address.isSiteLocalAddress || address.isMulticastAddress
        }
        return false
    }

    private fun isNonPublicAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress || address.isLoopbackAddress ||
            address.isLinkLocalAddress || address.isSiteLocalAddress || address.isMulticastAddress
        ) return true
        val bytes = address.address
        if (bytes.size == 4) return isNonPublicIpv4(bytes.map { it.toInt() and 0xff })
        if (bytes.size == 16) {
            val first = bytes[0].toInt() and 0xff
            if (first == 0xfc || first == 0xfd) return true
            if (bytes.take(10).all { it == 0.toByte() } &&
                bytes[10] == 0xff.toByte() && bytes[11] == 0xff.toByte()
            ) return isNonPublicIpv4(bytes.takeLast(4).map { it.toInt() and 0xff })
        }
        return false
    }

    private fun isNonPublicIpv4(o: List<Int>): Boolean {
        val a = o[0]
        val b = o[1]
        val c = o[2]
        return a == 0 || a == 10 || a == 127 || a >= 224 ||
            (a == 169 && b == 254) ||
            (a == 172 && b in 16..31) ||
            (a == 192 && (b == 168 || (b == 0 && c == 0) || (b == 0 && c == 2))) ||
            (a == 100 && b in 64..127) ||
            (a == 198 && (b in 18..19 || (b == 51 && c == 100))) ||
            (a == 203 && b == 0 && c == 113)
    }

    fun parseAgentCard(json: JSONObject): A2AAgentCard {
        val name = json.optString("name").trim()
        require(name.isNotBlank()) { "Agent Card is missing a name." }
        val interfaces = json.optJSONArray("supportedInterfaces")
            ?: throw IllegalArgumentException("Agent Card does not declare supportedInterfaces.")
        var endpoint: String? = null
        var version: String? = null
        for (index in 0 until interfaces.length()) {
            val item = interfaces.optJSONObject(index) ?: continue
            if (!item.optString("protocolBinding").equals("JSONRPC", ignoreCase = true)) continue
            val candidateVersion = item.optString("protocolVersion")
            if (candidateVersion != PROTOCOL_VERSION) continue
            val candidateUrl = normalizeHttpsUrl(item.optString("url")) ?: continue
            endpoint = candidateUrl
            version = candidateVersion
            break
        }
        require(endpoint != null) { "Agent Card has no supported JSON-RPC A2A 1.0 endpoint." }
        val skills = mutableListOf<A2AAgentSkill>()
        val skillArray = json.optJSONArray("skills") ?: JSONArray()
        for (index in 0 until minOf(skillArray.length(), 50)) {
            val skill = skillArray.optJSONObject(index) ?: continue
            val id = skill.optString("id").take(128)
            val skillName = skill.optString("name").take(160)
            val description = skill.optString("description").take(500)
            if (skillName.isNotBlank()) skills += A2AAgentSkill(id, skillName, description)
        }
        val capabilities = json.optJSONObject("capabilities")
        return A2AAgentCard(
            name = name.take(160),
            description = json.optString("description").take(1_000),
            endpoint = endpoint,
            protocolVersion = version ?: PROTOCOL_VERSION,
            supportsStreaming = capabilities?.optBoolean("streaming", false) == true,
            skills = skills
        )
    }

    fun buildSendRequest(taskText: String, messageId: String = UUID.randomUUID().toString()): JSONObject {
        require(taskText.isNotBlank()) { "Task description is required." }
        require(taskText.length <= MAX_TASK_CHARS) { "Task is too long." }
        return JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", "SendMessage")
            .put("params", JSONObject().put("message", JSONObject()
                .put("messageId", messageId)
                .put("role", "ROLE_USER")
                .put("parts", JSONArray().put(JSONObject().put("text", taskText))))
            )
    }

    fun parseSendResponse(response: JSONObject): A2ATaskResult {
        val error = response.optJSONObject("error")
        require(error == null) { "Remote agent error: " + (error?.optString("message") ?: "unknown error") }
        val result = response.optJSONObject("result")
            ?: throw IllegalStateException("A2A response is missing result.")
        val message = result.optJSONObject("message")
        val task = result.optJSONObject("task")
        val status = task?.optJSONObject("status")
        val taskId = task?.optString("id")?.takeIf { it.isNotBlank() && it != "null" }
        val state = status?.optString("state")?.takeIf { it.isNotBlank() } ?: if (message != null) "MESSAGE_RECEIVED" else "UNKNOWN"
        val output = StringBuilder()
        if (message != null) appendParts(output, message.optJSONArray("parts"))
        if (status != null) appendParts(output, status.optJSONObject("message")?.optJSONArray("parts"))
        val artifacts = task?.optJSONArray("artifacts") ?: JSONArray()
        for (index in 0 until minOf(artifacts.length(), 20)) {
            appendParts(output, artifacts.optJSONObject(index)?.optJSONArray("parts"))
        }
        return A2ATaskResult(taskId, state, output.toString().take(MAX_RESPONSE_CHARS))
    }

    fun discover(agentCardUrl: String, bearerToken: String = ""): A2AAgentCard {
        val url = normalizeHttpsUrl(agentCardUrl) ?: throw IllegalArgumentException("Use HTTPS, or HTTP only for localhost.")
        return JSONObject(execute(url, bearerToken, null, "GET")).let(::parseAgentCard)
    }

    fun sendMessage(card: A2AAgentCard, bearerToken: String, taskText: String): A2ATaskResult {
        val payload = buildSendRequest(taskText)
        val response = execute(card.endpoint, bearerToken, payload.toString(), "POST")
        return parseSendResponse(JSONObject(response))
    }

    private fun execute(url: String, bearerToken: String, payload: String?, method: String): String {
        require(normalizeHttpsUrl(url) != null) { "A2A endpoint URL is invalid or insecure." }
        val builder = Request.Builder().url(url).header("Accept", "application/json")
        if (method == "GET") builder.get() else {
            builder.header("Content-Type", "application/json")
                .header("A2A-Version", PROTOCOL_VERSION)
                .post(payload.orEmpty().toRequestBody("application/json; charset=utf-8".toMediaType()))
        }
        if (bearerToken.isNotBlank()) builder.header("Authorization", "Bearer " + bearerToken)
        http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("A2A server returned HTTP " + response.code + ".")
            val body = response.body ?: throw IllegalStateException("A2A server returned an empty response.")
            require(body.contentLength() <= MAX_RESPONSE_BYTES || body.contentLength() == -1L) {
                "A2A response exceeds the 1 MiB safety limit."
            }
            val source = body.source()
            source.request(MAX_RESPONSE_BYTES + 1L)
            require(source.buffer.size <= MAX_RESPONSE_BYTES) { "A2A response exceeds the 1 MiB safety limit." }
            return source.readUtf8().take(MAX_RESPONSE_CHARS * 2)
        }
    }

    private fun appendParts(target: StringBuilder, parts: JSONArray?) {
        if (parts == null) return
        for (index in 0 until minOf(parts.length(), 100)) {
            val text = parts.optJSONObject(index)?.optString("text").orEmpty()
            if (text.isNotBlank()) {
                if (target.length >= MAX_RESPONSE_CHARS) return
                if (target.isNotEmpty()) target.append("\n")
                val remaining = (MAX_RESPONSE_CHARS - target.length).coerceAtLeast(0)
                if (remaining > 0) target.append(text.take(remaining))
            }
        }
    }
}
