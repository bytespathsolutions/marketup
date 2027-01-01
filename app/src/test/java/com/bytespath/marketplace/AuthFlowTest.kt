package com.bytespath.marketplace

import com.bytespath.marketplace.data.local.ITokenManager
import com.bytespath.marketplace.data.local.TokenManager
import com.bytespath.marketplace.data.models.AccountLinkChallengeResponseDto
import com.bytespath.marketplace.data.models.AccountLinkVerifyRequestDto
import com.bytespath.marketplace.data.remote.AuthInterceptor
import com.bytespath.marketplace.data.remote.PublishingApi
import com.bytespath.marketplace.data.repository.PublishingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthFlowTest {

    private class TestTokenManager(
        initialToken: String?,
        private val apiKey: String? = null
    ) : ITokenManager {
        val tokenFlow = MutableStateFlow(initialToken)
        override val marketUpAccessToken: Flow<String?> = tokenFlow.asStateFlow()
        override suspend fun getCustomApiKey(): String? = apiKey
    }

    private class TestNullAuthStateTokenManager : TokenManager(object : android.content.ContextWrapper(null) {}) {
        override val marketUpAccessToken: Flow<String?> = flowOf(null)
        override suspend fun getCustomApiKey(): String? = null
        override suspend fun getAuthState(): net.openid.appauth.AuthState? = null
    }

    private fun createTestClient(capturedRequest: (Request) -> Unit, interceptor: AuthInterceptor): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                capturedRequest(chain.request())
                Response.Builder()
                    .request(chain.request())
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("".toResponseBody(null))
                    .build()
            }
            .build()
    }

    @Test
    fun testExplicitAuthorizationHeaderPreserved() {
        val tokenManager = TestTokenManager("marketup-token-999")
        val interceptor = AuthInterceptor(tokenManager)

        var capturedRequest: Request? = null
        val testClient = createTestClient({ capturedRequest = it }, interceptor)

        val request = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/auth/link/challenge")
            .header("Authorization", "Bearer cognito-rs256-token")
            .build()

        testClient.newCall(request).execute()

        assertEquals("Bearer cognito-rs256-token", capturedRequest?.header("Authorization"))
    }

    @Test
    fun testCognitoHeaderPreservedOnBothAccountLinkingEndpoints() {
        val tokenManager = TestTokenManager("marketup-hs256-token")
        val interceptor = AuthInterceptor(tokenManager)

        // 1. Challenge endpoint
        var req1: Request? = null
        val client1 = createTestClient({ req1 = it }, interceptor)
        val request1 = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/auth/link/challenge")
            .header("Authorization", "Bearer cognito-token-challenge")
            .build()
        client1.newCall(request1).execute()
        assertEquals("Bearer cognito-token-challenge", req1?.header("Authorization"))

        // 2. Verify endpoint
        var req2: Request? = null
        val client2 = createTestClient({ req2 = it }, interceptor)
        val request2 = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/auth/link/verify")
            .header("Authorization", "Bearer cognito-token-verify")
            .build()
        client2.newCall(request2).execute()
        assertEquals("Bearer cognito-token-verify", req2?.header("Authorization"))
    }

    @Test
    fun testMarketUpTokenInjectedOnSocialAndMetaEndpoints() {
        val tokenManager = TestTokenManager("marketup-hs256-token-123")
        val interceptor = AuthInterceptor(tokenManager)

        // 1. Social Accounts endpoint
        var req1: Request? = null
        val client1 = createTestClient({ req1 = it }, interceptor)
        val request1 = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/api/social/accounts")
            .build()
        client1.newCall(request1).execute()
        assertEquals("Bearer marketup-hs256-token-123", req1?.header("Authorization"))

        // 2. Meta OAuth Authorize endpoint
        var req2: Request? = null
        val client2 = createTestClient({ req2 = it }, interceptor)
        val request2 = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/api/meta/oauth/authorize")
            .build()
        client2.newCall(request2).execute()
        assertEquals("Bearer marketup-hs256-token-123", req2?.header("Authorization"))
    }

    @Test
    fun testMissingMarketUpSessionHeaderHandling() {
        val tokenManager = TestTokenManager(null)
        val interceptor = AuthInterceptor(tokenManager)

        var capturedRequest: Request? = null
        val testClient = createTestClient({ capturedRequest = it }, interceptor)

        val request = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/api/social/accounts")
            .build()

        testClient.newCall(request).execute()

        assertNull(capturedRequest?.header("Authorization"))
    }

    @Test
    fun testRefreshedMarketUpTokenIsUsedBySubsequentRequests() {
        val tokenManager = TestTokenManager("old-marketup-token-101")
        val interceptor = AuthInterceptor(tokenManager)

        // Request 1 uses initial token
        var req1: Request? = null
        val client1 = createTestClient({ req1 = it }, interceptor)
        val request1 = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/api/social/accounts")
            .build()
        client1.newCall(request1).execute()
        assertEquals("Bearer old-marketup-token-101", req1?.header("Authorization"))

        // Update token in TokenManager (simulating token refresh)
        tokenManager.tokenFlow.value = "refreshed-marketup-token-202"

        // Request 2 uses new refreshed token
        var req2: Request? = null
        val client2 = createTestClient({ req2 = it }, interceptor)
        val request2 = Request.Builder()
            .url("https://marketup-api-python-i9sq.onrender.com/api/social/accounts")
            .build()
        client2.newCall(request2).execute()
        assertEquals("Bearer refreshed-marketup-token-202", req2?.header("Authorization"))
    }

    @Test
    fun testAccountLinkingFailsWhenNoCognitoSessionExists() {
        val mockApi = object : PublishingApi {
            override suspend fun getInstagramAuthorizeUrl() = TODO()
            override suspend fun getFacebookAuthorizeUrl() = TODO()
            override suspend fun getMetaAuthorizeUrl() = TODO()
            override suspend fun getConnectedAccounts() = TODO()
            override suspend fun disconnectAccount(accountId: String) = TODO()
            override suspend fun publishNow(request: com.bytespath.marketplace.data.models.PublishNowRequestDto) = TODO()
            override suspend fun schedulePost(request: com.bytespath.marketplace.data.models.SchedulePostRequestDto) = TODO()
            override suspend fun getJobStatus(jobId: String) = TODO()
            override suspend fun getPostPublishingHistory(postId: String) = TODO()
            override suspend fun cognitoLogin(cognitoAuthHeader: String) = TODO()
            override suspend fun createLinkChallenge(cognitoAuthHeader: String): AccountLinkChallengeResponseDto {
                return AccountLinkChallengeResponseDto("ch-123")
            }
            override suspend fun verifyAndLinkAccount(cognitoAuthHeader: String, request: AccountLinkVerifyRequestDto): retrofit2.Response<Map<String, String>> = TODO()
        }

        val tokenManager = TestNullAuthStateTokenManager()
        val repository = PublishingRepository(mockApi, tokenManager)

        runBlocking {
            val challengeResult = repository.createLinkChallenge()
            assertTrue(challengeResult.isFailure)
            assertEquals("Cognito session not found", challengeResult.exceptionOrNull()?.message)

            val verifyResult = repository.verifyAndLinkAccount("ch-123", "user@example.com", "pass")
            assertTrue(verifyResult.isFailure)
            assertEquals("Cognito session not found", verifyResult.exceptionOrNull()?.message)
        }
    }
}
