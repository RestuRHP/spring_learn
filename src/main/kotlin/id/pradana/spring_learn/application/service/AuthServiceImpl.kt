package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.application.dto.AuthResponse
import id.pradana.spring_learn.application.dto.LoginRequest
import id.pradana.spring_learn.application.dto.RefreshTokenRequest
import id.pradana.spring_learn.application.dto.RegisterRequest
import id.pradana.spring_learn.application.dto.UserResponse
import id.pradana.spring_learn.domain.exception.EmailAlreadyExistsException
import id.pradana.spring_learn.domain.exception.InvalidCredentialsException
import id.pradana.spring_learn.domain.exception.InvalidTokenException
import id.pradana.spring_learn.domain.exception.TooManyRequestsException
import id.pradana.spring_learn.domain.exception.UserNotFoundException
import id.pradana.spring_learn.domain.model.User
import id.pradana.spring_learn.domain.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class AuthServiceImpl(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val tokenService: TokenService,
    private val loginRateLimiter: LoginRateLimiter,
) : AuthService {

    @Transactional
    override fun register(request: RegisterRequest): AuthResponse {
        val email = request.email.trim().lowercase()
        if (userRepository.existsByEmail(email)) {
            throw EmailAlreadyExistsException(email)
        }

        val user = User(
            name = request.name.trim(),
            email = email,
            passwordHash = passwordEncoder.encode(request.password)
                ?: error("Password encoding failed"),
            dateOfBirth = request.dateOfBirth,
            fcmToken = request.fcmToken,
            gender = request.gender,
        )
        val saved = userRepository.save(user)
        return issueTokens(saved)
    }

    @Transactional
    override fun login(request: LoginRequest, clientIp: String): AuthResponse {
        val email = request.email.trim().lowercase()

        if (loginRateLimiter.isBlocked(email, clientIp)) {
            throw TooManyRequestsException()
        }

        val user = userRepository.findByEmail(email)
            .orElseThrow {
                loginRateLimiter.recordFailure(email, clientIp)
                InvalidCredentialsException()
            }

        if (!passwordEncoder.matches(request.password, user.passwordHash)) {
            loginRateLimiter.recordFailure(email, clientIp)
            throw InvalidCredentialsException()
        }

        loginRateLimiter.reset(email, clientIp)
        return issueTokens(user)
    }

    @Transactional
    override fun refreshToken(request: RefreshTokenRequest): AuthResponse {
        val userId = tokenService.parseRefreshToken(request.refreshToken)
            ?: throw InvalidTokenException("Malformed refresh token")

        val user = userRepository.findById(userId)
            .orElseThrow { UserNotFoundException(userId) }

        if (user.refreshToken != RefreshTokenHasher.hash(request.refreshToken) ||
            user.refreshTokenExpiresAt == null ||
            user.refreshTokenExpiresAt!!.isBefore(Instant.now())
        ) {
            throw InvalidTokenException("Refresh token revoked or expired")
        }

        return issueTokens(user)
    }

    private fun issueTokens(user: User): AuthResponse {
        val accessToken = tokenService.generateAccessToken(user)
        val refreshToken = tokenService.generateRefreshToken(user)
        val expiresAt = Instant.now().plusMillis(tokenService.refreshTokenExpirationMs)

        val saved = userRepository.updateRefreshToken(
            user.id!!,
            RefreshTokenHasher.hash(refreshToken),
            expiresAt,
        )

        return AuthResponse(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = tokenService.accessTokenExpirationMs / 1000,
            user = UserResponse(
                id = saved.id!!,
                name = saved.name,
                email = saved.email,
                dateOfBirth = saved.dateOfBirth,
                fcmToken = saved.fcmToken,
                gender = saved.gender,
                phoneNumber = saved.phoneNumber,
                occupation = saved.occupation,
                address = saved.address,
            ),
        )
    }
}
