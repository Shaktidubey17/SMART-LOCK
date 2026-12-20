package com.smartlock.app.security

import kotlin.math.min

/**
 * Progressive cooldown after repeated failed authentication.
 *
 * The first [freeAttempts] failures carry no delay. After that the delay doubles each time,
 * starting at 30 seconds and capped at 30 minutes.
 */
object ThrottlePolicy {

    const val MIN_FREE_ATTEMPTS = 3
    const val MAX_FREE_ATTEMPTS = 10
    const val DEFAULT_FREE_ATTEMPTS = 5

    private const val BASE_SECONDS = 30L
    private const val MAX_SECONDS = 30L * 60L
    private const val MAX_DOUBLINGS = 6

    fun cooldownMillis(failures: Int, freeAttempts: Int): Long {
        val over = failures - freeAttempts
        if (over <= 0) return 0L
        val seconds = BASE_SECONDS shl min(over - 1, MAX_DOUBLINGS)
        return min(seconds, MAX_SECONDS) * 1000L
    }

    fun clampFreeAttempts(value: Int): Int = value.coerceIn(MIN_FREE_ATTEMPTS, MAX_FREE_ATTEMPTS)
}
