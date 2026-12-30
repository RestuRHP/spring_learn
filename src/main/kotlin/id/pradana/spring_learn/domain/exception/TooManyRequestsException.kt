package id.pradana.spring_learn.domain.exception

class TooManyRequestsException(retryAfterSeconds: Long = 3600) :
    RuntimeException("Too many failed login attempts. Try again in $retryAfterSeconds seconds") {
    val retryAfterSeconds: Long = retryAfterSeconds
}
