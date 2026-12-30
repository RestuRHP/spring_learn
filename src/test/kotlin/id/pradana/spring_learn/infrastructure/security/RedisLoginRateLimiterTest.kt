package id.pradana.spring_learn.infrastructure.security

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.ValueOperations
import java.util.concurrent.TimeUnit

class RedisLoginRateLimiterTest {

    private lateinit var redisTemplate: StringRedisTemplate
    private lateinit var valueOperations: ValueOperations<String, String>
    private lateinit var limiter: RedisLoginRateLimiter

    @BeforeEach
    fun setUp() {
        redisTemplate = mockk()
        valueOperations = mockk()
        every { redisTemplate.opsForValue() } returns valueOperations
        limiter = RedisLoginRateLimiter(redisTemplate)
    }

    @Test
    fun `isBlocked should return true when attempts reach max`() {
        every { valueOperations.get("login:failed:john@example.com:1.2.3.4") } returns "5"

        assertTrue(limiter.isBlocked("john@example.com", "1.2.3.4"))
    }

    @Test
    fun `isBlocked should return false when under max`() {
        every { valueOperations.get("login:failed:john@example.com:1.2.3.4") } returns "4"

        assertFalse(limiter.isBlocked("john@example.com", "1.2.3.4"))
    }

    @Test
    fun `isBlocked should return false when no record`() {
        every { valueOperations.get("login:failed:john@example.com:1.2.3.4") } returns null

        assertFalse(limiter.isBlocked("john@example.com", "1.2.3.4"))
    }

    @Test
    fun `recordFailure should increment and set expiry on first failure`() {
        every { valueOperations.increment("login:failed:john@example.com:1.2.3.4") } returns 1L
        every { redisTemplate.expire("login:failed:john@example.com:1.2.3.4", 3600L, TimeUnit.SECONDS) } returns true

        limiter.recordFailure("john@example.com", "1.2.3.4")

        verify { redisTemplate.expire("login:failed:john@example.com:1.2.3.4", 3600L, TimeUnit.SECONDS) }
    }

    @Test
    fun `recordFailure should not reset expiry on subsequent failures`() {
        every { valueOperations.increment("login:failed:john@example.com:1.2.3.4") } returns 3L

        limiter.recordFailure("john@example.com", "1.2.3.4")

        verify(exactly = 0) { redisTemplate.expire(any<String>(), any<Long>(), any<TimeUnit>()) }
    }

    @Test
    fun `reset should delete the key`() {
        every { redisTemplate.delete("login:failed:john@example.com:1.2.3.4") } returns true

        limiter.reset("john@example.com", "1.2.3.4")

        verify { redisTemplate.delete("login:failed:john@example.com:1.2.3.4") }
    }

    @Test
    fun `key should normalize email case`() {
        every { valueOperations.get("login:failed:john@example.com:1.2.3.4") } returns null

        limiter.isBlocked("John@Example.COM", "1.2.3.4")

        verify { valueOperations.get("login:failed:john@example.com:1.2.3.4") }
    }
}
