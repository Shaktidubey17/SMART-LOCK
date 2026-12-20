package com.smartlock.app.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted PBKDF2-HMAC-SHA256 hashing for PINs, pattern sequences and voice passphrases.
 * The original secret is never stored; only salt + derived hash are kept (and the pair is
 * additionally encrypted with the Keystore key by the repository layer).
 */
object SecretHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    private val random = SecureRandom()

    data class Hashed(val salt: ByteArray, val hash: ByteArray) {
        override fun equals(other: Any?): Boolean =
            other is Hashed && salt.contentEquals(other.salt) && hash.contentEquals(other.hash)

        override fun hashCode(): Int = 31 * salt.contentHashCode() + hash.contentHashCode()
    }

    fun hash(secret: String): Hashed {
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        return Hashed(salt, derive(secret, salt))
    }

    fun verify(secret: String, stored: Hashed): Boolean {
        val candidate = derive(secret, stored.salt)
        // Constant-time comparison to avoid leaking timing information.
        return MessageDigest.isEqual(candidate, stored.hash)
    }

    private fun derive(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
