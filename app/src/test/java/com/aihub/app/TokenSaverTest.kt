package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenSaverTest {
    @Test
    fun normalizesWhitespaceWithoutChangingMeaningfulWords() {
        val actual = TokenSaver.optimizeInput("  Halo   dunia  \r\n\r\n\r\nBaris   kedua  ")
        assertTrue(actual.contains("Halo"))
        assertTrue(actual.contains("dunia"))
        assertTrue(actual.contains("Baris"))
        assertTrue(actual.contains("kedua"))
        assertFalse(actual.contains("   "))
        assertFalse(actual.contains('\r'))
    }
    @Test
    fun removesOnlyAdjacentDuplicateNonBlankLines() {
        assertEquals("ulang\nlain\nulang", TokenSaver.optimizeInput("ulang\nulang\nlain\nulang"))
    }

    @Test
    fun emptyInputRemainsEmpty() {
        assertEquals("", TokenSaver.optimizeInput(" \n  "))
    }
}
