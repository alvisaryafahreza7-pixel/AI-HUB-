package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HttpRetryPolicyTest {
    @Test fun retriesRateLimitWithBoundedExponentialBackoff() {
        assertEquals(1_000L, HttpRetryPolicy.retryDelayMillis(429, null, 1))
        assertEquals(2_000L, HttpRetryPolicy.retryDelayMillis(429, null, 2))
        assertNull(HttpRetryPolicy.retryDelayMillis(429, null, 3))
    }

    @Test fun honorsRetryAfterSecondsButCapsWait() {
        assertEquals(5_000L, HttpRetryPolicy.retryDelayMillis(429, "5", 1))
        assertEquals(30_000L, HttpRetryPolicy.retryDelayMillis(503, "120", 1))
    }

    @Test fun clampsVeryLargeRetryAfterWithoutOverflow() {
        assertEquals(30_000L, HttpRetryPolicy.retryDelayMillis(429, "999999999999999999999999", 1))
    }

    @Test fun retriesTransientServerErrors() {
        assertEquals(1_000L, HttpRetryPolicy.retryDelayMillis(503, null, 1))
        assertNull(HttpRetryPolicy.retryDelayMillis(400, null, 1))
        assertNull(HttpRetryPolicy.retryDelayMillis(401, null, 1))
    }
}
