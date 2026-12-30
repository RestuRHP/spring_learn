package id.pradana.spring_learn.presentation.controller

import id.pradana.spring_learn.application.dto.AuthResponse
import id.pradana.spring_learn.application.dto.EncryptedPayload
import id.pradana.spring_learn.application.dto.LoginRequest
import id.pradana.spring_learn.application.dto.RefreshTokenRequest
import id.pradana.spring_learn.application.dto.RegisterRequest
import id.pradana.spring_learn.application.service.AuthService
import id.pradana.spring_learn.application.service.SecureLoginService
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService,
    private val secureLoginService: SecureLoginService,
) {

    private val log = LoggerFactory.getLogger(AuthController::class.java)

    @PostMapping("/register")
    fun register(@Valid @RequestBody request: RegisterRequest): ResponseEntity<AuthResponse> {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request))
    }

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<AuthResponse> {
        return ResponseEntity.ok(authService.login(request, clientIp(httpRequest)))
    }

    @PostMapping("/login/encrypted")
    fun loginEncrypted(
        @RequestBody payload: EncryptedPayload,
        httpRequest: HttpServletRequest,
    ): ResponseEntity<AuthResponse> {
        log.info(
            "Received encrypted login payload: encryptedKey={}, nonce={}, ciphertextLength={}",
            payload.encryptedKey,
            payload.nonce,
            payload.ciphertext.length,
        )
        return ResponseEntity.ok(secureLoginService.login(payload, clientIp(httpRequest)))
    }

    @PostMapping("/refresh")
    fun refresh(@Valid @RequestBody request: RefreshTokenRequest): ResponseEntity<AuthResponse> {
        return ResponseEntity.ok(authService.refreshToken(request))
    }

    private fun clientIp(request: HttpServletRequest): String {
        val forwardedFor = request.getHeader("X-Forwarded-For")
        return forwardedFor?.split(",")?.firstOrNull()?.trim()
            ?: request.remoteAddr
            ?: "unknown"
    }
}
