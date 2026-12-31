package com.bytespath.marketplace.ui.viewmodel

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytespath.marketplace.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun startCognitoSignIn(isSignUp: Boolean = false, onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val intent = repository.createAuthorizationIntent(isSignUp)
                onIntentReady(intent)
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.message ?: "Unable to start secure sign-in")
            }
        }
    }

    fun cancelSignIn() {
        _uiState.value = AuthUiState.Idle
    }

    fun handleAuthResponse(intent: Intent, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = repository.handleAuthorizationResponse(intent)
            result.onSuccess { authState ->
                val cognitoAccessToken = authState.accessToken
                if (cognitoAccessToken != null) {
                    repository.cognitoLogin(cognitoAccessToken)
                        .onSuccess { tokenResponse ->
                            repository.saveMarketUpTokens(tokenResponse.accessToken, tokenResponse.refreshToken)
                            _uiState.value = AuthUiState.Success
                            onSuccess()
                        }
                        .onFailure { ex ->
                            val msg = ex.message ?: ""
                            if (msg.contains("409") || msg.contains("ACCOUNT_LINK_REQUIRED")) {
                                _uiState.value = AuthUiState.RequiresAccountLinking
                            } else {
                                _uiState.value = AuthUiState.Error(msg.ifBlank { "Backend session initialization failed" })
                            }
                        }
                } else {
                    _uiState.value = AuthUiState.Error("Cognito access token missing")
                }
            }.onFailure { ex ->
                _uiState.value = AuthUiState.Error(ex.message ?: "Sign-in was unsuccessful")
            }
        }
    }

    fun logout(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState.Idle
            onSuccess()
        }
    }

    fun startCognitoSignOut(onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            try {
                val intent = repository.createLogoutIntent()
                onIntentReady(intent)
            } catch (_: Exception) {
            } finally {
                repository.logout()
                _uiState.value = AuthUiState.Idle
            }
        }
    }

    sealed class AuthUiState {
        object Idle : AuthUiState()
        object Loading : AuthUiState()
        object Success : AuthUiState()
        object RequiresAccountLinking : AuthUiState()
        data class Error(val message: String) : AuthUiState()
    }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repository) as T
        }
    }
}
