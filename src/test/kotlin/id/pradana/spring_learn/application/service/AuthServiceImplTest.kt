package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.application.dto.LoginRequest
import id.pradana.spring_learn.application.dto.RefreshTokenRequest
import id.pradana.spring_learn.application.dto.RegisterRequest
import id.pradana.spring_learn.domain.exception.EmailAlreadyExistsException
import id.pradana.spring_learn.domain.exception.InvalidCredentialsException
import id.pradana.spring_learn.domain.exception.InvalidTokenException
import id.pradana.spring_learn.domain.exception.TooManyRequestsException
import id.pradana.spring_learn.domain.model.User
import id.pradana.spring_learn.domain.repository.UserRepository
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.Instant
import java.time.LocalDate
import java.util.Optional
import java.util.UUID

class AuthServiceImplTest {

    private lateinit var userRepository: UserRepository
    private lateinit var passwordEncoder: PasswordEncoder
    private lateinit var tokenService: TokenService
    private lateinit var loginRateLimiter: LoginRateLimiter
    private lateinit var authService: AuthServiceImpl

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        passwordEncoder = mockk()
        loginRateLimiter = mockk {
            every { isBlocked(any(), any()) } returns false
            every { recordFailure(any(), any()) } just Runs
            every { reset(any(), any()) } just Runs
        }
        tokenService = mockk {
            every { accessTokenExpirationMs } returns 900_000L
            every { refreshTokenExpirationMs } returns 604_800_000L
        }
        authService = AuthServiceImpl(userRepository, passwordEncoder, tokenService, loginRateLimiter)
    }

    private fun sampleUser(id: UUID = UUID.randomUUID()) = User(
        id = id,
        name = "John Doe",
        email = "john@example.com",
        passwordHash = "hashed",
        dateOfBirth = LocalDate.of(1995, 5, 20),
        fcmToken = "fcm-token-123",
    )

    @Test
    fun `register should create user and return tokens`() {
        val request = RegisterRequest(
            name = "John Doe",
            email = "John@Example.com",
            password = "password123",
            dateOfBirth = LocalDate.of(1995, 5, 20),
            fcmToken = "fcm-token-123",
        )
        val savedUser = sampleUser()
        val savedSlot = slot<User>()
        val storedTokenSlot = slot<String>()

        every { userRepository.existsByEmail("john@example.com") } returns false
        every { passwordEncoder.encode("password123") } returns "hashed"
        every { userRepository.save(capture(savedSlot)) } returns savedUser
        every { tokenService.generateAccessToken(savedUser) } returns "access-token"
        every { tokenService.generateRefreshToken(savedUser) } returns "refresh-token"
        every { userRepository.updateRefreshToken(any(), capture(storedTokenSlot), any()) } returns savedUser

        val response = authService.register(request)

        assertEquals("access-token", response.accessToken)
        assertEquals("refresh-token", response.refreshToken)
        assertEquals("john@example.com", response.user.email)
        assertEquals("fcm-token-123", response.user.fcmToken)
        assertEquals(900, response.expiresIn)
        assertEquals(RefreshTokenHasher.hash("refresh-token"), storedTokenSlot.captured)
        assertTrue(storedTokenSlot.captured != "refresh-token")
        verify { userRepository.save(any()) }
    }

    @Test
    fun `register should throw when email already exists`() {
        val request = RegisterRequest(
            name = "John Doe",
            email = "john@example.com",
            password = "password123",
            dateOfBirth = LocalDate.of(1995, 5, 20),
        )
        every { userRepository.existsByEmail("john@example.com") } returns true

        assertThrows(EmailAlreadyExistsException::class.java) {
            authService.register(request)
        }
        verify(exactly = 0) { userRepository.save(any()) }
    }

    @Test
    fun `login should return tokens for valid credentials`() {
        val user = sampleUser()
        val request = LoginRequest(email = "john@example.com", password = "password123")

        every { userRepository.findByEmail("john@example.com") } returns Optional.of(user)
        every { passwordEncoder.matches("password123", "hashed") } returns true
        every { tokenService.generateAccessToken(user) } returns "access-token"
        every { tokenService.generateRefreshToken(user) } returns "refresh-token"
        every { userRepository.updateRefreshToken(any(), any(), any()) } returns user

        val response = authService.login(request, "127.0.0.1")

        assertEquals("access-token", response.accessToken)
        assertEquals("refresh-token", response.refreshToken)
        assertEquals(user.id, response.user.id)
        verify { loginRateLimiter.reset("john@example.com", "127.0.0.1") }
    }

    @Test
    fun `login should throw when user not found`() {
        val request = LoginRequest(email = "unknown@example.com", password = "password123")
        every { userRepository.findByEmail("unknown@example.com") } returns Optional.empty()

        assertThrows(InvalidCredentialsException::class.java) {
            authService.login(request, "127.0.0.1")
        }
        verify { loginRateLimiter.recordFailure("unknown@example.com", "127.0.0.1") }
    }

    @Test
    fun `login should throw when password does not match`() {
        val user = sampleUser()
        val request = LoginRequest(email = "john@example.com", password = "wrong-password")

        every { userRepository.findByEmail("john@example.com") } returns Optional.of(user)
        every { passwordEncoder.matches("wrong-password", "hashed") } returns false

        assertThrows(InvalidCredentialsException::class.java) {
            authService.login(request, "127.0.0.1")
        }
        verify { loginRateLimiter.recordFailure("john@example.com", "127.0.0.1") }
    }

    @Test
    fun `login should throw TooManyRequests when rate limited`() {
        val request = LoginRequest(email = "john@example.com", password = "password123")
        every { loginRateLimiter.isBlocked("john@example.com", "10.0.0.1") } returns true

        assertThrows(TooManyRequestsException::class.java) {
            authService.login(request, "10.0.0.1")
        }
        verify(exactly = 0) { userRepository.findByEmail(any()) }
    }

    @Test
    fun `refreshToken should return new tokens for valid refresh token`() {
        val userId = UUID.randomUUID()
        val refreshToken = "valid-refresh-token"
        val user = sampleUser(id = userId).copy(
            refreshToken = RefreshTokenHasher.hash(refreshToken),
            refreshTokenExpiresAt = Instant.now().plusSeconds(3600),
        )
        val request = RefreshTokenRequest(refreshToken = refreshToken)

        every { tokenService.parseRefreshToken(refreshToken) } returns userId
        every { userRepository.findById(userId) } returns Optional.of(user)
        every { tokenService.generateAccessToken(user) } returns "new-access"
        every { tokenService.generateRefreshToken(user) } returns "new-refresh"
        every { userRepository.updateRefreshToken(userId, any(), any()) } returns user

        val response = authService.refreshToken(request)

        assertEquals("new-access", response.accessToken)
        assertEquals("new-refresh", response.refreshToken)
        assertNotNull(response.user)
    }

    @Test
    fun `refreshToken should throw for malformed token`() {
        val request = RefreshTokenRequest(refreshToken = "bad-token")
        every { tokenService.parseRefreshToken("bad-token") } returns null

        assertThrows(InvalidTokenException::class.java) {
            authService.refreshToken(request)
        }
    }

    @Test
    fun `refreshToken should throw when stored token does not match`() {
        val userId = UUID.randomUUID()
        val user = sampleUser(id = userId).copy(
            refreshToken = RefreshTokenHasher.hash("different-token"),
            refreshTokenExpiresAt = Instant.now().plusSeconds(3600),
        )
        val request = RefreshTokenRequest(refreshToken = "some-token")

        every { tokenService.parseRefreshToken("some-token") } returns userId
        every { userRepository.findById(userId) } returns Optional.of(user)

        assertThrows(InvalidTokenException::class.java) {
            authService.refreshToken(request)
        }
    }

    @Test
    fun `refreshToken should throw when token expired`() {
        val userId = UUID.randomUUID()
        val refreshToken = "expired-token"
        val user = sampleUser(id = userId).copy(
            refreshToken = RefreshTokenHasher.hash(refreshToken),
            refreshTokenExpiresAt = Instant.now().minusSeconds(10),
        )
        val request = RefreshTokenRequest(refreshToken = refreshToken)

        every { tokenService.parseRefreshToken(refreshToken) } returns userId
        every { userRepository.findById(userId) } returns Optional.of(user)

        assertThrows(InvalidTokenException::class.java) {
            authService.refreshToken(request)
        }
    }
}
