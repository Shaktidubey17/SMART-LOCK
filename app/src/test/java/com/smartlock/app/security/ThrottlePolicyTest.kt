package com.smartlock.app.security

import org.junit.Assert.assertEquals
import org.junit.Test

class ThrottlePolicyTest {

    @Test
    fun noCooldownWithinFreeAttempts() {
        for (failures in 0..5) {
            assertEquals(0L, ThrottlePolicy.cooldownMillis(failures, freeAttempts = 5))
        }
    }

    @Test
    fun firstCooldownIsThirtySeconds() {
        assertEquals(30_000L, ThrottlePolicy.cooldownMillis(6, freeAttempts = 5))
    }

    @Test
    fun cooldownDoublesEachFailure() {
        assertEquals(60_000L, ThrottlePolicy.cooldownMillis(7, freeAttempts = 5))
        assertEquals(120_000L, ThrottlePolicy.cooldownMillis(8, freeAttempts = 5))
        assertEquals(240_000L, ThrottlePolicy.cooldownMillis(9, freeAttempts = 5))
    }

    @Test
    fun cooldownIsCappedAtThirtyMinutes() {
        assertEquals(30L * 60L * 1000L, ThrottlePolicy.cooldownMillis(100, freeAttempts = 3))
    }

    @Test
    fun clampKeepsFreeAttemptsInRange() {
        assertEquals(ThrottlePolicy.MIN_FREE_ATTEMPTS, ThrottlePolicy.clampFreeAttempts(0))
        assertEquals(ThrottlePolicy.MAX_FREE_ATTEMPTS, ThrottlePolicy.clampFreeAttempts(99))
        assertEquals(5, ThrottlePolicy.clampFreeAttempts(5))
    }
}
