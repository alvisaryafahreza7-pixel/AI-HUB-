package com.aihub.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class CloudCapability { OAUTH_APPS, SERVERLESS_COMPUTE, CONTAINER_COMPUTE, CI_CD, FILE_STORAGE, DATABASE, AI_INFERENCE, REMOTE_MCP }

data class CloudProvider(
    val id: String,
    val name: String,
    val capabilities: Set<CloudCapability>,
    val requiresExternalAccount: Boolean = true,
    val supportsOnDemand: Boolean = true
)

object CloudProviderRegistry {
    val providers = listOf(
        CloudProvider("composio", "Composio", setOf(CloudCapability.OAUTH_APPS)),
        CloudProvider("cloudflare", "Cloudflare Workers", setOf(CloudCapability.SERVERLESS_COMPUTE)),
        CloudProvider("google_cloud_run", "Google Cloud Run", setOf(CloudCapability.CONTAINER_COMPUTE)),
        CloudProvider("aws", "AWS", setOf(CloudCapability.CONTAINER_COMPUTE, CloudCapability.FILE_STORAGE, CloudCapability.DATABASE)),
        CloudProvider("github_actions", "GitHub Actions", setOf(CloudCapability.CI_CD)),
        CloudProvider("google_drive", "Google Drive", setOf(CloudCapability.FILE_STORAGE)),
        CloudProvider("microsoft_graph", "Microsoft OneDrive", setOf(CloudCapability.FILE_STORAGE)),
        CloudProvider("dropbox", "Dropbox", setOf(CloudCapability.FILE_STORAGE)),
        CloudProvider("supabase", "Supabase", setOf(CloudCapability.DATABASE)),
        CloudProvider("firebase", "Firebase", setOf(CloudCapability.DATABASE)),
        CloudProvider("ai_gateway", "OpenAI-compatible AI Gateway", setOf(CloudCapability.AI_INFERENCE)),
        CloudProvider("remote_mcp", "Remote MCP", setOf(CloudCapability.REMOTE_MCP))
    )

    fun find(id: String): CloudProvider? = providers.firstOrNull { it.id == id }
    fun supporting(capability: CloudCapability): List<CloudProvider> =
        providers.filter { capability in it.capabilities }
}

class CloudCredentialVault(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("cloud_vault_ciphertext", Context.MODE_PRIVATE)
    private val alias = "aihub_cloud_vault_v1"
    private val transformation = "AES/GCM/NoPadding"

    @Synchronized fun put(providerId: String, secret: String) {
        require(CloudProviderRegistry.find(providerId) != null) { "Unknown provider" }
        require(secret.isNotBlank()) { "Credential cannot be empty" }
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(secret.toByteArray(Charsets.UTF_8))
        val payload = JSONObject()
            .put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .put("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
        check(prefs.edit().putString(providerId, payload.toString()).commit()) { "Could not persist encrypted credential" }
    }

    @Synchronized fun get(providerId: String): String? {
        val raw = prefs.getString(providerId, null) ?: return null
        val payload = JSONObject(raw)
        val iv = Base64.decode(payload.getString("iv"), Base64.NO_WRAP)
        val encrypted = Base64.decode(payload.getString("data"), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    @Synchronized fun remove(providerId: String) {
        check(prefs.edit().remove(providerId).commit()) { "Could not remove credential" }
    }

    fun isConnected(providerId: String): Boolean = prefs.contains(providerId)

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

enum class CloudTaskState { QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELLED }

data class CloudTask(
    val id: String,
    val providerId: String,
    val operation: String,
    val state: CloudTaskState,
    val createdAt: Long,
    val requiresCostApproval: Boolean,
    val costApproved: Boolean = false,
    val resultSummary: String = ""
) {
    fun mayExecute(): Boolean =
        state == CloudTaskState.QUEUED && (!requiresCostApproval || costApproved)
}

/** Local task ledger only. Provider execution is deliberately delegated to explicit adapters. */
class CloudTaskLedger(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("cloud_task_ledger", Context.MODE_PRIVATE)

    @Synchronized fun add(task: CloudTask) {
        require(CloudProviderRegistry.find(task.providerId) != null) { "Unknown provider" }
        val all = readAll().filterNot { it.id == task.id } + task
        val json = JSONArray()
        all.takeLast(100).forEach { item ->
            json.put(JSONObject().put("id", item.id).put("provider", item.providerId)
                .put("operation", item.operation).put("state", item.state.name)
                .put("created", item.createdAt).put("costApproval", item.requiresCostApproval)
                .put("approved", item.costApproved).put("result", item.resultSummary.take(500)))
        }
        check(prefs.edit().putString("tasks", json.toString()).commit())
    }

    @Synchronized fun all(): List<CloudTask> = readAll()

    private fun readAll(): List<CloudTask> {
        val raw = prefs.getString("tasks", null) ?: return emptyList()
        val json = JSONArray(raw)
        return (0 until json.length()).mapNotNull { index ->
            runCatching {
                val item = json.getJSONObject(index)
                CloudTask(
                    item.getString("id"), item.getString("provider"), item.getString("operation"),
                    CloudTaskState.valueOf(item.getString("state")), item.getLong("created"),
                    item.getBoolean("costApproval"), item.getBoolean("approved"), item.optString("result")
                )
            }.getOrNull()
        }
    }
}

object CloudExecutionPolicy {
    const val MAX_TASKS_RETAINED = 100
    const val MAX_RESULT_SUMMARY_CHARS = 500

    fun canStart(task: CloudTask, hasCredential: Boolean): Boolean =
        task.mayExecute() && hasCredential && CloudProviderRegistry.find(task.providerId) != null
}
