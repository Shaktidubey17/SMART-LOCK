package com.smartlock.app.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternLogicTest {

    @Test
    fun shortPatternIsInvalid() {
        assertFalse(PatternLogic.isValid(listOf(0, 1, 2)))
    }

    @Test
    fun repeatedDotIsInvalid() {
        assertFalse(PatternLogic.isValid(listOf(0, 1, 1, 2)))
    }

    @Test
    fun outOfRangeDotIsInvalid() {
        assertFalse(PatternLogic.isValid(listOf(0, 1, 2, 9)))
    }

    @Test
    fun validPatternIsAccepted() {
        assertTrue(PatternLogic.isValid(listOf(0, 4, 8, 5)))
    }

    @Test
    fun encodeIsStable() {
        assertEquals("0-4-8-5", PatternLogic.encode(listOf(0, 4, 8, 5)))
    }

    @Test
    fun straightRowJumpReturnsMiddleDot() {
        // 0 -> 2 passes straight through dot 1.
        assertEquals(1, PatternLogic.intermediateDot(0, 2))
    }

    @Test
    fun diagonalJumpReturnsCentre() {
        // 0 -> 8 passes through the centre dot 4.
        assertEquals(4, PatternLogic.intermediateDot(0, 8))
    }

    @Test
    fun adjacentMoveHasNoIntermediate() {
        assertNull(PatternLogic.intermediateDot(0, 1))
    }

    @Test
    fun knightMoveHasNoIntermediate() {
        // 0 -> 5 is a knight's move and crosses no dot.
        assertNull(PatternLogic.intermediateDot(0, 5))
    }
}
