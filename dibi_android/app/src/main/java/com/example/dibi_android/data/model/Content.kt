package com.example.dibi_android.data.model

import com.google.gson.annotations.SerializedName

data class Content(
    val id: String,
    @SerializedName("theme_id") val themeId: Int,
    val title: String,
    val body: String,
    val summary: String?,
    val source: String?,
    @SerializedName("difficulty_level") val difficultyLevel: Int = 1,
    @SerializedName("estimated_read_time") val estimatedReadTime: Int = 3,
    @SerializedName("image_url") val imageUrl: String?,
    @SerializedName("created_at") val createdAt: String,
    val themes: Theme? = null
)

data class Theme(
    val id: Int,
    val name: String,
    val description: String?,
    @SerializedName("icon_url") val iconUrl: String?
)

data class User(
    val id: String,
    val email: String?,
    @SerializedName("phone_number") val phoneNumber: String?,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("avatar_url") val avatarUrl: String?,
    @SerializedName("is_premium") val isPremium: Boolean = false,
    @SerializedName("onboarding_completed") val onboardingCompleted: Boolean = false
)

data class UserStats(
    @SerializedName("user_id") val userId: String,
    @SerializedName("full_name") val fullName: String?,
    @SerializedName("is_premium") val isPremium: Boolean,
    @SerializedName("contents_viewed") val contentsViewed: Int,
    @SerializedName("contents_liked") val contentsLiked: Int,
    @SerializedName("contents_shared") val contentsShared: Int,
    @SerializedName("last_interaction_at") val lastInteractionAt: String?
)

data class Interaction(
    @SerializedName("user_id") val userId: String,
    @SerializedName("content_id") val contentId: String,
    val liked: Boolean?,
    val viewed: Boolean = true,
    val shared: Boolean = false
)

data class NotificationSettings(
    @SerializedName("user_id") val userId: String,
    val enabled: Boolean = true,
    @SerializedName("preferred_hour") val preferredHour: Int = 9,
    @SerializedName("preferred_minute") val preferredMinute: Int = 0,
    val timezone: String = "UTC"
)

data class UserPreference(
    @SerializedName("user_id") val userId: String,
    @SerializedName("theme_id") val themeId: Int,
    val weight: Float = 1.0f,
    val themes: Theme? = null
)
