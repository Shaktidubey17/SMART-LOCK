package com.smartlock.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.smartlock.app.security.KeystoreCipher
import com.smartlock.app.security.SecretHasher
import kotlinx.coroutines.flow.first
import java.util.Base64

/**
 * Stores authentication secrets. Every value is encrypted with the Keystore-backed AES-GCM key
 * before it reaches DataStore, so the file on disk contains no readable PIN, pattern, passphrase
 * or signature template.
 *
 * Unreadable or missing records (for example after the Keystore key was lost) are reported as
 * null, never as a crash.
 */
class SecureVault(
    private val store: DataStore<Preferences>,
    private val cipher: KeystoreCipher
) {

    sealed class Slot(val key: Preferences.Key<String>) {
        object Pin : Slot(stringPreferencesKey("vault_pin"))
        object RecoveryPin : Slot(stringPreferencesKey("vault_recovery_pin"))
        object Pattern : Slot(stringPreferencesKey("vault_pattern"))
        object Voice : Slot(stringPreferencesKey("vault_voice"))
        object Signature : Slot(stringPreferencesKey("vault_signature"))
    }

    suspend fun hasSecret(slot: Slot): Boolean =
        store.data.first()[slot.key] != null

    /** Stores a hashed secret (salt + hash) for a slot. */
    suspend fun putHashed(slot: Slot, hashed: SecretHasher.Hashed) {
        val payload = "${b64(hashed.salt)}:${b64(hashed.hash)}".toByteArray(Charsets.UTF_8)
        writeEncrypted(slot, payload)
    }

    suspend fun getHashed(slot: Slot): SecretHasher.Hashed? {
        val payload = readDecrypted(slot) ?: return null
        val parts = String(payload, Charsets.UTF_8).split(":")
        if (parts.size != 2) return null
        return try {
            SecretHasher.Hashed(unb64(parts[0]), unb64(parts[1]))
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    /** Stores arbitrary text (for example a signature template) encrypted. */
    suspend fun putText(slot: Slot, text: String) {
        writeEncrypted(slot, text.toByteArray(Charsets.UTF_8))
    }

    suspend fun getText(slot: Slot): String? =
        readDecrypted(slot)?.let { String(it, Charsets.UTF_8) }

    suspend fun remove(slot: Slot) {
        store.edit { it.remove(slot.key) }
    }

    /** Removes every stored secret and the Keystore key. Used by the authenticated reset. */
    suspend fun wipeAll() {
        store.edit { prefs ->
            listOf(Slot.Pin, Slot.RecoveryPin, Slot.Pattern, Slot.Voice, Slot.Signature)
                .forEach { prefs.remove(it.key) }
        }
        cipher.deleteKey()
    }

    private suspend fun writeEncrypted(slot: Slot, plain: ByteArray) {
        val encrypted = cipher.encrypt(plain)
        store.edit { it[slot.key] = encrypted }
    }

    private suspend fun readDecrypted(slot: Slot): ByteArray? {
        val encrypted = store.data.first()[slot.key] ?: return null
        return cipher.decrypt(encrypted)
    }

    private fun b64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
    private fun unb64(text: String): ByteArray = Base64.getDecoder().decode(text)
}
