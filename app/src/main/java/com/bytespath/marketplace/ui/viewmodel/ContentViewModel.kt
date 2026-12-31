
package com.bytespath.marketplace.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytespath.marketplace.data.models.GenerateContentRequest
import com.bytespath.marketplace.data.models.PostResponse
import com.bytespath.marketplace.data.repository.BusinessRepository
import com.bytespath.marketplace.data.repository.PostRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ContentViewModel(
    private val repository: PostRepository,
    private val businessRepository: BusinessRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ContentUiState>(ContentUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private var previousPosts: List<PostResponse> = emptyList()

    init {
        loadPosts()
    }

    fun loadPosts(status: String? = null) {
        viewModelScope.launch {
            _uiState.value = ContentUiState.Loading

            repository.listPosts()
                .onSuccess { allPosts ->
                    previousPosts = allPosts

                    val visiblePosts = status?.let { selectedStatus ->
                        allPosts.filter {
                            it.status.equals(selectedStatus, ignoreCase = true)
                        }
                    } ?: allPosts

                    _uiState.value = ContentUiState.Success(
                        posts = visiblePosts,
                        hasAnyPosts = allPosts.isNotEmpty()
                    )
                }
                .onFailure {
                    _uiState.value = ContentUiState.Error(
                        it.message ?: "Unable to load saved posts"
                    )
                }
        }
    }

    fun resetErrorState() {
        if (
            _uiState.value is ContentUiState.Error ||
            _uiState.value is ContentUiState.Generating
        ) {
            if (previousPosts.isNotEmpty()) {
                _uiState.value = ContentUiState.Success(
                    posts = previousPosts,
                    hasAnyPosts = true
                )
            } else {
                loadPosts()
            }
        }
    }

    fun generateContent(
        occasion: String? = null,
        postType: String? = "Post",
        tone: String? = "Professional",
        goal: String? = "Brand Awareness",
        includeHashtags: Boolean = true,
        includeCta: Boolean = true,
        includeImagePrompt: Boolean = true,
        includeReelIdea: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = ContentUiState.Generating

            val businessProfile = businessRepository
                .getLocalBusinessProfile()
                .getOrElse {
                    _uiState.value = ContentUiState.Error(
                        it.message ?: "Could not load your saved business profile."
                    )
                    return@launch
                } ?: run {
                _uiState.value = ContentUiState.Error(
                    "Save your business profile before generating content."
                )
                return@launch
            }

            val request = GenerateContentRequest(
                businessProfile = businessProfile,
                occasion = occasion,
                postType = postType,
                tone = tone,
                goal = goal,
                includeHashtags = includeHashtags,
                includeCta = includeCta,
                includeImagePrompt = includeImagePrompt,
                includeReelIdea = includeReelIdea
            )

            repository.generateContent(request)
                .onSuccess {
                    repository.listPosts()
                        .onSuccess { allPosts ->
                            previousPosts = allPosts

                            _uiState.value = ContentUiState.Success(
                                posts = allPosts,
                                hasAnyPosts = allPosts.isNotEmpty()
                            )

                            onSuccess()
                        }
                        .onFailure {
                            _uiState.value = ContentUiState.Error(
                                it.message ?: "Content generated, but posts could not be refreshed."
                            )
                        }
                }
                .onFailure {
                    _uiState.value = ContentUiState.Error(
                        it.message ?: "Generation failed"
                    )
                }
        }
    }

    fun approvePost(postId: String) {
        viewModelScope.launch {
            repository.approvePost(postId)
                .onSuccess {
                    loadPosts()
                }
                .onFailure {
                    _uiState.value = ContentUiState.Error(
                        it.message ?: "Unable to approve post"
                    )
                }
        }
    }

    fun rejectPost(postId: String) {
        viewModelScope.launch {
            repository.rejectPost(postId)
                .onSuccess {
                    loadPosts()
                }
                .onFailure {
                    _uiState.value = ContentUiState.Error(
                        it.message ?: "Unable to reject post"
                    )
                }
        }
    }

    sealed class ContentUiState {
        object Loading : ContentUiState()
        object Generating : ContentUiState()

        data class Success(
            val posts: List<PostResponse>,
            val hasAnyPosts: Boolean = posts.isNotEmpty()
        ) : ContentUiState()

        data class Error(val message: String) : ContentUiState()
    }

    class Factory(
        private val repository: PostRepository,
        private val businessRepository: BusinessRepository
    ) : ViewModelProvider.Factory {

        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ContentViewModel(
                repository,
                businessRepository
            ) as T
        }
    }
}
