package com.bytespath.marketplace.data.repository

import com.bytespath.marketplace.data.local.TokenManager
import com.bytespath.marketplace.data.models.*
import com.bytespath.marketplace.data.remote.PublishingApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

class PublishingRepository(
    private val api: PublishingApi,
    private val tokenManager: TokenManager,
    private val authRepository: AuthRepository? = null
) {
    private val _cachedAccounts = MutableStateFlow<List<SocialAccountDto>>(emptyList())
    val cachedAccounts: StateFlow<List<SocialAccountDto>> = _cachedAccounts.asStateFlow()
    suspend fun getInstagramAuthorizeUrl(): Result<String> {
        return runCatching {
            val response = api.getInstagramAuthorizeUrl()
            response.authorizationUrl
        }
    }

    suspend fun getFacebookAuthorizeUrl(): Result<String> {
        return runCatching {
            val response = api.getFacebookAuthorizeUrl()
            response.authorizationUrl
        }
    }

    suspend fun getMetaAuthorizeUrl(): Result<String> {
        return runCatching {
            val response = api.getMetaAuthorizeUrl()
            response.authorizationUrl
        }
    }

    suspend fun getConnectedAccounts(): Result<List<SocialAccountDto>> {
        return runCatching {
            val response = api.getConnectedAccounts()
            val active = response.accounts.filter { it.isActive }
            _cachedAccounts.value = active
            active
        }
    }

    suspend fun disconnectAccount(accountId: String): Result<Unit> {
        return runCatching {
            val response = api.disconnectAccount(accountId)
            if (!response.isSuccessful) {
                throw Exception("Failed to disconnect account (HTTP ${response.code()})")
            }
            _cachedAccounts.value = _cachedAccounts.value.filterNot { it.id == accountId }
        }
    }

    suspend fun publishNow(postId: String, targetAccountIds: List<String>, customImageUrl: String? = null): Result<List<PublishingJobDto>> {
        return runCatching {
            api.publishNow(PublishNowRequestDto(postId, targetAccountIds, customImageUrl))
        }
    }

    suspend fun schedulePost(postId: String, targetAccountIds: List<String>, scheduledAtUtcIso: String): Result<List<PublishingJobDto>> {
        return runCatching {
            api.schedulePost(SchedulePostRequestDto(postId, targetAccountIds, scheduledAtUtcIso))
        }
    }

    suspend fun getJobStatus(jobId: String): Result<PublishingJobDto> {
        return runCatching {
            api.getJobStatus(jobId)
        }
    }

    suspend fun getPostPublishingHistory(postId: String): Result<PostPublishingHistoryDto> {
        return runCatching {
            api.getPostPublishingHistory(postId)
        }
    }

    suspend fun createLinkChallenge(): Result<String> {
        val cognitoToken = authRepository?.getFreshAccessToken()
            ?: tokenManager.getAuthState()?.accessToken
            ?: return Result.failure(Exception("Cognito session not found"))
        return runCatching {
            api.createLinkChallenge("Bearer $cognitoToken").challengeId
        }
    }

    suspend fun verifyAndLinkAccount(challengeId: String, email: String, password: String): Result<Unit> {
        val cognitoToken = authRepository?.getFreshAccessToken()
            ?: tokenManager.getAuthState()?.accessToken
            ?: return Result.failure(Exception("Cognito session not found"))
        return runCatching {
            val response = api.verifyAndLinkAccount("Bearer $cognitoToken", AccountLinkVerifyRequestDto(challengeId, email, password))
            if (!response.isSuccessful) {
                val errorBody = response.errorBody()?.string() ?: "Account linking failed"
                throw Exception(errorBody)
            }
            val body = response.body()
            if (body != null && body.containsKey("access_token") && body.containsKey("refresh_token")) {
                tokenManager.saveMarketUpTokens(body["access_token"]!!, body["refresh_token"]!!)
            }
        }
    }

    fun pollJobStatus(jobId: String, maxDurationMs: Long = 60000L): Flow<Result<PublishingJobDto>> = flow {
        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < maxDurationMs) {
            val result = getJobStatus(jobId)
            emit(result)
            result.onSuccess { job ->
                if (job.status == "PUBLISHED" || job.status == "FAILED" || job.status == "REQUIRES_RECONCILIATION") {
                    return@flow
                }
            }
            val elapsed = System.currentTimeMillis() - startTime
            val interval = when {
                elapsed < 10000L -> 3000L
                elapsed < 40000L -> 5000L
                else -> 10000L
            }
            delay(interval)
        }
    }
}
