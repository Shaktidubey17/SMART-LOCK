package com.smartlock.app.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretHasherTest {

    @Test
    fun correctSecretVerifies() {
        val stored = SecretHasher.hash("9087")
        assertTrue(SecretHasher.verify("9087", stored))
    }

    @Test
    fun wrongSecretIsRejected() {
        val stored = SecretHasher.hash("9087")
        assertFalse(SecretHasher.verify("9088", stored))
    }

    @Test
    fun sameSecretGetsDifferentSaltEachTime() {
        val a = SecretHasher.hash("9087")
        val b = SecretHasher.hash("9087")
        assertNotEquals(a.salt.toList(), b.salt.toList())
        assertNotEquals(a.hash.toList(), b.hash.toList())
    }

    @Test
    fun hashDoesNotContainPlainSecret() {
        val stored = SecretHasher.hash("9087")
        assertFalse(String(stored.hash, Charsets.ISO_8859_1).contains("9087"))
    }
}
