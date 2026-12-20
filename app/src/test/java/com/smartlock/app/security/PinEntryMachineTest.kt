package com.smartlock.app.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class PinEntryMachineTest {

    private fun cellFor(layout: List<Int>, digit: Int): Int {
        // Pick the first cell that shows the digit. Duplicates are checked separately below.
        return layout.indexOf(digit).also { check(it >= 0) { "digit $digit missing from layout" } }
    }

    @Test
    fun enteringPinReturnsCompleteAttempt() {
        val machine = PinEntryMachine(SecureRandom(), initialLayout = listOf(9, 0, 8, 7, 1, 2, 3, 4, 5, 6, 0, 9))
        var last: PinEntryMachine.Attempt? = null
        for (digit in listOf(9, 0, 8, 7)) {
            last = machine.tap(cellFor(machine.layout, digit))
        }
        assertTrue(last is PinEntryMachine.Attempt.Complete)
        assertEquals("9087", (last as PinEntryMachine.Attempt.Complete).pin)
    }

    @Test
    fun keypadReshufflesAfterEveryAcceptedDigit() {
        val machine = PinEntryMachine(SecureRandom())
        var previous = machine.layout
        var changes = 0
        repeat(3) {
            machine.tap(0)
            if (machine.layout != previous) changes++
            previous = machine.layout
        }
        assertTrue("layout should change after accepted digits", changes >= 2)
    }

    @Test
    fun anyVisibleCopyOfADigitIsAccepted() {
        // Force a layout where 9 appears twice and check both positions are accepted.
        val layout = listOf(9, 2, 9, 0, 5, 1, 8, 3, 7, 4, 6, 0)
        val machine = PinEntryMachine(SecureRandom(), initialLayout = layout)
        val first = machine.tap(0)
        assertTrue(first is PinEntryMachine.Attempt.Accepted)
        assertEquals(9, (first as PinEntryMachine.Attempt.Accepted).digit)

        val machine2 = PinEntryMachine(SecureRandom(), initialLayout = layout)
        val second = machine2.tap(2)
        assertEquals(9, (second as PinEntryMachine.Attempt.Accepted).digit)
    }

    @Test
    fun tapsAreIgnoredWhileBusy() {
        val machine = PinEntryMachine(SecureRandom(), initialLayout = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 0, 1))
        machine.setBusy(true)
        assertEquals(PinEntryMachine.Attempt.Ignored, machine.tap(0))
        assertTrue(machine.enteredDigits.isEmpty())
    }

    @Test
    fun deleteRemovesLastDigit() {
        val machine = PinEntryMachine(SecureRandom(), initialLayout = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 0, 1))
        machine.tap(0)
        machine.tap(0)
        assertTrue(machine.delete())
        assertEquals(1, machine.enteredDigits.size)
    }

    @Test
    fun clearEmptiesEnteredDigits() {
        val machine = PinEntryMachine(SecureRandom(), initialLayout = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 0, 1))
        machine.tap(0)
        machine.clear()
        assertFalse(machine.isComplete)
        assertTrue(machine.enteredDigits.isEmpty())
    }

    @Test
    fun outOfRangeTapIsIgnored() {
        val machine = PinEntryMachine(SecureRandom(), initialLayout = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 0, 1))
        assertEquals(PinEntryMachine.Attempt.Ignored, machine.tap(40))
    }
}
