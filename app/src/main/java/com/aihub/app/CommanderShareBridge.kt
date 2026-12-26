package com.aihub.app

object CommanderShareBridge {
    const val MAX_SHARED_CHARS = 4000

    fun sanitizeSharedText(raw: String?): String {
        val value = raw.orEmpty().trim()
        if (value.isEmpty()) return ""
        return value.take(MAX_SHARED_CHARS)
    }
}
