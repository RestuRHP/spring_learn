package id.pradana.spring_learn.application.service

import id.pradana.spring_learn.application.dto.AuthResponse
import id.pradana.spring_learn.application.dto.LoginRequest
import id.pradana.spring_learn.application.dto.RefreshTokenRequest
import id.pradana.spring_learn.application.dto.RegisterRequest

interface AuthService {
    fun register(request: RegisterRequest): AuthResponse
    fun login(request: LoginRequest, clientIp: String): AuthResponse
    fun refreshToken(request: RefreshTokenRequest): AuthResponse
}
