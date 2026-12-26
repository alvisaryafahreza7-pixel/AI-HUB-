package com.aihub.app

import android.content.Context
import android.content.Intent

/**
 * Narrow Termux bridge. Intentionally exposes no arbitrary executable or argument input.
 * The diagnostic runs in a visible Termux terminal session after the user taps the button.
 */
object TermuxCommandBridge {
    private const val TERMUX_PACKAGE = "com.termux"
    private const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    private const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    private const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    private const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    private const val EXTRA_RUNNER = "com.termux.RUN_COMMAND_RUNNER"
    private const val EXTRA_COMMAND_LABEL = "com.termux.RUN_COMMAND_COMMAND_LABEL"

    fun runIdentityCheck(context: Context): String {
        val intent = Intent(ACTION_RUN_COMMAND).apply {
            setClassName(TERMUX_PACKAGE, "com.termux.app.RunCommandService")
            putExtra(EXTRA_COMMAND_PATH, "/data/data/com.termux/files/usr/bin/id")
            putExtra(EXTRA_ARGUMENTS, emptyArray<String>())
            putExtra(EXTRA_WORKDIR, "/data/data/com.termux/files/home")
            putExtra(EXTRA_RUNNER, "terminal-session")
            putExtra(EXTRA_COMMAND_LABEL, "AI Hub read-only identity check")
        }
        return try {
            context.startService(intent)
            "Request sent to Termux. Check the visible Termux session for the result. If rejected, enable allow-external-apps in Termux and grant the Android RUN_COMMAND permission."
        } catch (e: SecurityException) {
            "Termux denied the request. Check the RUN_COMMAND permission and Termux external-app command setting."
        } catch (e: Exception) {
            "Could not start Termux command service: " + (e.message ?: "unknown error")
        }
    }
}
