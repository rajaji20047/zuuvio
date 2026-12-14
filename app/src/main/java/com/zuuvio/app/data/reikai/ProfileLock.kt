package com.zuuvio.app.data.reikai

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted PBKDF2 profile PIN hashing and wrong-attempt throttle (5 misses -> 30s lock).
 */
object ProfileLock {
    const val PIN_LENGTH = 4
    private const val ITER = 60_000

    private fun derive(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITER, 256)).encoded

    fun hash(pin: String): Pair<String, String> {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return Base64.encodeToString(derive(pin, salt), Base64.NO_WRAP) to Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun verify(pin: String, hash: String, salt: String): Boolean = runCatching {
        if (hash.isBlank() || salt.isBlank()) return false
        val expected = Base64.decode(hash, Base64.NO_WRAP)
        MessageDigest.isEqual(derive(pin, Base64.decode(salt, Base64.NO_WRAP)), expected)
    }.getOrDefault(false)
}

object PinGuard {
    private var misses = 0
    private var until = 0L

    fun remainingMs(): Long = (until - System.currentTimeMillis()).coerceAtLeast(0)

    fun miss() {
        if (++misses >= 5) {
            misses = 0
            until = System.currentTimeMillis() + 30_000
        }
    }

    fun ok() {
        misses = 0
        until = 0
    }
}
