package id.pradana.spring_learn.application.service

interface LoginRateLimiter {
    fun isBlocked(email: String, clientIp: String): Boolean
    fun recordFailure(email: String, clientIp: String)
    fun reset(email: String, clientIp: String)
}
