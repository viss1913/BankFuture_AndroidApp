package com.example.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.AgentRegisterStep1Request
import com.example.data.model.AuthMeResponse
import com.example.data.model.FamilyOfficeRegisterStep1Request
import com.example.data.repository.ApiResult
import com.example.data.repository.AuthRepository
import com.example.util.AuthValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(SessionPreferences(application.applicationContext))

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _serverConfig = MutableStateFlow(ServerConfigUiState())
    val serverConfig: StateFlow<ServerConfigUiState> = _serverConfig.asStateFlow()

    private val _loginForm = MutableStateFlow(LoginFormState())
    val loginForm: StateFlow<LoginFormState> = _loginForm.asStateFlow()

    private val _forgotPasswordForm = MutableStateFlow(ForgotPasswordFormState())
    val forgotPasswordForm: StateFlow<ForgotPasswordFormState> = _forgotPasswordForm.asStateFlow()

    private val _agentRegisterForm = MutableStateFlow(AgentRegisterFormState())
    val agentRegisterForm: StateFlow<AgentRegisterFormState> = _agentRegisterForm.asStateFlow()

    private val _foRegisterForm = MutableStateFlow(FamilyOfficeFormState())
    val foRegisterForm: StateFlow<FamilyOfficeFormState> = _foRegisterForm.asStateFlow()

    private val _inviteForm = MutableStateFlow(InviteActivationFormState())
    val inviteForm: StateFlow<InviteActivationFormState> = _inviteForm.asStateFlow()

    private val _partnerWizardForm = MutableStateFlow(PartnerWizardFormState())
    val partnerWizardForm: StateFlow<PartnerWizardFormState> = _partnerWizardForm.asStateFlow()

    private val _isRefreshingProfile = MutableStateFlow(false)
    val isRefreshingProfile: StateFlow<Boolean> = _isRefreshingProfile.asStateFlow()

    init {
        bootstrapSession()
    }

    fun bootstrapSession() {
        viewModelScope.launch {
            _sessionState.value = SessionState.Loading
            val stored = repository.syncInMemoryTokenFromStore()
            _serverConfig.update {
                it.copy(
                    baseUrlInput = stored.baseUrl,
                    projectKeyInput = stored.projectKey,
                    savedBaseUrl = stored.baseUrl,
                    savedProjectKey = stored.projectKey
                )
            }
            if (stored.projectKey.isNotBlank()) {
                _agentRegisterForm.update {
                    if (it.projectKey.isBlank()) it.copy(projectKey = stored.projectKey) else it
                }
                _foRegisterForm.update {
                    if (it.projectKey.isBlank()) it.copy(projectKey = stored.projectKey) else it
                }
            }

            if (stored.jwtToken.isNullOrBlank() || stored.baseUrl.isBlank()) {
                _sessionState.value = SessionState.Unauthenticated
                return@launch
            }

            when (val meResult = repository.fetchMe()) {
                is ApiResult.Success -> routeAfterProfileLoaded(meResult.data)
                is ApiResult.Error -> {
                    if (meResult.code == 401) {
                        repository.logout()
                        _sessionState.value = SessionState.Unauthenticated
                    } else {
                        _sessionState.value = SessionState.BootstrapError(meResult.message)
                    }
                }
            }
        }
    }

    fun proceedToLoginFromBootstrapError() {
        _sessionState.value = SessionState.Unauthenticated
    }

    // ==================== SERVER CONFIG ====================

    fun openServerConfigSheet() {
        _serverConfig.update {
            it.copy(
                isSheetOpen = true,
                baseUrlInput = it.savedBaseUrl,
                projectKeyInput = it.savedProjectKey,
                errorMessage = null
            )
        }
    }

    fun closeServerConfigSheet() {
        _serverConfig.update { it.copy(isSheetOpen = false, errorMessage = null) }
    }

    fun onServerUrlChanged(value: String) {
        _serverConfig.update { it.copy(baseUrlInput = value, errorMessage = null) }
    }

    fun onServerProjectKeyChanged(value: String) {
        _serverConfig.update { it.copy(projectKeyInput = value, errorMessage = null) }
    }

    fun saveServerConfig() {
        val current = _serverConfig.value
        viewModelScope.launch {
            when (val res = repository.saveServerConfig(current.baseUrlInput, current.projectKeyInput)) {
                is ApiResult.Success -> {
                    val trimmedKey = current.projectKeyInput.trim()
                        .ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
                    _serverConfig.update {
                        it.copy(
                            savedBaseUrl = res.data,
                            savedProjectKey = trimmedKey,
                            baseUrlInput = res.data,
                            projectKeyInput = trimmedKey,
                            isSheetOpen = false,
                            errorMessage = null
                        )
                    }
                    if (trimmedKey.isNotBlank()) {
                        _agentRegisterForm.update {
                            if (it.projectKey.isBlank()) it.copy(projectKey = trimmedKey) else it
                        }
                        _foRegisterForm.update {
                            if (it.projectKey.isBlank()) it.copy(projectKey = trimmedKey) else it
                        }
                    }
                }
                is ApiResult.Error -> {
                    _serverConfig.update { it.copy(errorMessage = res.message) }
                }
            }
        }
    }

    // ==================== LOGIN & PASSWORD RECOVERY ====================

    fun onLoginEmailChanged(value: String) {
        _loginForm.update { it.copy(email = value, emailError = null, errorMessage = null) }
    }

    fun onLoginPasswordChanged(value: String) {
        _loginForm.update { it.copy(password = value, passwordError = null, errorMessage = null) }
    }

    fun toggleLoginPasswordVisibility() {
        _loginForm.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submitLogin() {
        if (_loginForm.value.isLoading) return
        if (!_serverConfig.value.isConfigured) {
            _loginForm.update { it.copy(errorMessage = "Сначала укажите базовый URL сервера API") }
            openServerConfigSheet()
            return
        }
        val state = _loginForm.value
        val trimmedEmail = state.email.trim()
        val emailError = when {
            trimmedEmail.isEmpty() -> "Введите электронную почту"
            !AuthValidators.isValidEmail(trimmedEmail) -> "Неверный формат электронной почты"
            else -> null
        }
        val passwordError = when {
            state.password.isEmpty() -> "Введите пароль"
            !AuthValidators.isValidPassword(state.password) -> "Пароль должен содержать минимум 6 символов"
            else -> null
        }
        if (emailError != null || passwordError != null) {
            _loginForm.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _loginForm.update {
                it.copy(
                    isLoading = true,
                    emailError = null,
                    passwordError = null,
                    errorMessage = null
                )
            }
            val projectKey = _serverConfig.value.savedProjectKey.takeIf { it.isNotBlank() }
            when (val res = repository.login(trimmedEmail, state.password, projectKey)) {
                is ApiResult.Success -> {
                    loadMeAndTransition { error ->
                        _loginForm.update { it.copy(isLoading = false, errorMessage = error) }
                    }
                }
                is ApiResult.Error -> {
                    val friendlyError = if (res.code == 401) {
                        "Неверная электронная почта или пароль"
                    } else {
                        res.message
                    }
                    _loginForm.update { it.copy(isLoading = false, errorMessage = friendlyError) }
                }
            }
        }
    }

    fun openForgotPasswordSheet() {
        val prefillEmail = _loginForm.value.email.trim()
        _forgotPasswordForm.value = ForgotPasswordFormState(
            isOpen = true,
            email = prefillEmail
        )
    }

    fun closeForgotPasswordSheet() {
        _forgotPasswordForm.update { it.copy(isOpen = false, isLoading = false) }
    }

    fun onForgotPasswordEmailChanged(value: String) {
        _forgotPasswordForm.update {
            it.copy(
                email = value,
                emailError = null,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun submitForgotPassword() {
        if (_forgotPasswordForm.value.isLoading) return
        if (!_serverConfig.value.isConfigured) {
            _forgotPasswordForm.update { it.copy(errorMessage = "Сначала укажите базовый URL сервера API") }
            openServerConfigSheet()
            return
        }
        val trimmedEmail = _forgotPasswordForm.value.email.trim()
        if (trimmedEmail.isEmpty()) {
            _forgotPasswordForm.update { it.copy(emailError = "Введите электронную почту") }
            return
        }
        if (!AuthValidators.isValidEmail(trimmedEmail)) {
            _forgotPasswordForm.update { it.copy(emailError = "Неверный формат электронной почты") }
            return
        }

        viewModelScope.launch {
            _forgotPasswordForm.update {
                it.copy(
                    isLoading = true,
                    emailError = null,
                    errorMessage = null,
                    successMessage = null
                )
            }
            val projectKey = _serverConfig.value.savedProjectKey.takeIf { it.isNotBlank() }
            when (val res = repository.requestPasswordReset(trimmedEmail, projectKey)) {
                is ApiResult.Success -> {
                    val msg = res.data.message?.takeIf { it.isNotBlank() }
                        ?: "Если аккаунт с адресом $trimmedEmail существует, инструкция по восстановлению отправлена на почту."
                    _forgotPasswordForm.update {
                        it.copy(
                            isLoading = false,
                            successMessage = msg
                        )
                    }
                }
                is ApiResult.Error -> {
                    val friendly = if (res.code == 404) {
                        "Сброс пароля через приложение пока не активирован на сервере. Обратитесь в поддержку BankFuture или к вашему финансовому советнику."
                    } else {
                        res.message
                    }
                    _forgotPasswordForm.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = friendly
                        )
                    }
                }
            }
        }
    }

    // ==================== AGENT REGISTRATION (2 STEPS) ====================

    fun updateAgentRegForm(transform: (AgentRegisterFormState) -> AgentRegisterFormState) {
        _agentRegisterForm.update { transform(it).copy(errorMessage = null) }
    }

    fun parseAgentPartnerLink() {
        if (!_serverConfig.value.isConfigured) {
            _agentRegisterForm.update { it.copy(errorMessage = "Сначала укажите базовый URL сервера API") }
            openServerConfigSheet()
            return
        }
        val state = _agentRegisterForm.value
        if (state.projectKey.isBlank()) {
            _agentRegisterForm.update { it.copy(errorMessage = "Укажите project_key перед распознаванием ссылки") }
            return
        }
        if (state.partnerRefUrl.isBlank() && state.partnerAgentId.isBlank()) {
            _agentRegisterForm.update { it.copy(errorMessage = "Введите реферальную ссылку или ID партнёра") }
            return
        }
        viewModelScope.launch {
            _agentRegisterForm.update { it.copy(isParsingPartner = true, errorMessage = null, parsedPartnerInfo = null) }
            when (val res = repository.parsePartnerAgent(
                projectKey = state.projectKey,
                partnerAgentId = state.partnerAgentId,
                partnerRefUrl = state.partnerRefUrl
            )) {
                is ApiResult.Success -> {
                    val parsedId = res.data.partnerAgentId.orEmpty()
                    val label = res.data.label ?: "Finam ID"
                    _agentRegisterForm.update {
                        it.copy(
                            isParsingPartner = false,
                            partnerAgentId = parsedId.ifBlank { it.partnerAgentId },
                            parsedPartnerInfo = if (parsedId.isNotBlank()) {
                                "$label распознан: $parsedId"
                            } else {
                                "Не удалось извлечь ID из ссылки"
                            }
                        )
                    }
                }
                is ApiResult.Error -> {
                    _agentRegisterForm.update {
                        it.copy(isParsingPartner = false, errorMessage = res.message)
                    }
                }
            }
        }
    }

    fun submitAgentRegisterStep1() {
        if (!_serverConfig.value.isConfigured) {
            _agentRegisterForm.update { it.copy(errorMessage = "Сначала укажите базовый URL сервера API") }
            openServerConfigSheet()
            return
        }
        val state = _agentRegisterForm.value
        if (state.projectKey.isBlank()) {
            _agentRegisterForm.update { it.copy(errorMessage = "Укажите project_key (публичный ключ проекта)") }
            return
        }
        if (!AuthValidators.isValidEmail(state.email)) {
            _agentRegisterForm.update { it.copy(errorMessage = "Введите корректный адрес электронной почты") }
            return
        }

        viewModelScope.launch {
            _agentRegisterForm.update { it.copy(isLoading = true, errorMessage = null) }
            val req = AgentRegisterStep1Request(
                email = state.email.trim(),
                projectKey = state.projectKey.trim(),
                firstName = state.firstName.trim().takeIf { it.isNotBlank() },
                lastName = state.lastName.trim().takeIf { it.isNotBlank() },
                phone = state.phone.trim().takeIf { it.isNotBlank() },
                partnerAgentId = state.partnerAgentId.trim().takeIf { it.isNotBlank() },
                partnerRefUrl = state.partnerRefUrl.trim().takeIf { it.isNotBlank() },
                ref = state.refCode.trim().takeIf { it.isNotBlank() }
            )
            when (val res = repository.registerAgentStep1(req)) {
                is ApiResult.Success -> {
                    _agentRegisterForm.update {
                        it.copy(
                            isLoading = false,
                            step = 2,
                            codeSentMessage = res.data.message ?: "Код подтверждения отправлен на почту",
                            expiresInMinutes = res.data.expiresInMinutes ?: 10
                        )
                    }
                }
                is ApiResult.Error -> {
                    _agentRegisterForm.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun submitAgentRegisterStep2() {
        val state = _agentRegisterForm.value
        if (!AuthValidators.isValidOtp(state.otpCode)) {
            _agentRegisterForm.update { it.copy(errorMessage = "Введите 6-значный код подтверждения") }
            return
        }
        if (!AuthValidators.isValidPassword(state.password)) {
            _agentRegisterForm.update { it.copy(errorMessage = "Пароль должен содержать минимум 6 символов") }
            return
        }
        if (state.password != state.confirmPassword) {
            _agentRegisterForm.update { it.copy(errorMessage = "Пароли не совпадают") }
            return
        }

        viewModelScope.launch {
            _agentRegisterForm.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.verifyAgentRegistration(state.email, state.otpCode, state.password)) {
                is ApiResult.Success -> {
                    loadMeAndTransition { error ->
                        _agentRegisterForm.update { it.copy(isLoading = false, errorMessage = error) }
                    }
                }
                is ApiResult.Error -> {
                    _agentRegisterForm.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun backToAgentStep1() {
        _agentRegisterForm.update { it.copy(step = 1, errorMessage = null) }
    }

    // ==================== FAMILY OFFICE REGISTRATION (2 STEPS) ====================

    fun updateFoRegForm(transform: (FamilyOfficeFormState) -> FamilyOfficeFormState) {
        _foRegisterForm.update { transform(it).copy(errorMessage = null) }
    }

    fun submitFamilyOfficeStep1() {
        if (!_serverConfig.value.isConfigured) {
            _foRegisterForm.update { it.copy(errorMessage = "Сначала укажите базовый URL сервера API") }
            openServerConfigSheet()
            return
        }
        val state = _foRegisterForm.value
        if (state.projectKey.isBlank()) {
            _foRegisterForm.update { it.copy(errorMessage = "Укажите project_key (публичный ключ проекта)") }
            return
        }
        if (state.lastName.isBlank() || state.firstName.isBlank() || state.phone.isBlank()) {
            _foRegisterForm.update { it.copy(errorMessage = "Заполните фамилию, имя и телефон") }
            return
        }
        if (!AuthValidators.isValidEmail(state.email)) {
            _foRegisterForm.update { it.copy(errorMessage = "Введите корректный адрес электронной почты") }
            return
        }

        viewModelScope.launch {
            _foRegisterForm.update { it.copy(isLoading = true, errorMessage = null) }
            val req = FamilyOfficeRegisterStep1Request(
                email = state.email.trim(),
                firstName = state.firstName.trim(),
                lastName = state.lastName.trim(),
                middleName = state.middleName.trim().takeIf { it.isNotBlank() },
                phone = state.phone.trim(),
                gender = state.gender,
                projectKey = state.projectKey.trim()
            )
            when (val res = repository.registerFamilyOfficeStep1(req)) {
                is ApiResult.Success -> {
                    _foRegisterForm.update {
                        it.copy(
                            isLoading = false,
                            step = 2,
                            codeSentMessage = res.data.message ?: "Код подтверждения отправлен на почту",
                            expiresInMinutes = res.data.expiresInMinutes ?: 10
                        )
                    }
                }
                is ApiResult.Error -> {
                    _foRegisterForm.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun submitFamilyOfficeStep2() {
        val state = _foRegisterForm.value
        if (!AuthValidators.isValidOtp(state.otpCode)) {
            _foRegisterForm.update { it.copy(errorMessage = "Введите 6-значный код подтверждения") }
            return
        }
        if (!AuthValidators.isValidPassword(state.password)) {
            _foRegisterForm.update { it.copy(errorMessage = "Пароль должен содержать минимум 6 символов") }
            return
        }
        if (state.password != state.confirmPassword) {
            _foRegisterForm.update { it.copy(errorMessage = "Пароли не совпадают") }
            return
        }

        viewModelScope.launch {
            _foRegisterForm.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.verifyFamilyOfficeRegistration(state.email, state.otpCode, state.password)) {
                is ApiResult.Success -> {
                    loadMeAndTransition { error ->
                        _foRegisterForm.update { it.copy(isLoading = false, errorMessage = error) }
                    }
                }
                is ApiResult.Error -> {
                    _foRegisterForm.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun backToFoStep1() {
        _foRegisterForm.update { it.copy(step = 1, errorMessage = null) }
    }

    // ==================== INVITE ACTIVATION ====================

    fun applyIncomingInviteToken(rawToken: String) {
        val extracted = AuthValidators.extractInviteToken(rawToken)
        if (extracted.isBlank()) return
        _inviteForm.value = InviteActivationFormState(rawTokenInput = extracted)
        checkInvitePreview()
    }

    fun updateInviteForm(transform: (InviteActivationFormState) -> InviteActivationFormState) {
        _inviteForm.update { transform(it).copy(errorMessage = null) }
    }

    fun checkInvitePreview() {
        if (!_serverConfig.value.isConfigured) {
            _inviteForm.update { it.copy(errorMessage = "Сначала укажите базовый URL сервера API") }
            openServerConfigSheet()
            return
        }
        val token = AuthValidators.extractInviteToken(_inviteForm.value.rawTokenInput)
        if (token.isBlank()) {
            _inviteForm.update { it.copy(errorMessage = "Вставьте токен или ссылку приглашения") }
            return
        }

        viewModelScope.launch {
            _inviteForm.update { it.copy(isCheckingPreview = true, errorMessage = null, preview = null) }
            when (val res = repository.previewInvite(token)) {
                is ApiResult.Success -> {
                    _inviteForm.update {
                        it.copy(
                            isCheckingPreview = false,
                            preview = res.data
                        )
                    }
                }
                is ApiResult.Error -> {
                    _inviteForm.update {
                        it.copy(isCheckingPreview = false, errorMessage = res.message)
                    }
                }
            }
        }
    }

    fun activateInvite() {
        if (!_serverConfig.value.isConfigured) {
            _inviteForm.update { it.copy(errorMessage = "Сначала укажите базовый URL сервера API") }
            openServerConfigSheet()
            return
        }
        val state = _inviteForm.value
        val token = AuthValidators.extractInviteToken(state.rawTokenInput)
        if (token.isBlank()) {
            _inviteForm.update { it.copy(errorMessage = "Вставьте токен или ссылку приглашения") }
            return
        }
        if (!AuthValidators.isValidPassword(state.password)) {
            _inviteForm.update { it.copy(errorMessage = "Пароль должен содержать минимум 6 символов") }
            return
        }
        if (state.password != state.confirmPassword) {
            _inviteForm.update { it.copy(errorMessage = "Пароли не совпадают") }
            return
        }

        viewModelScope.launch {
            _inviteForm.update { it.copy(isActivating = true, errorMessage = null) }
            when (val res = repository.activateInvite(token, state.password)) {
                is ApiResult.Success -> {
                    loadMeAndTransition { error ->
                        _inviteForm.update { it.copy(isActivating = false, errorMessage = error) }
                    }
                }
                is ApiResult.Error -> {
                    _inviteForm.update { it.copy(isActivating = false, errorMessage = res.message) }
                }
            }
        }
    }

    // ==================== PARTNER ID WIZARD ====================

    fun updatePartnerWizardForm(transform: (PartnerWizardFormState) -> PartnerWizardFormState) {
        _partnerWizardForm.update { transform(it).copy(errorMessage = null, successMessage = null) }
    }

    fun submitPartnerWizardSet() {
        val state = _partnerWizardForm.value
        if (state.partnerAgentId.isBlank() && state.partnerRefUrl.isBlank()) {
            _partnerWizardForm.update {
                it.copy(errorMessage = "Введите Finam ID или реферальную ссылку")
            }
            return
        }
        submitPartnerWizardInternal(
            action = "set",
            partnerAgentId = state.partnerAgentId,
            partnerRefUrl = state.partnerRefUrl
        )
    }

    fun submitPartnerWizardSkip() {
        submitPartnerWizardInternal(action = "skip", partnerAgentId = null, partnerRefUrl = null)
    }

    private fun submitPartnerWizardInternal(
        action: String,
        partnerAgentId: String?,
        partnerRefUrl: String?
    ) {
        viewModelScope.launch {
            _partnerWizardForm.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val res = repository.submitPartnerIdWizard(action, partnerAgentId, partnerRefUrl)) {
                is ApiResult.Success -> {
                    _partnerWizardForm.update {
                        it.copy(
                            isLoading = false,
                            successMessage = res.data.message ?: "Настройки Finam ID обновлены"
                        )
                    }
                    when (val meResult = repository.fetchMe()) {
                        is ApiResult.Success -> {
                            _sessionState.value = SessionState.Authenticated(meResult.data)
                        }
                        is ApiResult.Error -> {
                            _partnerWizardForm.update { it.copy(errorMessage = meResult.message) }
                        }
                    }
                }
                is ApiResult.Error -> {
                    _partnerWizardForm.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    // ==================== PROFILE & LOGOUT ====================

    fun enterWithoutAuthPreview() {
        val guestProfile = AuthMeResponse(
            id = -1,
            email = "new.client@familyoffice.local",
            role = "agent",
            agentId = -1,
            projectId = null,
            firstName = "Александр",
            lastName = "Иванов",
            gender = "male",
            birthDate = "1990-05-15",
            hasPartnerFullAccess = true
        )
        _loginForm.update { it.copy(isLoading = false, errorMessage = null) }
        _sessionState.value = SessionState.Authenticated(
            profile = guestProfile,
            isLocalPreview = true
        )
    }

    fun refreshProfile() {
        val current = _sessionState.value as? SessionState.Authenticated
        if (current?.isLocalPreview == true) {
            return
        }
        viewModelScope.launch {
            _isRefreshingProfile.value = true
            when (val res = repository.fetchMe()) {
                is ApiResult.Success -> {
                    _isRefreshingProfile.value = false
                    routeAfterProfileLoaded(res.data)
                }
                is ApiResult.Error -> {
                    _isRefreshingProfile.value = false
                    if (res.code == 401) {
                        logout()
                    }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _loginForm.value = LoginFormState()
            _forgotPasswordForm.value = ForgotPasswordFormState()
            _agentRegisterForm.value = AgentRegisterFormState(projectKey = _serverConfig.value.savedProjectKey)
            _foRegisterForm.value = FamilyOfficeFormState(projectKey = _serverConfig.value.savedProjectKey)
            _inviteForm.value = InviteActivationFormState()
            _partnerWizardForm.value = PartnerWizardFormState()
            _sessionState.value = SessionState.Unauthenticated
        }
    }

    private suspend fun loadMeAndTransition(onError: (String) -> Unit) {
        when (val meResult = repository.fetchMe()) {
            is ApiResult.Success -> {
                _loginForm.update { it.copy(isLoading = false, password = "") }
                _agentRegisterForm.update { it.copy(isLoading = false) }
                _foRegisterForm.update { it.copy(isLoading = false) }
                _inviteForm.update { it.copy(isActivating = false) }
                routeAfterProfileLoaded(meResult.data)
            }
            is ApiResult.Error -> {
                onError(meResult.message)
            }
        }
    }

    private fun routeAfterProfileLoaded(profile: AuthMeResponse) {
        val needsWizard = profile.partnerAgentIdRequired == true && profile.hasPartnerFullAccess != true
        _sessionState.value = if (needsWizard) {
            SessionState.NeedsPartnerWizard(profile)
        } else {
            SessionState.Authenticated(profile)
        }
    }
}
