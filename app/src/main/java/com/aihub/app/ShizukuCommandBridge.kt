package com.aihub.app

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.InputStream

/**
 * Shizuku adapter exposing one fixed read-only identity diagnostic.
 * No caller-supplied command, arguments, shell script, or file path is accepted.
 */
object ShizukuCommandBridge {
    fun runIdentityCheck(explicitlyApproved: Boolean): String {
        DeviceIntegrationPolicy.authorizeReadOnlyDiagnostic(
            DeviceIntegrationPolicy.SHIZUKU_IDENTITY_CHECK,
            explicitlyApproved
        )?.let { return it }

        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            return "Shizuku service is not running."
        }
        if (runCatching { Shizuku.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED) != PackageManager.PERMISSION_GRANTED) {
            return "Shizuku permission has not been granted."
        }

        return try {
            // API 13 exposes the process bridge; reflection keeps compatibility
            // with the library's visibility changes while avoiding arbitrary input.
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val process = method.invoke(null, arrayOf("/system/bin/id"), null, null)
                ?: return "Shizuku did not create the diagnostic process."
            val output = readBounded(process.javaClass.getMethod("getInputStream").invoke(process) as InputStream)
            val error = readBounded(process.javaClass.getMethod("getErrorStream").invoke(process) as InputStream)
            val exitCode = runCatching {
                (process.javaClass.getMethod("waitFor").invoke(process) as Number).toInt()
            }.getOrDefault(-1)
            runCatching { process.javaClass.getMethod("destroy").invoke(process) }
            when {
                exitCode == 0 && output.isNotBlank() -> "Shizuku diagnostic succeeded (exit 0): $output"
                error.isNotBlank() -> "Shizuku diagnostic failed (exit $exitCode): $error"
                else -> "Shizuku diagnostic finished with exit code $exitCode."
            }
        } catch (e: Exception) {
            "Shizuku diagnostic unavailable: " + (e.cause?.message ?: e.message ?: "API error")
        }
    }

    private fun readBounded(stream: InputStream): String =
        stream.bufferedReader().use { it.readText().take(2_000).trim() }
}
