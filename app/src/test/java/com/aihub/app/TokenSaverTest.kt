package com.aihub.app

import org.junit.Assert.assertEquals
import org.junit.Test

class TokenSaverTest {
    @Test
    fun normalizesWhitespaceWithoutChangingMeaningfulWords() {
        assertEquals("Halo dunia\n\nBaris kedua", TokenSaver.optimizeInput("  Halo   dunia  \r\n\r\n\r\nBaris   kedua  "))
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
