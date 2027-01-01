package com.bytespath.marketplace

import com.bytespath.marketplace.data.local.BusinessProfileStore
import com.bytespath.marketplace.data.models.*
import com.bytespath.marketplace.data.remote.MarketplaceApi
import com.bytespath.marketplace.data.repository.BusinessRepository
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class BusinessRepositoryTest {

    private class FakeBusinessProfileStore : BusinessProfileStore(object : android.content.ContextWrapper(null) {}) {
        private var storedProfile: BusinessResponse? = null

        override suspend fun getProfile(): BusinessResponse? = storedProfile

        override suspend fun saveProfile(profile: BusinessResponse) {
            storedProfile = profile
        }

        override suspend fun clearProfile() {
            storedProfile = null
        }

        override suspend fun hasCompletedProfile(): Boolean {
            return storedProfile != null
        }
    }

    private val sampleResponse = BusinessResponse(
        id = "b-100",
        businessName = "Sample Bakery",
        sector = "Food",
        createdAt = "2026-01-01T00:00:00Z"
    )

    private val sampleRequest = BusinessCreate(
        businessName = "Sample Bakery",
        sector = "Food"
    )

    @Test
    fun testExistingLocalCacheClearedWhenServerReturns404() {
        val store = FakeBusinessProfileStore()
        runBlocking { store.saveProfile(sampleResponse) }

        val mockApi = object : MarketplaceApi {
            override suspend fun signup(request: SignupRequest) = TODO()
            override suspend fun login(request: LoginRequest) = TODO()
            override suspend fun refresh(request: RefreshRequest) = TODO()
            override suspend fun getCurrentUser() = TODO()
            override suspend fun createBusiness(request: BusinessCreate) = TODO()
            override suspend fun getMyBusiness(): BusinessResponse {
                throw HttpException(Response.error<BusinessResponse>(404, "".toResponseBody(null)))
            }
            override suspend fun updateMyBusiness(request: BusinessCreate) = TODO()
            override suspend fun generateContent(request: GenerateContentRequest) = TODO()
            override suspend fun listPosts(status: String?) = TODO()
            override suspend fun approvePost(postId: String) = TODO()
            override suspend fun rejectPost(postId: String) = TODO()
        }

        val repository = BusinessRepository(mockApi, store)

        runBlocking {
            val result = repository.getMyBusiness(forceRefresh = true)
            assertTrue(result.isSuccess)
            assertNull(result.getOrNull())
            assertNull(store.getProfile()) // Verified local cache was cleared
        }
    }

    @Test
    fun testExistingLocalCacheWithNetworkFailureReturnsError() {
        val store = FakeBusinessProfileStore()
        runBlocking { store.saveProfile(sampleResponse) }

        val mockApi = object : MarketplaceApi {
            override suspend fun signup(request: SignupRequest) = TODO()
            override suspend fun login(request: LoginRequest) = TODO()
            override suspend fun refresh(request: RefreshRequest) = TODO()
            override suspend fun getCurrentUser() = TODO()
            override suspend fun createBusiness(request: BusinessCreate) = TODO()
            override suspend fun getMyBusiness(): BusinessResponse {
                throw IOException("Network unavailable")
            }
            override suspend fun updateMyBusiness(request: BusinessCreate) = TODO()
            override suspend fun generateContent(request: GenerateContentRequest) = TODO()
            override suspend fun listPosts(status: String?) = TODO()
            override suspend fun approvePost(postId: String) = TODO()
            override suspend fun rejectPost(postId: String) = TODO()
        }

        val repository = BusinessRepository(mockApi, store)

        runBlocking {
            val result = repository.getMyBusiness(forceRefresh = true)
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is IOException)
        }
    }

    @Test
    fun testCreateBusinessFailureReturnsError() {
        val store = FakeBusinessProfileStore()
        val mockApi = object : MarketplaceApi {
            override suspend fun signup(request: SignupRequest) = TODO()
            override suspend fun login(request: LoginRequest) = TODO()
            override suspend fun refresh(request: RefreshRequest) = TODO()
            override suspend fun getCurrentUser() = TODO()
            override suspend fun createBusiness(request: BusinessCreate): BusinessResponse {
                throw HttpException(Response.error<BusinessResponse>(500, "".toResponseBody(null)))
            }
            override suspend fun getMyBusiness() = TODO()
            override suspend fun updateMyBusiness(request: BusinessCreate) = TODO()
            override suspend fun generateContent(request: GenerateContentRequest) = TODO()
            override suspend fun listPosts(status: String?) = TODO()
            override suspend fun approvePost(postId: String) = TODO()
            override suspend fun rejectPost(postId: String) = TODO()
        }

        val repository = BusinessRepository(mockApi, store)

        runBlocking {
            val result = repository.createBusiness(sampleRequest)
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is HttpException)
        }
    }

    @Test
    fun testUpdateBusinessFailureReturnsError() {
        val store = FakeBusinessProfileStore()
        val mockApi = object : MarketplaceApi {
            override suspend fun signup(request: SignupRequest) = TODO()
            override suspend fun login(request: LoginRequest) = TODO()
            override suspend fun refresh(request: RefreshRequest) = TODO()
            override suspend fun getCurrentUser() = TODO()
            override suspend fun createBusiness(request: BusinessCreate) = TODO()
            override suspend fun getMyBusiness() = TODO()
            override suspend fun updateMyBusiness(request: BusinessCreate): BusinessResponse {
                throw HttpException(Response.error<BusinessResponse>(500, "".toResponseBody(null)))
            }
            override suspend fun generateContent(request: GenerateContentRequest) = TODO()
            override suspend fun listPosts(status: String?) = TODO()
            override suspend fun approvePost(postId: String) = TODO()
            override suspend fun rejectPost(postId: String) = TODO()
        }

        val repository = BusinessRepository(mockApi, store)

        runBlocking {
            val result = repository.updateBusiness(sampleRequest)
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is HttpException)
        }
    }

    @Test
    fun testExistingBusinessRetrievedAfterFreshLogin() {
        val store = FakeBusinessProfileStore()
        val mockApi = object : MarketplaceApi {
            override suspend fun signup(request: SignupRequest) = TODO()
            override suspend fun login(request: LoginRequest) = TODO()
            override suspend fun refresh(request: RefreshRequest) = TODO()
            override suspend fun getCurrentUser() = TODO()
            override suspend fun createBusiness(request: BusinessCreate) = TODO()
            override suspend fun getMyBusiness(): BusinessResponse = sampleResponse
            override suspend fun updateMyBusiness(request: BusinessCreate) = TODO()
            override suspend fun generateContent(request: GenerateContentRequest) = TODO()
            override suspend fun listPosts(status: String?) = TODO()
            override suspend fun approvePost(postId: String) = TODO()
            override suspend fun rejectPost(postId: String) = TODO()
        }

        val repository = BusinessRepository(mockApi, store)

        runBlocking {
            val result = repository.getMyBusiness(forceRefresh = true)
            assertTrue(result.isSuccess)
            assertEquals("b-100", result.getOrNull()?.id)
            assertEquals(sampleResponse, store.getProfile()) // Persisted locally after retrieval
        }
    }

    @Test
    fun testDuplicateCreateRetrievesExistingWithoutOverwriting() {
        val store = FakeBusinessProfileStore()
        val mockApi = object : MarketplaceApi {
            override suspend fun signup(request: SignupRequest) = TODO()
            override suspend fun login(request: LoginRequest) = TODO()
            override suspend fun refresh(request: RefreshRequest) = TODO()
            override suspend fun getCurrentUser() = TODO()
            override suspend fun createBusiness(request: BusinessCreate): BusinessResponse {
                // Return 409 Conflict indicating business profile already exists
                throw HttpException(Response.error<BusinessResponse>(409, "".toResponseBody(null)))
            }
            override suspend fun getMyBusiness(): BusinessResponse = sampleResponse
            override suspend fun updateMyBusiness(request: BusinessCreate) = TODO()
            override suspend fun generateContent(request: GenerateContentRequest) = TODO()
            override suspend fun listPosts(status: String?) = TODO()
            override suspend fun approvePost(postId: String) = TODO()
            override suspend fun rejectPost(postId: String) = TODO()
        }

        val repository = BusinessRepository(mockApi, store)

        runBlocking {
            val result = repository.createBusiness(sampleRequest)
            assertTrue(result.isSuccess)
            assertEquals("b-100", result.getOrNull()?.id)
            assertEquals(sampleResponse, store.getProfile())
        }
    }
}
