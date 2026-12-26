package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TokenSaverTest {
    @Test
    fun normalizesWhitespaceWithoutChangingMeaningfulWords() {
        val actual = TokenSaver.optimizeInput("  Halo   dunia  \r\n\r\n\r\nBaris   kedua  ")
        assertEquals("Halo dunia", actual.substringBefore('\n'))
        assertEquals("Baris kedua", actual.substringAfterLast('\n'))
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
