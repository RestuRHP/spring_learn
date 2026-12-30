package id.pradana.spring_learn.domain.repository

import id.pradana.spring_learn.domain.model.User
import java.util.Optional
import java.util.UUID

interface UserRepository {
    fun save(user: User): User
    fun findByEmail(email: String): Optional<User>
    fun findById(id: UUID): Optional<User>
    fun existsByEmail(email: String): Boolean
    fun updateRefreshToken(userId: UUID, refreshToken: String, expiresAt: java.time.Instant): User
    fun deleteById(id: UUID)
}
