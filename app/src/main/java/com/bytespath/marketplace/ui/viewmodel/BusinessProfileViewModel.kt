package com.bytespath.marketplace.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bytespath.marketplace.data.models.BusinessCreate
import com.bytespath.marketplace.data.models.BusinessResponse
import com.bytespath.marketplace.data.repository.AuthRepository
import com.bytespath.marketplace.data.repository.BusinessRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BusinessProfileForm(
    val businessName: String = "",
    val ownerName: String = "",
    val sector: String = "",
    val subSector: String = "",
    val description: String = "",
    val address: String = "",
    val city: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val instagramHandle: String = "",
    val facebookHandle: String = "",
    val brandPersonality: String = "",
    val toneOfVoice: String = "Professional & Friendly",
    val targetAudience: String = "",
    val preferredCta: String = "",
    val website: String = ""
) {
    fun toBusinessCreate() = BusinessCreate(
        businessName = businessName.trim(),
        ownerName = ownerName.trim().takeIf(String::isNotEmpty),
        sector = sector.trim(),
        subSector = subSector.trim().takeIf(String::isNotEmpty),
        description = description.trim().takeIf(String::isNotEmpty),
        address = address.trim().takeIf(String::isNotEmpty),
        city = city.trim().takeIf(String::isNotEmpty),
        phone = phone.trim().takeIf(String::isNotEmpty),
        whatsapp = whatsapp.trim().takeIf(String::isNotEmpty),
        email = email.trim().takeIf(String::isNotEmpty),
        socialHandles = mapOf(
            "instagram" to instagramHandle.trim(),
            "facebook" to facebookHandle.trim()
        ),
        brandPersonality = brandPersonality.trim().takeIf(String::isNotEmpty),
        toneOfVoice = toneOfVoice.trim().takeIf(String::isNotEmpty),
        targetAudience = targetAudience.trim().takeIf(String::isNotEmpty),
        preferredCta = preferredCta.trim().takeIf(String::isNotEmpty),
        website = website.trim().takeIf(String::isNotEmpty)
    )

    companion object {
        fun from(profile: BusinessResponse) = BusinessProfileForm(
            businessName = profile.businessName,
            ownerName = profile.ownerName.orEmpty(),
            sector = profile.sector,
            subSector = profile.subSector.orEmpty(),
            description = profile.description.orEmpty(),
            address = profile.address.orEmpty(),
            city = profile.city.orEmpty(),
            phone = profile.phone.orEmpty(),
            whatsapp = profile.whatsapp.orEmpty(),
            email = profile.email.orEmpty(),
            instagramHandle = profile.socialHandles["instagram"].orEmpty(),
            facebookHandle = profile.socialHandles["facebook"].orEmpty(),
            brandPersonality = profile.brandPersonality.orEmpty(),
            toneOfVoice = profile.toneOfVoice.orEmpty().ifBlank { "Professional & Friendly" },
            targetAudience = profile.targetAudience.orEmpty(),
            preferredCta = profile.preferredCta.orEmpty(),
            website = profile.website.orEmpty()
        )
    }
}

data class BusinessProfileUiState(
    val form: BusinessProfileForm = BusinessProfileForm(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
)

class BusinessProfileViewModel(
    private val businessRepository: BusinessRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(BusinessProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun updateForm(form: BusinessProfileForm) {
        _uiState.update { it.copy(form = form, error = null) }
    }

    fun validateStep(step: Int): String? {
        val form = _uiState.value.form
        return when (step) {
            0 -> when {
                form.businessName.isBlank() -> "Enter your business name to continue."
                form.sector.isBlank() -> "Enter your business type to continue."
                else -> null
            }
            1 -> if (
                form.email.isNotBlank() &&
                !android.util.Patterns.EMAIL_ADDRESS.matcher(form.email.trim()).matches()
            ) "Enter a valid email address." else null
            else -> null
        }
    }

    fun retryLoad() = load()

    fun save(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.form.businessName.isBlank()) {
            _uiState.update { it.copy(error = "Enter your business name before saving.") }
            return
        }
        if (
            state.form.email.isNotBlank() &&
            !android.util.Patterns.EMAIL_ADDRESS.matcher(state.form.email.trim()).matches()
        ) {
            _uiState.update { it.copy(error = "Enter a valid email address.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val isEditing = businessRepository.hasLocalBusinessProfile()
            val saveResult = if (isEditing) {
                businessRepository.updateBusiness(state.form.toBusinessCreate())
            } else {
                businessRepository.createBusiness(state.form.toBusinessCreate())
            }

            saveResult
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, saved = true) }
                    onSuccess()
                }
                .onFailure { exception ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = exception.message ?: "Could not save your business profile."
                        )
                    }
                }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val profile = businessRepository.getMyBusiness().getOrElse { exception ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = exception.message ?: "Could not load your saved business profile."
                    )
                }
                return@launch
            }
            val claims = authRepository.getProfileClaims()
            val form = profile?.let(BusinessProfileForm::from) ?: BusinessProfileForm(
                ownerName = claims?.name.orEmpty(),
                email = claims?.email.orEmpty(),
                phone = claims?.phone.orEmpty()
            )
            _uiState.update { it.copy(form = form, isLoading = false, error = null) }
        }
    }

    class Factory(
        private val businessRepository: BusinessRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BusinessProfileViewModel(businessRepository, authRepository) as T
        }
    }
}
