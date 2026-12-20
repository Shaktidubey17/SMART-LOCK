package com.smartlock.app.security

/**
 * Rules for the 3×3 pattern. Dots are numbered 0..8 in row-major order:
 *
 *   0 1 2
 *   3 4 5
 *   6 7 8
 *
 * A pattern is an ordered sequence of distinct dots. A dot may not be visited twice.
 */
object PatternLogic {

    const val DOTS = 9
    const val MIN_LENGTH = 4

    /** Returns true if the sequence is a valid pattern (distinct, in range, long enough). */
    fun isValid(sequence: List<Int>): Boolean =
        sequence.size >= MIN_LENGTH &&
            sequence.all { it in 0 until DOTS } &&
            sequence.distinct().size == sequence.size

    /** Canonical string form used for hashing, e.g. "0-1-2-5". */
    fun encode(sequence: List<Int>): String = sequence.joinToString(separator = "-")

    /**
     * Returns the dot that lies on the straight segment between [from] and [to] (exclusive),
     * if any. Android's pattern lock "jumps over" an unvisited dot when the path passes through
     * it, so the user does not have to tap every dot. Returns null when there is no such dot.
     */
    fun intermediateDot(from: Int, to: Int): Int? {
        val fr = from / 3
        val fc = from % 3
        val tr = to / 3
        val tc = to % 3
        val dr = tr - fr
        val dc = tc - fc
        // Knight-like moves and adjacent moves have no intermediate dot.
        if (kotlin.math.abs(dr) == 2 || kotlin.math.abs(dc) == 2) {
            val midR = fr + dr / 2
            val midC = fc + dc / 2
            val straightRow = dr == 0 && kotlin.math.abs(dc) == 2
            val straightCol = dc == 0 && kotlin.math.abs(dr) == 2
            val diagonal = kotlin.math.abs(dr) == 2 && kotlin.math.abs(dc) == 2
            if (straightRow || straightCol || diagonal) return midR * 3 + midC
        }
        return null
    }
}
