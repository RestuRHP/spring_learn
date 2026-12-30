package id.pradana.spring_learn.presentation.exception

import id.pradana.spring_learn.domain.exception.EmailAlreadyExistsException
import id.pradana.spring_learn.domain.exception.InvalidCredentialsException
import id.pradana.spring_learn.domain.exception.InvalidTokenException
import id.pradana.spring_learn.domain.exception.PayloadDecryptionException
import id.pradana.spring_learn.domain.exception.TooManyRequestsException
import id.pradana.spring_learn.domain.exception.UnauthorizedException
import id.pradana.spring_learn.domain.exception.UserNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

data class ErrorResponse(
    val timestamp: Instant,
    val status: Int,
    val error: String,
    val message: String,
    val path: String? = null,
)

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyExistsException::class)
    fun handleEmailExists(ex: EmailAlreadyExistsException): ResponseEntity<ErrorResponse> =
        build(HttpStatus.CONFLICT, ex.message ?: "Email already exists")

    @ExceptionHandler(InvalidCredentialsException::class)
    fun handleInvalidCredentials(ex: InvalidCredentialsException): ResponseEntity<ErrorResponse> =
        build(HttpStatus.UNAUTHORIZED, ex.message ?: "Invalid credentials")

    @ExceptionHandler(InvalidTokenException::class)
    fun handleInvalidToken(ex: InvalidTokenException): ResponseEntity<ErrorResponse> =
        build(HttpStatus.UNAUTHORIZED, ex.message ?: "Invalid token")

    @ExceptionHandler(TooManyRequestsException::class)
    fun handleTooManyRequests(ex: TooManyRequestsException): ResponseEntity<ErrorResponse> =
        build(HttpStatus.TOO_MANY_REQUESTS, ex.message ?: "Too many requests")

    @ExceptionHandler(UnauthorizedException::class)
    fun handleUnauthorized(ex: UnauthorizedException): ResponseEntity<ErrorResponse> =
        build(HttpStatus.UNAUTHORIZED, ex.message ?: "Unauthorized")

    @ExceptionHandler(UserNotFoundException::class)
    fun handleUserNotFound(ex: UserNotFoundException): ResponseEntity<ErrorResponse> =
        build(HttpStatus.NOT_FOUND, ex.message ?: "User not found")

    @ExceptionHandler(PayloadDecryptionException::class)
    fun handlePayloadDecryption(ex: PayloadDecryptionException): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_REQUEST, ex.message ?: "Failed to decrypt payload")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val message = ex.bindingResult.fieldErrors
            .joinToString("; ") { "${it.field}: ${it.defaultMessage}" }
        return build(HttpStatus.BAD_REQUEST, message.ifBlank { "Validation failed" })
    }

    private fun build(status: HttpStatus, message: String): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(status).body(
            ErrorResponse(
                timestamp = Instant.now(),
                status = status.value(),
                error = status.reasonPhrase,
                message = message,
            ),
        )
}
