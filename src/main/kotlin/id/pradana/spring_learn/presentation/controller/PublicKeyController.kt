package id.pradana.spring_learn.presentation.controller

import id.pradana.spring_learn.application.dto.PublicKeyResponse
import id.pradana.spring_learn.infrastructure.security.SecurePayloadDecryptor
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/keys")
class PublicKeyController(
    private val securePayloadDecryptor: SecurePayloadDecryptor,
) {

    @GetMapping("/public")
    fun getPublicKey(): ResponseEntity<PublicKeyResponse> {
        return ResponseEntity.ok(PublicKeyResponse(securePayloadDecryptor.publicKeyPem))
    }
}
