package com.aihub.app

/** Bounded retry policy for provider responses received before streaming starts. */
object HttpRetryPolicy {
    const val MAX_RETRIES = 2
    private const val BASE_DELAY_MS = 1_000L
    private const val MAX_DELAY_MS = 30_000L

    fun retryDelayMillis(statusCode: Int, retryAfter: String?, retryNumber: Int): Long? {
        if (retryNumber !in 1..MAX_RETRIES) return null
        if (statusCode != 429 && statusCode !in 500..599) return null

        val serverDelay = retryAfter?.trim()?.toLongOrNull()?.let { seconds ->
            (seconds.coerceAtLeast(1L) * 1_000L).coerceAtMost(MAX_DELAY_MS)
        }
        if (serverDelay != null) return serverDelay

        val exponent = (retryNumber - 1).coerceAtMost(4)
        return (BASE_DELAY_MS * (1L shl exponent)).coerceAtMost(MAX_DELAY_MS)
    }
}
