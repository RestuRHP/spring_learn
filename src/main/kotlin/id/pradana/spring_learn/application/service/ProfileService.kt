package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.application.dto.ProfileResponse
import id.pradana.spring_learn.application.dto.UpdateProfileRequest
import java.util.UUID

interface ProfileService {
    fun getProfile(userId: UUID): ProfileResponse
    fun updateProfile(userId: UUID, request: UpdateProfileRequest): ProfileResponse
    fun deleteAccount(userId: UUID)
}
