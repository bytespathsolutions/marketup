package com.bytespath.marketplace.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bytespath.marketplace.data.models.BusinessResponse
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private val Context.businessProfileDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "business_profile")

open class BusinessProfileStore(private val context: Context) {
    private val profileKey = stringPreferencesKey("business_profile_json")
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    open suspend fun getProfile(): BusinessResponse? {
        val profileJson = context.businessProfileDataStore.data.first()[profileKey] ?: return null
        return try {
            json.decodeFromString(BusinessResponse.serializer(), profileJson)
        } catch (exception: SerializationException) {
            throw IllegalStateException("The saved business profile could not be read", exception)
        }
    }

    open suspend fun saveProfile(profile: BusinessResponse) {
        val profileJson = json.encodeToString(BusinessResponse.serializer(), profile)
        context.businessProfileDataStore.edit { preferences ->
            preferences[profileKey] = profileJson
        }
    }

    open suspend fun clearProfile() {
        context.businessProfileDataStore.edit { preferences ->
            preferences.remove(profileKey)
        }
    }

    open suspend fun hasCompletedProfile(): Boolean {
        val profile = getProfile() ?: return false
        return profile.businessName.isNotBlank() && profile.sector.isNotBlank()
    }
}
