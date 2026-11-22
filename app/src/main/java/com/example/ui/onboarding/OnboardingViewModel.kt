package com.example.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.AgentClientRow
import com.example.data.model.AuthMeResponse
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.GoalCalculationDetails
import com.example.data.model.ClientAssetPayload
import com.example.data.model.ClientBalanceItemDto
import com.example.data.model.ClientCreditItemDto
import com.example.data.model.ClientCreditPayload
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.ClientExpensePayload
import com.example.data.model.ClientGoalPayload
import com.example.data.model.FamilyChildPayload
import com.example.data.model.FamilyProfilePayload
import com.example.data.model.FamilySpousePayload
import com.example.data.model.FirstRunResponse
import com.example.data.model.FullClientRequest
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.OnboardingClientPayload
import com.example.data.model.RiskOptionV2
import com.example.data.model.RiskProfileResultDto
import com.example.data.model.RiskQuestionV2
import com.example.data.model.RiskQuestionnaireV2
import com.example.data.model.TaxChildPayload
import com.example.data.repository.ApiResult
import com.example.data.repository.PfpDashboardParser
import com.example.data.repository.PfpRepository
import com.example.ui.dashboard.DashboardTab
import com.example.ui.dashboard.DashboardUiState
import com.example.ui.dashboard.ReportUiState
import com.example.ui.dashboard.ReportViewerMode
import com.example.ui.onboarding.goals.FinancialReserveAdvisor
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.onboarding.goals.GoalPriority
import com.example.ui.onboarding.goals.GoalSuggestion
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import com.example.util.OnboardingFormatters
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PfpRepository(SessionPreferences(application.applicationContext))

    private val _workspaceState = MutableStateFlow<WorkspaceLoadState>(WorkspaceLoadState.Idle)
    val workspaceState: StateFlow<WorkspaceLoadState> = _workspaceState.asStateFlow()

    private val _formState = MutableStateFlow(OnboardingFormState())
    val formState: StateFlow<OnboardingFormState> = _formState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _dashboardState = MutableStateFlow(DashboardUiState())
    val dashboardState: StateFlow<DashboardUiState> = _dashboardState.asStateFlow()

    private var checkedForUserId: Int? = null
    private var isLocalPreviewMode: Boolean = false
    private val localPreviewClients = mutableListOf<AgentClientRow>()
    private val localPreviewDashboards = mutableMapOf<Int, ClientDashboardData>()
    private val syncedMortgageCreditIds = mutableSetOf<Long>()
    private var nextLocalClientId: Int = 1001
    private var nextDraftId: Long = 100L

    private fun allocateDraftId(): Long {
        nextDraftId += 1L
        return nextDraftId
    }

    fun onAuthenticated(profile: AuthMeResponse, isLocalPreview: Boolean = false) {
        val modeChanged = this.isLocalPreviewMode != isLocalPreview
        this.isLocalPreviewMode = isLocalPreview
        _formState.update { it.copy(currentAgentProfile = profile) }
        val userKey = profile.id ?: profile.agentId ?: profile.clientId ?: -1
        if (!modeChanged && checkedForUserId == userKey && _workspaceState.value != WorkspaceLoadState.Idle) {
            return
        }
        checkedForUserId = userKey
        checkExistingPlans(profile)
    }

    fun refreshWorkspace() {
        val profile = _formState.value.currentAgentProfile
        checkExistingPlans(profile)
    }

    private fun checkExistingPlans(profile: AuthMeResponse?) {
        if (isLocalPreviewMode) {
            val clients = localPreviewClients.toList()
            val hasAnyPfp = clients.any { it.hasAnyPfp }
            if (!hasAnyPfp) {
                prepareFreshOnboarding(
                    profile = profile,
                    draftClient = null,
                    voluntary = false
                )
                _workspaceState.value = WorkspaceLoadState.NeedsOnboarding
            } else {
                _workspaceState.value = WorkspaceLoadState.Ready(clients)
            }
            return
        }

        viewModelScope.launch {
            _workspaceState.value = WorkspaceLoadState.Loading
            when (val res = repository.fetchPlansForProfile(profile = profile, page = 1, limit = 50)) {
                is ApiResult.Success -> {
                    val allClients = res.data.data
                    val role = profile?.role?.trim()?.lowercase()
                    val isAdmin = role in setOf("admin", "super_admin")
                    val relevantClients = if (!isAdmin && profile?.agentId != null && allClients.any { it.agentId != null }) {
                        allClients.filter { it.agentId == profile.agentId || it.agentId == null }
                    } else {
                        allClients
                    }
                    val hasAnyPfp = relevantClients.any { it.hasAnyPfp }
                    if (!hasAnyPfp) {
                        val matchingDraft = relevantClients.firstOrNull { row ->
                            (profile?.clientId != null && row.id == profile.clientId) ||
                                (!profile?.email.isNullOrBlank() && row.email.equals(profile?.email, ignoreCase = true))
                        }
                        val fullDraft = if (matchingDraft != null) {
                            repository.fetchClientCard(matchingDraft.id) ?: matchingDraft
                        } else {
                            null
                        }
                        prepareFreshOnboarding(
                            profile = profile,
                            draftClient = fullDraft,
                            voluntary = false
                        )
                        _workspaceState.value = WorkspaceLoadState.NeedsOnboarding
                    } else {
                        _workspaceState.value = WorkspaceLoadState.Ready(relevantClients)
                        val isClientRole = role == "client" ||
                            (profile != null && profile.agentId == null && role !in setOf("agent", "admin", "super_admin"))
                        if (isClientRole && relevantClients.size == 1 && relevantClients.first().hasAnyPfp) {
                            openClientDashboard(relevantClients.first(), openedAutoForClient = true)
                        }
                    }
                }
                is ApiResult.Error -> {
                    _workspaceState.value = WorkspaceLoadState.Error(res.message)
                }
            }
        }
    }

    fun startNewClientOnboarding(voluntary: Boolean = true) {
        val profile = _formState.value.currentAgentProfile
        prepareFreshOnboarding(profile = profile, draftClient = null, voluntary = voluntary)
        _workspaceState.value = WorkspaceLoadState.NeedsOnboarding
    }

    fun forceEnterOnboardingFromError() {
        val profile = _formState.value.currentAgentProfile
        prepareFreshOnboarding(profile = profile, draftClient = null, voluntary = false)
        _workspaceState.value = WorkspaceLoadState.NeedsOnboarding
    }

    fun cancelVoluntaryOnboarding() {
        refreshWorkspace()
    }

    private fun prepareFreshOnboarding(
        profile: AuthMeResponse?,
        draftClient: com.example.data.model.AgentClientRow?,
        voluntary: Boolean
    ) {
        syncedMortgageCreditIds.clear()
        if (voluntary) {
            _formState.value = OnboardingFormState(
                step = 1,
                isVoluntaryLaunch = true,
                knowledgeStatus = null,
                currentAgentProfile = profile
            )
            loadReferenceData()
            return
        }

        val resolvedGender = (draftClient?.gender ?: profile?.gender)
            ?.trim()
            ?.lowercase()
            ?.takeIf { it == "male" || it == "female" }
        val resolvedBirthIso = (draftClient?.birthDate ?: profile?.birthDate)
            ?.let { OnboardingFormatters.parseDisplayOrIsoToIso(it) }
        val resolvedAge = resolvedBirthIso?.let { OnboardingFormatters.calculateAgeFromIso(it) }
        val resolvedBirthDisplay = resolvedBirthIso?.let { OnboardingFormatters.isoToDisplayDate(it) }.orEmpty()
        val resolvedIncomeText = draftClient?.avgMonthlyIncome
            ?.takeIf { it > 0.0 }
            ?.toLong()
            ?.toString()
            .orEmpty()

        val status = buildClientKnowledgeStatus(profile = profile, draftClient = draftClient)

        _formState.value = OnboardingFormState(
            step = 1,
            isVoluntaryLaunch = false,
            knowledgeStatus = status,
            gender = resolvedGender,
            age = resolvedAge,
            birthDateIso = resolvedBirthIso,
            birthDateInput = resolvedBirthDisplay,
            firstName = (draftClient?.firstName ?: profile?.firstName).orEmpty(),
            lastName = (draftClient?.lastName ?: profile?.lastName).orEmpty(),
            middleName = (draftClient?.middleName ?: profile?.middleName).orEmpty(),
            phone = (draftClient?.phone ?: profile?.phone).orEmpty(),
            email = (draftClient?.email ?: profile?.email).orEmpty(),
            maritalStatus = draftClient?.maritalStatus?.takeIf { it.isNotBlank() },
            avgMonthlyIncomeText = resolvedIncomeText,
            currentAgentProfile = profile
        )
        loadReferenceData()
    }

    private fun loadReferenceData() {
        if (isLocalPreviewMode) {
            val localQuestionnaire = RiskQuestionnaireV2(
                id = 1,
                code = "FO_RISK_V2",
                name = "Экспресс-оценка риск-профиля",
                questions = listOf(
                    RiskQuestionV2(
                        code = "HORIZON",
                        title = "На какой срок вы готовы размещать основную часть капитала?",
                        sortOrder = 1,
                        options = listOf(
                            RiskOptionV2("SHORT", "До 2 лет", 1),
                            RiskOptionV2("MEDIUM", "3–7 лет", 2),
                            RiskOptionV2("LONG", "Более 7 лет", 3)
                        )
                    ),
                    RiskQuestionV2(
                        code = "DRAWDOWN",
                        title = "Как вы отнесётесь к временной просадке портфеля на 10–15%?",
                        sortOrder = 2,
                        options = listOf(
                            RiskOptionV2("EXIT", "Закрою позиции", 1),
                            RiskOptionV2("HOLD", "Спокойно пережду", 2),
                            RiskOptionV2("BUY_MORE", "Докуплены активы дешевле", 3)
                        )
                    )
                )
            )
            _formState.update {
                it.copy(
                    portfolioClasses = PfpRepository.defaultPortfolioClasses(),
                    questionnaire = localQuestionnaire,
                    isLoadingQuestionnaire = false,
                    questionnaireAnswers = if (it.questionnaireAnswers.isEmpty()) {
                        mapOf("HORIZON" to "MEDIUM", "DRAWDOWN" to "HOLD")
                    } else {
                        it.questionnaireAnswers
                    }
                )
            }
            return
        }

        viewModelScope.launch {
            val classes = repository.fetchPortfolioClasses()
            _formState.update { it.copy(portfolioClasses = classes) }
        }
        viewModelScope.launch {
            _formState.update { it.copy(isLoadingQuestionnaire = true) }
            when (val res = repository.fetchRiskQuestionnaire()) {
                is ApiResult.Success -> {
                    val q = res.data
                    val defaults = q?.questions?.associate { question ->
                        val middleOption = question.options.getOrNull(question.options.size / 2)
                            ?: question.options.firstOrNull()
                        question.code to (middleOption?.code ?: "")
                    }?.filterValues { it.isNotBlank() }.orEmpty()
                    _formState.update {
                        it.copy(
                            questionnaire = q,
                            isLoadingQuestionnaire = false,
                            questionnaireAnswers = if (it.questionnaireAnswers.isEmpty()) defaults else it.questionnaireAnswers
                        )
                    }
                }
                is ApiResult.Error -> {
                    _formState.update { it.copy(isLoadingQuestionnaire = false) }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateForm(transform: (OnboardingFormState) -> OnboardingFormState) {
        _formState.update { transform(it).copy(errorMessage = null) }
    }

    fun fillFromAgentProfile() {
        val profile = _formState.value.currentAgentProfile ?: return
        val profileBirthIso = profile.birthDate?.let { OnboardingFormatters.parseDisplayOrIsoToIso(it) }
        val profileAge = profileBirthIso?.let { OnboardingFormatters.calculateAgeFromIso(it) }
        _formState.update {
            it.copy(
                firstName = profile.firstName.orEmpty().ifBlank { it.firstName },
                lastName = profile.lastName.orEmpty().ifBlank { it.lastName },
                middleName = profile.middleName.orEmpty().ifBlank { it.middleName },
                phone = profile.phone.orEmpty().ifBlank { it.phone },
                email = profile.email.orEmpty().ifBlank { it.email },
                gender = profile.gender?.takeIf { g -> g == "male" || g == "female" } ?: it.gender,
                birthDateIso = profileBirthIso ?: it.birthDateIso,
                birthDateInput = profileBirthIso?.let { iso -> OnboardingFormatters.isoToDisplayDate(iso) } ?: it.birthDateInput,
                age = profileAge ?: it.age,
                errorMessage = null
            )
        }
    }

    fun onBirthDateInputChanged(raw: String) {
        if (raw.isBlank()) {
            _formState.update {
                it.copy(
                    birthDateInput = "",
                    birthDateIso = null,
                    age = null,
                    errorMessage = null
                )
            }
            return
        }
        val parsedIso = OnboardingFormatters.parseDisplayOrIsoToIso(raw)
        val calculatedAge = parsedIso?.let { OnboardingFormatters.calculateAgeFromIso(it) }
        _formState.update {
            it.copy(
                birthDateInput = raw,
                birthDateIso = parsedIso,
                age = calculatedAge,
                errorMessage = null
            )
        }
    }

    // ==================== CHILDREN ====================

    fun addChild() {
        val id = allocateDraftId()
        _formState.update { state ->
            state.copy(
                children = state.children + DraftChild(
                    id = id,
                    name = "",
                    birthDateInput = "",
                    birthDateIso = null,
                    age = null
                ),
                errorMessage = null
            )
        }
    }

    fun onChildBirthDateChanged(childId: Long, raw: String) {
        val parsedIso = if (raw.isBlank()) {
            null
        } else {
            OnboardingFormatters.parseDisplayOrIsoToIso(raw)
        }
        val calculatedAge = parsedIso?.let { OnboardingFormatters.calculateAgeFromIso(it) }
        _formState.update { state ->
            state.copy(
                children = state.children.map { child ->
                    if (child.id == childId) {
                        child.copy(
                            birthDateInput = raw,
                            birthDateIso = parsedIso,
                            age = calculatedAge
                        )
                    } else {
                        child
                    }
                },
                errorMessage = null
            )
        }
    }

    fun updateChild(childId: Long, transform: (DraftChild) -> DraftChild) {
        _formState.update { state ->
            state.copy(
                children = state.children.map { child ->
                    if (child.id == childId) transform(child) else child
                },
                errorMessage = null
            )
        }
    }

    fun removeChild(childId: Long) {
        _formState.update { state ->
            state.copy(children = state.children.filterNot { it.id == childId })
        }
    }

    // ==================== ASSETS & CREDITS ====================

    fun addAsset(type: String, defaultName: String, defaultYield: String) {
        val id = allocateDraftId()
        _formState.update { state ->
            state.copy(
                assets = state.assets + DraftAsset(
                    id = id,
                    type = type,
                    name = defaultName,
                    amountText = "",
                    yieldPercentText = defaultYield
                ),
                errorMessage = null
            )
        }
    }

    fun updateAsset(assetId: Long, transform: (DraftAsset) -> DraftAsset) {
        _formState.update { state ->
            state.copy(
                assets = state.assets.map { if (it.id == assetId) transform(it) else it },
                errorMessage = null
            )
        }
    }

    fun removeAsset(assetId: Long) {
        _formState.update { state ->
            state.copy(assets = state.assets.filterNot { it.id == assetId })
        }
    }

    fun addCredit(type: String, defaultName: String, defaultRate: String) {
        val id = allocateDraftId()
        _formState.update { state ->
            state.copy(
                credits = state.credits + DraftCredit(
                    id = id,
                    type = type,
                    name = defaultName,
                    balanceText = "",
                    monthlyPaymentText = "",
                    rateText = defaultRate
                ),
                errorMessage = null
            )
        }
    }

    fun updateCredit(creditId: Long, transform: (DraftCredit) -> DraftCredit) {
        _formState.update { state ->
            state.copy(
                credits = state.credits.map { if (it.id == creditId) transform(it) else it },
                errorMessage = null
            )
        }
    }

    fun removeCredit(creditId: Long) {
        syncedMortgageCreditIds.remove(creditId)
        _formState.update { state ->
            state.copy(
                credits = state.credits.filterNot { it.id == creditId },
                assets = state.assets.filterNot {
                    it.linkedCreditId == creditId && it.amountText.isBlank()
                }
            )
        }
    }

    // ==================== GOALS ====================

    fun addGoalPreset(goalTypeId: Int, name: String, defaultTarget: String, defaultTermYears: String) {
        val id = allocateDraftId()
        val matchedCategory = GoalCategoryType.entries.firstOrNull { it.backendPortfolioClassId == goalTypeId }
            ?: GoalCategoryType.CAPITAL
        _formState.update { state ->
            state.copy(
                goals = state.goals + DraftGoal(
                    id = id,
                    goalCategory = matchedCategory,
                    goalTypeId = goalTypeId,
                    name = name,
                    targetAmountText = defaultTarget,
                    termYearsText = defaultTermYears,
                    initialCapitalText = "0"
                ),
                errorMessage = null
            )
        }
    }

    fun updateGoal(goalId: Long, transform: (DraftGoal) -> DraftGoal) {
        _formState.update { state ->
            state.copy(
                goals = state.goals.map { if (it.id == goalId) transform(it) else it },
                errorMessage = null
            )
        }
    }

    fun removeGoal(goalId: Long) {
        _formState.update { state ->
            state.copy(
                goals = state.goals.filterNot { it.id == goalId },
                editingGoalId = if (state.editingGoalId == goalId) null else state.editingGoalId,
                goalFlowSubStep = if (state.editingGoalId == goalId) state.previousGoalSubStep else state.goalFlowSubStep,
                errorMessage = null
            )
        }
    }

    fun toggleEditSuggestionInline() {
        _formState.update {
            it.copy(
                isEditingSuggestionInline = !it.isEditingSuggestionInline,
                errorMessage = null
            )
        }
    }

    fun updateCurrentSuggestionGoal(transform: (DraftGoal) -> DraftGoal) {
        _formState.update { state ->
            val idx = state.currentSuggestionIndex
            val current = state.goalSuggestions.getOrNull(idx) ?: return@update state
            val updated = current.copy(previewGoal = transform(current.previewGoal))
            state.copy(
                goalSuggestions = state.goalSuggestions.mapIndexed { i, item ->
                    if (i == idx) updated else item
                },
                errorMessage = null
            )
        }
    }

    fun acceptCurrentSuggestion() {
        _formState.update { state ->
            val idx = state.currentSuggestionIndex
            val current = state.goalSuggestions.getOrNull(idx) ?: return@update state
            val goal = current.previewGoal
            val alreadyExists = if (goal.goalCategory == GoalCategoryType.PASSIVE_INCOME ||
                goal.goalCategory == GoalCategoryType.RETIREMENT
            ) {
                state.goals.any {
                    it.goalCategory == GoalCategoryType.PASSIVE_INCOME ||
                        it.goalCategory == GoalCategoryType.RETIREMENT
                }
            } else {
                !goal.goalCategory.repeatable && state.goals.any { it.goalCategory == goal.goalCategory }
            }
            val updatedGoals = if (alreadyExists) state.goals else state.goals + goal

            if (goal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE &&
                !SmartGoalAdvisorEngine.isGoalValid(goal)
            ) {
                return@update state.copy(
                    goals = updatedGoals,
                    editingGoalId = goal.id,
                    previousGoalSubStep = GoalFlowSubStep.AI_SUGGESTIONS,
                    goalFlowSubStep = GoalFlowSubStep.EDIT_GOAL,
                    isEditingSuggestionInline = false,
                    errorMessage = null
                )
            }
            if (!SmartGoalAdvisorEngine.isGoalValid(goal)) {
                return@update state.copy(errorMessage = "Укажите корректные параметры цели больше 0")
            }
            advanceSuggestionOrToCatalog(state.copy(goals = updatedGoals))
        }
    }

    fun declineCurrentSuggestion() {
        _formState.update { state ->
            val idx = state.currentSuggestionIndex
            val current = state.goalSuggestions.getOrNull(idx) ?: return@update state
            val updatedDeclined = if (state.declinedSuggestions.any { it.id == current.id }) {
                state.declinedSuggestions
            } else {
                state.declinedSuggestions + current
            }
            advanceSuggestionOrToCatalog(state.copy(declinedSuggestions = updatedDeclined))
        }
    }

    private fun advanceSuggestionOrToCatalog(state: OnboardingFormState): OnboardingFormState {
        val nextIndex = state.currentSuggestionIndex + 1
        return if (nextIndex < state.goalSuggestions.size) {
            state.copy(
                currentSuggestionIndex = nextIndex,
                isEditingSuggestionInline = false,
                errorMessage = null
            )
        } else {
            state.copy(
                currentSuggestionIndex = nextIndex,
                isEditingSuggestionInline = false,
                goalFlowSubStep = GoalFlowSubStep.CATALOG,
                errorMessage = null
            )
        }
    }

    fun jumpToGoalCatalog() {
        _formState.update {
            it.copy(
                goalFlowSubStep = GoalFlowSubStep.CATALOG,
                isEditingSuggestionInline = false,
                errorMessage = null
            )
        }
    }

    fun openGoalSubStep(subStep: GoalFlowSubStep) {
        _formState.update {
            it.copy(
                goalFlowSubStep = subStep,
                isEditingSuggestionInline = false,
                errorMessage = null
            )
        }
    }

    fun updateFreeTextGoalQuery(query: String) {
        _formState.update { it.copy(freeTextGoalQuery = query, errorMessage = null) }
    }

    fun addGoalFromCatalog(type: GoalCategoryType, openEditor: Boolean = true, customTitle: String? = null) {
        _formState.update { state ->
            if (state.goals.size >= SmartGoalAdvisorEngine.config.maxActiveGoals) {
                return@update state.copy(
                    errorMessage = "Максимум ${SmartGoalAdvisorEngine.config.maxActiveGoals} целей. Объедините или удалите лишние."
                )
            }
            if (type == GoalCategoryType.PASSIVE_INCOME || type == GoalCategoryType.RETIREMENT) {
                val existingIncomeGoal = state.goals.firstOrNull {
                    it.goalCategory == GoalCategoryType.PASSIVE_INCOME ||
                        it.goalCategory == GoalCategoryType.RETIREMENT
                }
                if (existingIncomeGoal != null) {
                    return@update state.copy(
                        editingGoalId = existingIncomeGoal.id,
                        previousGoalSubStep = state.goalFlowSubStep,
                        goalFlowSubStep = GoalFlowSubStep.EDIT_GOAL,
                        errorMessage = null
                    )
                }
            } else if (!type.repeatable) {
                val existing = state.goals.firstOrNull { it.goalCategory == type }
                if (existing != null) {
                    return@update state.copy(
                        editingGoalId = existing.id,
                        previousGoalSubStep = state.goalFlowSubStep,
                        goalFlowSubStep = GoalFlowSubStep.EDIT_GOAL,
                        errorMessage = null
                    )
                }
            }
            val newGoal = SmartGoalAdvisorEngine.createDraftFromCatalog(
                type = type,
                state = state,
                allocateGoalId = ::allocateDraftId,
                customTitle = customTitle
            )
            val cleanedDeclined = state.declinedSuggestions.filterNot { it.type == type }
            if (openEditor) {
                state.copy(
                    goals = state.goals + newGoal,
                    declinedSuggestions = cleanedDeclined,
                    editingGoalId = newGoal.id,
                    previousGoalSubStep = state.goalFlowSubStep,
                    goalFlowSubStep = GoalFlowSubStep.EDIT_GOAL,
                    freeTextGoalQuery = "",
                    errorMessage = null
                )
            } else {
                state.copy(
                    goals = state.goals + newGoal,
                    declinedSuggestions = cleanedDeclined,
                    freeTextGoalQuery = "",
                    errorMessage = null
                )
            }
        }
    }

    fun addGoalFromFreeText() {
        val state = _formState.value
        val query = state.freeTextGoalQuery.trim()
        if (query.isBlank()) return
        val matched = SmartGoalAdvisorEngine.matchFreeTextGoal(query) ?: GoalCategoryType.CUSTOM
        val title = if (matched == GoalCategoryType.CUSTOM) query.take(60) else null
        addGoalFromCatalog(type = matched, openEditor = true, customTitle = title)
    }

    fun openGoalEditor(goalId: Long) {
        _formState.update { state ->
            state.copy(
                editingGoalId = goalId,
                previousGoalSubStep = state.goalFlowSubStep,
                goalFlowSubStep = GoalFlowSubStep.EDIT_GOAL,
                errorMessage = null
            )
        }
    }

    fun finishGoalEditor() {
        _formState.update { state ->
            val editingGoal = state.goals.firstOrNull { it.id == state.editingGoalId }
            if (editingGoal != null && !SmartGoalAdvisorEngine.isGoalValid(editingGoal)) {
                val msg = if (editingGoal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE) {
                    "Укажите первоначальный капитал или пополнение в месяц больше 0 ₽"
                } else {
                    "Укажите стоимость и срок цели больше 0"
                }
                return@update state.copy(errorMessage = msg)
            }
            if (state.previousGoalSubStep == GoalFlowSubStep.AI_SUGGESTIONS) {
                return@update advanceSuggestionOrToCatalog(
                    state.copy(
                        editingGoalId = null,
                        goalFlowSubStep = GoalFlowSubStep.AI_SUGGESTIONS,
                        errorMessage = null
                    )
                )
            }
            state.copy(
                editingGoalId = null,
                goalFlowSubStep = if (state.previousGoalSubStep == GoalFlowSubStep.EDIT_GOAL) {
                    GoalFlowSubStep.SUMMARY
                } else {
                    state.previousGoalSubStep
                },
                errorMessage = null
            )
        }
    }

    fun moveGoalPriorityUp(goalId: Long) {
        _formState.update { state ->
            val index = state.goals.indexOfFirst { it.id == goalId }
            if (index <= 0) return@update state
            val mutable = state.goals.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index - 1, item)
            state.copy(goals = mutable)
        }
    }

    fun moveGoalPriorityDown(goalId: Long) {
        _formState.update { state ->
            val index = state.goals.indexOfFirst { it.id == goalId }
            if (index < 0 || index >= state.goals.lastIndex) return@update state
            val mutable = state.goals.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(index + 1, item)
            state.copy(goals = mutable)
        }
    }

    fun restoreDeclinedSuggestion(suggestionId: String) {
        _formState.update { state ->
            val suggestion = state.declinedSuggestions.firstOrNull { it.id == suggestionId }
                ?: return@update state
            val alreadyExists = !suggestion.type.repeatable &&
                state.goals.any { it.goalCategory == suggestion.type }
            val nextGoals = if (alreadyExists) state.goals else state.goals + suggestion.previewGoal
            state.copy(
                goals = nextGoals,
                declinedSuggestions = state.declinedSuggestions.filterNot { it.id == suggestionId },
                errorMessage = null
            )
        }
    }

    // ==================== LIQUID FINANCIAL RESERVE (STEP 9) ====================

    fun onReserveAmountChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }
        _formState.update {
            it.copy(
                reserveAmountText = digits,
                reserveDeclined = false,
                reserveManuallyEdited = true,
                errorMessage = null
            )
        }
    }

    fun onReserveCommentChanged(comment: String) {
        _formState.update {
            it.copy(
                reserveComment = comment.take(300),
                errorMessage = null
            )
        }
    }

    fun resetReserveToRecommendation() {
        _formState.update { state ->
            val rec = FinancialReserveAdvisor.calculateRecommendation(state)
            state.copy(
                reserveAmountText = rec.recommendedAmount.roundToLong().toString(),
                reserveDeclined = false,
                reserveManuallyEdited = false,
                errorMessage = null
            )
        }
    }

    fun declineReserve() {
        _formState.update {
            it.copy(
                reserveDeclined = true,
                errorMessage = null
            )
        }
    }

    fun restoreReserve() {
        _formState.update { state ->
            val nextAmountText = if (state.reserveAmountText.isBlank()) {
                FinancialReserveAdvisor.calculateRecommendation(state)
                    .recommendedAmount.roundToLong().toString()
            } else {
                state.reserveAmountText
            }
            state.copy(
                reserveDeclined = false,
                reserveAmountText = nextAmountText,
                errorMessage = null
            )
        }
    }

    // ==================== LIFE & HEALTH PROTECTION (STEP 10) ====================

    fun onLifeProtectionAmountChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }
        _formState.update {
            it.copy(
                lifeProtectionAmountText = digits,
                lifeProtectionDeclined = false,
                lifeProtectionManuallyEdited = true,
                errorMessage = null
            )
        }
    }

    fun onLifeProtectionTermChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(2)
        _formState.update {
            it.copy(
                lifeProtectionTermYearsText = digits,
                lifeProtectionDeclined = false,
                lifeProtectionManuallyEdited = true,
                errorMessage = null
            )
        }
    }

    fun resetLifeProtectionToRecommendation() {
        _formState.update { state ->
            val rec = LifeProtectionAdvisor.calculateRecommendation(state)
            state.copy(
                lifeProtectionAmountText = rec.recommendedLimit.roundToLong().toString(),
                lifeProtectionTermYearsText = rec.recommendedTermYears.toString(),
                lifeProtectionDeclined = false,
                lifeProtectionManuallyEdited = false,
                errorMessage = null
            )
        }
    }

    fun declineLifeProtection() {
        _formState.update {
            it.copy(
                lifeProtectionDeclined = true,
                errorMessage = null
            )
        }
    }

    fun restoreLifeProtection() {
        _formState.update { state ->
            val rec = LifeProtectionAdvisor.calculateRecommendation(state)
            val nextAmount = if (state.lifeProtectionAmountText.isBlank()) {
                rec.recommendedLimit.roundToLong().toString()
            } else {
                state.lifeProtectionAmountText
            }
            val nextTerm = if (state.lifeProtectionTermYearsText.isBlank()) {
                rec.recommendedTermYears.toString()
            } else {
                state.lifeProtectionTermYearsText
            }
            state.copy(
                lifeProtectionDeclined = false,
                lifeProtectionAmountText = nextAmount,
                lifeProtectionTermYearsText = nextTerm,
                errorMessage = null
            )
        }
    }

    // ==================== RISK PROFILE ====================

    fun selectQuestionnaireOption(questionCode: String, optionCode: String) {
        _formState.update { state ->
            state.copy(
                questionnaireAnswers = state.questionnaireAnswers + (questionCode to optionCode),
                errorMessage = null
            )
        }
    }

    fun selectRiskLevel(extended: String) {
        val baseThree = when (extended) {
            "CONSERVATIVE", "MODERATELY_CONSERVATIVE" -> "CONSERVATIVE"
            "AGGRESSIVE", "MODERATELY_AGGRESSIVE" -> "AGGRESSIVE"
            else -> "BALANCED"
        }
        _formState.update {
            it.copy(
                selectedRiskProfile = baseThree,
                selectedRiskExtended = extended,
                errorMessage = null
            )
        }
    }

    // ==================== STEP NAVIGATION & SUBMIT ====================

    fun goToPreviousStep() {
        _formState.update { state ->
            if (state.step == 7) {
                return@update when (state.goalFlowSubStep) {
                    GoalFlowSubStep.EDIT_GOAL -> state.copy(
                        editingGoalId = null,
                        goalFlowSubStep = state.previousGoalSubStep,
                        errorMessage = null
                    )
                    GoalFlowSubStep.SUMMARY -> state.copy(
                        goalFlowSubStep = GoalFlowSubStep.CATALOG,
                        errorMessage = null
                    )
                    GoalFlowSubStep.CATALOG -> {
                        if (state.goalSuggestions.isNotEmpty()) {
                            state.copy(
                                goalFlowSubStep = GoalFlowSubStep.AI_SUGGESTIONS,
                                currentSuggestionIndex = (state.goalSuggestions.size - 1).coerceAtLeast(0),
                                isEditingSuggestionInline = false,
                                errorMessage = null
                            )
                        } else {
                            state.copy(step = 6, errorMessage = null)
                        }
                    }
                    GoalFlowSubStep.AI_SUGGESTIONS -> {
                        if (state.currentSuggestionIndex > 0) {
                            state.copy(
                                currentSuggestionIndex = state.currentSuggestionIndex - 1,
                                isEditingSuggestionInline = false,
                                errorMessage = null
                            )
                        } else {
                            state.copy(step = 6, errorMessage = null)
                        }
                    }
                }
            }
            if (state.step == 9 && state.hasCapitalPreserveGoal) {
                return@update state.copy(
                    step = 7,
                    goalFlowSubStep = GoalFlowSubStep.SUMMARY,
                    errorMessage = null
                )
            }
            if (state.step == 11 && !LifeProtectionAdvisor.calculateRecommendation(state).isEligible) {
                return@update state.copy(step = 9, errorMessage = null)
            }
            if (state.step > 1) state.copy(step = state.step - 1, errorMessage = null) else state
        }
    }

    fun skipCurrentStep() {
        _formState.update { state ->
            if (state.step !in setOf(4, 5, 6, 8, 9, 10) || state.step >= state.totalSteps) {
                return@update state
            }
            val cleanedCredits = if (state.step == 5) {
                state.credits.filter { it.balance > 0.0 && it.monthlyPayment > 0.0 }
            } else {
                state.credits
            }
            val cleanedAssets = if (state.step == 6) {
                state.assets.filter { it.amount > 0.0 }
            } else if (state.step == 5) {
                syncMortgageAssetsFromCredits(
                    credits = cleanedCredits,
                    existingAssets = state.assets,
                    syncedCreditIds = syncedMortgageCreditIds,
                    allocateId = ::allocateDraftId
                )
            } else {
                state.assets
            }
            val baseAfterSkip = state.copy(
                expenseCreditsText = if (state.step == 4) "" else state.expenseCreditsText,
                expenseMortgageText = if (state.step == 4) "" else state.expenseMortgageText,
                expenseRentText = if (state.step == 4) "" else state.expenseRentText,
                expenseAlimonyText = if (state.step == 4) "" else state.expenseAlimonyText,
                expenseChildrenEducationText = if (state.step == 4) "" else state.expenseChildrenEducationText,
                expenseParentsSupportText = if (state.step == 4) "" else state.expenseParentsSupportText,
                expenseOtherText = if (state.step == 4) "" else state.expenseOtherText,
                capitalCashText = if (state.step == 8) "" else state.capitalCashText,
                capitalDepositsText = if (state.step == 8) "" else state.capitalDepositsText,
                capitalInvestmentsText = if (state.step == 8) "" else state.capitalInvestmentsText,
                reserveDeclined = if (state.step == 9) true else state.reserveDeclined,
                lifeProtectionDeclined = if (state.step == 10) true else state.lifeProtectionDeclined,
                credits = cleanedCredits,
                assets = cleanedAssets,
                errorMessage = null
            )
            val nextStep = if (state.step == 9 &&
                !LifeProtectionAdvisor.calculateRecommendation(baseAfterSkip).isEligible
            ) {
                11
            } else {
                state.step + 1
            }
            val updatedBase = baseAfterSkip.copy(step = nextStep)
            when (updatedBase.step) {
                7 -> initializeGoalFlowIfNeeded(updatedBase)
                9 -> initializeReserveIfNeeded(updatedBase)
                10 -> initializeLifeProtectionIfNeeded(updatedBase)
                else -> updatedBase
            }
        }
    }

    fun goToNextStep() {
        val state = _formState.value
        if (state.step == 7) {
            when (state.goalFlowSubStep) {
                GoalFlowSubStep.AI_SUGGESTIONS -> {
                    _formState.update {
                        it.copy(
                            goalFlowSubStep = if (it.goals.isNotEmpty()) {
                                GoalFlowSubStep.SUMMARY
                            } else {
                                GoalFlowSubStep.CATALOG
                            },
                            isEditingSuggestionInline = false,
                            errorMessage = null
                        )
                    }
                    return
                }
                GoalFlowSubStep.CATALOG -> {
                    _formState.update {
                        it.copy(
                            goalFlowSubStep = GoalFlowSubStep.SUMMARY,
                            errorMessage = null
                        )
                    }
                    return
                }
                GoalFlowSubStep.EDIT_GOAL -> {
                    finishGoalEditor()
                    return
                }
                GoalFlowSubStep.SUMMARY -> Unit
            }
        }
        val validationError = validateStep(state)
        if (validationError != null) {
            _formState.update { it.copy(errorMessage = validationError) }
            return
        }
        if (state.step < state.totalSteps) {
            val nextAssets = if (state.step == 5) {
                syncMortgageAssetsFromCredits(
                    credits = state.credits,
                    existingAssets = state.assets,
                    syncedCreditIds = syncedMortgageCreditIds,
                    allocateId = ::allocateDraftId
                )
            } else {
                state.assets
            }
            _formState.update { current ->
                val targetStep = when {
                    current.step == 7 && current.hasCapitalPreserveGoal -> 9
                    current.step == 9 && !LifeProtectionAdvisor.calculateRecommendation(current).isEligible -> 11
                    else -> current.step + 1
                }
                val stepped = current.copy(
                    step = targetStep,
                    assets = nextAssets,
                    errorMessage = null
                )
                when (stepped.step) {
                    7 -> initializeGoalFlowIfNeeded(stepped)
                    9 -> initializeReserveIfNeeded(stepped)
                    10 -> initializeLifeProtectionIfNeeded(stepped)
                    else -> stepped
                }
            }
        }
    }

    private fun initializeReserveIfNeeded(state: OnboardingFormState): OnboardingFormState {
        if (state.reserveManuallyEdited || state.reserveDeclined) return state
        val rec = FinancialReserveAdvisor.calculateRecommendation(state)
        return state.copy(
            reserveAmountText = rec.recommendedAmount.roundToLong().toString(),
            errorMessage = null
        )
    }

    private fun initializeLifeProtectionIfNeeded(state: OnboardingFormState): OnboardingFormState {
        if (state.lifeProtectionManuallyEdited || state.lifeProtectionDeclined) return state
        val rec = LifeProtectionAdvisor.calculateRecommendation(state)
        return state.copy(
            lifeProtectionAmountText = rec.recommendedLimit.roundToLong().toString(),
            lifeProtectionTermYearsText = rec.recommendedTermYears.toString(),
            errorMessage = null
        )
    }

    private fun initializeGoalFlowIfNeeded(state: OnboardingFormState): OnboardingFormState {
        val shouldRebuildSuggestions = state.goals.isEmpty() && state.declinedSuggestions.isEmpty()
        val suggestions = if (shouldRebuildSuggestions || state.goalSuggestions.isEmpty()) {
            SmartGoalAdvisorEngine.buildInitialSuggestions(
                state = state,
                allocateGoalId = ::allocateDraftId
            )
        } else {
            state.goalSuggestions
        }
        val startSubStep = when {
            state.goals.isNotEmpty() -> GoalFlowSubStep.SUMMARY
            suggestions.isNotEmpty() -> GoalFlowSubStep.AI_SUGGESTIONS
            else -> GoalFlowSubStep.CATALOG
        }
        return state.copy(
            goalSuggestions = suggestions,
            currentSuggestionIndex = if (shouldRebuildSuggestions) 0 else state.currentSuggestionIndex,
            isEditingSuggestionInline = false,
            goalFlowSubStep = startSubStep
        )
    }

    private fun validateStep(state: OnboardingFormState): String? {
        return when (state.step) {
            1 -> {
                val validBirthIso = OnboardingFormatters.parseDisplayOrIsoToIso(state.birthDateInput)
                    ?: state.birthDateIso
                val validAge = validBirthIso?.let { OnboardingFormatters.calculateAgeFromIso(it) }
                when {
                    state.firstName.isBlank() || state.lastName.isBlank() ->
                        "Укажите имя и фамилию"
                    state.gender != "male" && state.gender != "female" ->
                        "Укажите ваш пол"
                    validBirthIso == null || validAge == null ->
                        "Укажите корректную дату рождения (ДД.ММ.ГГГГ)"
                    else -> null
                }
            }
            2 -> {
                when {
                    state.maritalStatus.isNullOrBlank() ->
                        "Выберите семейное положение"
                    state.children.any { child ->
                        val childIso = OnboardingFormatters.parseDisplayOrIsoToIso(child.birthDateInput)
                            ?: child.birthDateIso
                        child.name.isBlank() || childIso == null
                    } -> "Укажите имя и дату рождения (ДД.ММ.ГГГГ) для каждого добавленного ребёнка"
                    else -> null
                }
            }
            3 -> {
                if (state.avgMonthlyIncome <= 0.0) {
                    "Укажите ваш ориентировочный доход в месяц"
                } else {
                    null
                }
            }
            4 -> null
            5 -> {
                val incompleteCredit = state.credits.any { it.balance > 0.0 && it.monthlyPayment <= 0.0 }
                if (incompleteCredit) {
                    "Укажите ежемесячный платёж по кредиту или нажмите «Пропустить»"
                } else {
                    null
                }
            }
            6 -> null
            7 -> {
                if (state.goals.isEmpty()) {
                    "Добавьте хотя бы одну финансовую цель"
                } else if (state.goals.any { !SmartGoalAdvisorEngine.isGoalValid(it) }) {
                    "Заполните обязательные параметры для каждой цели"
                } else {
                    null
                }
            }
            8 -> null
            9 -> {
                if (!state.reserveDeclined && state.reserveAmountText.isBlank()) {
                    "Укажите сумму резерва или нажмите «Отказаться от резерва»"
                } else {
                    null
                }
            }
            10 -> {
                if (!state.lifeProtectionDeclined && state.lifeProtectionAmount <= 0.0) {
                    "Укажите лимит защиты или нажмите «Отказаться от защиты»"
                } else {
                    null
                }
            }
            else -> null
        }
    }

    fun submitFirstRun() {
        val state = _formState.value
        val stepError = validateStep(state)
        if (stepError != null) {
            _formState.update { it.copy(errorMessage = stepError) }
            return
        }

        val effectiveBirthIso = OnboardingFormatters.parseDisplayOrIsoToIso(state.birthDateInput)
            ?: state.birthDateIso

        val expensesList = buildList {
            if (state.expenseCredits > 0) add(ClientExpensePayload("CREDITS", "Кредиты", state.expenseCredits))
            if (state.expenseMortgage > 0) add(ClientExpensePayload("MORTGAGE", "Ипотека", state.expenseMortgage))
            if (state.expenseRent > 0) add(ClientExpensePayload("RENT", "Аренда недвижимости", state.expenseRent))
            if (state.expenseAlimony > 0) add(ClientExpensePayload("ALIMONY", "Алименты", state.expenseAlimony))
            if (state.expenseChildrenEducation > 0) {
                add(ClientExpensePayload("CHILDREN_EDUCATION", "Обучение детей", state.expenseChildrenEducation))
            }
            if (state.expenseParentsSupport > 0) {
                add(ClientExpensePayload("PARENTS_SUPPORT", "Поддержка родителей", state.expenseParentsSupport))
            }
            if (state.expenseOther > 0) {
                add(ClientExpensePayload("OTHER", "Другое (еда, транспорт, связь)", state.expenseOther))
            }
        }.takeIf { it.isNotEmpty() }

        val assetsList = buildList {
            state.assets
                .filter { it.amount > 0.0 }
                .forEach {
                    add(
                        ClientAssetPayload(
                            type = it.type,
                            name = it.name.ifBlank { it.type },
                            currentValue = it.amount,
                            yieldPercent = it.yieldPercent
                        )
                    )
                }
            if (!state.hasCapitalPreserveGoal) {
                if (state.capitalCash > 0.0) {
                    add(
                        ClientAssetPayload(
                            type = "CASH",
                            name = "Кэш (наличные и карты)",
                            currentValue = state.capitalCash,
                            yieldPercent = 0.0
                        )
                    )
                }
                if (state.capitalDeposits > 0.0) {
                    add(
                        ClientAssetPayload(
                            type = "DEPOSIT",
                            name = "Депозиты и накопительные счета",
                            currentValue = state.capitalDeposits,
                            yieldPercent = 14.0
                        )
                    )
                }
                if (state.capitalInvestments > 0.0) {
                    add(
                        ClientAssetPayload(
                            type = "INVESTMENTS",
                            name = "Инвестиции",
                            currentValue = state.capitalInvestments,
                            yieldPercent = 15.0
                        )
                    )
                }
            }
        }.takeIf { it.isNotEmpty() }

        val creditsList = state.credits
            .filter { it.balance > 0.0 && it.monthlyPayment > 0.0 }
            .map {
                ClientCreditPayload(
                    type = it.type,
                    name = it.name.takeIf { n -> n.isNotBlank() },
                    balance = it.balance,
                    monthlyPayment = it.monthlyPayment,
                    rate = it.rate
                )
            }
            .takeIf { it.isNotEmpty() }

        val familyProfile = FamilyProfilePayload(
            maritalStatus = state.maritalStatus,
            children = state.children.mapNotNull { child ->
                val resolvedChildIso = OnboardingFormatters.parseDisplayOrIsoToIso(child.birthDateInput)
                    ?: child.birthDateIso
                    ?: return@mapNotNull null
                FamilyChildPayload(
                    firstName = child.name.trim().ifBlank { "Ребёнок" },
                    birthDate = resolvedChildIso
                )
            }.takeIf { it.isNotEmpty() },
            spouse = if (state.hasSpouse) {
                FamilySpousePayload(
                    employmentStatus = state.spouseEmploymentStatus,
                    monthlyIncome = state.spouseMonthlyIncome.takeIf { it > 0.0 }
                )
            } else {
                null
            }
        )

        val taxChildren = state.children.mapNotNull { child ->
            val resolvedChildIso = OnboardingFormatters.parseDisplayOrIsoToIso(child.birthDateInput)
                ?: child.birthDateIso
                ?: return@mapNotNull null
            TaxChildPayload(
                firstName = child.name.trim().ifBlank { "Ребёнок" },
                birthDate = resolvedChildIso,
                isFullTimeStudent = child.isFullTimeStudent
            )
        }.takeIf { it.isNotEmpty() }

        val effectiveReserveGoal = if (!state.reserveDeclined && state.reserveAmount > 0.0) {
            DraftGoal(
                id = allocateDraftId(),
                goalCategory = GoalCategoryType.CAPITAL_PRESERVE,
                goalTypeId = 7,
                name = "Ликвидный финансовый резерв",
                targetAmountText = state.reserveAmount.roundToLong().toString(),
                termYearsText = "1",
                initialCapitalText = minOf(state.reserveAmount, state.liquidCapitalTotal).roundToLong().toString(),
                comment = state.reserveComment.trim()
            )
        } else {
            null
        }

        val lifeRec = LifeProtectionAdvisor.calculateRecommendation(state)
        val effectiveLifeProtectionGoal = if (
            lifeRec.isEligible &&
            !state.lifeProtectionDeclined &&
            state.lifeProtectionAmount > 0.0
        ) {
            DraftGoal(
                id = allocateDraftId(),
                goalCategory = GoalCategoryType.LEGACY,
                goalTypeId = 5,
                name = "Защита жизни и здоровья",
                targetAmountText = state.lifeProtectionAmount.roundToLong().toString(),
                termYearsText = state.lifeProtectionTermYears.toString(),
                initialCapitalText = "0"
            )
        } else {
            null
        }

        val allDraftGoals = buildList {
            effectiveReserveGoal?.let { add(it) }
            addAll(state.goals)
            effectiveLifeProtectionGoal?.let { add(it) }
        }

        val goalsPayload = allDraftGoals.map { goal ->
            val isPassiveIncome = goal.goalTypeId == 2
            val payloadTarget = SmartGoalAdvisorEngine.effectiveTargetAmountForPayload(goal)
            ClientGoalPayload(
                goalTypeId = goal.goalTypeId,
                name = goal.name.trim(),
                targetAmount = payloadTarget,
                desiredMonthlyIncome = if (isPassiveIncome) goal.targetAmount else null,
                termMonths = goal.termMonths,
                riskProfile = if (goal.goalTypeId == 7 || goal.goalTypeId == 5) "CONSERVATIVE" else state.selectedRiskProfile,
                riskProfileExtended = if (goal.goalTypeId == 7 || goal.goalTypeId == 5) "CONSERVATIVE" else state.selectedRiskExtended,
                initialCapital = goal.initialCapital,
                avgMonthlyIncome = state.avgMonthlyIncome,
                monthlyReplenishment = goal.monthlyReplenishment
            )
        }

        val request = FullClientRequest(
            client = OnboardingClientPayload(
                firstName = state.firstName.trim(),
                lastName = state.lastName.trim(),
                middleName = state.middleName.trim().takeIf { it.isNotBlank() },
                birthDate = effectiveBirthIso,
                gender = state.gender,
                sex = state.gender,
                phone = state.phone.trim().takeIf { it.isNotBlank() },
                email = state.email.trim().takeIf { it.isNotBlank() },
                avgMonthlyIncome = state.avgMonthlyIncome,
                spouseAvgMonthlyIncome = if (state.hasSpouse && state.spouseMonthlyIncome > 0.0) {
                    state.spouseMonthlyIncome
                } else {
                    null
                },
                totalLiquidCapital = state.monetaryCapitalTotal.takeIf { it > 0.0 },
                employmentType = state.employmentType,
                familyProfile = familyProfile,
                enableChildrenTaxDeduction = state.enableChildrenTaxDeduction && state.children.isNotEmpty(),
                taxChildren = taxChildren,
                riskProfileAnswers = state.questionnaireAnswers.takeIf { it.isNotEmpty() },
                riskQuestionnaireVersionId = state.questionnaire?.id
            ),
            assets = assetsList,
            credits = creditsList,
            expenses = expensesList,
            goals = goalsPayload
        )

        val profile = state.currentAgentProfile
        val role = profile?.role?.trim()?.lowercase()
        val isClientRole = role == "client" ||
            (profile != null && profile.agentId == null && role !in setOf("agent", "admin", "super_admin"))

        if (isLocalPreviewMode) {
            val newClientId = nextLocalClientId++
            val annualYield = when (state.selectedRiskExtended) {
                "CONSERVATIVE" -> 12.0
                "MODERATELY_CONSERVATIVE" -> 14.0
                "MODERATELY_AGGRESSIVE" -> 17.5
                "AGGRESSIVE" -> 20.0
                else -> 15.5
            }
            val portfolioTitle = when (state.selectedRiskExtended) {
                "CONSERVATIVE" -> "Консервативный (ОФЗ + депозиты)"
                "MODERATELY_CONSERVATIVE" -> "Умеренно-консервативный (Облигации + дивиденды)"
                "MODERATELY_AGGRESSIVE" -> "Рост и дивиденды (Акции + ОФЗ)"
                "AGGRESSIVE" -> "Максимальный рост капитала"
                else -> "Сбалансированный Family Office"
            }
            val monthlyRate = (annualYield / 100.0) / 12.0
            val calculatedGoals = allDraftGoals.mapIndexed { idx, goal ->
                val months = goal.termMonths.coerceAtLeast(1)
                val targetCap = if (goal.goalTypeId == 2) {
                    goal.targetAmount * 12.0 / (annualYield / 100.0).coerceAtLeast(0.05)
                } else {
                    SmartGoalAdvisorEngine.effectiveTargetAmountForPayload(goal, annualYield)
                }
                val fvInitial = goal.initialCapital * (1.0 + monthlyRate).pow(months.toDouble())
                val remaining = (targetCap - fvInitial).coerceAtLeast(0.0)
                val annuityFactor = if (monthlyRate > 0.0) {
                    ((1.0 + monthlyRate).pow(months.toDouble()) - 1.0) / monthlyRate
                } else {
                    months.toDouble()
                }
                val monthlyNeed = goal.monthlyReplenishment
                    ?: ((remaining / annuityFactor.coerceAtLeast(1.0)).roundToLong().toDouble())

                CalculatedGoalResultDto(
                    goalId = idx + 1,
                    goalName = goal.name.trim(),
                    goalTypeId = goal.goalTypeId,
                    termMonths = months,
                    riskProfile = state.selectedRiskProfile,
                    riskProfileExtended = state.selectedRiskExtended,
                    summary = GoalCalculationSummary(
                        status = "OK",
                        initialCapital = goal.initialCapital,
                        monthlyReplenishment = monthlyNeed,
                        targetMonths = months,
                        projectedCapitalAtEnd = targetCap,
                        totalCapitalAtEnd = targetCap,
                        accumulationYieldPercent = annualYield,
                        portfolioYieldAnnual = annualYield
                    ),
                    details = GoalCalculationDetails(
                        portfolioId = idx + 1,
                        portfolioName = portfolioTitle
                    )
                )
            }
            val totalCap = calculatedGoals.sumOf { it.summary?.projectedCapitalAtEnd ?: 0.0 }
            val taxBenefit = if (state.enableChildrenTaxDeduction && state.children.isNotEmpty()) {
                state.children.size * 18_200.0
            } else {
                0.0
            }
            val localResult = FirstRunResponse(
                clientId = newClientId,
                calculation = CalculationResponse(
                    summary = CalculationSummary(
                        goalsCount = calculatedGoals.size,
                        totalCapital = totalCap,
                        totalStateBenefit = taxBenefit
                    ),
                    goals = calculatedGoals
                )
            )
            val localDashboard = buildDashboardFromSubmission(
                clientId = newClientId,
                state = state,
                request = request,
                calculation = localResult.calculation
            )
            localPreviewDashboards[newClientId] = localDashboard
            localPreviewClients.add(
                0,
                AgentClientRow(
                    id = newClientId,
                    agentId = profile?.agentId ?: -1,
                    firstName = state.firstName.trim(),
                    lastName = state.lastName.trim(),
                    middleName = state.middleName.trim().takeIf { it.isNotBlank() },
                    email = state.email.trim().takeIf { it.isNotBlank() },
                    phone = state.phone.trim().takeIf { it.isNotBlank() },
                    birthDate = effectiveBirthIso,
                    gender = state.gender,
                    avgMonthlyIncome = state.householdMonthlyIncome,
                    assetsTotal = state.assetsTotal,
                    liabilitiesTotal = state.creditsTotal,
                    netWorth = state.netWorth,
                    hasPlan = true,
                    hasPlanSummary = true,
                    hasGoals = true,
                    maritalStatus = state.maritalStatus,
                    parsedSummaryGoalsCount = calculatedGoals.size,
                    parsedSummaryTotalCapital = totalCap,
                    riskProfileResult = RiskProfileResultDto(
                        riskProfile = state.selectedRiskProfile,
                        riskProfileExtended = state.selectedRiskExtended
                    )
                )
            )
            _dashboardState.value = DashboardUiState(
                isOpen = true,
                openedFromFirstRun = true,
                clientId = newClientId,
                dashboard = localDashboard
            )
            _formState.update { current ->
                current.copy(
                    isSubmitting = false,
                    firstRunResult = localResult,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (
                val res = repository.submitFirstRun(
                    request = request,
                    isClientRole = isClientRole,
                    knownClientId = profile?.clientId
                )
            ) {
                is ApiResult.Success -> {
                    val createdClientId = res.data.clientId ?: profile?.clientId
                    val builtDashboard = buildDashboardFromSubmission(
                        clientId = createdClientId ?: 0,
                        state = state,
                        request = request,
                        calculation = res.data.calculation
                    )
                    _dashboardState.value = DashboardUiState(
                        isOpen = true,
                        openedFromFirstRun = true,
                        clientId = createdClientId,
                        dashboard = builtDashboard
                    )
                    _formState.update { current ->
                        val updatedProfile = if (createdClientId != null &&
                            current.currentAgentProfile != null &&
                            current.currentAgentProfile.clientId == null
                        ) {
                            current.currentAgentProfile.copy(clientId = createdClientId)
                        } else {
                            current.currentAgentProfile
                        }
                        current.copy(
                            isSubmitting = false,
                            firstRunResult = res.data,
                            currentAgentProfile = updatedProfile,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _formState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun finishResultAndOpenWorkspace() {
        _dashboardState.value = DashboardUiState()
        _formState.update { it.copy(firstRunResult = null) }
        refreshWorkspace()
    }

    // ==================== DASHBOARD & REPORTS ====================

    fun openClientDashboard(clientRow: AgentClientRow, openedAutoForClient: Boolean = false) {
        if (isLocalPreviewMode) {
            val localDash = localPreviewDashboards[clientRow.id]
                ?: PfpDashboardParser.parseClientDashboardJson("{}", clientRow)
            _dashboardState.value = DashboardUiState(
                isOpen = true,
                openedFromFirstRun = false,
                openedAutoForClient = openedAutoForClient,
                clientId = clientRow.id,
                dashboard = localDash
            )
            return
        }

        val immediateDashboard = ClientDashboardData(
            clientId = clientRow.id,
            displayName = clientRow.displayName,
            email = clientRow.email,
            phone = clientRow.phone,
            birthDate = clientRow.birthDate,
            gender = clientRow.gender,
            maritalStatus = clientRow.maritalStatus,
            avgMonthlyIncome = clientRow.avgMonthlyIncome,
            assetsTotal = clientRow.assetsTotal,
            liabilitiesTotal = clientRow.liabilitiesTotal,
            netWorth = clientRow.netWorth,
            lastRebalanceAt = clientRow.lastRebalanceAt,
            hasPlan = clientRow.hasAnyPfp,
            riskProfileResult = clientRow.riskProfileResult,
            calculation = PfpDashboardParser.parseCalculationResponseJson(clientRow.goalsSummary)
        )

        _dashboardState.value = DashboardUiState(
            isOpen = true,
            openedFromFirstRun = false,
            openedAutoForClient = openedAutoForClient,
            isLoading = true,
            clientId = clientRow.id,
            dashboard = immediateDashboard
        )

        viewModelScope.launch {
            val profile = _formState.value.currentAgentProfile
            val isClientRole = isCurrentUserClientRole(profile)
            when (
                val res = repository.fetchClientDashboard(
                    clientId = clientRow.id,
                    fallbackRow = clientRow,
                    isClientRole = isClientRole
                )
            ) {
                is ApiResult.Success -> {
                    _dashboardState.update { current ->
                        if (current.clientId == clientRow.id && current.isOpen) {
                            current.copy(
                                isLoading = false,
                                dashboard = res.data,
                                errorMessage = null
                            )
                        } else current
                    }
                }
                is ApiResult.Error -> {
                    _dashboardState.update { current ->
                        if (current.clientId == clientRow.id && current.isOpen) {
                            current.copy(
                                isLoading = false,
                                errorMessage = res.message
                            )
                        } else current
                    }
                }
            }
        }
    }

    fun refreshActiveDashboard() {
        val current = _dashboardState.value
        val clientId = current.clientId ?: current.dashboard?.clientId ?: return
        if (clientId <= 0 || isLocalPreviewMode) return

        viewModelScope.launch {
            _dashboardState.update { it.copy(isLoading = true, errorMessage = null) }
            val profile = _formState.value.currentAgentProfile
            val isClientRole = isCurrentUserClientRole(profile)
            when (
                val res = repository.fetchClientDashboard(
                    clientId = clientId,
                    fallbackRow = null,
                    isClientRole = isClientRole
                )
            ) {
                is ApiResult.Success -> {
                    _dashboardState.update {
                        it.copy(
                            isLoading = false,
                            dashboard = res.data,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun closeDashboard() {
        val wasFirstRun = _dashboardState.value.openedFromFirstRun
        _dashboardState.value = DashboardUiState()
        _formState.update { it.copy(firstRunResult = null) }
        if (wasFirstRun) {
            refreshWorkspace()
        }
    }

    fun recalculateFromDashboard() {
        val existing = _dashboardState.value.dashboard
        val profile = _formState.value.currentAgentProfile
        _dashboardState.value = DashboardUiState()
        prepareFreshOnboarding(profile = profile, draftClient = null, voluntary = true)
        if (existing != null) {
            val parts = existing.displayName.split(" ").filter { it.isNotBlank() }
            val birthIso = existing.birthDate?.let { OnboardingFormatters.parseDisplayOrIsoToIso(it) }
            _formState.update { f ->
                f.copy(
                    lastName = parts.getOrNull(0) ?: f.lastName,
                    firstName = parts.getOrNull(1) ?: f.firstName,
                    middleName = parts.getOrNull(2) ?: f.middleName,
                    email = existing.email ?: f.email,
                    phone = existing.phone ?: f.phone,
                    gender = existing.gender ?: f.gender,
                    birthDateIso = birthIso ?: f.birthDateIso,
                    birthDateInput = birthIso?.let { OnboardingFormatters.isoToDisplayDate(it) } ?: f.birthDateInput,
                    age = birthIso?.let { OnboardingFormatters.calculateAgeFromIso(it) } ?: f.age,
                    maritalStatus = existing.maritalStatus ?: f.maritalStatus,
                    avgMonthlyIncomeText = existing.avgMonthlyIncome?.takeIf { it > 0.0 }?.toLong()?.toString()
                        ?: f.avgMonthlyIncomeText
                )
            }
        }
        _workspaceState.value = WorkspaceLoadState.NeedsOnboarding
    }

    fun selectDashboardTab(tab: DashboardTab) {
        _dashboardState.update { it.copy(selectedTab = tab) }
    }

    fun setReportIncludeCover(include: Boolean) {
        _dashboardState.update {
            it.copy(report = it.report.copy(includeCover = include))
        }
    }

    fun setReportIncludeSummary(include: Boolean) {
        _dashboardState.update {
            it.copy(report = it.report.copy(includeSummary = include))
        }
    }

    fun openHtmlReport() {
        val dash = _dashboardState.value.dashboard ?: return
        val report = _dashboardState.value.report
        if (isLocalPreviewMode) {
            val html = PfpRepository.buildLocalPreviewReportHtml(dash)
            _dashboardState.update {
                it.copy(
                    report = it.report.copy(
                        activeViewerMode = ReportViewerMode.HTML,
                        htmlContent = html,
                        htmlBaseUrl = "https://pfp-api.bank-future.com/",
                        isLoadingHtml = false,
                        errorMessage = null
                    )
                )
            }
            return
        }

        val clientId = _dashboardState.value.clientId ?: dash.clientId
        if (clientId <= 0) {
            _dashboardState.update {
                it.copy(report = it.report.copy(errorMessage = "Не определён ID клиента для отчёта"))
            }
            return
        }

        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    report = it.report.copy(
                        activeViewerMode = ReportViewerMode.HTML,
                        isLoadingHtml = true,
                        errorMessage = null
                    )
                )
            }
            val isClientRole = isCurrentUserClientRole(_formState.value.currentAgentProfile)
            when (
                val res = repository.fetchReportHtml(
                    clientId = clientId,
                    includeCover = report.includeCover,
                    includeSummary = report.includeSummary,
                    isClientRole = isClientRole
                )
            ) {
                is ApiResult.Success -> {
                    _dashboardState.update {
                        it.copy(
                            report = it.report.copy(
                                isLoadingHtml = false,
                                htmlContent = res.data.html,
                                htmlBaseUrl = res.data.baseUrl,
                                errorMessage = null
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            report = it.report.copy(
                                isLoadingHtml = false,
                                errorMessage = res.message
                            )
                        )
                    }
                }
            }
        }
    }

    fun openPdfReport() {
        val dash = _dashboardState.value.dashboard ?: return
        val report = _dashboardState.value.report
        if (isLocalPreviewMode) {
            _dashboardState.update {
                it.copy(
                    report = it.report.copy(
                        errorMessage = "Генерация PDF-файла доступна после авторизации на сервере. В локальном демо доступен HTML-отчёт и печать в PDF."
                    )
                )
            }
            return
        }

        val clientId = _dashboardState.value.clientId ?: dash.clientId
        if (clientId <= 0) {
            _dashboardState.update {
                it.copy(report = it.report.copy(errorMessage = "Не определён ID клиента для PDF-отчёта"))
            }
            return
        }

        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    report = it.report.copy(
                        activeViewerMode = ReportViewerMode.PDF,
                        isLoadingPdf = true,
                        errorMessage = null
                    )
                )
            }
            val cacheDir = getApplication<Application>().cacheDir
            val isClientRole = isCurrentUserClientRole(_formState.value.currentAgentProfile)
            when (
                val res = repository.fetchReportPdfToFile(
                    cacheDir = cacheDir,
                    clientId = clientId,
                    includeCover = report.includeCover,
                    includeSummary = report.includeSummary,
                    isClientRole = isClientRole
                )
            ) {
                is ApiResult.Success -> {
                    _dashboardState.update {
                        it.copy(
                            report = it.report.copy(
                                isLoadingPdf = false,
                                pdfFile = res.data.file,
                                pdfFileName = res.data.fileName,
                                errorMessage = null
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            report = it.report.copy(
                                isLoadingPdf = false,
                                errorMessage = res.message
                            )
                        )
                    }
                }
            }
        }
    }

    fun dismissReportViewer() {
        _dashboardState.update {
            it.copy(
                report = it.report.copy(
                    activeViewerMode = null,
                    isLoadingHtml = false,
                    isLoadingPdf = false,
                    errorMessage = null
                )
            )
        }
    }

    fun sendReportPdfEmail() {
        val dash = _dashboardState.value.dashboard ?: return
        val clientId = _dashboardState.value.clientId ?: dash.clientId
        if (isLocalPreviewMode || clientId <= 0) return

        val report = _dashboardState.value.report
        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    report = it.report.copy(
                        isSendingEmail = true,
                        emailSuccessMessage = null,
                        errorMessage = null
                    )
                )
            }
            when (
                val res = repository.sendReportPdfEmail(
                    clientId = clientId,
                    includeCover = report.includeCover,
                    includeSummary = report.includeSummary
                )
            ) {
                is ApiResult.Success -> {
                    val sentTo = res.data.clientEmail ?: dash.email ?: "email клиента"
                    val fName = res.data.filename?.let { " ($it)" }.orEmpty()
                    _dashboardState.update {
                        it.copy(
                            report = it.report.copy(
                                isSendingEmail = false,
                                emailSuccessMessage = "PDF-отчёт отправлен на $sentTo$fName"
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            report = it.report.copy(
                                isSendingEmail = false,
                                errorMessage = res.message
                            )
                        )
                    }
                }
            }
        }
    }

    private fun isCurrentUserClientRole(profile: AuthMeResponse?): Boolean {
        val role = profile?.role?.trim()?.lowercase()
        return role == "client" ||
            (profile != null && profile.agentId == null && role !in setOf("agent", "admin", "super_admin"))
    }

    private fun buildDashboardFromSubmission(
        clientId: Int,
        state: OnboardingFormState,
        request: FullClientRequest,
        calculation: CalculationResponse?
    ): ClientDashboardData {
        val fullName = listOf(state.lastName, state.firstName, state.middleName)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .ifBlank { state.email.ifBlank { "Новый клиент" } }

        return ClientDashboardData(
            clientId = clientId,
            displayName = fullName,
            email = request.client.email,
            phone = request.client.phone,
            birthDate = request.client.birthDate,
            gender = request.client.gender,
            maritalStatus = state.maritalStatus,
            avgMonthlyIncome = state.avgMonthlyIncome,
            spouseAvgMonthlyIncome = if (state.hasSpouse) state.spouseMonthlyIncome else null,
            assetsTotal = state.assetsTotal,
            liabilitiesTotal = state.creditsTotal,
            netWorth = state.netWorth,
            hasPlan = true,
            riskProfileResult = RiskProfileResultDto(
                riskProfile = state.selectedRiskProfile,
                riskProfileExtended = state.selectedRiskExtended
            ),
            calculation = calculation,
            assets = request.assets.orEmpty().map {
                ClientBalanceItemDto(
                    name = it.name,
                    type = it.type,
                    currentValue = it.currentValue,
                    yieldPercent = it.yieldPercent
                )
            },
            liabilities = request.credits.orEmpty().map {
                ClientCreditItemDto(
                    name = it.name ?: it.type,
                    type = it.type,
                    balance = it.balance,
                    monthlyPayment = it.monthlyPayment,
                    rate = it.rate
                )
            },
            expenses = request.expenses.orEmpty().map {
                ClientExpenseItemDto(
                    name = it.name ?: it.category,
                    category = it.category,
                    amount = it.amount
                )
            }
        )
    }

    fun reset() {
        checkedForUserId = null
        isLocalPreviewMode = false
        localPreviewClients.clear()
        localPreviewDashboards.clear()
        syncedMortgageCreditIds.clear()
        _dashboardState.value = DashboardUiState()
        _workspaceState.value = WorkspaceLoadState.Idle
        _formState.value = OnboardingFormState()
        _searchQuery.value = ""
    }

    companion object {
        fun syncMortgageAssetsFromCredits(
            credits: List<DraftCredit>,
            existingAssets: List<DraftAsset>,
            syncedCreditIds: MutableSet<Long>,
            allocateId: () -> Long
        ): List<DraftAsset> {
            val added = mutableListOf<DraftAsset>()
            for (credit in credits) {
                if (credit.type != "MORTGAGE") continue
                if (credit.id in syncedCreditIds) continue
                syncedCreditIds.add(credit.id)
                if (existingAssets.any { it.linkedCreditId == credit.id }) continue
                val propertyName = if (credit.name.contains("дом", ignoreCase = true)) {
                    "Дом"
                } else {
                    "Квартира"
                }
                added += DraftAsset(
                    id = allocateId(),
                    type = "REAL_ESTATE",
                    name = propertyName,
                    amountText = "",
                    yieldPercentText = "8",
                    ownershipType = "PLEDGED",
                    linkedCreditId = credit.id
                )
            }
            return if (added.isEmpty()) existingAssets else existingAssets + added
        }

        fun buildClientKnowledgeStatus(
            profile: AuthMeResponse?,
            draftClient: com.example.data.model.AgentClientRow?
        ): ClientKnowledgeStatus {
            val firstName = (draftClient?.firstName ?: profile?.firstName).orEmpty().trim()
            val lastName = (draftClient?.lastName ?: profile?.lastName).orEmpty().trim()
            val email = (draftClient?.email ?: profile?.email).orEmpty().trim()
            val phone = (draftClient?.phone ?: profile?.phone).orEmpty().trim()
            val gender = (draftClient?.gender ?: profile?.gender).orEmpty().trim().lowercase()
            val birthRaw = (draftClient?.birthDate ?: profile?.birthDate).orEmpty().trim()
            val validBirthIso = if (birthRaw.isNotEmpty()) {
                OnboardingFormatters.parseDisplayOrIsoToIso(birthRaw)
            } else {
                null
            }

            val hasName = firstName.isNotEmpty() && lastName.isNotEmpty()
            val hasContacts = email.isNotEmpty() || phone.isNotEmpty()
            val hasGender = gender == "male" || gender == "female"
            val hasBirthDate = validBirthIso != null
            val hasFamily = !draftClient?.maritalStatus.isNullOrBlank()
            val hasIncome = (draftClient?.avgMonthlyIncome ?: 0.0) > 0.0
            val hasAnyPfp = draftClient?.hasAnyPfp == true

            val known = buildList {
                if (hasName) add("ФИО")
                if (hasContacts) add("Контакты")
                if (hasGender) add("Пол")
                if (hasBirthDate) add("Возраст")
                if (hasFamily) add("Семья")
                if (hasIncome) add("Доход")
            }

            val missing = buildList {
                if (!hasGender) add("Пол")
                if (!hasBirthDate) add("Дата рождения")
                if (!hasName) add("ФИО")
                if (!hasFamily) add("Семья и дети")
                if (!hasIncome) add("Доходы и расходы")
                if (!hasAnyPfp) add("Цели и риск-профиль")
            }

            return ClientKnowledgeStatus(
                hasName = hasName,
                hasContacts = hasContacts,
                hasGender = hasGender,
                hasBirthDate = hasBirthDate,
                hasFamily = hasFamily,
                hasIncome = hasIncome,
                hasAnyPfp = hasAnyPfp,
                knownLabels = known,
                missingLabels = missing
            )
        }
    }
}
