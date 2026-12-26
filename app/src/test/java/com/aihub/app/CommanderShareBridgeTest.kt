package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Test

class CommanderShareBridgeTest {
    @Test
    fun trimsSharedText() {
        assertEquals("Review this plan", CommanderShareBridge.sanitizeSharedText("  Review this plan  "))
    }

    @Test
    fun emptyInputStaysEmpty() {
        assertEquals("", CommanderShareBridge.sanitizeSharedText("  "))
        assertEquals("", CommanderShareBridge.sanitizeSharedText(null))
    }

    @Test
    fun sharedTextIsBounded() {
        val result = CommanderShareBridge.sanitizeSharedText("x".repeat(5000))
        assertEquals(CommanderShareBridge.MAX_SHARED_CHARS, result.length)
    }
}
