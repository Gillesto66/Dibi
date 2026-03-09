package com.example.dibi_android.data.remote

import com.example.dibi_android.data.model.User
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * 🔐 AUTH API SERVICE - Service d'authentification
 */

data class GoogleAuthRequest(
    val idToken: String
)

data class PhoneAuthRequest(
    val phoneNumber: String,
    val verificationCode: String? = null
)

data class ReconnectRequest(
    val phoneNumber: String? = null,
    val email: String? = null
)

data class AuthResponse(
    val success: Boolean,
    val user: User?,
    val token: String?,
    val error: String?
)

interface AuthApiService {
    
    @POST("auth/google")
    suspend fun authenticateWithGoogle(
        @Body request: GoogleAuthRequest
    ): Response<AuthResponse>
    
    @POST("auth/phone/send")
    suspend fun sendPhoneVerification(
        @Body request: PhoneAuthRequest
    ): Response<AuthResponse>
    
    @POST("auth/phone/verify")
    suspend fun verifyPhoneCode(
        @Body request: PhoneAuthRequest
    ): Response<AuthResponse>
    
    @POST("auth/reconnect")
    suspend fun reconnect(
        @Body request: ReconnectRequest
    ): Response<AuthResponse>
    
    @POST("auth/refresh")
    suspend fun refreshToken(
        @Body request: Map<String, String>
    ): Response<AuthResponse>
    
    @POST("auth/logout")
    suspend fun logout(
        @Body request: Map<String, String>
    ): Response<Map<String, Any>>
}