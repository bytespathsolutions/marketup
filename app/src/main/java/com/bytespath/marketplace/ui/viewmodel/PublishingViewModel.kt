package com.bytespath.marketplace.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytespath.marketplace.data.models.PostPublishingHistoryDto
import com.bytespath.marketplace.data.models.PublishingJobDto
import com.bytespath.marketplace.data.models.SocialAccountDto
import com.bytespath.marketplace.data.repository.PublishingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

class PublishingViewModel(
    private val publishingRepository: PublishingRepository
) : ViewModel() {

    private val _accounts = MutableStateFlow(publishingRepository.cachedAccounts.value)
    val accounts: StateFlow<List<SocialAccountDto>> = _accounts.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _publishingJobs = MutableStateFlow<List<PublishingJobDto>>(emptyList())
    val publishingJobs: StateFlow<List<PublishingJobDto>> = _publishingJobs.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _publishingError = MutableStateFlow<String?>(null)
    val publishingError: StateFlow<String?> = _publishingError.asStateFlow()

    private val _postHistory = MutableStateFlow<PostPublishingHistoryDto?>(null)
    val postHistory: StateFlow<PostPublishingHistoryDto?> = _postHistory.asStateFlow()

    private val _isLinking = MutableStateFlow(false)
    val isLinking: StateFlow<Boolean> = _isLinking.asStateFlow()

    private val _linkSuccess = MutableStateFlow(false)
    val linkSuccess: StateFlow<Boolean> = _linkSuccess.asStateFlow()

    private val _linkError = MutableStateFlow<String?>(null)
    val linkError: StateFlow<String?> = _linkError.asStateFlow()

    private val activePollingJobIds = mutableSetOf<String>()

    init {
        loadConnectedAccounts()
    }

    fun loadConnectedAccounts() {
        if (_isLoading.value) return
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            publishingRepository.getConnectedAccounts()
                .onSuccess { list ->
                    _accounts.value = list.filter { it.isActive }
                }
                .onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Failed to load connected accounts"
                }
            _isLoading.value = false
        }
    }

    suspend fun getInstagramAuthorizationUrl(): Result<String> {
        return publishingRepository.getInstagramAuthorizeUrl()
    }

    suspend fun getFacebookAuthorizationUrl(): Result<String> {
        return publishingRepository.getFacebookAuthorizeUrl()
    }

    suspend fun getAuthorizationUrl(): Result<String> {
        return publishingRepository.getMetaAuthorizeUrl()
    }

    fun disconnectAccount(accountId: String) {
        viewModelScope.launch {
            publishingRepository.disconnectAccount(accountId)
                .onSuccess {
                    loadConnectedAccounts()
                }
                .onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "Failed to disconnect account"
                }
        }
    }

    fun linkAccount(email: String, password: String) {
        viewModelScope.launch {
            _isLinking.value = true
            _linkError.value = null
            _linkSuccess.value = false

            publishingRepository.createLinkChallenge()
                .onSuccess { challengeId ->
                    publishingRepository.verifyAndLinkAccount(challengeId, email, password)
                        .onSuccess {
                            _linkSuccess.value = true
                            _isLinking.value = false
                            loadConnectedAccounts()
                        }
                        .onFailure { err ->
                            _linkError.value = err.localizedMessage ?: "Account verification failed"
                            _isLinking.value = false
                        }
                }
                .onFailure { err ->
                    _linkError.value = err.localizedMessage ?: "Failed to generate linking challenge"
                    _isLinking.value = false
                }
        }
    }

    fun publishNow(postId: String, targetAccountIds: List<String>, imageSource: String? = null) {
        if (targetAccountIds.isEmpty()) return

        val existingActiveJobs = _publishingJobs.value.filter { job ->
            job.postId == postId && targetAccountIds.contains(job.socialAccountId) &&
            (job.status == "QUEUED" || job.status == "PUBLISHING")
        }
        if (existingActiveJobs.isNotEmpty()) {
            _publishingError.value = "Active publishing job(s) already in progress for one or more selected target accounts."
            return
        }

        synchronized(this) {
            if (_isPublishing.value) return
            _isPublishing.value = true
        }

        _publishingError.value = null

        viewModelScope.launch {
            try {
                val historyResult = publishingRepository.getPostPublishingHistory(postId)
                if (historyResult.isFailure) {
                    _publishingError.value = "Unable to verify latest server publishing history. Cannot submit publish request until state is resolved."
                    return@launch
                }

                val history = historyResult.getOrThrow()
                _postHistory.value = history
                val currentList = _publishingJobs.value.toMutableList()
                currentList.removeAll { it.postId == postId }
                currentList.addAll(history.jobs)
                _publishingJobs.value = currentList

                val activeJobsServer = currentList.filter { job ->
                    job.postId == postId && targetAccountIds.contains(job.socialAccountId) &&
                    job.status != "PUBLISHED" && job.status != "FAILED" && job.status != "REQUIRES_RECONCILIATION"
                }
                if (activeJobsServer.isNotEmpty()) {
                    _publishingError.value = "Active publishing job(s) already in progress for one or more selected target accounts according to server history."
                    return@launch
                }

                publishingRepository.publishNow(postId, targetAccountIds, imageSource)
                    .onSuccess { jobs ->
                        val updatedList = _publishingJobs.value.toMutableList()
                        jobs.forEach { newJob ->
                            updatedList.removeAll { it.id == newJob.id }
                            updatedList.add(newJob)
                        }
                        _publishingJobs.value = updatedList

                        val pollingJobs = jobs.map { job ->
                            launch {
                                pollJobStatusAndAwaitTerminal(job.id)
                            }
                        }
                        pollingJobs.joinAll()

                        val activeJobsRemaining = _publishingJobs.value.any { job ->
                            job.postId == postId && targetAccountIds.contains(job.socialAccountId) &&
                            job.status != "PUBLISHED" && job.status != "FAILED" && job.status != "REQUIRES_RECONCILIATION"
                        }
                        if (activeJobsRemaining) {
                            _publishingError.value = "Status polling timed out while publishing is still in progress. Tap 'Refresh Status' to check server progress."
                        }
                        loadPostHistory(postId)
                    }
                    .onFailure { err ->
                        _publishingError.value = "Request failed or timed out: ${err.localizedMessage ?: "Network error"}. Server state recovered from history."
                        loadPostHistory(postId)
                    }
            } catch (e: Exception) {
                _publishingError.value = "Unexpected publishing error: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                _isPublishing.value = false
            }
        }
    }

    private suspend fun pollJobStatusAndAwaitTerminal(jobId: String) {
        val isAlreadyPolling = synchronized(activePollingJobIds) {
            if (activePollingJobIds.contains(jobId)) true
            else {
                activePollingJobIds.add(jobId)
                false
            }
        }
        if (isAlreadyPolling) return

        try {
            publishingRepository.pollJobStatus(jobId).collect { result ->
                result.onSuccess { updatedJob ->
                    val currentList = _publishingJobs.value.toMutableList()
                    val idx = currentList.indexOfFirst { it.id == updatedJob.id }
                    if (idx != -1) {
                        currentList[idx] = updatedJob
                    } else {
                        currentList.add(updatedJob)
                    }
                    _publishingJobs.value = currentList
                }.onFailure { err ->
                    _publishingError.value = "Status polling error for job $jobId: ${err.localizedMessage ?: "Connection error"}"
                }
            }
        } finally {
            synchronized(activePollingJobIds) {
                activePollingJobIds.remove(jobId)
            }
        }
    }

    fun refreshJobStatuses(postId: String) {
        viewModelScope.launch {
            _publishingError.value = null
            val historyResult = publishingRepository.getPostPublishingHistory(postId)
            if (historyResult.isFailure) {
                _publishingError.value = "Failed to refresh server history: ${historyResult.exceptionOrNull()?.localizedMessage ?: "Network error"}"
                return@launch
            }

            val history = historyResult.getOrThrow()
            _postHistory.value = history
            val currentList = _publishingJobs.value.toMutableList()
            currentList.removeAll { it.postId == postId }
            currentList.addAll(history.jobs)
            _publishingJobs.value = currentList

            currentList.forEach { job ->
                if (job.postId == postId && job.status != "PUBLISHED" && job.status != "FAILED" && job.status != "REQUIRES_RECONCILIATION") {
                    val isAlreadyPolling = synchronized(activePollingJobIds) { activePollingJobIds.contains(job.id) }
                    if (!isAlreadyPolling) {
                        launch {
                            pollJobStatusAndAwaitTerminal(job.id)
                        }
                    }
                }
            }
        }
    }

    fun loadPostHistory(postId: String) {
        viewModelScope.launch {
            publishingRepository.getPostPublishingHistory(postId)
                .onSuccess { history ->
                    _postHistory.value = history
                    val currentList = _publishingJobs.value.toMutableList()
                    currentList.removeAll { it.postId == postId }
                    currentList.addAll(history.jobs)
                    _publishingJobs.value = currentList
                }
                .onFailure { err ->
                    _publishingError.value = "Failed to load publishing history: ${err.localizedMessage ?: "Network error"}"
                }
        }
    }

    class Factory(
        private val publishingRepository: PublishingRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PublishingViewModel::class.java)) {
                return PublishingViewModel(publishingRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
