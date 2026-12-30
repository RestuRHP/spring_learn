package id.pradana.spring_learn.application.service

import java.security.MessageDigest

object RefreshTokenHasher {

    fun hash(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
