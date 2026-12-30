package id.pradana.spring_learn.infrastructure.persistence

import id.pradana.spring_learn.domain.model.User
import id.pradana.spring_learn.domain.repository.UserRepository
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.Optional
import java.util.UUID

@Repository
class UserRepositoryImpl(
    private val jpaRepository: UserJpaRepository,
) : UserRepository {

    override fun save(user: User): User {
        val entity = user.id?.let { jpaRepository.findById(it).orElse(null) }
            ?.copy(
                name = user.name,
                email = user.email,
                passwordHash = user.passwordHash,
                dateOfBirth = user.dateOfBirth,
                fcmToken = user.fcmToken,
                gender = user.gender,
                phoneNumber = user.phoneNumber,
                occupation = user.occupation,
                address = user.address,
                refreshToken = user.refreshToken,
                refreshTokenExpiresAt = user.refreshTokenExpiresAt,
                updatedAt = Instant.now(),
            )
            ?: UserEntity(
                name = user.name,
                email = user.email,
                passwordHash = user.passwordHash,
                dateOfBirth = user.dateOfBirth,
                fcmToken = user.fcmToken,
                gender = user.gender,
                phoneNumber = user.phoneNumber,
                occupation = user.occupation,
                address = user.address,
                refreshToken = user.refreshToken,
                refreshTokenExpiresAt = user.refreshTokenExpiresAt,
            )
        return jpaRepository.save(entity).toDomain()
    }

    override fun findByEmail(email: String): Optional<User> =
        jpaRepository.findByEmail(email).map { it.toDomain() }

    override fun findById(id: UUID): Optional<User> =
        jpaRepository.findById(id).map { it.toDomain() }

    override fun existsByEmail(email: String): Boolean =
        jpaRepository.existsByEmail(email)

    override fun updateRefreshToken(userId: UUID, refreshToken: String, expiresAt: Instant): User {
        val entity = jpaRepository.findById(userId).orElseThrow {
            id.pradana.spring_learn.domain.exception.UserNotFoundException(userId)
        }
        entity.refreshToken = refreshToken
        entity.refreshTokenExpiresAt = expiresAt
        entity.updatedAt = Instant.now()
        return jpaRepository.save(entity).toDomain()
    }

    override fun deleteById(id: UUID) {
        jpaRepository.deleteById(id)
    }

    private fun UserEntity.toDomain() = User(
        id = id,
        name = name,
        email = email,
        passwordHash = passwordHash,
        dateOfBirth = dateOfBirth,
        fcmToken = fcmToken,
        gender = gender,
        phoneNumber = phoneNumber,
        occupation = occupation,
        address = address,
        refreshToken = refreshToken,
        refreshTokenExpiresAt = refreshTokenExpiresAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
