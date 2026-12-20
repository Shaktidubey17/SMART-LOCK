package com.smartlock.app.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceMatcherTest {

    @Test
    fun normaliseIgnoresCaseAndPunctuation() {
        assertEquals("open the vault", VoiceMatcher.normalise("  Open, THE vault!  "))
    }

    @Test
    fun matchingIgnoresCaseAndPunctuation() {
        assertTrue(VoiceMatcher.matches("Blue Lake.", "blue lake"))
    }

    @Test
    fun differentWordsDoNotMatch() {
        assertFalse(VoiceMatcher.matches("blue river", "blue lake"))
    }

    @Test
    fun emptyRecognitionNeverMatches() {
        assertFalse(VoiceMatcher.matches("   ", "   "))
    }

    @Test
    fun passphraseLengthIsEnforced() {
        assertFalse(VoiceMatcher.isAcceptablePassphrase("hi"))
        assertTrue(VoiceMatcher.isAcceptablePassphrase("blue lake morning"))
        assertFalse(VoiceMatcher.isAcceptablePassphrase("one two three four five six seven"))
    }

    @Test
    fun enrolmentRequiresAgreeingSamples() {
        assertTrue(VoiceMatcher.samplesAgree(listOf("blue lake", "Blue lake.", "blue lake")))
        assertFalse(VoiceMatcher.samplesAgree(listOf("blue lake", "blue river", "blue lake")))
    }

    @Test
    fun enrolmentNeedsAllSamples() {
        assertFalse(VoiceMatcher.samplesAgree(listOf("blue lake", "blue lake")))
    }
}
