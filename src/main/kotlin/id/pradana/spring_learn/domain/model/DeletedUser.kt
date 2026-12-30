package id.pradana.spring_learn.domain.model

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DeletedUser(
    val id: UUID? = null,
    val originalUserId: UUID,
    val name: String,
    val email: String,
    val passwordHash: String,
    val dateOfBirth: LocalDate,
    val fcmToken: String? = null,
    val gender: Gender? = null,
    val phoneNumber: String? = null,
    val occupation: String? = null,
    val address: String? = null,
    val deletedAt: Instant = Instant.now(),
)
