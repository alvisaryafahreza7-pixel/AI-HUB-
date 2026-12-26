package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class AndroidFeatureBridgeTest {
    @Test
    fun addsHttpsToPlainDomain() {
        assertEquals("https://example.com", AndroidFeatureBridge.normalizeWebUrl("example.com"))
    }

    @Test
    fun preservesHttpsAddress() {
        assertEquals("https://example.com/docs", AndroidFeatureBridge.normalizeWebUrl("https://example.com/docs"))
    }

    @Test
    fun rejectsUnsafeSchemes() {
        try {
            AndroidFeatureBridge.normalizeWebUrl("javascript:alert(1)")
            fail("Unsafe scheme must be rejected")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun rejectsCredentialsInUrl() {
        try {
            AndroidFeatureBridge.normalizeWebUrl("https://user:pass@example.com")
            fail("Embedded credentials must be rejected")
        } catch (_: IllegalArgumentException) {
        }
    }
}
