package id.pradana.spring_learn.presentation.controller

import id.pradana.spring_learn.application.dto.AuthResponse
import id.pradana.spring_learn.application.dto.UserResponse
import id.pradana.spring_learn.application.service.AuthService
import id.pradana.spring_learn.application.service.SecureLoginService
import id.pradana.spring_learn.domain.exception.EmailAlreadyExistsException
import id.pradana.spring_learn.domain.exception.InvalidCredentialsException
import id.pradana.spring_learn.domain.exception.TooManyRequestsException
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.LocalDate
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var authService: AuthService

    @MockitoBean
    private lateinit var secureLoginService: SecureLoginService

    private fun authResponse() = AuthResponse(
        accessToken = "access-token",
        refreshToken = "refresh-token",
        expiresIn = 900,
        user = UserResponse(
            id = UUID.randomUUID(),
            name = "John Doe",
            email = "john@example.com",
            dateOfBirth = LocalDate.of(1995, 5, 20),
            fcmToken = "fcm-token",
            gender = null,
            phoneNumber = null,
            occupation = null,
            address = null,
        ),
    )

    @Test
    fun `register should return 201 with tokens`() {
        whenever(authService.register(any())).thenReturn(authResponse())

        val body = """
            {
                "name": "John Doe",
                "email": "john@example.com",
                "password": "password123",
                "dateOfBirth": "1995-05-20",
                "fcmToken": "fcm-token"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.accessToken").value("access-token"))
            .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
            .andExpect(jsonPath("$.user.email").value("john@example.com"))
    }

    @Test
    fun `register should return 400 on validation failure`() {
        val body = """
            {
                "name": "",
                "email": "not-an-email",
                "password": "short",
                "dateOfBirth": "2999-01-01"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `register should return 409 when email exists`() {
        whenever(authService.register(any())).thenThrow(EmailAlreadyExistsException("john@example.com"))

        val body = """
            {
                "name": "John Doe",
                "email": "john@example.com",
                "password": "password123",
                "dateOfBirth": "1995-05-20"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.error").value("Conflict"))
    }

    @Test
    fun `login should return 200 with tokens`() {
        whenever(authService.login(any(), any())).thenReturn(authResponse())

        val body = """
            {"email": "john@example.com", "password": "password123"}
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.accessToken").value("access-token"))
    }

    @Test
    fun `login should return 401 on invalid credentials`() {
        whenever(authService.login(any(), any())).thenThrow(InvalidCredentialsException())

        val body = """
            {"email": "john@example.com", "password": "wrong"}
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `login should return 429 when rate limited`() {
        whenever(authService.login(any(), any())).thenThrow(TooManyRequestsException())

        val body = """
            {"email": "john@example.com", "password": "password123"}
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isTooManyRequests)
    }

    @Test
    fun `login encrypted should return 200 with tokens`() {
        whenever(secureLoginService.login(any(), any())).thenReturn(authResponse())

        val body = """
            {"encrypted_key": "a2V5", "nonce": "bm9uY2U=", "ciphertext": "Y2lwaGVy"}
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/login/encrypted")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.accessToken").value("access-token"))
    }

    @Test
    fun `login encrypted should return 400 on decryption failure`() {
        whenever(secureLoginService.login(any(), any()))
            .thenThrow(id.pradana.spring_learn.domain.exception.PayloadDecryptionException())

        val body = """
            {"encrypted_key": "a2V5", "nonce": "bm9uY2U=", "ciphertext": "Y2lwaGVy"}
        """.trimIndent()

        mockMvc.perform(
            post("/api/auth/login/encrypted")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `refresh should return 200 with new tokens`() {
        whenever(authService.refreshToken(any())).thenReturn(authResponse())

        val body = """{"refreshToken": "some-refresh-token"}"""

        mockMvc.perform(
            post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.accessToken").value("access-token"))
    }

}
