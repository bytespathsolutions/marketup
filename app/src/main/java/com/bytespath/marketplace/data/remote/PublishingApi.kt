package com.bytespath.marketplace.data.remote

import com.bytespath.marketplace.data.models.*
import retrofit2.Response
import retrofit2.http.*

interface PublishingApi {

    @GET("api/instagram/oauth/authorize")
    suspend fun getInstagramAuthorizeUrl(): MetaAuthorizeDto

    @GET("api/facebook/oauth/authorize")
    suspend fun getFacebookAuthorizeUrl(): MetaAuthorizeDto

    @GET("api/meta/oauth/authorize")
    suspend fun getMetaAuthorizeUrl(): MetaAuthorizeDto

    @GET("api/social/accounts")
    suspend fun getConnectedAccounts(): ConnectedAccountsListDto

    @DELETE("api/social/accounts/{id}")
    suspend fun disconnectAccount(@Path("id") accountId: String): Response<Unit>

    @POST("api/social/publish-now")
    suspend fun publishNow(@Body request: PublishNowRequestDto): List<PublishingJobDto>

    @POST("api/social/schedule")
    suspend fun schedulePost(@Body request: SchedulePostRequestDto): List<PublishingJobDto>

    @GET("api/social/jobs/{id}/status")
    suspend fun getJobStatus(@Path("id") jobId: String): PublishingJobDto

    @GET("api/social/posts/{id}/publishing-history")
    suspend fun getPostPublishingHistory(@Path("id") postId: String): PostPublishingHistoryDto

    @POST("auth/cognito-login")
    suspend fun cognitoLogin(@Header("Authorization") cognitoAuthHeader: String): CognitoLoginResponseDto

    @POST("auth/link/challenge")
    suspend fun createLinkChallenge(@Header("Authorization") cognitoAuthHeader: String): AccountLinkChallengeResponseDto

    @POST("auth/link/verify")
    suspend fun verifyAndLinkAccount(@Header("Authorization") cognitoAuthHeader: String, @Body request: AccountLinkVerifyRequestDto): Response<Map<String, String>>
}
