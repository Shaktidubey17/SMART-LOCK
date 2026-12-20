package com.smartlock.app.security

/**
 * Matches a recognised spoken passphrase against the registered one.
 *
 * Important limitation: this checks the WORDS that a speech recogniser returned. It does not
 * verify who is speaking. Voice Lock is therefore never used alone; it always sits beside the
 * PIN or fingerprint as a convenience factor.
 *
 * Replay: a recording of the passphrase would produce the same words. The app mitigates this
 * by requiring the user to speak it live through the recogniser (no file input is accepted),
 * by limiting attempts through the shared failure counter, and by requiring a PIN or biometric
 * fallback. It does not claim to defeat a determined replay attack.
 */
object VoiceMatcher {

    const val MIN_WORDS = 2
    const val MAX_WORDS = 6
    const val ENROLLMENT_SAMPLES = 3

    /** Lower-case, remove punctuation, collapse whitespace. */
    fun normalise(text: String): String =
        text.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    /** A passphrase must be 2–6 words so it is distinctive but not impossible to say. */
    fun isAcceptablePassphrase(text: String): Boolean {
        val words = normalise(text).split(" ").filter { it.isNotEmpty() }
        return words.size in MIN_WORDS..MAX_WORDS
    }

    /** During enrolment, all recorded samples must normalise to the same phrase. */
    fun samplesAgree(samples: List<String>): Boolean {
        if (samples.size < ENROLLMENT_SAMPLES) return false
        val first = normalise(samples.first())
        return first.isNotEmpty() && samples.all { normalise(it) == first }
    }

    fun matches(recognised: String, registered: String): Boolean =
        normalise(recognised).isNotEmpty() && normalise(recognised) == normalise(registered)
}
