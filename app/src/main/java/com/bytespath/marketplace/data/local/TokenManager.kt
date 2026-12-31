package com.bytespath.marketplace.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import net.openid.appauth.AuthState
import org.json.JSONException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_prefs")

interface ITokenManager {
    val marketUpAccessToken: Flow<String?>
    suspend fun getCustomApiKey(): String?
}

open class TokenManager(private val context: Context) : ITokenManager {

    companion object {
        private val AUTH_STATE_KEY = stringPreferencesKey("auth_state_json")
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val MARKETUP_ACCESS_TOKEN_KEY = stringPreferencesKey("marketup_access_token")
        private val MARKETUP_REFRESH_TOKEN_KEY = stringPreferencesKey("marketup_refresh_token")
        private val POSTS_KEY = stringPreferencesKey("posts_json")
        private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        private val BRAND_COLOR_KEY = stringPreferencesKey("brand_color_hex")
        private val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("notifications_enabled")
        private val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        private val HAS_COMPLETED_TOUR_KEY = booleanPreferencesKey("has_completed_tour")
        private val IS_NEW_REGISTRATION_KEY = booleanPreferencesKey("is_new_registration")
    }

    val authStateJson: Flow<String?> by lazy {
        context.dataStore.data.map { preferences -> preferences[AUTH_STATE_KEY] }
    }

    val accessToken: Flow<String?> by lazy {
        context.dataStore.data.map { preferences -> preferences[ACCESS_TOKEN_KEY] }
    }

    val refreshToken: Flow<String?> by lazy {
        context.dataStore.data.map { preferences -> preferences[REFRESH_TOKEN_KEY] }
    }

    override val marketUpAccessToken: Flow<String?> by lazy {
        context.dataStore.data.map { preferences -> preferences[MARKETUP_ACCESS_TOKEN_KEY] }
    }

    val marketUpRefreshToken: Flow<String?> by lazy {
        context.dataStore.data.map { preferences -> preferences[MARKETUP_REFRESH_TOKEN_KEY] }
    }

    val themeMode: Flow<String> by lazy {
        context.dataStore.data.map { preferences -> preferences[THEME_MODE_KEY] ?: "system" }
    }

    val brandColorHex: Flow<String> by lazy {
        context.dataStore.data.map { preferences -> preferences[BRAND_COLOR_KEY] ?: "0xFFF0793D" }
    }

    val notificationsEnabled: Flow<Boolean> by lazy {
        context.dataStore.data.map { preferences -> preferences[NOTIFICATIONS_ENABLED_KEY] ?: false }
    }

    val customApiKey: Flow<String?> by lazy {
        context.dataStore.data.map { preferences -> preferences[CUSTOM_API_KEY] }
    }

    val hasCompletedTour: Flow<Boolean> by lazy {
        context.dataStore.data.map { preferences -> preferences[HAS_COMPLETED_TOUR_KEY] ?: false }
    }

    val isNewRegistration: Flow<Boolean> by lazy {
        context.dataStore.data.map { preferences -> preferences[IS_NEW_REGISTRATION_KEY] ?: false }
    }

    suspend fun setHasCompletedTour(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HAS_COMPLETED_TOUR_KEY] = completed
        }
    }

    suspend fun setIsNewRegistration(isNew: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_NEW_REGISTRATION_KEY] = isNew
        }
    }

    suspend fun saveThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode
        }
    }

    suspend fun saveBrandColor(colorHex: String) {
        context.dataStore.edit { preferences ->
            preferences[BRAND_COLOR_KEY] = colorHex
        }
    }

    suspend fun saveNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED_KEY] = enabled
        }
    }

    suspend fun saveCustomApiKey(key: String) {
        context.dataStore.edit { preferences ->
            if (key.isBlank()) {
                preferences.remove(CUSTOM_API_KEY)
            } else {
                preferences[CUSTOM_API_KEY] = key.trim()
            }
        }
    }

    override suspend fun getCustomApiKey(): String? {
        return context.dataStore.data.first()[CUSTOM_API_KEY]?.takeIf { it.isNotBlank() }
    }

    suspend fun saveAuthState(authState: AuthState) {
        val jsonString = authState.jsonSerializeString()
        val accessTokenVal = authState.accessToken
        val refreshTokenVal = authState.refreshToken
        context.dataStore.edit { preferences ->
            preferences[AUTH_STATE_KEY] = jsonString
            if (accessTokenVal != null) preferences[ACCESS_TOKEN_KEY] = accessTokenVal
            if (refreshTokenVal != null) preferences[REFRESH_TOKEN_KEY] = refreshTokenVal
        }
    }

    open suspend fun getAuthState(): AuthState? {
        val jsonString = authStateJson.first() ?: return null
        return try {
            AuthState.jsonDeserialize(jsonString)
        } catch (_: JSONException) {
            null
        }
    }

    suspend fun savePostsJson(json: String) {
        context.dataStore.edit { preferences ->
            preferences[POSTS_KEY] = json
        }
    }

    suspend fun getPostsJson(): String? {
        return context.dataStore.data.first()[POSTS_KEY]
    }

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN_KEY] = accessToken
            preferences[REFRESH_TOKEN_KEY] = refreshToken
        }
    }

    suspend fun saveMarketUpTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { preferences ->
            preferences[MARKETUP_ACCESS_TOKEN_KEY] = accessToken
            preferences[MARKETUP_REFRESH_TOKEN_KEY] = refreshToken
        }
    }

    suspend fun clearTokens() {
        context.dataStore.edit { preferences ->
            preferences.remove(AUTH_STATE_KEY)
            preferences.remove(ACCESS_TOKEN_KEY)
            preferences.remove(REFRESH_TOKEN_KEY)
            preferences.remove(MARKETUP_ACCESS_TOKEN_KEY)
            preferences.remove(MARKETUP_REFRESH_TOKEN_KEY)
        }
    }
}
