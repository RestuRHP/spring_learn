package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.application.dto.UpdateProfileRequest
import id.pradana.spring_learn.domain.exception.UserNotFoundException
import id.pradana.spring_learn.domain.model.Gender
import id.pradana.spring_learn.domain.model.User
import id.pradana.spring_learn.domain.repository.DeletedUserRepository
import id.pradana.spring_learn.domain.repository.UserRepository
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.Optional
import java.util.UUID

class ProfileServiceImplTest {

    private lateinit var userRepository: UserRepository
    private lateinit var deletedUserRepository: DeletedUserRepository
    private lateinit var profileService: ProfileServiceImpl

    @BeforeEach
    fun setUp() {
        userRepository = mockk()
        deletedUserRepository = mockk {
            every { save(any()) } answers { firstArg() }
        }
        profileService = ProfileServiceImpl(userRepository, deletedUserRepository)
    }

    private fun sampleUser(id: UUID = UUID.randomUUID()) = User(
        id = id,
        name = "John Doe",
        email = "john@example.com",
        passwordHash = "hashed",
        dateOfBirth = LocalDate.of(1995, 5, 20),
        fcmToken = "fcm-token",
        gender = Gender.MALE,
    )

    @Test
    fun `getProfile should return user data`() {
        val user = sampleUser()
        every { userRepository.findById(user.id!!) } returns Optional.of(user)

        val profile = profileService.getProfile(user.id!!)

        assertEquals(user.id, profile.id)
        assertEquals("john@example.com", profile.email)
        assertEquals(Gender.MALE, profile.gender)
        assertNull(profile.phoneNumber)
    }

    @Test
    fun `getProfile should throw when user not found`() {
        val id = UUID.randomUUID()
        every { userRepository.findById(id) } returns Optional.empty()

        assertThrows(UserNotFoundException::class.java) {
            profileService.getProfile(id)
        }
    }

    @Test
    fun `updateProfile should update only provided fields`() {
        val user = sampleUser()
        val savedSlot = slot<User>()
        every { userRepository.findById(user.id!!) } returns Optional.of(user)
        every { userRepository.save(capture(savedSlot)) } answers { firstArg() }

        val profile = profileService.updateProfile(
            user.id!!,
            UpdateProfileRequest(phoneNumber = "08123456789", occupation = "Engineer"),
        )

        assertEquals("08123456789", savedSlot.captured.phoneNumber)
        assertEquals("Engineer", savedSlot.captured.occupation)
        assertNull(savedSlot.captured.address)
        assertEquals(Gender.MALE, savedSlot.captured.gender)
        assertEquals("08123456789", profile.phoneNumber)
    }

    @Test
    fun `deleteAccount should archive user then delete it`() {
        val user = sampleUser()
        val archivedSlot = slot<id.pradana.spring_learn.domain.model.DeletedUser>()
        every { userRepository.findById(user.id!!) } returns Optional.of(user)
        every { deletedUserRepository.save(capture(archivedSlot)) } answers { firstArg() }
        every { userRepository.deleteById(user.id!!) } just Runs

        profileService.deleteAccount(user.id!!)

        assertEquals(user.id, archivedSlot.captured.originalUserId)
        assertEquals("john@example.com", archivedSlot.captured.email)
        assertEquals("hashed", archivedSlot.captured.passwordHash)
        assertNotNull(archivedSlot.captured.deletedAt)
        verify { userRepository.deleteById(user.id!!) }
    }

    @Test
    fun `deleteAccount should throw when user not found`() {
        val id = UUID.randomUUID()
        every { userRepository.findById(id) } returns Optional.empty()

        assertThrows(UserNotFoundException::class.java) {
            profileService.deleteAccount(id)
        }
        verify(exactly = 0) { deletedUserRepository.save(any()) }
    }
}
