package com.example.dibi_android.data.remote

import com.example.dibi_android.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface DibiApiService {
    
    // Content endpoints
    @GET("content/daily")
    suspend fun getDailyContent(): Response<Content>
    
    @GET("content/{id}")
    suspend fun getContentById(@Path("id") contentId: String): Response<Content>
    
    @POST("content/{id}/interact")
    suspend fun interactWithContent(
        @Path("id") contentId: String,
        @Body interaction: InteractionRequest
    ): Response<SuccessResponse>
    
    @GET("content/history")
    suspend fun getContentHistory(): Response<List<ContentHistoryItem>>
    
    @POST("content/{id}/share-image")
    suspend fun generateShareImage(@Path("id") contentId: String): Response<ShareImageResponse>
    
    // User endpoints
    @GET("user/profile")
    suspend fun getUserProfile(): Response<UserStats>
    
    @PUT("user/profile")
    suspend fun updateUserProfile(@Body profile: UpdateProfileRequest): Response<User>
    
    @GET("user/preferences")
    suspend fun getUserPreferences(): Response<List<UserPreference>>
    
    @PUT("user/preferences")
    suspend fun updateUserPreferences(@Body preferences: UpdatePreferencesRequest): Response<SuccessResponse>
    
    @POST("user/premium")
    suspend fun activatePremium(): Response<PremiumResponse>
    
    // Notification endpoints
    @POST("notifications/token")
    suspend fun registerFCMToken(@Body request: FCMTokenRequest): Response<SuccessResponse>
    
    @DELETE("notifications/token")
    suspend fun unregisterFCMToken(@Body request: FCMTokenDeleteRequest): Response<SuccessResponse>
    
    @GET("notifications/settings")
    suspend fun getNotificationSettings(): Response<NotificationSettings>
    
    @PUT("notifications/settings")
    suspend fun updateNotificationSettings(@Body settings: NotificationSettings): Response<NotificationSettings>
    
    // Public endpoints
    @GET("themes")
    suspend fun getThemes(): Response<List<Theme>>
}

// Request/Response models
data class InteractionRequest(
    val liked: Boolean?,
    val shared: Boolean = false
)

data class UpdateProfileRequest(
    val full_name: String?,
    val avatar_url: String?
)

data class UpdatePreferencesRequest(
    val theme_ids: List<Int>
)

data class FCMTokenRequest(
    val token: String,
    val device_id: String
)

data class FCMTokenDeleteRequest(
    val device_id: String
)

data class SuccessResponse(
    val success: Boolean
)

data class ShareImageResponse(
    val imageUrl: String
)

data class PremiumResponse(
    val success: Boolean,
    val is_premium: Boolean
)

data class ContentHistoryItem(
    val content_id: String,
    val liked: Boolean?,
    val created_at: String,
    val contents: Content
)
