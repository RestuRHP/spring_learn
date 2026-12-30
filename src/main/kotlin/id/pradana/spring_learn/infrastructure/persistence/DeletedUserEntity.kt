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
@Table(name = "deleted_users")
data class DeletedUserEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(name = "original_user_id", nullable = false)
    val originalUserId: UUID,

    @Column(nullable = false, length = 100)
    val name: String,

    @Column(nullable = false, length = 255)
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
    val phoneNumber: String? = null,

    @Column(name = "occupation", length = 100)
    val occupation: String? = null,

    @Column(name = "address", length = 500)
    val address: String? = null,

    @Column(name = "deleted_at", nullable = false)
    val deletedAt: Instant = Instant.now(),
)
