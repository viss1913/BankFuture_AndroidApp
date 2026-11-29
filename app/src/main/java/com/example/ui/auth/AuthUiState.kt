package com.example.ui.auth

import com.example.data.local.SessionPreferences
import com.example.data.model.AgentInvitePreviewResponse
import com.example.data.model.AuthMeResponse

sealed interface SessionState {
    data object Loading : SessionState
    data class BootstrapError(val message: String) : SessionState
    data object Unauthenticated : SessionState
    data class NeedsPartnerWizard(val profile: AuthMeResponse) : SessionState
    data class Authenticated(
        val profile: AuthMeResponse,
        val isLocalPreview: Boolean = false
    ) : SessionState
}

data class ServerConfigUiState(
    val baseUrlInput: String = SessionPreferences.DEFAULT_BASE_URL,
    val projectKeyInput: String = SessionPreferences.DEFAULT_PROJECT_KEY,
    val savedBaseUrl: String = SessionPreferences.DEFAULT_BASE_URL,
    val savedProjectKey: String = SessionPreferences.DEFAULT_PROJECT_KEY,
    val isSheetOpen: Boolean = false,
    val errorMessage: String? = null
) {
    val isConfigured: Boolean get() = savedBaseUrl.isNotBlank()
}

data class LoginFormState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val errorMessage: String? = null
)

data class ForgotPasswordFormState(
    val isOpen: Boolean = false,
    val email: String = "",
    val emailError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

data class AgentRegisterFormState(
    val step: Int = 1,
    val projectKey: String = SessionPreferences.DEFAULT_PROJECT_KEY,
    val isProjectKeyEditable: Boolean = false,
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val partnerAgentId: String = "",
    val partnerRefUrl: String = "",
    val refCode: String = "",
    val isPartnerSectionExpanded: Boolean = false,
    val isParsingPartner: Boolean = false,
    val parsedPartnerInfo: String? = null,
    val otpCode: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val codeSentMessage: String? = null,
    val expiresInMinutes: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class FamilyOfficeFormState(
    val step: Int = 1,
    val projectKey: String = SessionPreferences.DEFAULT_PROJECT_KEY,
    val isProjectKeyEditable: Boolean = false,
    val lastName: String = "",
    val firstName: String = "",
    val middleName: String = "",
    val phone: String = "",
    val email: String = "",
    val gender: String = "male",
    val otpCode: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val codeSentMessage: String? = null,
    val expiresInMinutes: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class InviteActivationFormState(
    val rawTokenInput: String = "",
    val preview: AgentInvitePreviewResponse? = null,
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isCheckingPreview: Boolean = false,
    val isActivating: Boolean = false,
    val errorMessage: String? = null
)

data class PartnerWizardFormState(
    val partnerAgentId: String = "",
    val partnerRefUrl: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)
