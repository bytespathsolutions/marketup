package com.bytespath.marketplace.data.repository

import com.bytespath.marketplace.data.local.BusinessProfileStore
import com.bytespath.marketplace.data.models.BusinessCreate
import com.bytespath.marketplace.data.models.BusinessResponse
import com.bytespath.marketplace.data.remote.MarketplaceApi
import retrofit2.HttpException
import java.io.IOException

class BusinessRepository(
    private val api: MarketplaceApi,
    private val profileStore: BusinessProfileStore
) {
    private suspend fun persistProfile(profile: BusinessResponse) {
        profileStore.saveProfile(profile)
    }

    suspend fun clearLocalBusinessProfile() {
        profileStore.clearProfile()
    }

    suspend fun hasLocalBusinessProfile(): Boolean =
        profileStore.hasCompletedProfile()

    suspend fun getLocalBusinessProfile(): Result<BusinessResponse?> {
        return try {
            Result.success(profileStore.getProfile())
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    suspend fun saveLocalBusinessProfile(request: BusinessCreate): Result<BusinessResponse> {
        if (request.businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("Business name is required"))
        }
        if (request.sector.isBlank()) {
            return Result.failure(IllegalArgumentException("Business type is required"))
        }

        val serverCheck = getMyBusiness(forceRefresh = true)
        val existingServerProfile = serverCheck.getOrNull()

        return if (existingServerProfile != null) {
            updateBusiness(request)
        } else {
            createBusiness(request)
        }
    }

    suspend fun createBusiness(request: BusinessCreate): Result<BusinessResponse> {
        if (request.businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("Business name is required"))
        }
        if (request.sector.isBlank()) {
            return Result.failure(IllegalArgumentException("Business type is required"))
        }

        return try {
            val profile = api.createBusiness(request)
            persistProfile(profile)
            Result.success(profile)
        } catch (exception: HttpException) {
            if (exception.code() == 400 || exception.code() == 409) {
                val existingResult = getMyBusiness(forceRefresh = true)
                val existing = existingResult.getOrNull()
                if (existing != null) {
                    Result.success(existing)
                } else {
                    Result.failure(exception)
                }
            } else {
                Result.failure(exception)
            }
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    suspend fun getMyBusiness(forceRefresh: Boolean = false): Result<BusinessResponse?> {
        if (!forceRefresh) {
            val local = profileStore.getProfile()
            if (local != null) {
                return Result.success(local)
            }
        }

        return try {
            val profile = api.getMyBusiness()
            persistProfile(profile)
            Result.success(profile)
        } catch (exception: HttpException) {
            if (exception.code() == 404) {
                profileStore.clearProfile()
                Result.success(null)
            } else {
                val fallback = profileStore.getProfile()
                if (fallback != null && !forceRefresh) {
                    Result.success(fallback)
                } else {
                    Result.failure(exception)
                }
            }
        } catch (exception: IOException) {
            val fallback = profileStore.getProfile()
            if (fallback != null && !forceRefresh) {
                Result.success(fallback)
            } else {
                Result.failure(exception)
            }
        } catch (exception: Exception) {
            val fallback = profileStore.getProfile()
            if (fallback != null && !forceRefresh) {
                Result.success(fallback)
            } else {
                Result.failure(exception)
            }
        }
    }

    suspend fun updateBusiness(request: BusinessCreate): Result<BusinessResponse> {
        if (request.businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("Business name is required"))
        }
        if (request.sector.isBlank()) {
            return Result.failure(IllegalArgumentException("Business type is required"))
        }

        return try {
            val updated = api.updateMyBusiness(request)
            persistProfile(updated)
            Result.success(updated)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }
}
