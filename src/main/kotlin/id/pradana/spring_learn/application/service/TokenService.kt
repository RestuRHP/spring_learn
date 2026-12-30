package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.domain.model.User
import java.util.UUID

interface TokenService {
    val accessTokenExpirationMs: Long
    val refreshTokenExpirationMs: Long

    fun generateAccessToken(user: User): String
    fun generateRefreshToken(user: User): String
    fun parseRefreshToken(token: String): UUID?
}
