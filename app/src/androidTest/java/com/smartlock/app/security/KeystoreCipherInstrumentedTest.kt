package com.smartlock.app.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs on a device or emulator. Checks that the Keystore-backed AES-GCM layer round-trips data,
 * produces different ciphertext each time, and refuses tampered input.
 */
@RunWith(AndroidJUnit4::class)
class KeystoreCipherInstrumentedTest {

    private lateinit var cipher: KeystoreCipher

    @Before
    fun setUp() {
        // Use a test-only alias so the real app key is never touched.
        cipher = KeystoreCipher(keyAlias = "smartlock_test_key")
    }

    @After
    fun tearDown() {
        cipher.deleteKey()
    }

    @Test
    fun encryptThenDecryptReturnsOriginal() {
        val plain = "9087".toByteArray(Charsets.UTF_8)
        val encrypted = cipher.encrypt(plain)
        assertArrayEquals(plain, cipher.decrypt(encrypted))
    }

    @Test
    fun repeatedEncryptionUsesFreshIv() {
        val plain = "same input".toByteArray(Charsets.UTF_8)
        assertNotEquals(cipher.encrypt(plain), cipher.encrypt(plain))
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        val encrypted = cipher.encrypt("secret".toByteArray(Charsets.UTF_8))
        val bytes = android.util.Base64.decode(encrypted, android.util.Base64.NO_WRAP)
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        val tampered = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        assertNull(cipher.decrypt(tampered))
    }

    @Test
    fun garbageInputReturnsNullInsteadOfCrashing() {
        assertNull(cipher.decrypt("not base64 at all !!"))
    }
}
