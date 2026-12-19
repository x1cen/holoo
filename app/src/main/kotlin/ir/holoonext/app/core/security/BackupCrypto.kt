package ir.holoonext.app.core.security

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Authenticated AES-256-GCM encryption for `.hplus` backup files.
 * Binary format (v2, default): [6B magic "HPLUS2"][4B iterations][16B salt][12B IV][ciphertext+16B tag]
 *   with the ENTIRE 38-byte header authenticated via GCM AAD.
 * Binary format (v1, legacy read-only): [6B magic "HPLUS1"]... with MAGIC-only AAD.
 */
object BackupCrypto {
    private val MAGIC_V1 = "HPLUS1".toByteArray(Charsets.US_ASCII)
    private val MAGIC_V2 = "HPLUS2".toByteArray(Charsets.US_ASCII)
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val TAG_BYTES = 16
    private const val HEADER_BYTES = 6 + 4 + SALT_BYTES + IV_BYTES
    private const val ITERATIONS = 210_000

    fun isEncrypted(bytes: ByteArray): Boolean {
        if (bytes.size < HEADER_BYTES + TAG_BYTES) return false
        val magic = bytes.copyOfRange(0, 6)
        return magic.contentEquals(MAGIC_V2) || magic.contentEquals(MAGIC_V1)
    }

    fun encrypt(plainBytes: ByteArray, passphrase: String): ByteArray {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(rng::nextBytes)
        val iv = ByteArray(IV_BYTES).also(rng::nextBytes)

        val headerBuf = ByteBuffer.allocate(HEADER_BYTES)
        headerBuf.put(MAGIC_V2)
        headerBuf.putInt(ITERATIONS)
        headerBuf.put(salt)
        headerBuf.put(iv)
        val header = headerBuf.array()

        val key = deriveKey(passphrase, salt, ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(header)
        val ciphertext = cipher.doFinal(plainBytes)

        val out = ByteBuffer.allocate(header.size + ciphertext.size)
        out.put(header)
        out.put(ciphertext)
        return out.array()
    }

    fun decrypt(encryptedBytes: ByteArray, passphrase: String): ByteArray {
        require(isEncrypted(encryptedBytes)) { "Invalid encrypted backup format" }
        val header = encryptedBytes.copyOfRange(0, HEADER_BYTES)
        val buf = ByteBuffer.wrap(encryptedBytes)
        val magic = ByteArray(6)
        buf.get(magic)
        val isV2 = magic.contentEquals(MAGIC_V2)
        val iterations = buf.int
        require(iterations in 10_000..1_000_000) { "Invalid KDF iteration count" }
        val salt = ByteArray(SALT_BYTES)
        buf.get(salt)
        val iv = ByteArray(IV_BYTES)
        buf.get(iv)
        val ciphertext = ByteArray(buf.remaining())
        buf.get(ciphertext)

        val key = deriveKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(if (isV2) header else MAGIC_V1)
        return cipher.doFinal(ciphertext)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        var rawBytes: ByteArray? = null
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            rawBytes = bytes
            SecretKeySpec(bytes, "AES")
        } finally {
            rawBytes?.fill(0)
            spec.clearPassword()
        }
    }
}
