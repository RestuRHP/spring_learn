package id.pradana.spring_learn.application.service

import tools.jackson.databind.ObjectMapper
import id.pradana.spring_learn.application.dto.AuthResponse
import id.pradana.spring_learn.application.dto.EncryptedPayload
import id.pradana.spring_learn.application.dto.LoginRequest
import id.pradana.spring_learn.domain.exception.PayloadDecryptionException
import id.pradana.spring_learn.infrastructure.security.SecurePayloadDecryptor
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class SecureLoginServiceImpl(
    private val securePayloadDecryptor: SecurePayloadDecryptor,
    private val authService: AuthService,
    private val objectMapper: ObjectMapper,
) : SecureLoginService {

    private val log = LoggerFactory.getLogger(SecureLoginServiceImpl::class.java)

    override fun login(payload: EncryptedPayload, clientIp: String): AuthResponse {
        val plaintext = try {
            securePayloadDecryptor.decrypt(payload)
        } catch (e: Exception) {
            log.warn("Failed to decrypt login payload", e)
            throw PayloadDecryptionException("Failed to decrypt payload")
        }

        log.info("Decrypted login payload: {}", plaintext)

        val loginRequest = try {
            objectMapper.readValue(plaintext, LoginRequest::class.java)
        } catch (e: Exception) {
            log.warn("Decrypted payload is not a valid login request: {}", plaintext)
            throw PayloadDecryptionException("Decrypted payload is not a valid login request")
        }

        return authService.login(loginRequest, clientIp)
    }
}
