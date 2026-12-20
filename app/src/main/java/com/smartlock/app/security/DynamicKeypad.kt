package com.smartlock.app.security

import java.security.SecureRandom

/**
 * Layout rules for the Dynamic PIN keypad.
 *
 * The keypad is a 3-column x 4-row grid = 12 cells. It holds every digit 0-9 once, plus two
 * extra cells that duplicate randomly chosen digits. Each cell is a position on screen; the
 * value of a cell is the digit it enters. Because every digit appears at least once, the user
 * can always tap any visible copy of the digit they need.
 *
 * The layout is regenerated (shuffled) after every accepted digit.
 */
object DynamicKeypad {

    const val COLUMNS = 3
    const val ROWS = 4
    const val CELLS = COLUMNS * ROWS
    const val DUPLICATE_CELLS = CELLS - 10
    const val PIN_LENGTH = 4

    /** Returns a fresh shuffled layout of 12 digit values. Uses a cryptographic RNG. */
    fun generate(random: SecureRandom = SecureRandom()): List<Int> {
        val cells = MutableList(10) { it }
        repeat(DUPLICATE_CELLS) { cells.add(random.nextInt(10)) }
        // Fisher-Yates shuffle with the secure RNG.
        for (i in cells.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = cells[i]
            cells[i] = cells[j]
            cells[j] = tmp
        }
        return cells
    }

    /** True if the layout has 12 cells and every digit 0-9 appears at least once. */
    fun isValidLayout(layout: List<Int>): Boolean =
        layout.size == CELLS &&
            layout.all { it in 0..9 } &&
            (0..9).all { digit -> layout.contains(digit) }

    /** Returns the digit at a cell index, or null if the index is out of range. */
    fun digitAt(layout: List<Int>, cellIndex: Int): Int? = layout.getOrNull(cellIndex)
}
