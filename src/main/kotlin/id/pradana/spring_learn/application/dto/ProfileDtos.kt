package id.pradana.spring_learn.application.dto

import id.pradana.spring_learn.domain.model.Gender
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.util.UUID

data class UpdateProfileRequest(
    @field:Size(max = 30, message = "Phone number must be at most 30 characters")
    val phoneNumber: String? = null,

    @field:Size(max = 100, message = "Occupation must be at most 100 characters")
    val occupation: String? = null,

    @field:Size(max = 500, message = "Address must be at most 500 characters")
    val address: String? = null,
)

data class ProfileResponse(
    val id: UUID,
    val name: String,
    val email: String,
    val dateOfBirth: LocalDate,
    val fcmToken: String?,
    val gender: Gender?,
    val phoneNumber: String?,
    val occupation: String?,
    val address: String?,
)
