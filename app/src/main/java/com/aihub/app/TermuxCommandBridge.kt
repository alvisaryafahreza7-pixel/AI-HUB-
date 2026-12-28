package com.aihub.app

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Narrow Termux bridge. It only runs a fixed, read-only identity diagnostic
 * after an explicit in-app tap and returns bounded stdout/stderr/exit status.
 */
object TermuxCommandBridge {
    private const val TERMUX_PACKAGE = "com.termux"
    private const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    private const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    private const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    private const val EXTRA_COMMAND_LABEL = "com.termux.RUN_COMMAND_COMMAND_LABEL"
    private const val EXTRA_PENDING_INTENT = "com.termux.RUN_COMMAND_PENDING_INTENT"
    private const val RESULT_BUNDLE = "result"
    private val nextId = AtomicInteger(1)
    private val callbacks = ConcurrentHashMap<Int, (String) -> Unit>()

    fun runIdentityCheck(context: Context, explicitlyApproved: Boolean, onResult: (String) -> Unit): String {
        DeviceIntegrationPolicy.authorizeReadOnlyDiagnostic(
            DeviceIntegrationPolicy.TERMUX_IDENTITY_CHECK,
            explicitlyApproved
        )?.let { return it }

        if (!isInstalled(context)) return "Termux is not installed."
        val executionId = nextId.getAndIncrement()
        callbacks[executionId] = onResult
        val resultIntent = Intent(context, TermuxCommandResultReceiver::class.java)
            .putExtra(TermuxCommandResultReceiver.EXTRA_EXECUTION_ID, executionId)
        val pendingFlags = PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_MUTABLE
        val resultPendingIntent = PendingIntent.getBroadcast(context, executionId, resultIntent, pendingFlags)

        val intent = Intent(ACTION_RUN_COMMAND).apply {
            setClassName(TERMUX_PACKAGE, "com.termux.app.RunCommandService")
            putExtra(EXTRA_COMMAND_PATH, "/data/data/com.termux/files/usr/bin/id")
            putExtra(EXTRA_ARGUMENTS, emptyArray<String>())
            putExtra(EXTRA_WORKDIR, "/data/data/com.termux/files/home")
            putExtra(EXTRA_BACKGROUND, true)
            putExtra(EXTRA_COMMAND_LABEL, "AI HUB read-only identity check")
            putExtra(EXTRA_PENDING_INTENT, resultPendingIntent)
        }
        return try {
            context.startService(intent)
            "Identity check sent to Termux. Waiting for its bounded result..."
        } catch (e: SecurityException) {
            callbacks.remove(executionId)
            resultPendingIntent.cancel()
            "Termux denied the request. Grant RUN_COMMAND permission and enable allow-external-apps in Termux."
        } catch (e: Exception) {
            callbacks.remove(executionId)
            resultPendingIntent.cancel()
            "Could not start Termux command service: " + (e.message ?: "unknown error")
        }
    }

    internal fun deliverResult(context: Context, intent: Intent) {
        val id = intent.getIntExtra(TermuxCommandResultReceiver.EXTRA_EXECUTION_ID, -1)
        val callback = callbacks.remove(id) ?: return
        val result = intent.getBundleExtra(RESULT_BUNDLE) ?: Bundle()
        val internalError = result.getInt("err", 0)
        val errorMessage = result.getString("errmsg").orEmpty()
        val stdout = result.getString("stdout").orEmpty().take(2_000)
        val stderr = result.getString("stderr").orEmpty().take(1_000)
        val exitCode = result.getInt("exitCode", -1)
        val message = when {
            internalError != 0 -> "Termux could not execute the request (error $internalError): ${errorMessage.take(800)}"
            exitCode == 0 -> "Termux diagnostic succeeded (exit 0): ${stdout.ifBlank { "No output returned." }}"
            else -> "Termux diagnostic failed (exit $exitCode). stdout: ${stdout.ifBlank { "—" }} stderr: ${stderr.ifBlank { "—" }}"
        }
        callback(message)
    }

    private fun isInstalled(context: Context): Boolean = try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
        true
    } catch (_: Exception) {
        false
    }
}

class TermuxCommandResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        TermuxCommandBridge.deliverResult(context, intent)
    }

    companion object {
        const val EXTRA_EXECUTION_ID = "aihub.termux.EXECUTION_ID"
    }
}
