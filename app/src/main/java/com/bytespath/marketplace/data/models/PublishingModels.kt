package com.bytespath.marketplace.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SocialAccountDto(
    val id: String,
    @SerialName("business_id") val businessId: String,
    val platform: String, // "instagram" or "facebook"
    @SerialName("account_id") val accountId: String,
    @SerialName("account_name") val accountName: String,
    @SerialName("profile_picture_url") val profilePictureUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ConnectedAccountsListDto(
    val accounts: List<SocialAccountDto>
)

@Serializable
data class MetaAuthorizeDto(
    @SerialName("authorization_url") val authorizationUrl: String
)

@Serializable
data class PublishNowRequestDto(
    @SerialName("post_id") val postId: String,
    @SerialName("target_account_ids") val targetAccountIds: List<String>,
    @SerialName("custom_image_url") val customImageUrl: String? = null
)

@Serializable
data class SchedulePostRequestDto(
    @SerialName("post_id") val postId: String,
    @SerialName("target_account_ids") val targetAccountIds: List<String>,
    @SerialName("scheduled_at") val scheduledAt: String
)

@Serializable
data class PublishingJobDto(
    val id: String,
    @SerialName("post_id") val postId: String,
    @SerialName("business_id") val businessId: String,
    @SerialName("social_account_id") val socialAccountId: String,
    val platform: String,
    @SerialName("account_name") val accountName: String? = null,
    val status: String, // APPROVED, SCHEDULED, QUEUED, PUBLISHING, PUBLISHED, FAILED, REQUIRES_RECONCILIATION
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("platform_post_id") val platformPostId: String? = null,
    @SerialName("image_url") val imageUrl: String,
    @SerialName("caption_text") val captionText: String,
    @SerialName("retry_count") val retryCount: Int = 0,
    @SerialName("max_retries") val maxRetries: Int = 3,
    @SerialName("error_message") val errorMessage: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class PublishingLogDto(
    val id: String,
    @SerialName("publish_job_id") val publishJobId: String,
    val status: String,
    val message: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class PostPublishingHistoryDto(
    @SerialName("post_id") val postId: String,
    @SerialName("overall_status") val overallStatus: String,
    val jobs: List<PublishingJobDto>,
    val logs: List<PublishingLogDto>
)

@Serializable
data class CognitoLoginResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
    val status: String
)

@Serializable
data class AccountLinkChallengeResponseDto(
    @SerialName("challenge_id") val challengeId: String
)

@Serializable
data class AccountLinkVerifyRequestDto(
    @SerialName("challenge_id") val challengeId: String,
    val email: String,
    val password: String
)
