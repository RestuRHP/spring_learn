package id.pradana.spring_learn.domain.model

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class User(
    val id: UUID? = null,
    val name: String,
    val email: String,
    val passwordHash: String,
    val dateOfBirth: LocalDate,
    val fcmToken: String? = null,
    val gender: Gender? = null,
    val phoneNumber: String? = null,
    val occupation: String? = null,
    val address: String? = null,
    val refreshToken: String? = null,
    val refreshTokenExpiresAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)
