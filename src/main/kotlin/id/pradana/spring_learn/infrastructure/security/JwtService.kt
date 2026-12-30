package id.pradana.spring_learn.infrastructure.security

import id.pradana.spring_learn.application.service.TokenService
import id.pradana.spring_learn.domain.model.User
import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.util.Date
import java.util.UUID
import javax.crypto.SecretKey

@Service
class JwtService(
    @Value("\${jwt.secret}") private val secret: String,
    @Value("\${jwt.access-expiration-ms}") override val accessTokenExpirationMs: Long,
    @Value("\${jwt.refresh-expiration-ms}") override val refreshTokenExpirationMs: Long,
) : TokenService {

    private val key: SecretKey = Keys.hmacShaKeyFor(secret.toByteArray())

    override fun generateAccessToken(user: User): String = buildToken(
        subject = user.id.toString(),
        email = user.email,
        type = "access",
        expirationMs = accessTokenExpirationMs,
    )

    override fun generateRefreshToken(user: User): String = buildToken(
        subject = user.id.toString(),
        email = user.email,
        type = "refresh",
        expirationMs = refreshTokenExpirationMs,
    )

    override fun parseRefreshToken(token: String): UUID? {
        return try {
            val claims = parse(token)
            if (claims["type"] != "refresh") return null
            UUID.fromString(claims.subject)
        } catch (e: Exception) {
            null
        }
    }

    fun extractUserId(token: String): UUID? = try {
        UUID.fromString(parse(token).subject)
    } catch (e: Exception) {
        null
    }

    private fun buildToken(subject: String, email: String, type: String, expirationMs: Long): String {
        val now = Date()
        return Jwts.builder()
            .subject(subject)
            .claim("email", email)
            .claim("type", type)
            .issuedAt(now)
            .expiration(Date(now.time + expirationMs))
            .signWith(key)
            .compact()
    }

    private fun parse(token: String): Claims =
        Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .payload
}
