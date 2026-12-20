package com.smartlock.app.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class DynamicKeypadTest {

    @Test
    fun generatedLayoutHasTwelveCellsAndEveryDigit() {
        repeat(500) {
            val layout = DynamicKeypad.generate(SecureRandom())
            assertTrue("layout must be valid: $layout", DynamicKeypad.isValidLayout(layout))
        }
    }

    @Test
    fun layoutHasExactlyTwoDuplicateCells() {
        repeat(200) {
            val layout = DynamicKeypad.generate()
            val duplicates = layout.groupingBy { it }.eachCount().values.sumOf { count -> count - 1 }
            assertEquals(2, duplicates)
        }
    }

    @Test
    fun layoutChangesBetweenGenerations() {
        val first = DynamicKeypad.generate()
        var differs = false
        repeat(20) {
            if (DynamicKeypad.generate() != first) differs = true
        }
        assertTrue("keypad should be shuffled, not fixed", differs)
    }

    @Test
    fun rejectsLayoutMissingADigit() {
        val layout = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 8, 8, 8)
        assertFalse(DynamicKeypad.isValidLayout(layout))
    }

    @Test
    fun rejectsWrongSize() {
        assertFalse(DynamicKeypad.isValidLayout(listOf(0, 1, 2)))
    }

    @Test
    fun digitAtReturnsNullOutOfRange() {
        assertEquals(null, DynamicKeypad.digitAt(List(12) { it % 10 }, 12))
    }
}
