package ir.holoonext.app.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PBKDF2-HMAC-SHA256 PIN hashing & constant-time verification.
 * Replaces Holoo 5.4's plaintext GlobalSetting.Password storage.
 */
object PinCrypto {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class PinRecord(val saltBase64: String, val hashBase64: String, val iterations: Int = ITERATIONS)

    fun hashPin(pin: String): PinRecord {
        require(pin.length in 4..8) { "PIN must be 4 to 8 characters" }
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = derive(pin.toCharArray(), salt, ITERATIONS)
        val enc = Base64.getEncoder()
        return PinRecord(
            saltBase64 = enc.encodeToString(salt),
            hashBase64 = enc.encodeToString(hash),
            iterations = ITERATIONS,
        )
    }

    fun verifyPin(pin: String, record: PinRecord): Boolean {
        val dec = Base64.getDecoder()
        val salt = runCatching { dec.decode(record.saltBase64) }.getOrNull() ?: return false
        val expected = runCatching { dec.decode(record.hashBase64) }.getOrNull() ?: return false
        val actual = derive(pin.toCharArray(), salt, record.iterations)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun derive(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
