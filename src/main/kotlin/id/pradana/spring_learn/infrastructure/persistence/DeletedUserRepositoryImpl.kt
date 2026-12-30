package id.pradana.spring_learn.infrastructure.persistence

import id.pradana.spring_learn.domain.model.DeletedUser
import id.pradana.spring_learn.domain.repository.DeletedUserRepository
import org.springframework.stereotype.Repository

@Repository
class DeletedUserRepositoryImpl(
    private val jpaRepository: DeletedUserJpaRepository,
) : DeletedUserRepository {

    override fun save(deletedUser: DeletedUser): DeletedUser {
        val entity = DeletedUserEntity(
            originalUserId = deletedUser.originalUserId,
            name = deletedUser.name,
            email = deletedUser.email,
            passwordHash = deletedUser.passwordHash,
            dateOfBirth = deletedUser.dateOfBirth,
            fcmToken = deletedUser.fcmToken,
            gender = deletedUser.gender,
            phoneNumber = deletedUser.phoneNumber,
            occupation = deletedUser.occupation,
            address = deletedUser.address,
            deletedAt = deletedUser.deletedAt,
        )
        return jpaRepository.save(entity).toDomain()
    }

    private fun DeletedUserEntity.toDomain() = DeletedUser(
        id = id,
        originalUserId = originalUserId,
        name = name,
        email = email,
        passwordHash = passwordHash,
        dateOfBirth = dateOfBirth,
        fcmToken = fcmToken,
        gender = gender,
        phoneNumber = phoneNumber,
        occupation = occupation,
        address = address,
        deletedAt = deletedAt,
    )
}
