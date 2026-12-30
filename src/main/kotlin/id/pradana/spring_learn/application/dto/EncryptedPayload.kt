package id.pradana.spring_learn.application.dto

import com.fasterxml.jackson.annotation.JsonAlias
import com.fasterxml.jackson.annotation.JsonProperty

data class EncryptedPayload(
    @JsonProperty("encrypted_key")
    @JsonAlias("encryptedKey")
    val encryptedKey: String,
    val nonce: String,
    val ciphertext: String,
)
