package com.bytespath.marketplace.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.bytespath.marketplace.data.local.BusinessProfileStore
import com.bytespath.marketplace.data.local.TokenManager
import com.bytespath.marketplace.data.models.CognitoLoginResponseDto
import com.bytespath.marketplace.data.remote.PublishingApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import net.openid.appauth.*
import org.json.JSONObject
import kotlin.coroutines.resume

data class CognitoProfileClaims(
    val name: String?,
    val email: String?,
    val phone: String?
)

class AuthRepository(
    context: Context,
    private val tokenManager: TokenManager,
    private val publishingApiRef: PublishingApi? = null,
    private val profileStore: BusinessProfileStore? = null
) {
    companion object {
        const val ISSUER_URI = "https://cognito-idp.ap-southeast-2.amazonaws.com/ap-southeast-2_OF9btlw6d"
        const val HOSTED_UI_DOMAIN = "https://ap-southeast-2of9btlw6d.auth.ap-southeast-2.amazoncognito.com"
        const val CLIENT_ID = "3sgl70i5v1fsvlp9qu1aa8it28"
        const val REDIRECT_URI = "com.bytespath.marketplace://oauth2redirect"
        const val SCOPES = "openid email profile"
    }

    private val authService = AuthorizationService(context)
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    suspend fun getServiceConfiguration(): AuthorizationServiceConfiguration {
        return suspendCancellableCoroutine { continuation ->
            AuthorizationServiceConfiguration.fetchFromIssuer(
                Uri.parse(ISSUER_URI)
            ) { serviceConfiguration, ex ->
                if (serviceConfiguration != null) {
                    continuation.resume(serviceConfiguration)
                } else {
                    android.util.Log.w("AuthRepository", "OIDC discovery failed (${ex?.message}), using Hosted UI domain fallback", ex)
                    val fallbackConfig = AuthorizationServiceConfiguration(
                        Uri.parse("$HOSTED_UI_DOMAIN/oauth2/authorize"),
                        Uri.parse("$HOSTED_UI_DOMAIN/oauth2/token")
                    )
                    continuation.resume(fallbackConfig)
                }
            }
        }
    }

    suspend fun createAuthorizationIntent(isSignUp: Boolean = false): Intent = withContext(Dispatchers.IO) {
        val serviceConfig = getServiceConfiguration()
        val builder = AuthorizationRequest.Builder(
            serviceConfig,
            CLIENT_ID,
            ResponseTypeValues.CODE,
            Uri.parse(REDIRECT_URI)
        ).setScopes(SCOPES)

        if (isSignUp) {
            builder.setAdditionalParameters(mapOf("screen_hint" to "signup"))
        }

        val authRequest = builder.build()
        authService.getAuthorizationRequestIntent(authRequest)
    }

    suspend fun handleAuthorizationResponse(intent: Intent): Result<AuthState> {
        val response = AuthorizationResponse.fromIntent(intent)
        val ex = AuthorizationException.fromIntent(intent)

        if (ex != null) {
            return Result.failure(ex)
        }
        if (response == null) {
            return Result.failure(Exception("Authorization response was empty"))
        }

        val authState = AuthState(response, ex)
        val tokenExchangeRequest = response.createTokenExchangeRequest()

        return suspendCancellableCoroutine { continuation ->
            authService.performTokenRequest(tokenExchangeRequest) { tokenResponse, tokenEx ->
                authState.update(tokenResponse, tokenEx)
                if (tokenEx != null) {
                    continuation.resume(Result.failure(tokenEx))
                } else {
                    repositoryScope.launch {
                        try {
                            tokenManager.saveAuthState(authState)
                            if (continuation.isActive) {
                                continuation.resume(Result.success(authState))
                            }
                        } catch (exception: Exception) {
                            if (continuation.isActive) {
                                continuation.resume(Result.failure(exception))
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun cognitoLogin(cognitoAccessToken: String): Result<CognitoLoginResponseDto> {
        val api = publishingApiRef ?: return Result.failure(Exception("PublishingApi not initialized"))
        return runCatching {
            api.cognitoLogin("Bearer $cognitoAccessToken")
        }
    }

    suspend fun saveMarketUpTokens(accessToken: String, refreshToken: String) {
        profileStore?.clearProfile()
        tokenManager.saveMarketUpTokens(accessToken, refreshToken)
    }

    suspend fun getFreshAccessToken(): String? = withContext(Dispatchers.IO) {
        val authState = tokenManager.getAuthState() ?: return@withContext null

        if (!authState.needsTokenRefresh && !authState.accessToken.isNullOrEmpty()) {
            return@withContext authState.accessToken
        }
        if (authState.refreshToken.isNullOrBlank()) return@withContext null

        return@withContext suspendCancellableCoroutine { continuation ->
            authState.performActionWithFreshTokens(authService) { accessToken, _, ex ->
                if (ex == null && accessToken != null) {
                    repositoryScope.launch {
                        try {
                            tokenManager.saveAuthState(authState)
                            if (continuation.isActive) continuation.resume(accessToken)
                        } catch (_: Exception) {
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }
                } else {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
    }

    suspend fun getFreshMarketUpAccessToken(forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        val currentMarketUpToken = tokenManager.marketUpAccessToken.first()
        if (!forceRefresh && !currentMarketUpToken.isNullOrEmpty()) {
            return@withContext currentMarketUpToken
        }

        val cognitoAccessToken = getFreshAccessToken() ?: return@withContext null
        val loginResult = cognitoLogin(cognitoAccessToken)
        loginResult.getOrNull()?.let { response ->
            saveMarketUpTokens(response.accessToken, response.refreshToken)
            return@withContext response.accessToken
        }
        return@withContext null
    }

    suspend fun isLoggedIn(): Boolean {
        val hasMarketUpToken = !tokenManager.marketUpAccessToken.first().isNullOrEmpty()
        val hasCognitoAuthState = tokenManager.getAuthState() != null
        return hasMarketUpToken || hasCognitoAuthState
    }

    suspend fun getProfileClaims(): CognitoProfileClaims? = withContext(Dispatchers.IO) {
        val idToken = tokenManager.getAuthState()?.lastTokenResponse?.idToken
            ?: return@withContext null
        val payload = idToken.split('.').getOrNull(1) ?: return@withContext null
        val claims = try {
            val decoded = Base64.decode(
                payload,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            JSONObject(String(decoded, Charsets.UTF_8))
        } catch (_: IllegalArgumentException) {
            return@withContext null
        } catch (_: org.json.JSONException) {
            return@withContext null
        }

        fun claim(name: String): String? =
            claims.optString(name).takeIf { it.isNotBlank() && it != "null" }

        val name = claim("name") ?: listOfNotNull(claim("given_name"), claim("family_name"))
            .joinToString(" ")
            .takeIf(String::isNotBlank)
        CognitoProfileClaims(
            name = name,
            email = claim("email"),
            phone = claim("phone_number")
        )
    }

    suspend fun logout() {
        tokenManager.clearTokens()
        profileStore?.clearProfile()
    }

    suspend fun createLogoutIntent(): Intent = withContext(Dispatchers.IO) {
        val logoutUri = Uri.parse("$HOSTED_UI_DOMAIN/logout").buildUpon()
            .appendQueryParameter("client_id", CLIENT_ID)
            .appendQueryParameter("logout_uri", REDIRECT_URI)
            .build()

        Intent(Intent.ACTION_VIEW, logoutUri)
    }
}
