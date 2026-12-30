package id.pradana.spring_learn.application.service

import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.jacksonObjectMapper
import id.pradana.spring_learn.application.dto.AuthResponse
import id.pradana.spring_learn.application.dto.EncryptedPayload
import id.pradana.spring_learn.application.dto.LoginRequest
import id.pradana.spring_learn.application.dto.UserResponse
import id.pradana.spring_learn.domain.exception.PayloadDecryptionException
import id.pradana.spring_learn.infrastructure.security.SecurePayloadDecryptor
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.security.KeyPairGenerator
import java.time.LocalDate
import java.util.Base64
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import java.security.spec.MGF1ParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SecureLoginServiceImplTest {

    private val keyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    private val privateKeyPem = "-----BEGIN PRIVATE KEY-----\n" +
        Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(keyPair.private.encoded) +
        "\n-----END PRIVATE KEY-----"

    private val authService = mock<AuthService>()
    private val objectMapper: ObjectMapper = jacksonObjectMapper()
    private val service = SecureLoginServiceImpl(
        SecurePayloadDecryptor(privateKeyPem),
        authService,
        objectMapper,
    )

    @Test
    fun `login decrypts payload and delegates to authService`() {
        val authResponse = AuthResponse(
            accessToken = "access",
            refreshToken = "refresh",
            expiresIn = 900,
            user = UserResponse(
                id = UUID.randomUUID(),
                name = "John",
                email = "john@example.com",
                dateOfBirth = LocalDate.of(1995, 5, 20),
                fcmToken = null,
                gender = null,
                phoneNumber = null,
                occupation = null,
                address = null,
            ),
        )
        whenever(authService.login(any(), any())).thenReturn(authResponse)

        val payload = encryptLikeMobile("""{"email":"john@example.com","password":"password123"}""")

        val result = service.login(payload, "127.0.0.1")

        assertEquals(authResponse, result)
        val captor = argumentCaptor<LoginRequest>()
        verify(authService).login(captor.capture(), any())
        assertEquals("john@example.com", captor.firstValue.email)
        assertEquals("password123", captor.firstValue.password)
    }

    @Test
    fun `login throws PayloadDecryptionException on invalid ciphertext`() {
        val payload = EncryptedPayload(
            encryptedKey = Base64.getEncoder().encodeToString(ByteArray(256)),
            nonce = Base64.getEncoder().encodeToString(ByteArray(12)),
            ciphertext = Base64.getEncoder().encodeToString(ByteArray(32)),
        )

        assertFailsWith<PayloadDecryptionException> { service.login(payload, "127.0.0.1") }
    }

    @Test
    fun `login throws PayloadDecryptionException when plaintext is not login json`() {
        val payload = encryptLikeMobile("""{"foo":"bar"}""")

        assertFailsWith<PayloadDecryptionException> { service.login(payload, "127.0.0.1") }
    }

    private fun encryptLikeMobile(plaintext: String): EncryptedPayload {
        val sessionKey = ByteArray(32) { it.toByte() }
        val nonce = ByteArray(12) { (it + 1).toByte() }

        val aes = Cipher.getInstance("AES/GCM/NoPadding")
        aes.init(Cipher.ENCRYPT_MODE, SecretKeySpec(sessionKey, "AES"), GCMParameterSpec(128, nonce))
        val ciphertext = aes.doFinal(plaintext.toByteArray(Charsets.UTF_8))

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
}
