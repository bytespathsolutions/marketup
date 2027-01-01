package com.bytespath.marketplace.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytespath.marketplace.data.models.BusinessCreate
import com.bytespath.marketplace.data.models.BusinessResponse
import com.bytespath.marketplace.data.models.PostResponse
import com.bytespath.marketplace.data.repository.BusinessRepository
import com.bytespath.marketplace.data.repository.PostRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val businessRepository: BusinessRepository,
    private val postRepository: PostRepository
) : ViewModel() {

    companion object {
        private const val TAG = "HomeViewModel"
    }

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        loadHomeData()
    }

    fun loadHomeData() {
        viewModelScope.launch {
            Log.d(TAG, "State transition: -> Loading")
            _uiState.value = HomeUiState.Loading

            // 1. Instantly display local cached business profile if present
            val localBusiness = businessRepository.getLocalBusinessProfile().getOrNull()
            val initialPosts = postRepository.listPosts().getOrDefault(emptyList())

            if (localBusiness != null) {
                Log.d(TAG, "State transition: Loading -> Success (local cache: ${localBusiness.businessName}, ID: ${localBusiness.id})")
                _uiState.value = HomeUiState.Success(
                    business = localBusiness,
                    recentPosts = initialPosts
                )
            }

            // 2. Perform background server sync for latest business profile & posts
            Log.d(TAG, "Fetching getMyBusiness from server (forceRefresh = true)...")
            val businessResult = businessRepository.getMyBusiness(forceRefresh = true)
            val postsResult = postRepository.listPosts()

            val business = businessResult.getOrNull() ?: localBusiness
            val posts = postsResult.getOrDefault(emptyList())

            if (businessResult.isSuccess) {
                Log.d(TAG, "State transition -> Success (server fetched business name: ${business?.businessName}, ID: ${business?.id})")
                _uiState.value = HomeUiState.Success(
                    business = business,
                    recentPosts = posts
                )
            } else {
                val failureEx = businessResult.exceptionOrNull()
                Log.e(TAG, "State transition -> Error / Fallback: ${failureEx?.message}")
                if (localBusiness != null) {
                    _uiState.value = HomeUiState.Success(
                        business = localBusiness,
                        recentPosts = posts
                    )
                } else {
                    _uiState.value = HomeUiState.Error(
                        failureEx?.message ?: "Business details are unavailable"
                    )
                }
            }
        }
    }

    fun addSocialHandle(platform: String, handle: String) {
        viewModelScope.launch {
            val state = _uiState.value as? HomeUiState.Success ?: return@launch
            val currentBusiness = state.business ?: return@launch

            val cleanedPlatform = platform.trim().lowercase()
            val cleanedHandle = handle.trim().let { if (!it.startsWith("@") && !it.startsWith("http")) "@$it" else it }

            val updatedHandles = currentBusiness.socialHandles + (cleanedPlatform to cleanedHandle)

            val updateRequest = BusinessCreate(
                businessName = currentBusiness.businessName,
                ownerName = currentBusiness.ownerName,
                sector = currentBusiness.sector,
                subSector = currentBusiness.subSector,
                description = currentBusiness.description,
                address = currentBusiness.address,
                city = currentBusiness.city,
                phone = currentBusiness.phone,
                whatsapp = currentBusiness.whatsapp,
                email = currentBusiness.email,
                brandColors = currentBusiness.brandColors,
                brandPersonality = currentBusiness.brandPersonality,
                toneOfVoice = currentBusiness.toneOfVoice,
                targetAudience = currentBusiness.targetAudience,
                preferredCta = currentBusiness.preferredCta,
                socialHandles = updatedHandles,
                website = currentBusiness.website
            )

            businessRepository.saveLocalBusinessProfile(updateRequest)
            loadHomeData()
        }
    }

    sealed class HomeUiState {
        object Loading : HomeUiState()
        data class Success(
            val business: BusinessResponse?,
            val recentPosts: List<PostResponse>
        ) : HomeUiState()
        data class Error(val message: String) : HomeUiState()
    }

    class Factory(
        private val businessRepository: BusinessRepository,
        private val postRepository: PostRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(businessRepository, postRepository) as T
        }
    }
}
