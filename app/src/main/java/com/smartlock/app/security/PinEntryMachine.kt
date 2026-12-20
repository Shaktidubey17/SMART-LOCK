package com.smartlock.app.security

import java.security.SecureRandom

/**
 * Pure state machine for one PIN entry attempt on the dynamic keypad.
 *
 * Rules:
 * - Each tap on a cell records that cell's digit and advances to the next PIN box.
 * - After every accepted digit the keypad is reshuffled (new layout).
 * - Taps are ignored while [busy] is true (animation or verification in progress), which
 *   prevents accidental double-taps.
 * - When [DynamicKeypad.PIN_LENGTH] digits have been entered the attempt is complete and the
 *   caller decides whether it matches (see [Attempt.Complete]).
 */
class PinEntryMachine(
    private val random: SecureRandom = SecureRandom(),
    initialLayout: List<Int> = DynamicKeypad.generate(random)
) {
    var layout: List<Int> = initialLayout
        private set

    private val entered = mutableListOf<Int>()

    var busy: Boolean = false
        private set

    val enteredDigits: List<Int> get() = entered.toList()
    val isComplete: Boolean get() = entered.size == DynamicKeypad.PIN_LENGTH

    sealed class Attempt {
        /** The tap was ignored (busy, or the attempt is already complete). */
        object Ignored : Attempt()

        /** A digit was accepted; the keypad has been reshuffled. */
        data class Accepted(val digit: Int, val remaining: Int) : Attempt()

        /** The final digit was accepted; the full entry is ready to verify. */
        data class Complete(val pin: String) : Attempt()
    }

    /** Handles a tap on a cell. [cellIndex] is 0-based in row-major order (0..11). */
    fun tap(cellIndex: Int): Attempt {
        if (busy || isComplete) return Attempt.Ignored
        val digit = DynamicKeypad.digitAt(layout, cellIndex) ?: return Attempt.Ignored
        entered.add(digit)

        if (isComplete) {
            busy = true
            return Attempt.Complete(entered.joinToString(separator = ""))
        }

        layout = DynamicKeypad.generate(random)
        return Attempt.Accepted(digit, DynamicKeypad.PIN_LENGTH - entered.size)
    }

    /** Removes the last entered digit. The keypad is reshuffled as with any accepted digit. */
    fun delete(): Boolean {
        if (busy || entered.isEmpty()) return false
        entered.removeAt(entered.lastIndex)
        layout = DynamicKeypad.generate(random)
        return true
    }

    /** Clears all entered digits. */
    fun clear() {
        if (busy) return
        entered.clear()
        layout = DynamicKeypad.generate(random)
    }

    /** Marks the machine busy while the caller verifies, so no further taps are accepted. */
    fun setBusy(value: Boolean) {
        busy = value
    }

    /** Resets the machine for the next attempt, with a new layout. */
    fun reset() {
        entered.clear()
        busy = false
        layout = DynamicKeypad.generate(random)
    }
}
