package com.sneezerray.search.data.sync

import android.util.Base64
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object SyncCrypto {

    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    fun encryptPayload(payload: SyncPayload, passphrase: String): String {
        require(passphrase.length >= 6) { "Passphrase must be at least 6 characters." }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }

        val key = deriveAesKey(passphrase, salt, ITERATIONS)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        val plaintext = json.encodeToString(payload).toByteArray(StandardCharsets.UTF_8)
        val ciphertext = cipher.doFinal(plaintext)

        val envelope = EncryptedSyncEnvelope(
            iterations = ITERATIONS,
            saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertextB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        )
        return json.encodeToString(envelope)
    }

    fun decryptPayload(envelopeJson: String, passphrase: String): SyncPayload {
        val envelope = json.decodeFromString<EncryptedSyncEnvelope>(envelopeJson)
        val salt = Base64.decode(envelope.saltB64, Base64.NO_WRAP)
        val iv = Base64.decode(envelope.ivB64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.ciphertextB64, Base64.NO_WRAP)

        val key = deriveAesKey(passphrase, salt, envelope.iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        val plaintext = cipher.doFinal(ciphertext)
        return json.decodeFromString(String(plaintext, StandardCharsets.UTF_8))
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
