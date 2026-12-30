package id.pradana.spring_learn.presentation.controller

import id.pradana.spring_learn.application.dto.ProfileResponse
import id.pradana.spring_learn.application.dto.UpdateProfileRequest
import id.pradana.spring_learn.application.service.ProfileService
import id.pradana.spring_learn.domain.exception.UnauthorizedException
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/profile")
class ProfileController(
    private val profileService: ProfileService,
) {

    @GetMapping
    fun getProfile(): ResponseEntity<ProfileResponse> {
        return ResponseEntity.ok(profileService.getProfile(currentUserId()))
    }

    @PutMapping
    fun updateProfile(@Valid @RequestBody request: UpdateProfileRequest): ResponseEntity<ProfileResponse> {
        return ResponseEntity.ok(profileService.updateProfile(currentUserId(), request))
    }

    @DeleteMapping
    fun deleteAccount(): ResponseEntity<Void> {
        profileService.deleteAccount(currentUserId())
        return ResponseEntity.noContent().build()
    }

    private fun currentUserId(): UUID {
        val principal = SecurityContextHolder.getContext().authentication?.principal as? String
            ?: throw UnauthorizedException("Missing authentication")
        return try {
            UUID.fromString(principal)
        } catch (e: IllegalArgumentException) {
            throw UnauthorizedException("Invalid authentication principal")
        }
    }
}
