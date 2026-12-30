package id.pradana.spring_learn.infrastructure.persistence

import id.pradana.spring_learn.domain.model.Gender
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "users")
data class UserEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(nullable = false, length = 100)
    val name: String,

    @Column(nullable = false, unique = true, length = 255)
    val email: String,

    @Column(name = "password_hash", nullable = false, length = 255)
    val passwordHash: String,

    @Column(name = "date_of_birth", nullable = false)
    val dateOfBirth: LocalDate,

    @Column(name = "fcm_token", length = 512)
    val fcmToken: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 20)
    val gender: Gender? = null,

    @Column(name = "phone_number", length = 30)
    var phoneNumber: String? = null,

    @Column(name = "occupation", length = 100)
    var occupation: String? = null,

    @Column(name = "address", length = 500)
    var address: String? = null,

    @Column(name = "refresh_token", length = 1024)
    var refreshToken: String? = null,

    @Column(name = "refresh_token_expires_at")
    var refreshTokenExpiresAt: Instant? = null,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
)
