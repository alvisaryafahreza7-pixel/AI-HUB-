package com.aihub.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecretStore(context: Context) {
    private val appContext = context.applicationContext
    private val alias = "aihub_provider_key"

    private fun safeNamespace(namespace: String): String =
        namespace.filter { it.isLetterOrDigit() || it == '_' }.take(32).ifBlank { "default" }

    private fun preferences(namespace: String) =
        appContext.getSharedPreferences("secure_" + safeNamespace(namespace), Context.MODE_PRIVATE)

    private fun key(namespace: String): SecretKey {
        val keyAlias = if (namespace == "provider") alias else "aihub_" + safeNamespace(namespace)
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(keyAlias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build())
        return generator.generateKey()
    }

    fun save(value: String) = saveSecret("provider", value)
    fun read(): String = readSecret("provider")

    fun saveSecret(namespace: String, value: String) {
        val safe = safeNamespace(namespace)
        val prefs = preferences(safe)
        if (value.isBlank()) {
            prefs.edit().remove("cipher").remove("iv").apply()
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(safe))
        prefs.edit()
            .putString("cipher", Base64.encodeToString(cipher.doFinal(value.toByteArray()), Base64.NO_WRAP))
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    fun readSecret(namespace: String): String = try {
        val safe = safeNamespace(namespace)
        val prefs = preferences(safe)
        val encrypted = prefs.getString("cipher", null) ?: return ""
        val iv = Base64.decode(prefs.getString("iv", null), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(safe), GCMParameterSpec(128, iv))
        String(cipher.doFinal(Base64.decode(encrypted, Base64.NO_WRAP)))
    } catch (_: Exception) { "" }
}
