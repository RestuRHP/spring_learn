package id.pradana.spring_learn.infrastructure.security

import id.pradana.spring_learn.application.service.LoginRateLimiter
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

@Component
class RedisLoginRateLimiter(
    private val redisTemplate: StringRedisTemplate,
) : LoginRateLimiter {

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5L
        const val WINDOW_SECONDS = 3600L
        private const val KEY_PREFIX = "login:failed:"
    }

    override fun isBlocked(email: String, clientIp: String): Boolean {
        val count = redisTemplate.opsForValue().get(key(email, clientIp))?.toLongOrNull() ?: 0L
        return count >= MAX_FAILED_ATTEMPTS
    }

    override fun recordFailure(email: String, clientIp: String) {
        val key = key(email, clientIp)
        val count = redisTemplate.opsForValue().increment(key) ?: 1L
        if (count == 1L) {
            redisTemplate.expire(key, WINDOW_SECONDS, TimeUnit.SECONDS)
        }
    }

    override fun reset(email: String, clientIp: String) {
        redisTemplate.delete(key(email, clientIp))
    }

    private fun key(email: String, clientIp: String): String =
        "$KEY_PREFIX${email.lowercase()}:$clientIp"
}
