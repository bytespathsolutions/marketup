package com.bytespath.marketplace.data.remote

import com.bytespath.marketplace.data.local.ITokenManager
import com.bytespath.marketplace.data.repository.AuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenManager: ITokenManager,
    private val authRepository: AuthRepository? = null
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val request = originalRequest.newBuilder()

        // Preserve explicit Authorization headers (e.g. Cognito RS256 token for account linking)
        if (originalRequest.header("Authorization") == null) {
            val token = runBlocking {
                if (authRepository != null) {
                    authRepository.getFreshMarketUpAccessToken()
                } else {
                    tokenManager.marketUpAccessToken.first()
                }
            }
            if (!token.isNullOrEmpty()) {
                request.addHeader("Authorization", "Bearer $token")
            }
        }

        val customApiKey = runBlocking { tokenManager.getCustomApiKey() }
        if (!customApiKey.isNullOrEmpty()) {
            request.addHeader("X-Api-Key", customApiKey)
        }

        val response = chain.proceed(request.build())

        // Auto-recovery: If an implicit MarketUp request receives HTTP 401, force-refresh the MarketUp token via active Cognito session and retry once!
        if (response.code == 401 && originalRequest.header("Authorization") == null && authRepository != null) {
            val newToken = runBlocking {
                authRepository.getFreshMarketUpAccessToken(forceRefresh = true)
            }
            if (!newToken.isNullOrEmpty()) {
                response.close()
                val retryRequest = originalRequest.newBuilder()
                    .header("Authorization", "Bearer $newToken")
                if (!customApiKey.isNullOrEmpty()) {
                    retryRequest.header("X-Api-Key", customApiKey)
                }
                return chain.proceed(retryRequest.build())
            }
        }

        return response
    }
}
