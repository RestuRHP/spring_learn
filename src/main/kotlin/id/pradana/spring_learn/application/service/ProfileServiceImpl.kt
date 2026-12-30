package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.application.dto.ProfileResponse
import id.pradana.spring_learn.application.dto.UpdateProfileRequest
import id.pradana.spring_learn.domain.exception.UserNotFoundException
import id.pradana.spring_learn.domain.model.DeletedUser
import id.pradana.spring_learn.domain.model.User
import id.pradana.spring_learn.domain.repository.DeletedUserRepository
import id.pradana.spring_learn.domain.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class ProfileServiceImpl(
    private val userRepository: UserRepository,
    private val deletedUserRepository: DeletedUserRepository,
) : ProfileService {

    override fun getProfile(userId: UUID): ProfileResponse {
        val user = findUser(userId)
        return user.toProfileResponse()
    }

    @Transactional
    override fun updateProfile(userId: UUID, request: UpdateProfileRequest): ProfileResponse {
        val user = findUser(userId)
        val updated = user.copy(
            phoneNumber = request.phoneNumber ?: user.phoneNumber,
            occupation = request.occupation ?: user.occupation,
            address = request.address ?: user.address,
        )
        return userRepository.save(updated).toProfileResponse()
    }

    @Transactional
    override fun deleteAccount(userId: UUID) {
        val user = findUser(userId)
        deletedUserRepository.save(user.toDeletedUser())
        userRepository.deleteById(user.id!!)
    }

    private fun findUser(userId: UUID): User =
        userRepository.findById(userId).orElseThrow { UserNotFoundException(userId) }

    private fun User.toProfileResponse() = ProfileResponse(
        id = id!!,
        name = name,
        email = email,
        dateOfBirth = dateOfBirth,
        fcmToken = fcmToken,
        gender = gender,
        phoneNumber = phoneNumber,
        occupation = occupation,
        address = address,
    )

    private fun User.toDeletedUser() = DeletedUser(
        originalUserId = id!!,
        name = name,
        email = email,
        passwordHash = passwordHash,
        dateOfBirth = dateOfBirth,
        fcmToken = fcmToken,
        gender = gender,
        phoneNumber = phoneNumber,
        occupation = occupation,
        address = address,
    )
}
