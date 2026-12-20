package com.smartlock.app.data

import com.smartlock.app.security.PatternLogic
import com.smartlock.app.security.SecretHasher
import com.smartlock.app.security.SignatureMatcher
import com.smartlock.app.security.ThrottlePolicy
import com.smartlock.app.security.VoiceMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Single entry point for every authentication secret and for the shared failed-attempt counter.
 *
 * Hashing (PBKDF2) runs on Dispatchers.Default so the UI thread is never blocked.
 * Methods return booleans or null; they never throw for normal wrong input or missing data.
 */
class AuthRepository(
    private val vault: SecureVault,
    private val settings: SettingsRepository
) {

    // ---------- PIN ----------

    suspend fun hasPin(): Boolean = vault.hasSecret(SecureVault.Slot.Pin)

    suspend fun setPin(pin: String) = withContext(Dispatchers.Default) {
        vault.putHashed(SecureVault.Slot.Pin, SecretHasher.hash(pin))
    }

    suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.Default) {
        val stored = vault.getHashed(SecureVault.Slot.Pin) ?: return@withContext false
        SecretHasher.verify(pin, stored)
    }

    // ---------- Recovery PIN ----------

    suspend fun hasRecoveryPin(): Boolean = vault.hasSecret(SecureVault.Slot.RecoveryPin)

    suspend fun setRecoveryPin(pin: String) = withContext(Dispatchers.Default) {
        vault.putHashed(SecureVault.Slot.RecoveryPin, SecretHasher.hash(pin))
    }

    suspend fun verifyRecoveryPin(pin: String): Boolean = withContext(Dispatchers.Default) {
        val stored = vault.getHashed(SecureVault.Slot.RecoveryPin) ?: return@withContext false
        SecretHasher.verify(pin, stored)
    }

    // ---------- Pattern ----------

    suspend fun hasPattern(): Boolean = vault.hasSecret(SecureVault.Slot.Pattern)

    suspend fun setPattern(sequence: List<Int>): Boolean {
        if (!PatternLogic.isValid(sequence)) return false
        withContext(Dispatchers.Default) {
            vault.putHashed(SecureVault.Slot.Pattern, SecretHasher.hash(PatternLogic.encode(sequence)))
        }
        return true
    }

    suspend fun verifyPattern(sequence: List<Int>): Boolean = withContext(Dispatchers.Default) {
        if (!PatternLogic.isValid(sequence)) return@withContext false
        val stored = vault.getHashed(SecureVault.Slot.Pattern) ?: return@withContext false
        SecretHasher.verify(PatternLogic.encode(sequence), stored)
    }

    // ---------- Voice passphrase ----------

    suspend fun hasVoice(): Boolean = vault.hasSecret(SecureVault.Slot.Voice)

    /** Saves the passphrase only if the enrolment samples agree and the phrase is an acceptable length. */
    suspend fun setVoicePassphrase(samples: List<String>): Boolean {
        if (!VoiceMatcher.samplesAgree(samples)) return false
        val phrase = VoiceMatcher.normalise(samples.first())
        if (!VoiceMatcher.isAcceptablePassphrase(phrase)) return false
        withContext(Dispatchers.Default) {
            vault.putHashed(SecureVault.Slot.Voice, SecretHasher.hash(phrase))
        }
        return true
    }

    suspend fun verifyVoice(recognised: String): Boolean = withContext(Dispatchers.Default) {
        val stored = vault.getHashed(SecureVault.Slot.Voice) ?: return@withContext false
        val normalised = VoiceMatcher.normalise(recognised)
        normalised.isNotEmpty() && SecretHasher.verify(normalised, stored)
    }

    // ---------- Signature template ----------

    suspend fun hasSignature(): Boolean = vault.hasSecret(SecureVault.Slot.Signature)

    suspend fun saveSignature(template: SignatureMatcher.Template) {
        vault.putText(SecureVault.Slot.Signature, SignatureMatcher.encode(template))
    }

    /** Returns the stored template, or null if none is saved or it cannot be decrypted. */
    suspend fun loadSignature(): SignatureMatcher.Template? =
        vault.getText(SecureVault.Slot.Signature)?.let { SignatureMatcher.decode(it) }

    // ---------- Failed-attempt counter and cooldown ----------

    /** Milliseconds left in the current cooldown, or 0 when attempts are allowed. */
    suspend fun cooldownRemainingMillis(now: Long = System.currentTimeMillis()): Long {
        val state = settings.currentFailureState()
        return (state.lockoutUntilMillis - now).coerceAtLeast(0L)
    }

    /** Records one failed attempt and sets the next cooldown. Returns the cooldown applied in ms. */
    suspend fun recordFailure(now: Long = System.currentTimeMillis()): Long {
        val failures = settings.currentFailureState().failures + 1
        val freeAttempts = settings.currentSettings().freeAttempts
        val cooldown = ThrottlePolicy.cooldownMillis(failures, freeAttempts)
        settings.recordFailure(failures, if (cooldown > 0) now + cooldown else 0L)
        return cooldown
    }

    suspend fun recordSuccess() = settings.clearFailures()

    suspend fun failureCount(): Int = settings.currentFailureState().failures

    /** Removes every secret. Called only after the recovery PIN has been verified. */
    suspend fun wipeAllSecrets() {
        vault.wipeAll()
        settings.clearFailures()
    }
}
