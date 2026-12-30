package id.pradana.spring_learn.infrastructure.persistence

import id.pradana.spring_learn.domain.model.User
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@DataJpaTest
@Import(UserRepositoryImpl::class)
class UserRepositoryImplTest {

    @Autowired
    private lateinit var repository: UserRepositoryImpl

    private fun sampleUser(email: String = "test@example.com") = User(
        name = "Test User",
        email = email,
        passwordHash = "hashed-password",
        dateOfBirth = LocalDate.of(1995, 5, 20),
        fcmToken = "fcm-token",
    )

    @Test
    fun `save should persist user and generate id`() {
        val saved = repository.save(sampleUser())

        assertNotNull(saved.id)
        assertEquals("test@example.com", saved.email)
        assertEquals("Test User", saved.name)
        assertEquals("fcm-token", saved.fcmToken)
    }

    @Test
    fun `findByEmail should return saved user`() {
        repository.save(sampleUser())

        val found = repository.findByEmail("test@example.com")

        assertTrue(found.isPresent)
        assertEquals("Test User", found.get().name)
    }

    @Test
    fun `existsByEmail should reflect saved users`() {
        assertTrue(!repository.existsByEmail("new@example.com"))

        repository.save(sampleUser("new@example.com"))

        assertTrue(repository.existsByEmail("new@example.com"))
    }

    @Test
    fun `updateRefreshToken should store token and expiry`() {
        val saved = repository.save(sampleUser())
        val expiresAt = Instant.now().plusSeconds(3600)

        val updated = repository.updateRefreshToken(saved.id!!, "refresh-token", expiresAt)

        assertEquals("refresh-token", updated.refreshToken)
        assertEquals(expiresAt.truncatedTo(java.time.temporal.ChronoUnit.MILLIS),
            updated.refreshTokenExpiresAt?.truncatedTo(java.time.temporal.ChronoUnit.MILLIS))
    }

    @Test
    fun `findById should return saved user`() {
        val saved = repository.save(sampleUser())

        val found = repository.findById(saved.id!!)

        assertTrue(found.isPresent)
        assertEquals(saved.email, found.get().email)
    }

    @Test
    fun `deleteById should remove user so email can be registered again`() {
        val saved = repository.save(sampleUser("reused@example.com"))

        repository.deleteById(saved.id!!)

        assertTrue(repository.findById(saved.id!!).isEmpty)
        assertTrue(!repository.existsByEmail("reused@example.com"))

        val reRegistered = repository.save(sampleUser("reused@example.com"))
        assertNotNull(reRegistered.id)
        assertTrue(repository.existsByEmail("reused@example.com"))
    }
}
