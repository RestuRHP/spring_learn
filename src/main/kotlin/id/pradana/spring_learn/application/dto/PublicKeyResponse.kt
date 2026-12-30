package id.pradana.spring_learn.application.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class PublicKeyResponse(
    @JsonProperty("public_key")
    val publicKey: String,
)
