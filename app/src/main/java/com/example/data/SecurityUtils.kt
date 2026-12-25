package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Lightweight, zero-dependency salted SHA-256 PIN hasher with constant-time comparison.
 */
object SecurityUtils {

    private const val SALT_BYTES = 16
    private const val HASH_ITERATIONS = 1200

    fun generateSaltBase64(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val saltBytes = Base64.decode(saltBase64, Base64.NO_WRAP)
        val digest = MessageDigest.getInstance("SHA-256")
        var current = pin.toByteArray(Charsets.UTF_8)
        for (i in 0 until HASH_ITERATIONS) {
            digest.reset()
            digest.update(saltBytes)
            digest.update(current)
            current = digest.digest()
        }
        return Base64.encodeToString(current, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, storedHashBase64: String?, saltBase64: String?): Boolean {
        if (storedHashBase64.isNullOrEmpty() || saltBase64.isNullOrEmpty() || pin.isEmpty()) {
            return false
        }
        return runCatching {
            val candidateHash = Base64.decode(hashPin(pin, saltBase64), Base64.NO_WRAP)
            val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            MessageDigest.isEqual(candidateHash, expectedHash)
        }.getOrDefault(false)
    }

    fun isValidPin(pin: String): Boolean = pin.length in 4..6 && pin.all { it.isDigit() }

    fun normalizeSecretCode(code: String): String = code.trim()
}
