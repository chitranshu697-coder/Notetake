package com.morph.app.data.remote

import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Automatic per-account client-side encryption (AES-256-GCM) for MORPH cloud sync.
 *
 * Encrypts sensitive text fields (note title/content/folder/tags, event title/description,
 * reminder title/notes/category) on the phone before uploading to Supabase so the database
 * dashboard only displays unreadable `enc:v1:...` ciphertext while both devices decrypt
 * seamlessly using the signed-in account's derived key.
 */
object MorphCrypto {
    private const val PREFIX = "enc:v1:"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BITS = 128
    private const val KEY_LENGTH_BITS = 256
    private const val PBKDF2_ITERATIONS = 20_000
    private val DOMAIN_SALT = "morph.app.vault.v1.salt".toByteArray(Charsets.UTF_8)

    private val secureRandom = SecureRandom()
    private val keyCache = ConcurrentHashMap<String, SecretKeySpec>()

    fun encrypt(plainText: String, userId: String): String {
        if (plainText.isEmpty() || userId.isBlank()) return plainText
        val key = deriveKey(userId)
        val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)

        return PREFIX + Base64.getEncoder().encodeToString(combined)
    }

    fun decrypt(storedValue: String, userId: String): String {
        if (!storedValue.startsWith(PREFIX) || userId.isBlank()) {
            // Backward compatibility: older plain-text rows remain readable and get
            // upgraded to encrypted ciphertext automatically on the next upsert.
            return storedValue
        }
        return runCatching {
            val encoded = storedValue.removePrefix(PREFIX)
            val combined = Base64.getDecoder().decode(encoded)
            if (combined.size <= IV_LENGTH_BYTES) return@runCatching storedValue

            val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherBytes = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(userId), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("[Unable to decrypt]")
    }

    private fun deriveKey(userId: String): SecretKeySpec {
        return keyCache.getOrPut(userId) {
            val spec = PBEKeySpec(
                userId.toCharArray(),
                DOMAIN_SALT,
                PBKDF2_ITERATIONS,
                KEY_LENGTH_BITS
            )
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val keyBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(keyBytes, "AES")
        }
    }
}
