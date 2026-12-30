package id.pradana.spring_learn.infrastructure.security

import id.pradana.spring_learn.application.dto.EncryptedPayload
import org.junit.jupiter.api.Test
import java.security.KeyPairGenerator
import java.security.spec.MGF1ParameterSpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SecurePayloadDecryptorTest {

    private val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val privateKeyPem = "-----BEGIN PRIVATE KEY-----\n" +
        Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(keyPair.private.encoded) +
        "\n-----END PRIVATE KEY-----"
    private val decryptor = SecurePayloadDecryptor(privateKeyPem)

    @Test
    fun `decrypts payload encrypted like the mobile app`() {
        val plaintext = """{"name":"Budi","phone":"081234567890"}"""
        val payload = encryptLikeMobile(plaintext)

        assertEquals(plaintext, decryptor.decrypt(payload))
    }

    @Test
    fun `decrypts unicode plaintext`() {
        val plaintext = "Halo, ini pesan rahasia — dengan emoji 🔐 dan unicode é"
        val payload = encryptLikeMobile(plaintext)

        assertEquals(plaintext, decryptor.decrypt(payload))
    }

    @Test
    fun `publicKeyPem matches the configured keypair`() {
        val servedDer = Base64.getDecoder().decode(
            decryptor.publicKeyPem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .filterNot { it.isWhitespace() },
        )

        assertEquals(String(keyPair.public.encoded.toList().map { it.toInt().toChar() }.toCharArray()), String(servedDer.toList().map { it.toInt().toChar() }.toCharArray()))
    }

    @Test
    fun `fails on tampered ciphertext`() {
        val payload = encryptLikeMobile("secret")
        val tampered = payload.copy(ciphertext = flipMiddleBase64Char(payload.ciphertext))

        assertFailsWith(Exception::class) { decryptor.decrypt(tampered) }
    }

    /** Mirrors SecurePayloadEncryptor.encrypt() in Dart. */
    private fun encryptLikeMobile(plaintext: String): EncryptedPayload {
        val sessionKey = ByteArray(32).also { it.indices.forEach { i -> it[i] = (i * 7 + 3).toByte() } }
        val nonce = ByteArray(12).also { it.indices.forEach { i -> it[i] = (i * 5 + 1).toByte() } }

        val aes = Cipher.getInstance("AES/GCM/NoPadding")
        aes.init(Cipher.ENCRYPT_MODE, SecretKeySpec(sessionKey, "AES"), GCMParameterSpec(128, nonce))
        val ciphertext = aes.doFinal(plaintext.toByteArray(Charsets.UTF_8)) // ciphertext || tag

        val rsa = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        rsa.init(
            Cipher.ENCRYPT_MODE,
            keyPair.public,
            OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT),
        )
        val encryptedKey = rsa.doFinal(sessionKey)

        val encoder = Base64.getEncoder()
        return EncryptedPayload(
            encryptedKey = encoder.encodeToString(encryptedKey),
            nonce = encoder.encodeToString(nonce),
            ciphertext = encoder.encodeToString(ciphertext),
        )
    }

    private fun flipMiddleBase64Char(value: String): String {
        val mid = value.length / 2
        val replacement = if (value[mid] == 'A') 'B' else 'A'
        return value.substring(0, mid) + replacement + value.substring(mid + 1)
    }
}
