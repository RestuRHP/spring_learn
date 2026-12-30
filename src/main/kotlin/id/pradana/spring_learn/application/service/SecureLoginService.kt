package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.application.dto.AuthResponse
import id.pradana.spring_learn.application.dto.EncryptedPayload

interface SecureLoginService {
    fun login(payload: EncryptedPayload, clientIp: String): AuthResponse
}
