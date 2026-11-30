package com.tck.factoryflow.auth

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Fail-closed, device-local credential verifier.
 *
 * Legacy staff records have no verifier and therefore cannot authenticate offline until
 * an administrator provisions their credentials on this device. Never store passwords.
 */
class OfflineCredentialStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "tck_offline_credentials_v1", Context.MODE_PRIVATE
    )

    fun enroll(email: String, password: String) {
        require(password.length >= 10) { "Offline passwords must have at least 10 characters." }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = derive(password, salt)
        prefs.edit().putString(key(email), encode(salt) + ":" + encode(hash)).apply()
    }

    fun hasVerifier(email: String): Boolean = prefs.contains(key(email))

    fun verify(email: String, password: String): Boolean {
        if (password.isBlank()) return false
        val saved = prefs.getString(key(email), null)?.split(':') ?: return false
        if (saved.size != 2) return false
        return runCatching {
            val salt = Base64.decode(saved[0], Base64.NO_WRAP)
            val expected = Base64.decode(saved[1], Base64.NO_WRAP)
            salt.size == SALT_BYTES && expected.size == HASH_BYTES &&
                MessageDigest.isEqual(expected, derive(password, salt))
        }.getOrDefault(false)
    }

    private fun key(email: String) = email.trim().lowercase(java.util.Locale.ROOT)

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, HASH_BYTES * 8)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private companion object {
        const val SALT_BYTES = 16
        const val HASH_BYTES = 32
        const val ITERATIONS = 210_000
    }
}
