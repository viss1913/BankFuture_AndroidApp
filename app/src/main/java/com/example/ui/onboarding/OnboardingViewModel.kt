package com.example.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.AgentClientRow
import com.example.data.model.AuthMeResponse
import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationGoalPayload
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
import com.example.data.model.ClientRawGoalDto
import com.example.data.model.EvaluateRiskClientRef
import com.example.data.model.EvaluateRiskGoalRef
import com.example.data.model.EvaluateRiskProfileRequest
import com.example.data.model.FamilyChildPayload
import com.example.data.model.FamilyObligationPayload
import com.example.data.model.FamilyProfilePayload
import com.example.data.model.FamilySpousePayload
import com.example.data.model.FirstRunResponse
import com.example.data.model.FullClientRequest
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.data.model.OnboardingClientPayload
import com.example.data.model.RiskProfileExplanationDto
import com.example.data.model.RiskProfileResultDto
import com.example.data.model.RiskQuestionnaireV2
import com.example.data.model.TaxChildPayload
import com.example.data.repository.ApiResult
import com.example.data.repository.PfpDashboardParser
import com.example.data.repository.PfpRepository
import com.example.ui.dashboard.DashboardBottomTab
import com.example.ui.dashboard.DashboardUiState
import com.example.ui.dashboard.MoreSubScreen
import com.example.ui.dashboard.PortfolioSubTab
import com.example.ui.dashboard.GoalEditHelper
import com.example.ui.dashboard.GoalEditSubmission
import com.example.ui.dashboard.MonthlyRolloverPlan
import com.example.ui.dashboard.PartnerReferralLinkBuilder
import com.example.ui.dashboard.PlanLifecycleEngine
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.RebalancePromptState
import com.example.ui.dashboard.ReportUiState
import com.example.ui.dashboard.ReportViewerMode
import com.example.ui.dashboard.YearMonthValue
import com.example.ui.dashboard.components.PartnerCheckoutDispatchState
import com.example.ui.dashboard.review.BudgetBalanceAssessment
import com.example.ui.dashboard.review.BudgetBalancerScenario
import com.example.ui.dashboard.review.BudgetBalancerUiState
import com.example.ui.dashboard.review.GoalBalanceMeta
import com.example.ui.dashboard.review.GoalTuningDraft
import com.example.ui.dashboard.review.PartnerProductOffer
import com.example.ui.dashboard.review.PartnerProvider
import com.example.ui.dashboard.review.PlanBudgetBalancerEngine
import com.example.ui.dashboard.review.PostCalcBalancerStage
import com.example.ui.dashboard.review.PostCalcGoalBalancerEngine
import com.example.ui.dashboard.review.PostCalcGoalBalancerState
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.ReserveInstrumentChoice
import com.example.ui.dashboard.review.ReviewWizardCalculator
import com.example.ui.dashboard.review.ReviewWizardState
import com.example.ui.dashboard.review.ReviewWizardStep
import com.example.ui.dashboard.review.ScenarioProposal
import com.example.ui.onboarding.goals.FinancialReserveAdvisor
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.ui.onboarding.goals.GoalFlowSubStep
import com.example.ui.onboarding.goals.GoalPriority
import com.example.ui.onboarding.goals.GoalSuggestion
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import com.example.ui.onboarding.goals.SmartGoalAdvisorEngine
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.util.BirthDateValidation
import com.example.util.ClientNameResolver
import com.example.util.OnboardingFormatters
import com.example.util.PfpAnalyticsTracker
import com.example.ui.onboarding.screens.normalizeOnboardingGender
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionPreferences = SessionPreferences(application.applicationContext)
    private val repository = PfpRepository(sessionPreferences)

    private val _workspaceState = MutableStateFlow<WorkspaceLoadState>(WorkspaceLoadState.Idle)
    val workspaceState: StateFlow<WorkspaceLoadState> = _workspaceState.asStateFlow()

    private val _formState = MutableStateFlow(OnboardingFormState())
    val formState: StateFlow<OnboardingFormState> = _formState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var budgetBalancerJob: Job? = null
    private var postCalcRecalcJob: Job? = null
    private var postCalcRecalcSeq: Long = 0L

    private val _dashboardState = MutableStateFlow(DashboardUiState())
    val dashboardState: StateFlow<DashboardUiState> = _dashboardState.asStateFlow()

    private var checkedForUserId: Int? = null
    private var isLocalPreviewMode: Boolean = false
    private val localPreviewClients = mutableListOf<AgentClientRow>()
    private val localPreviewDashboards = mutableMapOf<Int, ClientDashboardData>()
    private val syncedMortgageCreditIds = mutableSetOf<Long>()
    private val dismissedExpenseCreditAmounts = mutableMapOf<String, Double>()
    private var nextLocalClientId: Int = 1001
    private var nextDraftId: Long = 100L
    private var lastSubmittedFirstRunRequest: FullClientRequest? = null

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
        checkExistingPlans(profile, autoOpenLatestPlan = true)
    }

    fun refreshWorkspace(autoOpenLatestPlan: Boolean = false) {
        val profile = _formState.value.currentAgentProfile
        checkExistingPlans(profile, autoOpenLatestPlan = autoOpenLatestPlan)
    }

    private fun currentUserKey(profile: AuthMeResponse? = _formState.value.currentAgentProfile): Int {
        return profile?.id ?: profile?.agentId ?: profile?.clientId ?: -1
    }

    private fun recordLatestPlanActivity(
        clientId: Int,
        calculation: CalculationResponse?,
        isRecalculation: Boolean,
        savedAtIso: String = nowUtcIso()
    ) {
        if (clientId <= 0) return
        val userKey = currentUserKey()
        if (isLocalPreviewMode) {
            val idx = localPreviewClients.indexOfFirst { it.id == clientId }
            if (idx >= 0) {
                val existing = localPreviewClients[idx]
                val totalCap = calculation?.summary?.totalCapital?.takeIf { it > 0.0 }
                    ?: existing.parsedSummaryTotalCapital
                val goalsCount = calculation?.goals?.size?.takeIf { it > 0 }
                    ?: existing.parsedSummaryGoalsCount
                localPreviewClients[idx] = existing.copy(
                    updatedAt = savedAtIso,
                    lastRebalanceAt = if (isRecalculation) savedAtIso else existing.lastRebalanceAt,
                    parsedSummaryGoalsCount = goalsCount,
                    parsedSummaryTotalCapital = totalCap
                )
            }
            return
        }
        val knownMaxId = maxOf(
            clientId,
            (_workspaceState.value as? WorkspaceLoadState.Ready)?.clients?.maxOfOrNull { it.id } ?: 0
        )
        viewModelScope.launch {
            sessionPreferences.saveLastActivePlanClient(
                userKey = userKey,
                clientId = clientId,
                savedAtIso = savedAtIso,
                knownMaxClientId = knownMaxId
            )
            if (isRecalculation && calculation != null && calculation.goals.isNotEmpty()) {
                val json = repository.serializeCalculation(calculation.copy(generatedAt = savedAtIso))
                if (!json.isNullOrBlank()) {
                    sessionPreferences.saveRecalculatedPlanSnapshot(
                        clientId = clientId,
                        calculationJson = json,
                        savedAtIso = savedAtIso
                    )
                }
            } else if (!isRecalculation) {
                sessionPreferences.clearRecalculatedPlanSnapshot(clientId)
            }
        }
    }

    private suspend fun executePersistentClientFallback(
        request: com.example.data.model.CalculationRequest
    ): ApiResult<CalculationResponse> {
        val persisted = repository.submitMyPlanCalculation(request)
        if (persisted is ApiResult.Success) return persisted
        return repository.calculateClientPlan(request)
    }

    private fun checkExistingPlans(
        profile: AuthMeResponse?,
        autoOpenLatestPlan: Boolean = true
    ) {
        val isClientRole = isCurrentUserClientRole(profile)
        val userKey = currentUserKey(profile)
        if (isLocalPreviewMode) {
            val clients = localPreviewClients.toList()
            val latestPlanClient = selectLatestPlanClient(clients)
            if (latestPlanClient == null) {
                prepareFreshOnboarding(
                    profile = profile,
                    draftClient = null,
                    voluntary = false
                )
                _workspaceState.value = WorkspaceLoadState.NeedsOnboarding
            } else {
                if (autoOpenLatestPlan) {
                    openClientDashboard(latestPlanClient, openedAutoForClient = isClientRole)
                }
                _workspaceState.value = WorkspaceLoadState.Ready(clients)
            }
            return
        }

        viewModelScope.launch {
            _workspaceState.value = WorkspaceLoadState.Loading
            val latestPlanRef = sessionPreferences.getLastActivePlanClient(userKey)
            when (
                val res = repository.fetchPlansForProfile(
                    profile = profile,
                    page = 1,
                    limit = 100,
                    knownLatestClientId = latestPlanRef?.clientId
                )
            ) {
                is ApiResult.Success -> {
                    val allClients = res.data.data
                    val role = profile?.role?.trim()?.lowercase()
                    val isAdmin = role in setOf("admin", "super_admin")
                    val filteredClients = if (!isAdmin && profile?.agentId != null && allClients.any { it.agentId != null }) {
                        allClients.filter { it.agentId == profile.agentId || it.agentId == null }
                    } else {
                        allClients
                    }
                    val relevantClients = if (filteredClients.any { it.hasAnyPfp } || !allClients.any { it.hasAnyPfp }) {
                        filteredClients
                    } else {
                        allClients
                    }
                    val latestPlanClient = selectLatestPlanClient(
                        clients = relevantClients,
                        preferredLatestClientId = latestPlanRef?.clientId,
                        preferredSavedAtIso = latestPlanRef?.savedAtIso,
                        preferredKnownMaxClientId = latestPlanRef?.knownMaxClientId
                    )
                    if (latestPlanClient == null) {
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
                        if (autoOpenLatestPlan) {
                            openClientDashboard(latestPlanClient, openedAutoForClient = isClientRole)
                        }
                        _workspaceState.value = WorkspaceLoadState.Ready(relevantClients)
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
        refreshWorkspace(autoOpenLatestPlan = true)
    }

    private fun prepareFreshOnboarding(
        profile: AuthMeResponse?,
        draftClient: com.example.data.model.AgentClientRow?,
        voluntary: Boolean
    ) {
        syncedMortgageCreditIds.clear()
        dismissedExpenseCreditAmounts.clear()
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

        val resolvedGender = normalizeOnboardingGender(draftClient?.gender ?: profile?.gender)
        val resolvedBirthIso = (draftClient?.birthDate ?: profile?.birthDate)
            ?.let { OnboardingFormatters.parseDisplayOrIsoToIso(it) }
        val resolvedAge = resolvedBirthIso?.let { OnboardingFormatters.calculateAgeFromIso(it) }
        val resolvedBirthDisplay = resolvedBirthIso?.let { OnboardingFormatters.isoToDisplayDate(it) }.orEmpty()
        val resolvedIncomeText = draftClient?.avgMonthlyIncome
            ?.takeIf { it > 0.0 }
            ?.toLong()
            ?.toString()
            .orEmpty()

        val (normalizedFirst, normalizedLast) = ClientNameResolver.normalizeNamePair(
            firstName = draftClient?.firstName ?: profile?.firstName,
            lastName = draftClient?.lastName ?: profile?.lastName
        )
        val status = buildClientKnowledgeStatus(profile = profile, draftClient = draftClient)

        _formState.value = OnboardingFormState(
            step = 1,
            isVoluntaryLaunch = false,
            knowledgeStatus = status,
            gender = resolvedGender,
            age = resolvedAge,
            birthDateIso = resolvedBirthIso,
            birthDateInput = resolvedBirthDisplay,
            firstName = normalizedFirst,
            lastName = normalizedLast,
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
            _formState.update {
                it.copy(
                    portfolioClasses = PfpRepository.defaultPortfolioClasses(),
                    questionnaire = RiskProfileAdvisor.FINAM_RISK_V1_QUESTIONNAIRE,
                    isLoadingQuestionnaire = false,
                    currentRiskQuestionIndex = 0,
                    showRiskQuestionReview = true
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
                    val loaded = res.data?.takeIf { it.questions.isNotEmpty() }
                        ?: RiskProfileAdvisor.FINAM_RISK_V1_QUESTIONNAIRE
                    _formState.update {
                        it.copy(
                            questionnaire = loaded,
                            isLoadingQuestionnaire = false,
                            currentRiskQuestionIndex = RiskProfileAdvisor.firstUnansweredIndex(loaded, it.questionnaireAnswers)
                        )
                    }
                }
                is ApiResult.Error -> {
                    _formState.update {
                        it.copy(
                            questionnaire = it.questionnaire ?: RiskProfileAdvisor.FINAM_RISK_V1_QUESTIONNAIRE,
                            isLoadingQuestionnaire = false
                        )
                    }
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
        val (normalizedFirst, normalizedLast) = ClientNameResolver.normalizeNamePair(
            firstName = profile.firstName,
            lastName = profile.lastName
        )
        _formState.update {
            it.copy(
                firstName = normalizedFirst.ifBlank { it.firstName },
                lastName = normalizedLast.ifBlank { it.lastName },
                middleName = profile.middleName.orEmpty().ifBlank { it.middleName },
                phone = profile.phone.orEmpty().ifBlank { it.phone },
                email = profile.email.orEmpty().ifBlank { it.email },
                gender = normalizeOnboardingGender(profile.gender) ?: it.gender,
                birthDateIso = profileBirthIso ?: it.birthDateIso,
                birthDateInput = profileBirthIso?.let { iso -> OnboardingFormatters.isoToDisplayDate(iso) } ?: it.birthDateInput,
                age = profileAge ?: it.age,
                errorMessage = null
            )
        }
    }

    fun onBirthDateInputChanged(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty()) {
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
        val validation = OnboardingFormatters.validateClientBirthDate(clean)
        val validResult = validation as? BirthDateValidation.Valid
        _formState.update {
            it.copy(
                birthDateInput = clean,
                birthDateIso = validResult?.isoDate,
                age = validResult?.age,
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
        val clean = raw.filter { it.isDigit() }.take(8)
        val validation = OnboardingFormatters.validateChildBirthDate(clean)
        val validResult = validation as? BirthDateValidation.Valid
        _formState.update { state ->
            state.copy(
                children = state.children.map { child ->
                    if (child.id == childId) {
                        child.copy(
                            birthDateInput = clean,
                            birthDateIso = validResult?.isoDate,
                            age = validResult?.age,
                            showBirthDateError = false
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
                    if (child.id == childId) {
                        val updated = transform(child)
                        updated.copy(name = OnboardingFormatters.capitalizeFirstLetter(updated.name))
                    } else {
                        child
                    }
                },
                errorMessage = null
            )
        }
    }

    fun removeChild(childId: Long) {
        _formState.update { state ->
            val remaining = state.children.filterNot { it.id == childId }
            state.copy(
                children = remaining,
                expenseChildrenEducationText = if (remaining.isEmpty()) "" else state.expenseChildrenEducationText
            )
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
            val removed = state.credits.firstOrNull { it.id == creditId }
            when (removed?.sourceExpenseKey) {
                EXPENSE_SOURCE_MORTGAGE -> dismissedExpenseCreditAmounts[EXPENSE_SOURCE_MORTGAGE] = state.expenseMortgage
                EXPENSE_SOURCE_CREDITS -> dismissedExpenseCreditAmounts[EXPENSE_SOURCE_CREDITS] = state.expenseCredits
            }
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
        _formState.update { state ->
            val idx = state.currentSuggestionIndex
            val current = state.goalSuggestions.getOrNull(idx)
            if (state.isEditingSuggestionInline) {
                val backup = state.editingSuggestionBackup
                val childBackups = state.editingSuggestionChildGoalsBackup
                val restoredSuggestions = if (current != null && backup != null && current.previewGoal.id == backup.id) {
                    val restoredChildGoals = if (childBackups.isNotEmpty() && current.childGoals.isNotEmpty()) {
                        childBackups
                    } else {
                        current.childGoals
                    }
                    state.goalSuggestions.mapIndexed { i, item ->
                        if (i == idx) {
                            item.copy(
                                previewGoal = backup,
                                childGoals = restoredChildGoals
                            )
                        } else {
                            item
                        }
                    }
                } else {
                    state.goalSuggestions
                }
                state.copy(
                    goalSuggestions = restoredSuggestions,
                    isEditingSuggestionInline = false,
                    editingSuggestionBackup = null,
                    editingSuggestionChildGoalsBackup = emptyList(),
                    errorMessage = null
                )
            } else {
                state.copy(
                    isEditingSuggestionInline = true,
                    editingSuggestionBackup = current?.previewGoal,
                    editingSuggestionChildGoalsBackup = current?.childGoals.orEmpty(),
                    errorMessage = null
                )
            }
        }
    }

    fun updateCurrentSuggestionGoal(transform: (DraftGoal) -> DraftGoal) {
        _formState.update { state ->
            val idx = state.currentSuggestionIndex
            val current = state.goalSuggestions.getOrNull(idx) ?: return@update state
            val updatedPreview = transform(current.previewGoal)
            val updatedChildGoals = if (current.childGoals.isNotEmpty()) {
                current.childGoals.map { childGoal ->
                    if (childGoal.id == updatedPreview.id) updatedPreview else childGoal
                }
            } else {
                current.childGoals
            }
            val updated = current.copy(
                previewGoal = updatedPreview,
                childGoals = updatedChildGoals
            )
            state.copy(
                goalSuggestions = state.goalSuggestions.mapIndexed { i, item ->
                    if (i == idx) updated else item
                },
                errorMessage = null
            )
        }
    }

    fun updateCurrentSuggestionChildGoal(childGoalId: Long, transform: (DraftGoal) -> DraftGoal) {
        _formState.update { state ->
            val idx = state.currentSuggestionIndex
            val current = state.goalSuggestions.getOrNull(idx) ?: return@update state
            if (current.childGoals.isEmpty()) {
                return@update state
            }
            val updatedChildGoals = current.childGoals.map { childGoal ->
                if (childGoal.id == childGoalId) transform(childGoal) else childGoal
            }
            val updated = current.copy(
                previewGoal = updatedChildGoals.first(),
                childGoals = updatedChildGoals
            )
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

            if (current.isMultiChildEducation) {
                val invalidChild = current.childGoals.firstOrNull { !SmartGoalAdvisorEngine.isGoalValid(it) }
                if (invalidChild != null) {
                    return@update state.copy(errorMessage = "Укажите корректную стоимость и срок обучения для каждого ребёнка")
                }
                val newGoals = current.childGoals.filter { candidate ->
                    state.goals.none { existing ->
                        existing.id == candidate.id ||
                            (existing.goalCategory == GoalCategoryType.CHILD_EDUCATION &&
                                existing.details.childId != null &&
                                existing.details.childId == candidate.details.childId)
                    }
                }
                val updatedState = state.copy(
                    goals = state.goals + newGoals,
                    editingSuggestionBackup = null,
                    editingSuggestionChildGoalsBackup = emptyList()
                )
                return@update advanceSuggestionOrToCatalog(updatedState)
            }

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
                    editingSuggestionBackup = null,
                    editingSuggestionChildGoalsBackup = emptyList(),
                    errorMessage = null
                )
            }
            if (!SmartGoalAdvisorEngine.isGoalValid(goal)) {
                return@update state.copy(errorMessage = "Укажите корректные параметры цели больше 0")
            }
            val updatedState = state.copy(
                goals = updatedGoals,
                editingSuggestionBackup = null,
                editingSuggestionChildGoalsBackup = emptyList()
            )
            if (goal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE) {
                maybeOfferLegacyAfterCapitalPreserve(updatedState, goal)?.let { return@update it }
            }
            advanceSuggestionOrToCatalog(updatedState)
        }
    }

    fun declineCurrentSuggestion() {
        _formState.update { state ->
            val idx = state.currentSuggestionIndex
            val current = state.goalSuggestions.getOrNull(idx) ?: return@update state
            val backup = state.editingSuggestionBackup
            val childBackups = state.editingSuggestionChildGoalsBackup
            val restoredCurrent = if (state.isEditingSuggestionInline && backup != null && current.previewGoal.id == backup.id) {
                current.copy(
                    previewGoal = backup,
                    childGoals = if (childBackups.isNotEmpty() && current.childGoals.isNotEmpty()) childBackups else current.childGoals
                )
            } else {
                current
            }
            val restoredSuggestions = state.goalSuggestions.mapIndexed { i, item ->
                if (i == idx) restoredCurrent else item
            }
            val updatedDeclined = if (state.declinedSuggestions.any { it.id == restoredCurrent.id }) {
                state.declinedSuggestions
            } else {
                state.declinedSuggestions + restoredCurrent
            }
            advanceSuggestionOrToCatalog(
                state.copy(
                    goalSuggestions = restoredSuggestions,
                    declinedSuggestions = updatedDeclined,
                    editingSuggestionBackup = null,
                    editingSuggestionChildGoalsBackup = emptyList()
                )
            )
        }
    }

    private fun advanceSuggestionOrToCatalog(state: OnboardingFormState): OnboardingFormState {
        val nextIndex = state.currentSuggestionIndex + 1
        return if (nextIndex < state.goalSuggestions.size) {
            state.copy(
                currentSuggestionIndex = nextIndex,
                isEditingSuggestionInline = false,
                editingSuggestionBackup = null,
                editingSuggestionChildGoalsBackup = emptyList(),
                errorMessage = null
            )
        } else {
            state.copy(
                currentSuggestionIndex = nextIndex,
                isEditingSuggestionInline = false,
                editingSuggestionBackup = null,
                editingSuggestionChildGoalsBackup = emptyList(),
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
                editingSuggestionBackup = null,
                editingSuggestionChildGoalsBackup = emptyList(),
                errorMessage = null
            )
        }
    }

    fun openGoalSubStep(subStep: GoalFlowSubStep) {
        _formState.update {
            it.copy(
                goalFlowSubStep = subStep,
                isEditingSuggestionInline = false,
                editingSuggestionBackup = null,
                editingSuggestionChildGoalsBackup = emptyList(),
                errorMessage = null
            )
        }
    }

    fun updateFreeTextGoalQuery(query: String) {
        _formState.update { it.copy(freeTextGoalQuery = query, errorMessage = null) }
    }

    fun addConfiguredGoal(draft: DraftGoal) {
        if (!SmartGoalAdvisorEngine.isGoalValid(draft)) {
            _formState.update { it.copy(errorMessage = "Укажите корректные параметры цели больше 0") }
            return
        }
        val allocatedId = allocateDraftId()
        _formState.update { state ->
            if (state.goals.size >= SmartGoalAdvisorEngine.config.maxActiveGoals) {
                return@update state.copy(
                    errorMessage = "Максимум ${SmartGoalAdvisorEngine.config.maxActiveGoals} целей. Объедините или удалите лишние."
                )
            }
            val finalGoal = draft.copy(
                id = allocatedId,
                name = draft.name.trim().ifBlank { draft.goalCategory.title }
            )
            val updated = state.copy(
                goals = state.goals + finalGoal,
                declinedSuggestions = state.declinedSuggestions.filterNot { it.type == finalGoal.goalCategory },
                errorMessage = null
            )
            if (finalGoal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE) {
                maybeOfferLegacyAfterCapitalPreserve(updated, finalGoal)?.let { return@update it }
            }
            transitionToStep(updated, nextStepAfterStep(updated, fromStep = 7))
        }
    }

    fun addGoalFromCatalog(type: GoalCategoryType, openEditor: Boolean = true, customTitle: String? = null) {
        _formState.update { state ->
            if (state.goals.size >= SmartGoalAdvisorEngine.config.maxActiveGoals) {
                return@update state.copy(
                    errorMessage = "Максимум ${SmartGoalAdvisorEngine.config.maxActiveGoals} целей. Объедините или удалите лишние."
                )
            }
            val sourceSubStep = if (
                state.goalFlowSubStep == GoalFlowSubStep.AI_SUGGESTIONS &&
                state.goalSuggestions.getOrNull(state.currentSuggestionIndex) == null
            ) {
                GoalFlowSubStep.CATALOG
            } else {
                state.goalFlowSubStep
            }
            if (type == GoalCategoryType.PASSIVE_INCOME || type == GoalCategoryType.RETIREMENT) {
                val existingIncomeGoal = state.goals.firstOrNull {
                    it.goalCategory == GoalCategoryType.PASSIVE_INCOME ||
                        it.goalCategory == GoalCategoryType.RETIREMENT
                }
                if (existingIncomeGoal != null) {
                    return@update state.copy(
                        editingGoalId = existingIncomeGoal.id,
                        previousGoalSubStep = sourceSubStep,
                        goalFlowSubStep = GoalFlowSubStep.EDIT_GOAL,
                        errorMessage = null
                    )
                }
            } else if (!type.repeatable) {
                val existing = state.goals.firstOrNull { it.goalCategory == type }
                if (existing != null) {
                    return@update state.copy(
                        editingGoalId = existing.id,
                        previousGoalSubStep = sourceSubStep,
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
                    previousGoalSubStep = sourceSubStep,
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
            if (editingGoal != null && editingGoal.goalCategory == GoalCategoryType.CAPITAL_PRESERVE) {
                maybeOfferLegacyAfterCapitalPreserve(state, editingGoal)?.let { return@update it }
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
            if (state.previousGoalSubStep == GoalFlowSubStep.CATALOG && editingGoal != null) {
                val cleared = state.copy(
                    editingGoalId = null,
                    goalFlowSubStep = GoalFlowSubStep.CATALOG,
                    errorMessage = null
                )
                return@update transitionToStep(cleared, nextStepAfterStep(cleared, fromStep = 7))
            }
            state.copy(
                editingGoalId = null,
                goalFlowSubStep = if (state.previousGoalSubStep == GoalFlowSubStep.EDIT_GOAL) {
                    GoalFlowSubStep.CATALOG
                } else {
                    state.previousGoalSubStep
                },
                errorMessage = null
            )
        }
    }

    private fun maybeOfferLegacyAfterCapitalPreserve(
        state: OnboardingFormState,
        capitalPreserveGoal: DraftGoal
    ): OnboardingFormState? {
        if (!SmartGoalAdvisorEngine.isElderlyClient(state.gender, state.age)) return null
        if (state.goals.any { it.goalCategory == GoalCategoryType.LEGACY }) return null
        if (state.declinedSuggestions.any { it.type == GoalCategoryType.LEGACY }) return null
        if (state.goalSuggestions.any { it.type == GoalCategoryType.LEGACY }) return null

        val legacySuggestion = SmartGoalAdvisorEngine.buildLegacySuggestionFromCapitalPreserve(
            state = state,
            capitalPreserveGoal = capitalPreserveGoal,
            allocateGoalId = ::allocateDraftId
        )
        val insertIdx = (state.currentSuggestionIndex + 1).coerceIn(0, state.goalSuggestions.size)
        val nextSuggestions = state.goalSuggestions.toMutableList().apply {
            add(insertIdx, legacySuggestion)
        }
        return state.copy(
            goalSuggestions = nextSuggestions,
            currentSuggestionIndex = insertIdx,
            editingGoalId = null,
            isEditingSuggestionInline = false,
            goalFlowSubStep = GoalFlowSubStep.AI_SUGGESTIONS,
            errorMessage = null
        )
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
            val nextGoals = if (alreadyExists) {
                state.goals
            } else {
                val toAdd = suggestion.effectiveGoals.filter { candidate ->
                    state.goals.none { it.id == candidate.id }
                }
                state.goals + toAdd
            }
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

    fun confirmReserveAndAdvance() {
        _formState.update { state ->
            val rec = FinancialReserveAdvisor.calculateRecommendation(state)
            val effectiveAmountText = state.reserveAmountText.ifBlank {
                rec.recommendedAmount.roundToLong().toString()
            }
            val updated = state.copy(
                reserveAmountText = effectiveAmountText,
                reserveDeclined = false,
                errorMessage = null
            )
            transitionToStep(updated, nextStepAfterStep(updated, fromStep = 9))
        }
    }

    fun declineReserve() {
        _formState.update { state ->
            val updated = state.copy(
                reserveDeclined = true,
                errorMessage = null
            )
            transitionToStep(updated, nextStepAfterStep(updated, fromStep = 9))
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

    fun confirmLifeProtectionAndAdvance() {
        _formState.update { state ->
            val rec = LifeProtectionAdvisor.calculateRecommendation(state)
            val effectiveAmountText = state.lifeProtectionAmountText.ifBlank {
                rec.recommendedLimit.roundToLong().toString()
            }
            val effectiveAmount = effectiveAmountText.toDoubleOrNull() ?: 0.0
            if (effectiveAmount <= 0.0) {
                return@update state.copy(errorMessage = "Укажите сумму защиты жизни больше 0 ₽ или нажмите «Отказаться»")
            }
            val effectiveTermText = state.lifeProtectionTermYearsText.ifBlank {
                rec.recommendedTermYears.toString()
            }
            val updated = state.copy(
                lifeProtectionAmountText = effectiveAmountText,
                lifeProtectionTermYearsText = effectiveTermText,
                lifeProtectionDeclined = false,
                errorMessage = null
            )
            transitionToStep(updated, nextStepAfterStep(updated, fromStep = 10))
        }
    }

    fun declineLifeProtection() {
        _formState.update { state ->
            val updated = state.copy(
                lifeProtectionDeclined = true,
                errorMessage = null
            )
            transitionToStep(updated, nextStepAfterStep(updated, fromStep = 10))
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
        if (_formState.value.isSubmitting) return
        var shouldAutoSubmit = false
        _formState.update { state ->
            val updatedAnswers = state.questionnaireAnswers + (questionCode to optionCode)
            val ordered = RiskProfileAdvisor.orderedQuestions(state.questionnaire)
            val answeredIdx = ordered.indexOfFirst { it.code == questionCode }.coerceAtLeast(0)
            val isNowComplete = RiskProfileAdvisor.isQuestionnaireComplete(state.questionnaire, updatedAnswers)
            val nextIdx = if (isNowComplete) {
                answeredIdx
            } else {
                val afterUnanswered = (answeredIdx + 1 until ordered.size)
                    .firstOrNull { updatedAnswers[ordered[it].code].isNullOrBlank() }
                afterUnanswered ?: RiskProfileAdvisor.firstUnansweredIndex(state.questionnaire, updatedAnswers)
            }
            shouldAutoSubmit = isNowComplete
            if (isNowComplete) {
                val (localDto, localExp) = RiskProfileAdvisor.evaluateLocalFallback(
                    state = state,
                    answers = updatedAnswers,
                    isGuestCapped = false
                )
                val resolvedExtended = localDto.riskProfileExtended ?: state.selectedRiskExtended
                val resolvedThree = RiskProfileAdvisor.foldToThreeLevels(localDto.riskProfile ?: resolvedExtended)
                state.copy(
                    questionnaireAnswers = updatedAnswers,
                    currentRiskQuestionIndex = nextIdx,
                    showRiskQuestionReview = true,
                    evaluatedRiskResult = localDto,
                    evaluatedRiskExplanation = localExp,
                    selectedRiskProfile = resolvedThree,
                    selectedRiskExtended = resolvedExtended,
                    riskEvaluationError = null,
                    errorMessage = null
                )
            } else {
                state.copy(
                    questionnaireAnswers = updatedAnswers,
                    currentRiskQuestionIndex = nextIdx,
                    showRiskQuestionReview = true,
                    riskEvaluationError = null,
                    errorMessage = null
                )
            }
        }
        if (shouldAutoSubmit) {
            viewModelScope.launch {
                delay(260L)
                val latest = _formState.value
                if (latest.step == 11 && !latest.isSubmitting && latest.firstRunResult == null &&
                    RiskProfileAdvisor.isQuestionnaireComplete(latest.questionnaire, latest.questionnaireAnswers)
                ) {
                    submitFirstRun()
                }
            }
        }
    }

    fun selectRiskQuestionIndex(index: Int) {
        _formState.update { state ->
            val ordered = RiskProfileAdvisor.orderedQuestions(state.questionnaire)
            val safeIdx = index.coerceIn(0, (ordered.size - 1).coerceAtLeast(0))
            state.copy(
                currentRiskQuestionIndex = safeIdx,
                showRiskQuestionReview = true,
                errorMessage = null
            )
        }
    }

    fun reopenRiskQuestionnaire(startIndex: Int = 0) {
        _formState.update { state ->
            val ordered = RiskProfileAdvisor.orderedQuestions(state.questionnaire)
            val safeIdx = startIndex.coerceIn(0, (ordered.size - 1).coerceAtLeast(0))
            state.copy(
                currentRiskQuestionIndex = safeIdx,
                showRiskQuestionReview = true,
                errorMessage = null
            )
        }
    }

    fun finishRiskQuestionReview() {
        val state = _formState.value
        if (!RiskProfileAdvisor.isQuestionnaireComplete(state.questionnaire, state.questionnaireAnswers)) {
            _formState.update {
                it.copy(
                    currentRiskQuestionIndex = RiskProfileAdvisor.firstUnansweredIndex(it.questionnaire, it.questionnaireAnswers),
                    errorMessage = "Ответьте на все 8 вопросов риск-профиля"
                )
            }
            return
        }
        _formState.update { it.copy(showRiskQuestionReview = false, errorMessage = null) }
        if (state.evaluatedRiskResult == null) {
            evaluateCurrentRiskProfile()
        }
    }

    fun evaluateCurrentRiskProfile() {
        val state = _formState.value
        val answers = state.questionnaireAnswers
        if (!RiskProfileAdvisor.isQuestionnaireComplete(state.questionnaire, answers)) return

        if (isLocalPreviewMode) {
            val (resultDto, explanationDto) = RiskProfileAdvisor.evaluateLocalFallback(
                state = state,
                answers = answers,
                isGuestCapped = false
            )
            val threeLevel = RiskProfileAdvisor.foldToThreeLevels(resultDto.riskProfileExtended ?: resultDto.riskProfile)
            val extended = resultDto.riskProfileExtended ?: threeLevel
            _formState.update {
                it.copy(
                    isEvaluatingRisk = false,
                    evaluatedRiskResult = resultDto,
                    evaluatedRiskExplanation = explanationDto,
                    selectedRiskProfile = threeLevel,
                    selectedRiskExtended = extended,
                    riskEvaluationError = null
                )
            }
            return
        }

        val anchorGoal = state.goals.firstOrNull { it.goalTypeId != 7 && it.goalTypeId != 5 }
            ?: state.goals.firstOrNull()
        val effectiveBirthIso = OnboardingFormatters.parseDisplayOrIsoToIso(state.birthDateInput)
            ?: state.birthDateIso
        val req = EvaluateRiskProfileRequest(
            riskProfileAnswers = answers,
            goal = anchorGoal?.let {
                EvaluateRiskGoalRef(
                    goalTypeId = RiskProfileAdvisor.resolveGoalTypeId(
                        category = it.goalCategory,
                        portfolioClasses = state.portfolioClasses,
                        fallbackId = it.goalTypeId
                    ),
                    termMonths = it.termMonths
                )
            } ?: EvaluateRiskGoalRef(goalTypeId = 3, termMonths = 60),
            client = EvaluateRiskClientRef(
                birthDate = effectiveBirthIso,
                gender = state.gender
            )
        )

        viewModelScope.launch {
            _formState.update { it.copy(isEvaluatingRisk = true, riskEvaluationError = null) }
            when (val res = repository.evaluateRiskProfile(req)) {
                is ApiResult.Success -> {
                    val serverRes = res.data.riskProfileResult
                    val serverExp = res.data.riskProfileExplanation ?: serverRes?.explanation
                    val resolvedExtended = serverRes?.riskProfileExtended
                        ?: serverRes?.riskProfile
                        ?: state.selectedRiskExtended
                    val resolvedThree = RiskProfileAdvisor.foldToThreeLevels(
                        serverRes?.riskProfile ?: resolvedExtended
                    )
                    _formState.update {
                        it.copy(
                            isEvaluatingRisk = false,
                            evaluatedRiskResult = serverRes?.copy(
                                explanation = serverRes.explanation ?: serverExp
                            ),
                            evaluatedRiskExplanation = serverExp,
                            selectedRiskProfile = resolvedThree,
                            selectedRiskExtended = resolvedExtended,
                            riskEvaluationError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    val (fallbackDto, fallbackExp) = RiskProfileAdvisor.evaluateLocalFallback(
                        state = _formState.value,
                        answers = answers,
                        isGuestCapped = true
                    )
                    _formState.update {
                        it.copy(
                            isEvaluatingRisk = false,
                            evaluatedRiskResult = fallbackDto,
                            evaluatedRiskExplanation = fallbackExp,
                            selectedRiskProfile = RiskProfileAdvisor.foldToThreeLevels(fallbackDto.riskProfileExtended),
                            selectedRiskExtended = fallbackDto.riskProfileExtended ?: "BALANCED",
                            riskEvaluationError = null
                        )
                    }
                }
            }
        }
    }

    fun selectRiskLevel(extended: String) {
        val baseThree = RiskProfileAdvisor.foldToThreeLevels(extended)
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
            val prevStep = previousStepBeforeStep(state)
            if (prevStep != state.step) {
                state.copy(step = prevStep, errorMessage = null)
            } else {
                state
            }
        }
    }

    fun skipCurrentStep() {
        _formState.update { state ->
            if (state.step !in setOf(4, 5, 6, 8, 9, 10) || state.step >= state.totalSteps) {
                return@update state
            }
            val cleanedCredits = when (state.step) {
                4 -> {
                    syncedMortgageCreditIds.clear()
                    emptyList()
                }
                5 -> state.credits.filter { it.balance > 0.0 && it.monthlyPayment > 0.0 }
                else -> state.credits
            }
            val cleanedAssets = if (state.step == 6) {
                state.assets.filter { it.amount > 0.0 }
            } else if (state.step == 4) {
                state.assets.filterNot { it.linkedCreditId != null && it.amountText.isBlank() }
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
            val nextStep = nextStepAfterStep(baseAfterSkip, fromStep = state.step)
            transitionToStep(baseAfterSkip, nextStep)
        }
    }

    fun goToNextStep() {
        val state = _formState.value
        if (state.step == 7) {
            when (state.goalFlowSubStep) {
                GoalFlowSubStep.AI_SUGGESTIONS -> {
                    _formState.update {
                        it.copy(
                            goalFlowSubStep = GoalFlowSubStep.CATALOG,
                            isEditingSuggestionInline = false,
                            errorMessage = null
                        )
                    }
                    return
                }
                GoalFlowSubStep.EDIT_GOAL -> {
                    finishGoalEditor()
                    return
                }
                GoalFlowSubStep.CATALOG, GoalFlowSubStep.SUMMARY -> Unit
            }
        }
        if (state.step == 2 && !state.maritalStatus.isNullOrBlank()) {
            val childValidity = state.children.map { child ->
                OnboardingFormatters.validateChildBirthDate(
                    child.birthDateInput.ifBlank { child.birthDateIso.orEmpty() }
                ) is BirthDateValidation.Valid
            }
            if (childValidity.any { !it }) {
                _formState.update { current ->
                    current.copy(
                        children = current.children.mapIndexed { index, child ->
                            child.copy(showBirthDateError = !(childValidity.getOrNull(index) ?: false))
                        },
                        errorMessage = null
                    )
                }
                return
            }
        }
        if (state.step == 3 && state.avgMonthlyIncome <= 0.0) {
            _formState.update { current ->
                current.copy(
                    showStep3IncomeError = true,
                    errorMessage = null
                )
            }
            return
        }
        val validationError = validateStep(state)
        if (validationError != null) {
            _formState.update { it.copy(errorMessage = validationError) }
            return
        }
        if (state.step < state.totalSteps) {
            val hasCreditExpenses = shouldShowCreditsStep(state)
            val nextCredits = if (state.step == 4) {
                if (hasCreditExpenses) {
                    syncCreditsFromExpenses(
                        expenseMortgage = state.expenseMortgage,
                        expenseCredits = state.expenseCredits,
                        existingCredits = state.credits,
                        dismissedExpenseAmounts = dismissedExpenseCreditAmounts,
                        allocateId = ::allocateDraftId
                    )
                } else {
                    syncedMortgageCreditIds.clear()
                    dismissedExpenseCreditAmounts.clear()
                    emptyList()
                }
            } else {
                state.credits
            }
            val nextAssets = if (state.step == 4 && !hasCreditExpenses) {
                state.assets.filterNot { it.linkedCreditId != null && it.amountText.isBlank() }
            } else if (state.step == 5) {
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
                val targetStep = nextStepAfterStep(current, fromStep = current.step)
                val updated = current.copy(
                    credits = nextCredits,
                    assets = nextAssets,
                    errorMessage = null
                )
                transitionToStep(updated, targetStep)
            }
        }
    }

    private fun shouldShowCreditsStep(state: OnboardingFormState): Boolean {
        return state.expenseCredits > 0.0 || state.expenseMortgage > 0.0
    }

    private fun shouldOfferFinancialReserve(state: OnboardingFormState): Boolean {
        return !SmartGoalAdvisorEngine.isElderlyClient(state.gender, state.age) &&
            state.assetsTotal >= LifeProtectionAdvisor.MIN_ASSETS_RUB &&
            state.monetaryCapitalTotal > 0.0
    }

    private fun nextStepAfterStep(state: OnboardingFormState, fromStep: Int = state.step): Int {
        return when (fromStep) {
            4 -> if (shouldShowCreditsStep(state)) 5 else 6
            7 -> {
                if (state.hasCapitalPreserveGoal) {
                    when {
                        shouldOfferFinancialReserve(state) -> 9
                        LifeProtectionAdvisor.calculateRecommendation(state).isEligible -> 10
                        else -> 11
                    }
                } else {
                    8
                }
            }
            8 -> {
                when {
                    shouldOfferFinancialReserve(state) -> 9
                    LifeProtectionAdvisor.calculateRecommendation(state).isEligible -> 10
                    else -> 11
                }
            }
            9 -> {
                if (LifeProtectionAdvisor.calculateRecommendation(state).isEligible) 10 else 11
            }
            else -> (fromStep + 1).coerceAtMost(state.totalSteps)
        }
    }

    private fun previousStepBeforeStep(state: OnboardingFormState): Int {
        return when (state.step) {
            6 -> if (shouldShowCreditsStep(state)) 5 else 4
            11 -> {
                when {
                    LifeProtectionAdvisor.calculateRecommendation(state).isEligible -> 10
                    shouldOfferFinancialReserve(state) -> 9
                    !state.hasCapitalPreserveGoal -> 8
                    else -> 7
                }
            }
            10 -> {
                when {
                    shouldOfferFinancialReserve(state) -> 9
                    !state.hasCapitalPreserveGoal -> 8
                    else -> 7
                }
            }
            9 -> if (state.hasCapitalPreserveGoal) 7 else 8
            else -> (state.step - 1).coerceAtLeast(1)
        }
    }

    private fun transitionToStep(state: OnboardingFormState, targetStep: Int): OnboardingFormState {
        val stepped = state.copy(
            step = targetStep,
            errorMessage = null,
            showStep3IncomeError = false
        )
        return when (stepped.step) {
            7 -> initializeGoalFlowIfNeeded(stepped)
            9 -> initializeReserveIfNeeded(stepped)
            10 -> initializeLifeProtectionIfNeeded(stepped)
            else -> stepped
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
            state.goals.isNotEmpty() -> GoalFlowSubStep.CATALOG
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
                when {
                    state.firstName.isBlank() || state.lastName.isBlank() ->
                        "Укажите имя и фамилию"
                    state.gender != "male" && state.gender != "female" ->
                        "Укажите ваш пол"
                    else -> when (val validation = state.birthDateValidation) {
                        is BirthDateValidation.Valid -> null
                        is BirthDateValidation.Error -> validation.message
                        BirthDateValidation.Empty,
                        BirthDateValidation.Incomplete -> OnboardingFormatters.BIRTHDATE_ERROR_TYPO
                    }
                }
            }
            2 -> {
                when {
                    state.maritalStatus.isNullOrBlank() ->
                        "Выберите семейное положение"
                    state.children.any { child ->
                        OnboardingFormatters.validateChildBirthDate(
                            child.birthDateInput.ifBlank { child.birthDateIso.orEmpty() }
                        ) !is BirthDateValidation.Valid
                    } -> OnboardingFormatters.CHILD_BIRTHDATE_ERROR_REQUIRED
                    else -> null
                }
            }
            3 -> {
                if (state.avgMonthlyIncome <= 0.0) {
                    "Укажите ежемесячный доход, чтобы мы могли собрать план"
                } else {
                    null
                }
            }
            4 -> null
            5 -> {
                val incompleteCredit = state.credits.any { it.balance > 0.0 && it.monthlyPayment <= 0.0 }
                if (incompleteCredit) {
                    "Укажите ежемесячный платёж по кредиту или удалите карточку"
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
            11 -> {
                if (!RiskProfileAdvisor.isQuestionnaireComplete(state.questionnaire, state.questionnaireAnswers)) {
                    "Заполни риск-профиль полностью (ответьте на все 8 вопросов)"
                } else {
                    null
                }
            }
            else -> null
        }
    }

    fun submitFirstRun() {
        val state = _formState.value
        if (state.isSubmitting) return
        val stepError = validateStep(state)
        if (stepError != null) {
            _formState.update {
                it.copy(
                    errorMessage = stepError,
                    currentRiskQuestionIndex = if (it.step == 11) {
                        RiskProfileAdvisor.firstUnansweredIndex(it.questionnaire, it.questionnaireAnswers)
                    } else it.currentRiskQuestionIndex,
                    showRiskQuestionReview = if (it.step == 11) true else it.showRiskQuestionReview
                )
            }
            return
        }

        val effectiveBirthIso = OnboardingFormatters.parseDisplayOrIsoToIso(state.birthDateInput)
            ?: state.birthDateIso

        // Map expenses cleanly to spec enum categories (LOANS, HOUSING, CHILDREN, OTHER)
        val expensesList = buildList {
            if (state.expenseCredits > 0) add(ClientExpensePayload("LOANS", "Кредиты", state.expenseCredits))
            val housingTotal = state.expenseMortgage + state.expenseRent
            if (housingTotal > 0) {
                val housingLabel = when {
                    state.expenseMortgage > 0 && state.expenseRent > 0 -> "Ипотека и аренда"
                    state.expenseMortgage > 0 -> "Ипотека"
                    else -> "Аренда недвижимости"
                }
                add(ClientExpensePayload("HOUSING", housingLabel, housingTotal))
            }
            if (state.expenseChildrenEducation > 0) {
                add(ClientExpensePayload("CHILDREN", "Обучение детей", state.expenseChildrenEducation))
            }
            val otherTotal = state.expenseAlimony + state.expenseParentsSupport + state.expenseOther
            if (otherTotal > 0) {
                add(ClientExpensePayload("OTHER", "Другое (еда, транспорт, поддержка близких)", otherTotal))
            }
        }.takeIf { it.isNotEmpty() }

        val familyObligations = buildList {
            if (state.expenseCredits > 0) add(FamilyObligationPayload("loans", state.expenseCredits))
            if (state.expenseMortgage > 0) add(FamilyObligationPayload("mortgage", state.expenseMortgage))
            if (state.expenseRent > 0) add(FamilyObligationPayload("rent", state.expenseRent))
            if (state.expenseAlimony > 0) add(FamilyObligationPayload("alimony", state.expenseAlimony))
            if (state.expenseChildrenEducation > 0) add(FamilyObligationPayload("education", state.expenseChildrenEducation))
            if (state.expenseParentsSupport > 0) add(FamilyObligationPayload("elder_support", state.expenseParentsSupport))
            if (state.expenseOther > 0) add(FamilyObligationPayload("other", state.expenseOther))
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
                            type = "BROKERAGE",
                            name = "Инвестиции (брокерский счёт, ИИС, ПДС)",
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
            },
            familyObligations = familyObligations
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

        val effectiveReserveGoal = if (
            shouldOfferFinancialReserve(state) &&
            !state.reserveDeclined &&
            state.reserveAmount > 0.0
        ) {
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
            addAll(state.goals.map { g ->
                val resolvedTypeId = if (g.goalTypeId == 7 || g.goalTypeId == 5) {
                    g.goalTypeId
                } else {
                    RiskProfileAdvisor.resolveGoalTypeId(
                        category = g.goalCategory,
                        portfolioClasses = state.portfolioClasses,
                        fallbackId = g.goalTypeId
                    )
                }
                g.copy(goalTypeId = resolvedTypeId)
            })
            effectiveLifeProtectionGoal?.let { add(it) }
        }

        val effectiveClientIncome = state.avgMonthlyIncome.takeIf { it > 0.0 }
            ?: state.householdMonthlyIncome.takeIf { it > 0.0 }
            ?: 100_000.0

        fun buildGoalsPayload(riskThree: String, riskExtended: String): List<ClientGoalPayload> {
            return allDraftGoals.map { goal ->
                val isIncomeGoal = goal.goalTypeId == 1 || goal.goalTypeId == 2
                val isInvestmentGrowOnly = goal.goalTypeId == 3
                val isConservativeOnly = goal.goalTypeId == 7 || goal.goalTypeId == 5
                val payloadTarget = if (isInvestmentGrowOnly) {
                    null
                } else {
                    SmartGoalAdvisorEngine.effectiveTargetAmountForPayload(goal)
                }
                ClientGoalPayload(
                    goalTypeId = goal.goalTypeId,
                    name = goal.name.trim(),
                    targetAmount = payloadTarget,
                    desiredMonthlyIncome = if (isIncomeGoal) goal.targetAmount else null,
                    termMonths = goal.termMonths,
                    riskProfile = if (isConservativeOnly) "CONSERVATIVE" else riskThree,
                    riskProfileExtended = if (isConservativeOnly) "CONSERVATIVE" else riskExtended,
                    initialCapital = goal.initialCapital,
                    avgMonthlyIncome = effectiveClientIncome,
                    monthlyReplenishment = goal.monthlyReplenishment
                )
            }
        }

        val initialThreeRisk = RiskProfileAdvisor.foldToThreeLevels(
            state.evaluatedRiskResult?.riskProfile ?: state.selectedRiskExtended
        )
        val initialExtendedRisk = state.evaluatedRiskResult?.riskProfileExtended ?: state.selectedRiskExtended
        val versionId = state.questionnaire?.id ?: RiskProfileAdvisor.QUESTIONNAIRE_ID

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
                avgMonthlyIncome = effectiveClientIncome,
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
                riskQuestionnaireVersionId = versionId
            ),
            assets = assetsList,
            credits = creditsList,
            expenses = expensesList,
            goals = buildGoalsPayload(initialThreeRisk, initialExtendedRisk)
        )

        val profile = state.currentAgentProfile
        val role = profile?.role?.trim()?.lowercase()
        val isClientRole = role == "client" ||
            (profile != null && profile.agentId == null && role !in setOf("agent", "admin", "super_admin"))

        if (isLocalPreviewMode) {
            val newClientId = nextLocalClientId++
            val (localRiskDto, localRiskExp) = if (state.evaluatedRiskResult != null) {
                state.evaluatedRiskResult to (state.evaluatedRiskExplanation ?: state.evaluatedRiskResult.explanation)
            } else {
                RiskProfileAdvisor.evaluateLocalFallback(state, state.questionnaireAnswers, isGuestCapped = false)
            }
            val effectiveExt = localRiskDto.riskProfileExtended ?: state.selectedRiskExtended
            val effectiveThree = RiskProfileAdvisor.foldToThreeLevels(localRiskDto.riskProfile ?: effectiveExt)
            val annualYield = when (effectiveExt) {
                "CONSERVATIVE" -> 12.0
                "MODERATELY_CONSERVATIVE" -> 14.0
                "MODERATELY_AGGRESSIVE" -> 17.5
                "AGGRESSIVE" -> 18.7
                else -> 15.2
            }
            val portfolioTitle = when (effectiveExt) {
                "CONSERVATIVE" -> "Консервативный (ОФЗ + депозиты)"
                "MODERATELY_CONSERVATIVE" -> "Умеренно-консервативный (Облигации + дивиденды)"
                "MODERATELY_AGGRESSIVE" -> "Рост и дивиденды (Акции + ОФЗ)"
                "AGGRESSIVE" -> "Агрессивный рост капитала"
                else -> "Сбалансированный Family Office"
            }
            val monthlyRate = (annualYield / 100.0) / 12.0
            val calculatedGoals = allDraftGoals.mapIndexed { idx, goal ->
                val isConservativeOnly = goal.goalTypeId == 7 || goal.goalTypeId == 5
                val goalYield = if (isConservativeOnly) 12.0 else annualYield
                val goalMonthlyRate = (goalYield / 100.0) / 12.0
                val months = goal.termMonths.coerceAtLeast(1)
                val targetCap = if (goal.goalTypeId == 1 || goal.goalTypeId == 2) {
                    goal.targetAmount * 12.0 / (goalYield / 100.0).coerceAtLeast(0.05)
                } else {
                    SmartGoalAdvisorEngine.effectiveTargetAmountForPayload(goal, goalYield)
                }
                val fvInitial = goal.initialCapital * (1.0 + goalMonthlyRate).pow(months.toDouble())
                val remaining = (targetCap - fvInitial).coerceAtLeast(0.0)
                val annuityFactor = if (goalMonthlyRate > 0.0) {
                    ((1.0 + goalMonthlyRate).pow(months.toDouble()) - 1.0) / goalMonthlyRate
                } else {
                    months.toDouble()
                }
                val monthlyNeed = goal.monthlyReplenishment
                    ?: ((remaining / annuityFactor.coerceAtLeast(1.0)).roundToLong().toDouble())

                val initialGoalInstruments = buildLocalPreviewInstruments(
                    goalTypeId = goal.goalTypeId,
                    riskExtended = if (isConservativeOnly) "CONSERVATIVE" else effectiveExt,
                    baseAmount = goal.initialCapital,
                    isMonthly = false
                )
                val monthlyGoalInstruments = buildLocalPreviewInstruments(
                    goalTypeId = goal.goalTypeId,
                    riskExtended = if (isConservativeOnly) "CONSERVATIVE" else effectiveExt,
                    baseAmount = monthlyNeed,
                    isMonthly = true
                )

                CalculatedGoalResultDto(
                    goalId = idx + 1,
                    goalName = goal.name.trim(),
                    goalTypeId = goal.goalTypeId,
                    termMonths = months,
                    riskProfile = if (isConservativeOnly) "CONSERVATIVE" else effectiveThree,
                    riskProfileExtended = if (isConservativeOnly) "CONSERVATIVE" else effectiveExt,
                    summary = GoalCalculationSummary(
                        status = "OK",
                        initialCapital = goal.initialCapital,
                        monthlyReplenishment = monthlyNeed,
                        targetMonths = months,
                        projectedCapitalAtEnd = targetCap,
                        totalCapitalAtEnd = targetCap,
                        accumulationYieldPercent = goalYield,
                        portfolioYieldAnnual = goalYield
                    ),
                    financials = GoalFinancialsDto(
                        costInitial = goal.targetAmount,
                        costWithInflation = targetCap,
                        inflationAnnualPercent = 7.0,
                        initialCapital = goal.initialCapital,
                        capitalGap = 0.0,
                        recommendedReplenishment = monthlyNeed,
                        portfolioYieldAnnualPercent = goalYield
                    ),
                    details = GoalCalculationDetails(
                        portfolioId = idx + 1,
                        portfolioName = if (isConservativeOnly) "Консервативный резерв" else portfolioTitle,
                        initialInstruments = initialGoalInstruments,
                        monthlyInstruments = monthlyGoalInstruments
                    )
                )
            }
            val totalCap = calculatedGoals.sumOf { it.summary?.projectedCapitalAtEnd ?: 0.0 }
            val totalInitCap = calculatedGoals.sumOf { it.summary?.initialCapital ?: 0.0 }
            val totalMonthlyPlan = calculatedGoals.sumOf { it.summary?.monthlyReplenishment ?: 0.0 }
            val tempSummary = CalculationSummary(
                goalsCount = calculatedGoals.size,
                totalCapital = totalCap
            )
            val consolidatedInit = com.example.ui.dashboard.PortfolioAnalytics.buildConsolidatedInitialAllocation(
                tempSummary,
                calculatedGoals
            )
            val consolidatedMonthly = com.example.ui.dashboard.PortfolioAnalytics.buildConsolidatedMonthlyAllocation(
                tempSummary,
                calculatedGoals
            )
            val taxBenefit = if (state.enableChildrenTaxDeduction && state.children.isNotEmpty()) {
                state.children.size * 18_200.0
            } else {
                0.0
            }
            val mergedRiskDto = localRiskDto.copy(explanation = localRiskDto.explanation ?: localRiskExp)
            val localResult = FirstRunResponse(
                clientId = newClientId,
                calculation = CalculationResponse(
                    summary = CalculationSummary(
                        goalsCount = calculatedGoals.size,
                        totalCapital = totalCap,
                        totalStateBenefit = taxBenefit,
                        consolidatedPortfolio = com.example.data.model.ConsolidatedPortfolioDto(
                            totalInitialCapital = totalInitCap,
                            totalMonthlyReplenishment = totalMonthlyPlan,
                            assetsAllocation = consolidatedInit,
                            cashFlowAllocation = consolidatedMonthly
                        )
                    ),
                    goals = calculatedGoals
                ),
                riskProfileResult = mergedRiskDto,
                riskProfileExplanation = localRiskExp
            )
            val localDashboard = buildDashboardFromSubmission(
                clientId = newClientId,
                state = state.copy(
                    selectedRiskProfile = effectiveThree,
                    selectedRiskExtended = effectiveExt,
                    evaluatedRiskResult = mergedRiskDto,
                    evaluatedRiskExplanation = localRiskExp
                ),
                request = request,
                calculation = localResult.calculation,
                overrideRiskResult = mergedRiskDto,
                overrideRiskExplanation = localRiskExp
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
                    lastRebalanceAt = nowUtcIso(),
                    createdAt = nowUtcIso(),
                    updatedAt = nowUtcIso(),
                    maritalStatus = state.maritalStatus,
                    parsedSummaryGoalsCount = calculatedGoals.size,
                    parsedSummaryTotalCapital = totalCap,
                    riskProfileResult = mergedRiskDto
                )
            )
            recordLatestPlanActivity(
                clientId = newClientId,
                calculation = localDashboard.calculation,
                isRecalculation = false
            )
            lastSubmittedFirstRunRequest = request
            val initialWizard = attachPostCalcBalancerIfNeeded(
                dashboard = localDashboard,
                wizard = ReviewWizardCalculator.buildInitialState(
                    dashboard = localDashboard,
                    calculation = localDashboard.calculation,
                    autoOpen = true
                )
            )
            if (initialWizard.isActive) {
                PfpAnalyticsTracker.trackWizardStarted(
                    stepsCount = initialWizard.activePyramidSteps.size,
                    goalsCount = calculatedGoals.size
                )
            }
            _dashboardState.value = DashboardUiState(
                isOpen = true,
                openedFromFirstRun = true,
                clientId = newClientId,
                dashboard = localDashboard,
                reviewWizard = initialWizard
            )
            _formState.update { current ->
                current.copy(
                    isSubmitting = false,
                    firstRunResult = localResult,
                    evaluatedRiskResult = mergedRiskDto,
                    evaluatedRiskExplanation = localRiskExp,
                    selectedRiskProfile = effectiveThree,
                    selectedRiskExtended = effectiveExt,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            val minCalculationDurationMs = randomCalculationMinimumDurationMs()
            val startedAtMs = System.currentTimeMillis()
            _formState.update {
                it.copy(
                    isSubmitting = true,
                    submittingDurationMs = minCalculationDurationMs,
                    errorMessage = null
                )
            }
            when (
                val res = repository.submitFirstRun(
                    request = request,
                    isClientRole = isClientRole,
                    knownClientId = profile?.clientId
                )
            ) {
                is ApiResult.Success -> {
                    var finalResponse = res.data
                    val createdClientId = finalResponse.clientId ?: profile?.clientId
                    var serverRiskDto: RiskProfileResultDto? = finalResponse.riskProfileResult
                        ?: state.evaluatedRiskResult
                    var serverRiskExp: RiskProfileExplanationDto? = finalResponse.riskProfileExplanation
                        ?: serverRiskDto?.explanation
                        ?: state.evaluatedRiskExplanation

                    // Step 4-5 from live cabinet spec §6: save answers on the client_id so server computes
                    // uncapped risk_profile_result (using full client capacity) + risk_profile_explanation.
                    if (state.questionnaireAnswers.isNotEmpty() && (createdClientId != null || isClientRole)) {
                        val saveRes = repository.saveRiskProfileAnswers(
                            clientId = if (isClientRole) null else createdClientId,
                            answers = state.questionnaireAnswers,
                            versionId = versionId
                        )
                        if (saveRes is ApiResult.Success) {
                            val savedBody = saveRes.data
                            val fetchedExp = savedBody.riskProfileExplanation
                                ?: savedBody.riskProfileResult?.explanation
                            val fetchedRisk = savedBody.riskProfileResult?.let { dto ->
                                if (dto.explanation == null && fetchedExp != null) {
                                    dto.copy(explanation = fetchedExp)
                                } else dto
                            }
                            if (fetchedRisk != null) {
                                serverRiskDto = fetchedRisk
                                serverRiskExp = fetchedExp ?: fetchedRisk.explanation
                            } else if (fetchedExp != null) {
                                serverRiskExp = fetchedExp
                            }
                        }
                    }

                    // If server computed a different uncapped risk profile than guest evaluate sent,
                    // update goals & recalculate so portfolios/yields reflect the authoritative profile.
                    val finalExtended = serverRiskDto?.riskProfileExtended
                        ?: serverRiskDto?.riskProfile
                        ?: initialExtendedRisk
                    val finalThree = RiskProfileAdvisor.foldToThreeLevels(
                        serverRiskDto?.riskProfile ?: finalExtended
                    )
                    val nonReserveGoalChanged = finalResponse.calculation?.goals.orEmpty().any { g ->
                        g.goalTypeId != 7 && g.goalTypeId != 5 &&
                            (!g.riskProfile.equals(finalThree, ignoreCase = true) ||
                                (!g.riskProfileExtended.isNullOrBlank() &&
                                    !g.riskProfileExtended.equals(finalExtended, ignoreCase = true)))
                    }
                    val extendedChanged = !finalExtended.equals(initialExtendedRisk, ignoreCase = true)
                    var authoritativeRequest = request
                    if ((finalThree != initialThreeRisk || extendedChanged || nonReserveGoalChanged) &&
                        !isClientRole && !request.client.email.isNullOrBlank()
                    ) {
                        val updatedReq = request.copy(goals = buildGoalsPayload(finalThree, finalExtended))
                        val recalcRes = repository.submitFirstRun(
                            request = updatedReq,
                            isClientRole = false,
                            knownClientId = createdClientId
                        )
                        if (recalcRes is ApiResult.Success) {
                            finalResponse = recalcRes.data
                            authoritativeRequest = updatedReq
                        }
                    }

                    lastSubmittedFirstRunRequest = authoritativeRequest

                    val enrichedFirstRun = finalResponse.copy(
                        riskProfileResult = serverRiskDto,
                        riskProfileExplanation = serverRiskExp
                    )

                    val builtDashboard = buildDashboardFromSubmission(
                        clientId = createdClientId ?: 0,
                        state = state.copy(
                            selectedRiskProfile = finalThree,
                            selectedRiskExtended = finalExtended,
                            evaluatedRiskResult = serverRiskDto,
                            evaluatedRiskExplanation = serverRiskExp
                        ),
                        request = authoritativeRequest,
                        calculation = enrichedFirstRun.calculation,
                        overrideRiskResult = serverRiskDto,
                        overrideRiskExplanation = serverRiskExp,
                        rawDebugExchange = enrichedFirstRun.rawDebugExchange
                    )
                    val initialWizard = attachPostCalcBalancerIfNeeded(
                        dashboard = builtDashboard,
                        wizard = ReviewWizardCalculator.buildInitialState(
                            dashboard = builtDashboard,
                            calculation = builtDashboard.calculation,
                            autoOpen = true
                        )
                    )
                    if (initialWizard.isActive) {
                        PfpAnalyticsTracker.trackWizardStarted(
                            stepsCount = initialWizard.activePyramidSteps.size,
                            goalsCount = builtDashboard.calculation?.goals?.size ?: 0
                        )
                    }
                    val elapsedMs = System.currentTimeMillis() - startedAtMs
                    val remainingMs = (minCalculationDurationMs - elapsedMs).coerceAtLeast(0L)
                    if (remainingMs > 0L) {
                        delay(remainingMs)
                    }

                    _dashboardState.value = DashboardUiState(
                        isOpen = true,
                        openedFromFirstRun = true,
                        clientId = createdClientId,
                        dashboard = builtDashboard,
                        reviewWizard = initialWizard
                    )
                    recordLatestPlanActivity(
                        clientId = createdClientId ?: 0,
                        calculation = builtDashboard.calculation,
                        isRecalculation = false
                    )
                    evaluateAndRunPlanLifecycleIfNeeded(
                        dashboard = builtDashboard,
                        openedFromFirstRun = true
                    )
                    _formState.update { current ->
                        val updatedProfile = if (createdClientId != null &&
                            createdClientId > 0 &&
                            current.currentAgentProfile != null &&
                            (isClientRole || current.currentAgentProfile.clientId == null)
                        ) {
                            current.currentAgentProfile.copy(clientId = createdClientId)
                        } else {
                            current.currentAgentProfile
                        }
                        current.copy(
                            isSubmitting = false,
                            firstRunResult = enrichedFirstRun,
                            evaluatedRiskResult = serverRiskDto,
                            evaluatedRiskExplanation = serverRiskExp,
                            selectedRiskProfile = finalThree,
                            selectedRiskExtended = finalExtended,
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
        refreshWorkspace(autoOpenLatestPlan = true)
    }

    // ==================== DASHBOARD & REPORTS ====================

    fun openClientDashboard(clientRow: AgentClientRow, openedAutoForClient: Boolean = false) {
        lastSubmittedFirstRunRequest = null
        if (isLocalPreviewMode) {
            val localDash = localPreviewDashboards[clientRow.id]
                ?: PfpDashboardParser.parseClientDashboardJson("{}", clientRow)
            _dashboardState.value = DashboardUiState(
                isOpen = true,
                openedFromFirstRun = false,
                openedAutoForClient = openedAutoForClient,
                clientId = clientRow.id,
                dashboard = localDash,
                reviewWizard = localDash?.let {
                    ReviewWizardCalculator.buildInitialState(
                        dashboard = it,
                        calculation = it.calculation,
                        autoOpen = false
                    )
                } ?: ReviewWizardState()
            )
            if (localDash != null) {
                evaluateAndRunPlanLifecycleIfNeeded(
                    dashboard = localDash,
                    openedFromFirstRun = false
                )
            }
            return
        }

        val immediateDashboard = ClientDashboardData(
            clientId = clientRow.id,
            displayName = clientRow.displayName,
            firstName = clientRow.firstName,
            lastName = clientRow.lastName,
            middleName = clientRow.middleName,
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
            dashboard = immediateDashboard,
            reviewWizard = ReviewWizardCalculator.buildInitialState(
                dashboard = immediateDashboard,
                calculation = immediateDashboard.calculation,
                autoOpen = false
            )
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
                    var enrichedDashboard = if (isClientRole && profile != null) {
                        res.data.copy(
                            firstName = res.data.firstName?.takeIf { it.isNotBlank() }
                                ?: profile.firstName?.takeIf { it.isNotBlank() },
                            lastName = res.data.lastName?.takeIf { it.isNotBlank() }
                                ?: profile.lastName?.takeIf { it.isNotBlank() },
                            middleName = res.data.middleName?.takeIf { it.isNotBlank() }
                                ?: profile.middleName?.takeIf { it.isNotBlank() }
                        )
                    } else {
                        res.data
                    }
                    val storedRecalc = sessionPreferences.getRecalculatedPlanSnapshot(clientRow.id)
                    if (storedRecalc != null) {
                        val serverLatestTimestamp = latestTimestampOf(
                            clientRow.lastRebalanceAt,
                            clientRow.planGeneratedAt,
                            enrichedDashboard.lastRebalanceAt,
                            enrichedDashboard.calculation?.generatedAt
                        )
                        if (isTimestampNewer(storedRecalc.savedAtIso, serverLatestTimestamp)) {
                            val restoredCalc = repository.deserializeCalculation(storedRecalc.calculationJson)
                            if (restoredCalc != null && restoredCalc.goals.isNotEmpty()) {
                                enrichedDashboard = enrichedDashboard.copy(
                                    calculation = restoredCalc.copy(
                                        generatedAt = restoredCalc.generatedAt ?: storedRecalc.savedAtIso
                                    ),
                                    lastRebalanceAt = storedRecalc.savedAtIso
                                )
                            }
                        }
                    }
                    _dashboardState.update { current ->
                        if (current.clientId == clientRow.id && current.isOpen) {
                            val builtWizard = ReviewWizardCalculator.buildInitialState(
                                dashboard = enrichedDashboard,
                                calculation = enrichedDashboard.calculation,
                                autoOpen = false
                            )
                            current.copy(
                                isLoading = false,
                                dashboard = enrichedDashboard,
                                reviewWizard = builtWizard.copy(
                                    selectedProductIds = current.reviewWizard.selectedProductIds
                                        .ifEmpty { builtWizard.selectedProductIds },
                                    submittedCheckoutIds = current.reviewWizard.submittedCheckoutIds
                                ),
                                errorMessage = null
                            )
                        } else current
                    }
                    if (_dashboardState.value.clientId == clientRow.id && _dashboardState.value.isOpen) {
                        evaluateAndRunPlanLifecycleIfNeeded(
                            dashboard = enrichedDashboard,
                            openedFromFirstRun = false
                        )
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
                    var enrichedDashboard = if (isClientRole && profile != null) {
                        res.data.copy(
                            firstName = res.data.firstName?.takeIf { it.isNotBlank() }
                                ?: profile.firstName?.takeIf { it.isNotBlank() },
                            lastName = res.data.lastName?.takeIf { it.isNotBlank() }
                                ?: profile.lastName?.takeIf { it.isNotBlank() },
                            middleName = res.data.middleName?.takeIf { it.isNotBlank() }
                                ?: profile.middleName?.takeIf { it.isNotBlank() }
                        )
                    } else {
                        res.data
                    }
                    val storedRecalc = sessionPreferences.getRecalculatedPlanSnapshot(clientId)
                    if (storedRecalc != null) {
                        val serverLatestTimestamp = latestTimestampOf(
                            enrichedDashboard.lastRebalanceAt,
                            enrichedDashboard.calculation?.generatedAt
                        )
                        if (isTimestampNewer(storedRecalc.savedAtIso, serverLatestTimestamp)) {
                            val restoredCalc = repository.deserializeCalculation(storedRecalc.calculationJson)
                            if (restoredCalc != null && restoredCalc.goals.isNotEmpty()) {
                                enrichedDashboard = enrichedDashboard.copy(
                                    calculation = restoredCalc.copy(
                                        generatedAt = restoredCalc.generatedAt ?: storedRecalc.savedAtIso
                                    ),
                                    lastRebalanceAt = storedRecalc.savedAtIso
                                )
                            }
                        }
                    }
                    _dashboardState.update { state ->
                        val refreshedWizard = ReviewWizardCalculator.buildInitialState(
                            dashboard = enrichedDashboard,
                            calculation = enrichedDashboard.calculation,
                            autoOpen = state.reviewWizard.isActive
                        )
                        state.copy(
                            isLoading = false,
                            dashboard = enrichedDashboard,
                            reviewWizard = refreshedWizard.copy(
                                currentStep = if (state.reviewWizard.isActive) {
                                    state.reviewWizard.currentStep
                                } else {
                                    ReviewWizardStep.INTRO
                                },
                                selectedProductIds = state.reviewWizard.selectedProductIds
                                    .ifEmpty { refreshedWizard.selectedProductIds },
                                submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds
                            ),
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

    // ==================== REVIEW & TUNE WIZARD + PARTNER SHOWCASE ====================

    fun launchReviewWizard() {
        val current = _dashboardState.value
        val dash = current.dashboard ?: return
        val existingWizard = current.reviewWizard
        val wizardToOpen = if (existingWizard.activePyramidSteps.isNotEmpty()) {
            existingWizard.copy(
                isActive = true,
                currentStep = ReviewWizardStep.INTRO,
                syncNotice = null
            )
        } else {
            ReviewWizardCalculator.buildInitialState(
                dashboard = dash,
                calculation = dash.calculation,
                autoOpen = true
            )
        }
        if (!wizardToOpen.isActive) return
        PfpAnalyticsTracker.trackWizardStarted(
            stepsCount = wizardToOpen.activePyramidSteps.size,
            goalsCount = dash.calculation?.goals?.size ?: 0
        )
        _dashboardState.update { it.copy(reviewWizard = wizardToOpen) }
    }

    fun startReviewWizardSteps() {
        _dashboardState.update { state ->
            PfpAnalyticsTracker.trackStepCompleted(
                stepName = ReviewWizardStep.INTRO.analyticsKey,
                wasModified = false
            )
            state.copy(
                reviewWizard = state.reviewWizard.startPresentation()
            )
        }
    }

    fun skipReviewWizardToDashboard() {
        val fromStep = _dashboardState.value.reviewWizard.currentStep.analyticsKey
        PfpAnalyticsTracker.trackWizardSkipped(fromStep)
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    isActive = false,
                    syncNotice = null
                )
            )
        }
    }

    fun updateReviewDraft(updatedDraft: GoalTuningDraft) {
        _dashboardState.update { state ->
            val nextDrafts = state.reviewWizard.draftsByStep + (updatedDraft.step to updatedDraft)
            val updatedDash = state.dashboard?.let { dash ->
                val recalc = ReviewWizardCalculator.applyDraftsToCalculation(dash.calculation, nextDrafts)
                dash.copy(calculation = recalc)
            }
            if (isLocalPreviewMode && updatedDash != null) {
                localPreviewDashboards[updatedDash.clientId] = updatedDash
            }
            state.copy(
                dashboard = updatedDash,
                reviewWizard = state.reviewWizard.copy(
                    draftsByStep = nextDrafts,
                    syncNotice = null
                )
            )
        }
    }

    fun selectReserveInstrumentChoice(choice: ReserveInstrumentChoice) {
        val currentDraft = _dashboardState.value.reviewWizard.draftsByStep[ReviewWizardStep.RESERVE]
        val nextDraft = currentDraft?.copy(reserveChoice = choice, modified = true)
        val addId = if (choice == ReserveInstrumentChoice.DEPOSIT) {
            ReviewWizardCalculator.PRODUCT_RESERVE_DEPOSIT
        } else {
            ReviewWizardCalculator.PRODUCT_RESERVE_FINAM_MM
        }
        val removeId = if (choice == ReserveInstrumentChoice.DEPOSIT) {
            ReviewWizardCalculator.PRODUCT_RESERVE_FINAM_MM
        } else {
            ReviewWizardCalculator.PRODUCT_RESERVE_DEPOSIT
        }
        val providerCode = if (choice == ReserveInstrumentChoice.DEPOSIT) "deposit" else "finam"
        PfpAnalyticsTracker.trackProductSelected(
            provider = providerCode,
            productId = addId,
            amount = currentDraft?.initialCapital ?: 0.0,
            selected = true
        )
        _dashboardState.update { state ->
            val nextDrafts = if (nextDraft != null) {
                state.reviewWizard.draftsByStep + (ReviewWizardStep.RESERVE to nextDraft)
            } else {
                state.reviewWizard.draftsByStep
            }
            val nextSelected = (state.reviewWizard.selectedProductIds - removeId) + addId
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    draftsByStep = nextDrafts,
                    selectedProductIds = nextSelected
                )
            )
        }
    }

    fun togglePartnerProduct(offer: PartnerProductOffer) {
        val currentlySelected = offer.id in _dashboardState.value.reviewWizard.selectedProductIds
        val nextSelected = !currentlySelected
        PfpAnalyticsTracker.trackProductSelected(
            provider = offer.provider.code,
            productId = offer.id,
            amount = offer.amount,
            selected = nextSelected
        )
        _dashboardState.update { state ->
            val updatedSet = if (nextSelected) {
                state.reviewWizard.selectedProductIds + offer.id
            } else {
                state.reviewWizard.selectedProductIds - offer.id
            }
            state.copy(
                reviewWizard = state.reviewWizard.copy(selectedProductIds = updatedSet)
            )
        }
    }

    fun nextReviewWizardStep() {
        val currentState = _dashboardState.value
        val wizard = currentState.reviewWizard
        val currentStep = wizard.currentStep
        val currentDraft = wizard.currentPresentationGoal?.draft ?: wizard.draftsByStep[currentStep]
        val nextWizard = wizard.advanceToNext() ?: return

        PfpAnalyticsTracker.trackStepCompleted(
            stepName = wizard.currentFlowKey,
            wasModified = currentDraft?.modified == true
        )

        val shouldSync = currentDraft?.modified == true ||
            (nextWizard.currentStep == ReviewWizardStep.FINAL && wizard.draftsByStep.values.any { it.modified })

        _dashboardState.update { state ->
            state.copy(
                reviewWizard = nextWizard.copy(
                    syncNotice = if (shouldSync && !isLocalPreviewMode) {
                        "Сохраняем обновлённые параметры плана..."
                    } else {
                        null
                    }
                )
            )
        }

        if (shouldSync) {
            syncModifiedDraftsToBackend()
        }
        if (nextWizard.currentStep == ReviewWizardStep.FINAL ||
            nextWizard.currentStep == ReviewWizardStep.ACTION_STEPS
        ) {
            loadAutofollowStrategiesFromHtmlIfNeeded()
        }
    }

    fun loadAutofollowStrategiesFromHtmlIfNeeded() {
        val state = _dashboardState.value
        val wizard = state.reviewWizard
        if (wizard.autofollowHtmlLoaded || wizard.isLoadingAutofollowHtml) return

        // Reuse already downloaded HTML report if present
        val cachedHtml = state.report.htmlContent
        if (!cachedHtml.isNullOrBlank()) {
            val parsed = com.example.ui.dashboard.review.ReportHtmlStrategyParser.parseAutofollowStrategies(cachedHtml)
            _dashboardState.update { current ->
                current.copy(
                    reviewWizard = current.reviewWizard.copy(
                        autofollowStrategies = parsed,
                        isLoadingAutofollowHtml = false,
                        autofollowHtmlLoaded = true
                    )
                )
            }
            return
        }

        val dash = state.dashboard ?: return
        val clientId = state.clientId ?: dash.clientId
        if (isLocalPreviewMode || clientId <= 0) {
            _dashboardState.update { current ->
                current.copy(
                    reviewWizard = current.reviewWizard.copy(
                        isLoadingAutofollowHtml = false,
                        autofollowHtmlLoaded = true
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _dashboardState.update { current ->
                current.copy(
                    reviewWizard = current.reviewWizard.copy(isLoadingAutofollowHtml = true)
                )
            }
            val isClientRole = isCurrentUserClientRole(_formState.value.currentAgentProfile)
            when (
                val res = repository.fetchReportHtml(
                    clientId = clientId,
                    includeCover = false,
                    includeSummary = true,
                    isClientRole = isClientRole
                )
            ) {
                is ApiResult.Success -> {
                    val parsed = com.example.ui.dashboard.review.ReportHtmlStrategyParser.parseAutofollowStrategies(
                        res.data.html
                    )
                    _dashboardState.update { current ->
                        current.copy(
                            report = current.report.copy(
                                htmlContent = current.report.htmlContent ?: res.data.html,
                                htmlBaseUrl = current.report.htmlBaseUrl ?: res.data.baseUrl
                            ),
                            reviewWizard = current.reviewWizard.copy(
                                autofollowStrategies = parsed,
                                isLoadingAutofollowHtml = false,
                                autofollowHtmlLoaded = true
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    _dashboardState.update { current ->
                        current.copy(
                            reviewWizard = current.reviewWizard.copy(
                                isLoadingAutofollowHtml = false,
                                autofollowHtmlLoaded = true
                            )
                        )
                    }
                }
            }
        }
    }

    fun openDepositAgentFromWizard() {
        _dashboardState.update { state ->
            state.copy(
                selectedTab = DashboardBottomTab.MORE,
                activeMoreSubScreen = MoreSubScreen.DEPOSITS,
                reviewWizard = state.reviewWizard.copy(
                    isActive = false,
                    checkoutOffer = null
                )
            )
        }
    }

    fun previousReviewWizardStep() {
        val prevWizard = _dashboardState.value.reviewWizard.stepBack() ?: return
        _dashboardState.update { state ->
            state.copy(reviewWizard = prevWizard)
        }
    }

    fun downloadPdfFromWizard(source: String) {
        PfpAnalyticsTracker.trackPdfDownloaded(source)
        openPdfReport()
    }

    fun openPartnerCheckout(offer: PartnerProductOffer) {
        PfpAnalyticsTracker.trackProductCheckoutClicked(
            provider = offer.provider.code,
            productId = offer.id,
            amount = offer.amount
        )
        _dashboardState.update { state ->
            state.copy(
                checkoutDispatch = PartnerCheckoutDispatchState(),
                reviewWizard = state.reviewWizard.copy(checkoutOffer = offer)
            )
        }
    }

    fun confirmPartnerCheckout(offer: PartnerProductOffer) {
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    selectedProductIds = state.reviewWizard.selectedProductIds + offer.id,
                    submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds + offer.id
                )
            )
        }
    }

    fun dismissPartnerCheckout() {
        _dashboardState.update { state ->
            state.copy(
                checkoutDispatch = PartnerCheckoutDispatchState(),
                reviewWizard = state.reviewWizard.copy(checkoutOffer = null)
            )
        }
    }

    fun sendPartnerOfferEmail(offer: PartnerProductOffer) {
        val current = _dashboardState.value
        val dash = current.dashboard ?: return
        val clientId = current.clientId ?: dash.clientId
        val clientEmail = dash.email?.trim()
        val profile = _formState.value.currentAgentProfile

        if (clientEmail.isNullOrBlank()) {
            _dashboardState.update {
                it.copy(
                    checkoutDispatch = it.checkoutDispatch.copy(
                        isSendingEmail = false,
                        errorMessage = "У клиента не указан email для отправки реферальной ссылки"
                    )
                )
            }
            return
        }

        if (isLocalPreviewMode || clientId <= 0) {
            val resolved = PartnerReferralLinkBuilder.buildOfferReferralLink(offer, profile)
            _dashboardState.update { state ->
                state.copy(
                    checkoutDispatch = PartnerCheckoutDispatchState(
                        isSendingEmail = false,
                        sentEmailMessage = "Реферальная ссылка подготовлена для $clientEmail (демо-режим)",
                        serverTrackedUrl = resolved.url
                    ),
                    reviewWizard = state.reviewWizard.copy(
                        selectedProductIds = state.reviewWizard.selectedProductIds + offer.id,
                        submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds + offer.id
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    checkoutDispatch = PartnerCheckoutDispatchState(isSendingEmail = true)
                )
            }

            when (offer.provider) {
                PartnerProvider.FINAM -> {
                    when (
                        val res = repository.sendBrokerAccountEmail(
                            clientId = clientId,
                            shortDescription = offer.subtitle
                        )
                    ) {
                        is ApiResult.Success -> {
                            val sentTo = res.data.clientEmail ?: clientEmail
                            _dashboardState.update { state ->
                                state.copy(
                                    checkoutDispatch = PartnerCheckoutDispatchState(
                                        isSendingEmail = false,
                                        sentEmailMessage = "Письмо с реферальной ссылкой Финам отправлено на $sentTo",
                                        serverTrackedUrl = res.data.openUrl,
                                        promoBonusUrl = res.data.promoUrls?.bonus,
                                        promoTransferUrl = res.data.promoUrls?.transfer
                                    ),
                                    reviewWizard = state.reviewWizard.copy(
                                        selectedProductIds = state.reviewWizard.selectedProductIds + offer.id,
                                        submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds + offer.id
                                    )
                                )
                            }
                        }
                        is ApiResult.Error -> {
                            _dashboardState.update {
                                it.copy(
                                    checkoutDispatch = it.checkoutDispatch.copy(
                                        isSendingEmail = false,
                                        errorMessage = res.message
                                    )
                                )
                            }
                        }
                    }
                }
                PartnerProvider.SBER_LIFE -> {
                    when (
                        val res = repository.sendLifeInsuranceEmail(
                            clientId = clientId,
                            shortDescription = offer.subtitle
                        )
                    ) {
                        is ApiResult.Success -> {
                            val sentTo = res.data.clientEmail ?: clientEmail
                            _dashboardState.update { state ->
                                state.copy(
                                    checkoutDispatch = PartnerCheckoutDispatchState(
                                        isSendingEmail = false,
                                        sentEmailMessage = "Письмо «Оформить НСЖ» со ссылкой отправлено на $sentTo",
                                        serverTrackedUrl = res.data.offerUrl
                                    ),
                                    reviewWizard = state.reviewWizard.copy(
                                        selectedProductIds = state.reviewWizard.selectedProductIds + offer.id,
                                        submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds + offer.id
                                    )
                                )
                            }
                        }
                        is ApiResult.Error -> {
                            _dashboardState.update {
                                it.copy(
                                    checkoutDispatch = it.checkoutDispatch.copy(
                                        isSendingEmail = false,
                                        errorMessage = res.message
                                    )
                                )
                            }
                        }
                    }
                }
                else -> {
                    _dashboardState.update {
                        it.copy(
                            checkoutDispatch = PartnerCheckoutDispatchState(
                                isSendingEmail = false,
                                errorMessage = "Для этого партнёра используйте кнопки «Открыть» или «Копировать» выше"
                            )
                        )
                    }
                }
            }
        }
    }

    fun finishReviewWizardToDashboard() {
        PfpAnalyticsTracker.trackStepCompleted(
            stepName = ReviewWizardStep.ACTION_STEPS.analyticsKey,
            wasModified = _dashboardState.value.reviewWizard.draftsByStep.values.any { it.modified }
        )
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    isActive = false,
                    syncNotice = null
                )
            )
        }
    }

    fun openBudgetBalancer() {
        val currentState = _dashboardState.value
        val dashboard = currentState.dashboard ?: return
        val calculation = dashboard.calculation ?: return
        val wizard = currentState.reviewWizard

        val overview = PresentationInsightsEngine.computePlanMonthlyOverview(
            dashboard = dashboard,
            calculation = calculation,
            wizardState = wizard
        )
        val assessment = PlanBudgetBalancerEngine.assess(
            overview = overview,
            dashboard = dashboard,
            calculation = calculation
        )
        if (!assessment.canOfferBalancer) return

        budgetBalancerJob?.cancel()
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    budgetBalancer = BudgetBalancerUiState(
                        isOpen = true,
                        assessment = assessment,
                        isLoading = true,
                        isApplying = false,
                        applyingScenarioId = null,
                        errorMessage = null,
                        scenarios = emptyList()
                    )
                )
            )
        }

        budgetBalancerJob = viewModelScope.launch {
            val allMetas = PlanBudgetBalancerEngine.extractGoalMetas(dashboard, calculation)
            val proposals = PlanBudgetBalancerEngine.buildCandidateProposals(
                assessment = assessment,
                dashboard = dashboard,
                calculation = calculation
            )
            if (proposals.isEmpty()) {
                _dashboardState.update { state ->
                    state.copy(
                        reviewWizard = state.reviewWizard.copy(
                            budgetBalancer = state.reviewWizard.budgetBalancer.copy(
                                isLoading = false,
                                scenarios = emptyList()
                            )
                        )
                    )
                }
                return@launch
            }

            val outcomes = coroutineScope {
                proposals.map { proposal ->
                    async {
                        evaluateBalancerProposal(
                            proposal = proposal,
                            assessment = assessment,
                            dashboard = dashboard,
                            calculation = calculation,
                            allMetas = allMetas
                        )
                    }
                }.awaitAll()
            }

            val rawScenarios = outcomes.mapNotNull { it.first }
            val firstError = outcomes.firstNotNullOfOrNull { it.second }

            val finalizedScenarios = rawScenarios.let { list ->
                if (list.isNotEmpty() && list.none { it.recommended }) {
                    listOf(list.first().copy(recommended = true)) + list.drop(1)
                } else {
                    list
                }
            }

            _dashboardState.update { state ->
                if (!state.reviewWizard.budgetBalancer.isOpen) return@update state
                state.copy(
                    reviewWizard = state.reviewWizard.copy(
                        budgetBalancer = state.reviewWizard.budgetBalancer.copy(
                            isLoading = false,
                            scenarios = finalizedScenarios,
                            errorMessage = if (finalizedScenarios.isEmpty()) firstError else null
                        )
                    )
                )
            }
        }
    }

    fun retryBudgetBalancer() {
        openBudgetBalancer()
    }

    fun dismissBudgetBalancer() {
        if (_dashboardState.value.reviewWizard.budgetBalancer.isApplying) return
        budgetBalancerJob?.cancel()
        budgetBalancerJob = null
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    budgetBalancer = BudgetBalancerUiState(isOpen = false)
                )
            )
        }
    }

    fun applyBudgetBalancerScenario(scenario: BudgetBalancerScenario) {
        val currentState = _dashboardState.value
        val dashboard = currentState.dashboard ?: return
        val calculation = dashboard.calculation ?: return
        if (currentState.reviewWizard.budgetBalancer.isApplying) return

        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    budgetBalancer = state.reviewWizard.budgetBalancer.copy(
                        isApplying = true,
                        applyingScenarioId = scenario.id,
                        errorMessage = null
                    )
                )
            )
        }

        if (isLocalPreviewMode) {
            var localCalc = calculation
            for (diff in scenario.diffs) {
                val submission = GoalEditSubmission(
                    goalIndex = diff.goalIndex ?: localCalc.goals.size,
                    goalId = diff.goalId,
                    goalTypeId = diff.goalTypeId,
                    name = diff.updatedPayload.name,
                    initialCapital = diff.updatedPayload.initialCapital,
                    targetAmount = diff.updatedPayload.targetAmount,
                    desiredMonthlyIncome = diff.updatedPayload.desiredMonthlyIncome,
                    termMonths = diff.updatedPayload.termMonths,
                    monthlyReplenishment = diff.updatedPayload.monthlyReplenishment,
                    monthlyReplenishmentManuallyEdited = diff.isReserveGoal || diff.isInvestmentGrowthGoal,
                    riskProfile = diff.updatedPayload.riskProfile,
                    riskProfileExtended = diff.updatedPayload.riskProfileExtended
                )
                localCalc = if (diff.isNewGoal) {
                    GoalEditHelper.applyLocalPreviewAddGoal(localCalc, submission)
                } else {
                    GoalEditHelper.applyLocalPreviewRecalculation(localCalc, submission)
                }
            }
            applyBalancedPlanToWizardAndDashboard(localCalc, scenario)
            return
        }

        val profile = _formState.value.currentAgentProfile
        val isClientRole = isCurrentUserClientRole(profile)

        viewModelScope.launch {
            var finalResult: ApiResult<CalculationResponse>? = null

            if (isClientRole) {
                var needsFullFallback = false
                for (diff in scenario.diffs) {
                    val stepResult = when {
                        diff.isNewGoal -> repository.addMyPlanGoal(diff.updatedPayload)
                        diff.goalId != null -> repository.recalculateGoal(
                            goalId = diff.goalId,
                            goal = diff.updatedPayload
                        )
                        else -> {
                            needsFullFallback = true
                            break
                        }
                    }
                    when (stepResult) {
                        is ApiResult.Success -> {
                            finalResult = stepResult
                        }
                        is ApiResult.Error -> {
                            if (stepResult.code == 404 || stepResult.code == 405) {
                                needsFullFallback = true
                                break
                            } else {
                                finalResult = stepResult
                                break
                            }
                        }
                    }
                }
                if (needsFullFallback) {
                    finalResult = executePersistentClientFallback(scenario.fullRequestWithLife)
                }
            } else {
                finalResult = repository.calculateClientPlan(scenario.fullRequestWithLife)
            }

            when (val res = finalResult) {
                is ApiResult.Success -> {
                    val serverCalc = res.data
                    if (serverCalc.goals.isEmpty()) {
                        _dashboardState.update { state ->
                            state.copy(
                                reviewWizard = state.reviewWizard.copy(
                                    budgetBalancer = state.reviewWizard.budgetBalancer.copy(
                                        isApplying = false,
                                        applyingScenarioId = null,
                                        errorMessage = "Сервер вернул пустой список целей при сохранении"
                                    )
                                )
                            )
                        }
                        return@launch
                    }

                    // Keep lastSubmittedFirstRunRequest aligned if present
                    lastSubmittedFirstRunRequest = lastSubmittedFirstRunRequest?.let { prev ->
                        val prevGoals = prev.goals.orEmpty().toMutableList()
                        for (diff in scenario.diffs) {
                            val p = diff.updatedPayload
                            val idx = diff.goalIndex
                            if (!diff.isNewGoal && idx != null && idx in prevGoals.indices) {
                                prevGoals[idx] = prevGoals[idx].copy(
                                    name = p.name,
                                    targetAmount = p.targetAmount,
                                    desiredMonthlyIncome = p.desiredMonthlyIncome,
                                    termMonths = p.termMonths,
                                    riskProfile = p.riskProfile,
                                    riskProfileExtended = p.riskProfileExtended,
                                    initialCapital = p.initialCapital,
                                    monthlyReplenishment = p.monthlyReplenishment
                                )
                            }
                        }
                        prev.copy(goals = prevGoals)
                    }

                    applyBalancedPlanToWizardAndDashboard(serverCalc, scenario)
                }
                is ApiResult.Error -> {
                    _dashboardState.update { state ->
                        state.copy(
                            reviewWizard = state.reviewWizard.copy(
                                budgetBalancer = state.reviewWizard.budgetBalancer.copy(
                                    isApplying = false,
                                    applyingScenarioId = null,
                                    errorMessage = res.message
                                )
                            )
                        )
                    }
                }
                null -> {
                    _dashboardState.update { state ->
                        state.copy(
                            reviewWizard = state.reviewWizard.copy(
                                budgetBalancer = state.reviewWizard.budgetBalancer.copy(
                                    isApplying = false,
                                    applyingScenarioId = null,
                                    errorMessage = "Не удалось применить выбранный вариант"
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun evaluateBalancerProposal(
        proposal: ScenarioProposal,
        assessment: BudgetBalanceAssessment,
        dashboard: ClientDashboardData,
        calculation: CalculationResponse,
        allMetas: List<GoalBalanceMeta>
    ): Pair<BudgetBalancerScenario?, String?> {
        val pass1Res = calculateScenarioStateless(proposal, calculation)
        val pass1Calc = when (pass1Res) {
            is ApiResult.Success -> pass1Res.data
            is ApiResult.Error -> return null to pass1Res.message
        }
        val pass1Scenario = PlanBudgetBalancerEngine.materializeScenarioFromServer(
            proposal = proposal,
            serverResponse = pass1Calc,
            assessment = assessment
        )

        val refinedProposal = PlanBudgetBalancerEngine.buildRefinedProposalIfNeeded(
            proposal = proposal,
            pass1Response = pass1Calc,
            assessment = assessment,
            dashboard = dashboard,
            allMetas = allMetas
        ) ?: return pass1Scenario to null

        val pass2Res = calculateScenarioStateless(refinedProposal, calculation)
        val pass2Scenario = if (pass2Res is ApiResult.Success) {
            PlanBudgetBalancerEngine.materializeScenarioFromServer(
                proposal = refinedProposal,
                serverResponse = pass2Res.data,
                assessment = assessment
            )
        } else {
            null
        }

        val best = PlanBudgetBalancerEngine.pickCloserScenario(
            pass1 = pass1Scenario,
            pass2 = pass2Scenario,
            assessment = assessment
        )
        return best to null
    }

    private suspend fun calculateScenarioStateless(
        proposal: ScenarioProposal,
        currentCalculation: CalculationResponse
    ): ApiResult<CalculationResponse> {
        if (!isLocalPreviewMode) {
            // Strictly stateless POST /api/client/calculate WITHOUT LIFE/НСЖ goals
            return repository.calculateClientPlan(proposal.statelessRequestWithoutLife)
        }
        // Offline demo mode only (no server configured)
        var nonLifeGoals = currentCalculation.goals.filterIndexed { idx, g ->
            val typeId = GoalEditHelper.resolveGoalTypeId(g)
            !GoalEditHelper.isLifeGoal(typeId, g.goalType)
        }
        var workingCalc = currentCalculation.copy(goals = nonLifeGoals)
        proposal.entries.forEachIndexed { nonLifeIdx, entry ->
            if (!entry.isModified && !entry.isNewGoal) return@forEachIndexed
            val p = entry.payload
            val sub = GoalEditSubmission(
                goalIndex = if (entry.isNewGoal) workingCalc.goals.size else nonLifeIdx,
                goalId = entry.originalMeta?.goalId,
                goalTypeId = p.goalTypeId,
                name = p.name,
                initialCapital = p.initialCapital,
                targetAmount = p.targetAmount,
                desiredMonthlyIncome = p.desiredMonthlyIncome,
                termMonths = p.termMonths,
                monthlyReplenishment = p.monthlyReplenishment,
                monthlyReplenishmentManuallyEdited = GoalEditHelper.isReserveGoal(p.goalTypeId) ||
                    GoalEditHelper.isInvestmentGrowthGoal(p.goalTypeId),
                riskProfile = p.riskProfile,
                riskProfileExtended = p.riskProfileExtended
            )
            workingCalc = if (entry.isNewGoal) {
                GoalEditHelper.applyLocalPreviewAddGoal(workingCalc, sub)
            } else {
                GoalEditHelper.applyLocalPreviewRecalculation(workingCalc, sub)
            }
        }
        return ApiResult.Success(workingCalc)
    }

    private fun applyBalancedPlanToWizardAndDashboard(
        newCalculation: CalculationResponse,
        scenario: BudgetBalancerScenario
    ) {
        _dashboardState.update { state ->
            val dash = state.dashboard ?: return@update state
            val mutableRawGoals = dash.rawGoals.toMutableList()
            for (diff in scenario.diffs) {
                val p = diff.updatedPayload
                if (diff.isNewGoal) {
                    val createdDto = newCalculation.goals.lastOrNull {
                        GoalEditHelper.resolveGoalTypeId(it) == p.goalTypeId
                    }
                    mutableRawGoals.add(
                        ClientRawGoalDto(
                            id = createdDto?.goalId,
                            goalTypeId = p.goalTypeId,
                            name = p.name,
                            targetAmount = p.desiredMonthlyIncome ?: p.targetAmount ?: 0.0,
                            initialCapital = p.initialCapital,
                            monthlyReplenishment = p.monthlyReplenishment ?: diff.afterMonthly,
                            termMonths = p.termMonths,
                            riskProfile = p.riskProfile
                        )
                    )
                } else {
                    val rawIdx = mutableRawGoals.indexOfFirst { r ->
                        (diff.goalId != null && r.id == diff.goalId)
                    }.takeIf { it >= 0 } ?: diff.goalIndex?.takeIf { it in mutableRawGoals.indices }
                    if (rawIdx != null) {
                        val old = mutableRawGoals[rawIdx]
                        mutableRawGoals[rawIdx] = old.copy(
                            name = p.name,
                            targetAmount = p.desiredMonthlyIncome ?: p.targetAmount ?: old.targetAmount,
                            initialCapital = p.initialCapital,
                            monthlyReplenishment = p.monthlyReplenishment ?: diff.afterMonthly,
                            termMonths = p.termMonths,
                            riskProfile = p.riskProfile
                        )
                    }
                }
            }

            val savedAtIso = nowUtcIso()
            val stampedCalc = newCalculation.copy(generatedAt = savedAtIso)
            val updatedDashboard = dash.copy(
                calculation = stampedCalc,
                rawGoals = mutableRawGoals,
                lastRebalanceAt = savedAtIso,
                rawDebugExchange = newCalculation.rawDebugExchange ?: dash.rawDebugExchange
            )

            if (isLocalPreviewMode) {
                localPreviewDashboards[updatedDashboard.clientId] = updatedDashboard
            }
            recordLatestPlanActivity(
                clientId = updatedDashboard.clientId,
                calculation = stampedCalc,
                isRecalculation = true,
                savedAtIso = savedAtIso
            )

            val rebuiltWizard = ReviewWizardCalculator.buildInitialState(
                dashboard = updatedDashboard,
                calculation = stampedCalc,
                autoOpen = true
            )

            state.copy(
                dashboard = updatedDashboard,
                reviewWizard = rebuiltWizard.copy(
                    isActive = true,
                    currentStep = ReviewWizardStep.INTRO,
                    currentGoalStepIndex = -1,
                    selectedProductIds = state.reviewWizard.selectedProductIds
                        .ifEmpty { rebuiltWizard.selectedProductIds },
                    submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds,
                    syncNotice = "План обновлён: «${scenario.title}»",
                    budgetBalancer = BudgetBalancerUiState(isOpen = false),
                    postCalcBalancer = PostCalcGoalBalancerState(stage = PostCalcBalancerStage.NONE)
                )
            )
        }
    }

    // ==================== INTERACTIVE POST-CALC GOAL BALANCING ====================

    private fun attachPostCalcBalancerIfNeeded(
        dashboard: ClientDashboardData,
        wizard: ReviewWizardState
    ): ReviewWizardState {
        if (!wizard.isActive) return wizard
        val overview = PresentationInsightsEngine.computePlanMonthlyOverview(
            dashboard = dashboard,
            calculation = dashboard.calculation,
            wizardState = wizard
        )
        val balancerState = PostCalcGoalBalancerEngine.buildInitialState(
            dashboard = dashboard,
            calculation = dashboard.calculation,
            overview = overview
        )
        return wizard.copy(postCalcBalancer = balancerState)
    }

    fun enterPostCalcGoalTuning() {
        _dashboardState.update { state ->
            val current = state.reviewWizard.postCalcBalancer
            if (current.items.isEmpty()) return@update state
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    postCalcBalancer = current.copy(
                        stage = PostCalcBalancerStage.TUNING,
                        errorMessage = null
                    )
                )
            )
        }
    }

    fun keepPlanAsIsAfterCalculation() {
        postCalcRecalcSeq += 1L
        postCalcRecalcJob?.cancel()
        postCalcRecalcJob = null
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    currentStep = ReviewWizardStep.INTRO,
                    currentGoalStepIndex = -1,
                    postCalcBalancer = PostCalcGoalBalancerState(stage = PostCalcBalancerStage.NONE)
                )
            )
        }
    }

    fun backToPostCalcBalancerDecision() {
        val current = _dashboardState.value.reviewWizard.postCalcBalancer
        if (current.isCommitting) return
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    postCalcBalancer = state.reviewWizard.postCalcBalancer.copy(
                        stage = PostCalcBalancerStage.DECISION,
                        errorMessage = null
                    )
                )
            )
        }
    }

    fun stepPostCalcGoalAmount(goalIndex: Int, direction: Int) {
        if (updatePostCalcTunableItem(goalIndex) { item ->
                PostCalcGoalBalancerEngine.stepAmount(item, direction)
            }
        ) {
            scheduleAutoRecalculatePostCalcGoals(debounceMs = 260L)
        }
    }

    fun updatePostCalcGoalAmountInput(goalIndex: Int, rawText: String) {
        val hasDigits = rawText.any { it.isDigit() }
        if (updatePostCalcTunableItem(goalIndex) { item ->
                PostCalcGoalBalancerEngine.updateAmountInput(item, rawText)
            } && hasDigits
        ) {
            scheduleAutoRecalculatePostCalcGoals(debounceMs = 580L)
        }
    }

    fun stepPostCalcGoalTerm(goalIndex: Int, deltaYears: Int) {
        if (updatePostCalcTunableItem(goalIndex) { item ->
                PostCalcGoalBalancerEngine.stepTermYears(item, deltaYears)
            }
        ) {
            scheduleAutoRecalculatePostCalcGoals(debounceMs = 260L)
        }
    }

    fun updatePostCalcGoalTermInput(goalIndex: Int, rawText: String) {
        val hasDigits = rawText.any { it.isDigit() }
        if (updatePostCalcTunableItem(goalIndex) { item ->
                PostCalcGoalBalancerEngine.updateTermInput(item, rawText)
            } && hasDigits
        ) {
            scheduleAutoRecalculatePostCalcGoals(debounceMs = 580L)
        }
    }

    private fun updatePostCalcTunableItem(
        goalIndex: Int,
        transform: (com.example.ui.dashboard.review.TunableGoalItem) -> com.example.ui.dashboard.review.TunableGoalItem
    ): Boolean {
        var changed = false
        _dashboardState.update { state ->
            val balancer = state.reviewWizard.postCalcBalancer
            if (!balancer.isActive || balancer.isCommitting) return@update state
            val updatedItems = balancer.items.map { item ->
                if (item.goalIndex == goalIndex) {
                    val next = transform(item)
                    if (next != item) changed = true
                    next
                } else {
                    item
                }
            }
            if (!changed) return@update state
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    postCalcBalancer = balancer.copy(
                        items = updatedItems,
                        errorMessage = null
                    )
                )
            )
        }
        return changed
    }

    private fun scheduleAutoRecalculatePostCalcGoals(debounceMs: Long) {
        val currentState = _dashboardState.value
        val balancer = currentState.reviewWizard.postCalcBalancer
        if (!balancer.isActive || balancer.isCommitting) return

        val seq = ++postCalcRecalcSeq
        postCalcRecalcJob?.cancel()
        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    postCalcBalancer = state.reviewWizard.postCalcBalancer.copy(
                        isRecalculating = true,
                        errorMessage = null
                    )
                )
            )
        }

        postCalcRecalcJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                kotlinx.coroutines.delay(debounceMs)
            }
            if (seq != postCalcRecalcSeq) return@launch
            executePostCalcRecalculation(seq)
        }
    }

    fun recalculatePostCalcGoals() {
        val currentState = _dashboardState.value
        val balancer = currentState.reviewWizard.postCalcBalancer
        if (!balancer.isActive || balancer.isCommitting) return
        scheduleAutoRecalculatePostCalcGoals(debounceMs = 0L)
    }

    private suspend fun executePostCalcRecalculation(seq: Long) {
        val currentState = _dashboardState.value
        val dashboard = currentState.dashboard ?: return
        val calculation = dashboard.calculation ?: return
        val balancer = currentState.reviewWizard.postCalcBalancer
        if (!balancer.isActive || balancer.isCommitting) return

        val itemsSnapshot = balancer.items
        if (isLocalPreviewMode) {
            var localCalc = calculation
            itemsSnapshot.forEach { item ->
                val sub = PostCalcGoalBalancerEngine.buildGoalEditSubmission(item)
                localCalc = GoalEditHelper.applyLocalPreviewRecalculation(localCalc, sub)
            }
            if (seq != postCalcRecalcSeq) return
            val allIndices = localCalc.goals.indices.toList()
            _dashboardState.update { state ->
                if (!state.reviewWizard.postCalcBalancer.isActive) return@update state
                val updated = PostCalcGoalBalancerEngine.applyRecalculatedResponse(
                    state = state.reviewWizard.postCalcBalancer,
                    requestGoalIndices = allIndices,
                    recalculatedResponse = localCalc,
                    excludedLifeMonthlyOnly = null
                )
                state.copy(
                    reviewWizard = state.reviewWizard.copy(postCalcBalancer = updated)
                )
            }
            return
        }

        val (includedIndices, statelessReq) = PostCalcGoalBalancerEngine.buildStatelessRecalcRequest(
            dashboard = dashboard,
            calculation = calculation,
            items = itemsSnapshot
        )
        val excludedLifeMonthly = calculation.goals.mapIndexedNotNull { idx, goal ->
            val raw = dashboard.rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
                ?: dashboard.rawGoals.getOrNull(idx)
            val typeId = GoalEditHelper.resolveGoalTypeId(goal, raw)
            if (GoalEditHelper.isLifeGoal(typeId, goal.goalType)) {
                PortfolioAnalytics.effectiveMonthlyReplenishment(goal).coerceAtLeast(0.0)
            } else {
                null
            }
        }.sum()

        when (val res = repository.calculateClientPlan(statelessReq)) {
            is ApiResult.Success -> {
                if (seq != postCalcRecalcSeq) return
                _dashboardState.update { state ->
                    if (!state.reviewWizard.postCalcBalancer.isActive) return@update state
                    val updated = PostCalcGoalBalancerEngine.applyRecalculatedResponse(
                        state = state.reviewWizard.postCalcBalancer,
                        requestGoalIndices = includedIndices,
                        recalculatedResponse = res.data,
                        excludedLifeMonthlyOnly = excludedLifeMonthly
                    )
                    state.copy(
                        reviewWizard = state.reviewWizard.copy(postCalcBalancer = updated)
                    )
                }
            }
            is ApiResult.Error -> {
                if (seq != postCalcRecalcSeq) return
                _dashboardState.update { state ->
                    if (!state.reviewWizard.postCalcBalancer.isActive) return@update state
                    state.copy(
                        reviewWizard = state.reviewWizard.copy(
                            postCalcBalancer = state.reviewWizard.postCalcBalancer.copy(
                                isRecalculating = false,
                                errorMessage = res.message
                            )
                        )
                    )
                }
            }
        }
    }

    fun proceedToPlanFromPostCalcBalancer() {
        val currentState = _dashboardState.value
        val dashboard = currentState.dashboard ?: return
        val calculation = dashboard.calculation ?: return
        val balancer = currentState.reviewWizard.postCalcBalancer
        if (!balancer.isActive || balancer.isCommitting) return

        // Cancel any pending debounced preview recalculation so we commit immediately with the latest values.
        postCalcRecalcSeq += 1L
        postCalcRecalcJob?.cancel()
        postCalcRecalcJob = null

        val modifiedItems = balancer.items.filter { it.isModifiedFromInitial }
        if (modifiedItems.isEmpty()) {
            keepPlanAsIsAfterCalculation()
            return
        }

        _dashboardState.update { state ->
            state.copy(
                reviewWizard = state.reviewWizard.copy(
                    postCalcBalancer = state.reviewWizard.postCalcBalancer.copy(
                        isRecalculating = false,
                        isCommitting = true,
                        errorMessage = null
                    )
                )
            )
        }

        if (isLocalPreviewMode) {
            var localCalc = calculation
            modifiedItems.forEach { item ->
                val sub = PostCalcGoalBalancerEngine.buildGoalEditSubmission(item)
                localCalc = GoalEditHelper.applyLocalPreviewRecalculation(localCalc, sub)
            }
            commitPostCalcTunedPlan(localCalc, modifiedItems)
            return
        }

        val profile = _formState.value.currentAgentProfile
        val isClientRole = isCurrentUserClientRole(profile)
        val fullReq = PostCalcGoalBalancerEngine.buildFullCommitRequest(
            dashboard = dashboard,
            calculation = calculation,
            items = balancer.items
        )

        postCalcRecalcJob = viewModelScope.launch {
            var finalResult: ApiResult<CalculationResponse>? = null

            if (isClientRole) {
                var needsFullFallback = false
                for (item in modifiedItems) {
                    val payload = PostCalcGoalBalancerEngine.buildUpdatedPayloadForItem(item)
                    val stepResult = if (item.goalId != null) {
                        repository.recalculateGoal(goalId = item.goalId, goal = payload)
                    } else {
                        needsFullFallback = true
                        break
                    }
                    when (stepResult) {
                        is ApiResult.Success -> finalResult = stepResult
                        is ApiResult.Error -> {
                            if (stepResult.code == 404 || stepResult.code == 405) {
                                needsFullFallback = true
                                break
                            } else {
                                finalResult = stepResult
                                break
                            }
                        }
                    }
                }
                if (needsFullFallback) {
                    finalResult = executePersistentClientFallback(fullReq)
                }
            } else {
                finalResult = repository.calculateClientPlan(fullReq)
            }

            when (val res = finalResult) {
                is ApiResult.Success -> {
                    val serverCalc = res.data
                    if (serverCalc.goals.isEmpty()) {
                        _dashboardState.update { state ->
                            state.copy(
                                reviewWizard = state.reviewWizard.copy(
                                    postCalcBalancer = state.reviewWizard.postCalcBalancer.copy(
                                        isCommitting = false,
                                        errorMessage = "Сервер вернул пустой список целей при сохранении"
                                    )
                                )
                            )
                        }
                        return@launch
                    }

                    lastSubmittedFirstRunRequest = lastSubmittedFirstRunRequest?.let { prev ->
                        val prevGoals = prev.goals.orEmpty().toMutableList()
                        for (item in modifiedItems) {
                            val p = PostCalcGoalBalancerEngine.buildUpdatedPayloadForItem(item)
                            if (item.goalIndex in prevGoals.indices) {
                                prevGoals[item.goalIndex] = prevGoals[item.goalIndex].copy(
                                    name = p.name,
                                    targetAmount = p.targetAmount,
                                    desiredMonthlyIncome = p.desiredMonthlyIncome,
                                    termMonths = p.termMonths,
                                    riskProfile = p.riskProfile,
                                    riskProfileExtended = p.riskProfileExtended,
                                    initialCapital = p.initialCapital,
                                    monthlyReplenishment = p.monthlyReplenishment
                                )
                            }
                        }
                        prev.copy(goals = prevGoals)
                    }

                    commitPostCalcTunedPlan(serverCalc, modifiedItems)
                }
                is ApiResult.Error -> {
                    _dashboardState.update { state ->
                        state.copy(
                            reviewWizard = state.reviewWizard.copy(
                                postCalcBalancer = state.reviewWizard.postCalcBalancer.copy(
                                    isCommitting = false,
                                    errorMessage = res.message
                                )
                            )
                        )
                    }
                }
                null -> {
                    _dashboardState.update { state ->
                        state.copy(
                            reviewWizard = state.reviewWizard.copy(
                                postCalcBalancer = state.reviewWizard.postCalcBalancer.copy(
                                    isCommitting = false,
                                    errorMessage = "Не удалось сохранить обновлённые параметры целей"
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    private fun commitPostCalcTunedPlan(
        newCalculation: CalculationResponse,
        modifiedItems: List<com.example.ui.dashboard.review.TunableGoalItem>
    ) {
        _dashboardState.update { state ->
            val dash = state.dashboard ?: return@update state
            val mutableRawGoals = dash.rawGoals.toMutableList()
            for (item in modifiedItems) {
                val payload = PostCalcGoalBalancerEngine.buildUpdatedPayloadForItem(item)
                val updatedDto = newCalculation.goals.firstOrNull { g ->
                    item.goalId != null && g.goalId == item.goalId
                } ?: newCalculation.goals.getOrNull(item.goalIndex)
                val nextMonthly = updatedDto?.let { PortfolioAnalytics.effectiveMonthlyReplenishment(it) }
                    ?: item.monthlyReplenishment
                val rawIdx = mutableRawGoals.indexOfFirst { r ->
                    item.goalId != null && r.id == item.goalId
                }.takeIf { it >= 0 } ?: item.goalIndex.takeIf { it in mutableRawGoals.indices }
                if (rawIdx != null) {
                    val old = mutableRawGoals[rawIdx]
                    mutableRawGoals[rawIdx] = old.copy(
                        name = payload.name,
                        targetAmount = payload.desiredMonthlyIncome ?: payload.targetAmount ?: old.targetAmount,
                        initialCapital = payload.initialCapital,
                        monthlyReplenishment = payload.monthlyReplenishment ?: nextMonthly,
                        termMonths = payload.termMonths,
                        riskProfile = payload.riskProfile
                    )
                }
            }

            val savedAtIso = nowUtcIso()
            val stampedCalc = newCalculation.copy(generatedAt = savedAtIso)
            val updatedDashboard = dash.copy(
                calculation = stampedCalc,
                rawGoals = mutableRawGoals,
                lastRebalanceAt = savedAtIso,
                rawDebugExchange = newCalculation.rawDebugExchange ?: dash.rawDebugExchange
            )

            if (isLocalPreviewMode) {
                localPreviewDashboards[updatedDashboard.clientId] = updatedDashboard
            }
            recordLatestPlanActivity(
                clientId = updatedDashboard.clientId,
                calculation = stampedCalc,
                isRecalculation = true,
                savedAtIso = savedAtIso
            )

            val rebuiltWizard = ReviewWizardCalculator.buildInitialState(
                dashboard = updatedDashboard,
                calculation = stampedCalc,
                autoOpen = true
            )

            state.copy(
                dashboard = updatedDashboard,
                reviewWizard = rebuiltWizard.copy(
                    isActive = true,
                    currentStep = ReviewWizardStep.INTRO,
                    currentGoalStepIndex = -1,
                    selectedProductIds = state.reviewWizard.selectedProductIds
                        .ifEmpty { rebuiltWizard.selectedProductIds },
                    submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds,
                    postCalcBalancer = PostCalcGoalBalancerState(stage = PostCalcBalancerStage.NONE)
                )
            )
        }
    }

    private fun syncModifiedDraftsToBackend() {
        if (isLocalPreviewMode) return
        val current = _dashboardState.value
        val modifiedDrafts = current.reviewWizard.draftsByStep.values.filter { it.modified }
        if (modifiedDrafts.isEmpty()) return

        val profile = _formState.value.currentAgentProfile
        val isClientRole = isCurrentUserClientRole(profile)
        val clientId = current.clientId ?: current.dashboard?.clientId

        viewModelScope.launch {
            _dashboardState.update { state ->
                state.copy(
                    reviewWizard = state.reviewWizard.copy(
                        isSyncingBackend = true,
                        syncNotice = "Синхронизируем обновлённый план с сервером..."
                    )
                )
            }

            var syncedSuccessfully = false

            if (isClientRole) {
                for (draft in modifiedDrafts) {
                    val goalId = draft.goalId ?: continue
                    val payload = CalculationGoalPayload(
                        goalTypeId = draft.goalTypeId,
                        name = draft.goalName,
                        targetAmount = if (draft.step == ReviewWizardStep.MAIN_GOAL) {
                            draft.targetAmountInitial.takeIf { it > 0.0 } ?: draft.projectedCapital
                        } else {
                            draft.projectedCapital.takeIf { it > 0.0 }
                        },
                        termMonths = draft.termMonths,
                        riskProfile = draft.riskProfile,
                        initialCapital = draft.initialCapital,
                        monthlyReplenishment = draft.monthlyReplenishment.takeIf { it > 0.0 }
                    )
                    if (repository.recalculateGoal(goalId = goalId, goal = payload) is ApiResult.Success) {
                        syncedSuccessfully = true
                    }
                }
            } else {
                val baseRequest = lastSubmittedFirstRunRequest
                if (baseRequest != null && !baseRequest.goals.isNullOrEmpty()) {
                    val byIndex = modifiedDrafts.associateBy { it.goalIndex }
                    val updatedGoals = baseRequest.goals.mapIndexed { idx, original ->
                        val draft = byIndex[idx] ?: return@mapIndexed original
                        original.copy(
                            initialCapital = draft.initialCapital,
                            monthlyReplenishment = draft.monthlyReplenishment.takeIf { it > 0.0 }
                                ?: original.monthlyReplenishment,
                            termMonths = draft.termMonths,
                            riskProfile = draft.riskProfile,
                            riskProfileExtended = draft.riskProfile,
                            targetAmount = if (draft.step == ReviewWizardStep.RESERVE) {
                                draft.initialCapital.coerceAtLeast(50_000.0)
                            } else {
                                original.targetAmount
                            }
                        )
                    }
                    val updatedRequest = baseRequest.copy(goals = updatedGoals)
                    val res = repository.submitFirstRun(
                        request = updatedRequest,
                        isClientRole = false,
                        knownClientId = clientId
                    )
                    if (res is ApiResult.Success) {
                        lastSubmittedFirstRunRequest = updatedRequest
                        syncedSuccessfully = true
                        val serverCalc = res.data.calculation
                        if (serverCalc != null) {
                            _dashboardState.update { state ->
                                val applied = ReviewWizardCalculator.applyDraftsToCalculation(
                                    calculation = serverCalc,
                                    drafts = state.reviewWizard.draftsByStep
                                )
                                state.copy(
                                    dashboard = state.dashboard?.copy(calculation = applied)
                                )
                            }
                        }
                    }
                }
            }

            _dashboardState.update { state ->
                state.copy(
                    reviewWizard = state.reviewWizard.copy(
                        isSyncingBackend = false,
                        syncNotice = if (syncedSuccessfully) {
                            "Параметры синхронизированы — PDF-отчёт учтёт ваши правки"
                        } else {
                            "Изменения применены к плану"
                        }
                    )
                )
            }
        }
    }

    fun openGoalEditModal(goalIndex: Int) {
        val goals = _dashboardState.value.dashboard?.calculation?.goals.orEmpty()
        if (goalIndex !in goals.indices) return
        _dashboardState.update { state ->
            state.copy(
                editingGoalIndex = goalIndex,
                isAddingGoal = false,
                isRecalculatingGoal = false,
                goalEditError = null,
                goalEditSuccessMessage = null
            )
        }
    }

    fun openAddGoalModal() {
        if (_dashboardState.value.dashboard == null) return
        _dashboardState.update { state ->
            state.copy(
                editingGoalIndex = null,
                isAddingGoal = true,
                isRecalculatingGoal = false,
                goalEditError = null,
                goalEditSuccessMessage = null
            )
        }
    }

    fun dismissGoalEditModal() {
        if (_dashboardState.value.isRecalculatingGoal) return
        _dashboardState.update { state ->
            state.copy(
                editingGoalIndex = null,
                isAddingGoal = false,
                goalEditError = null
            )
        }
    }

    fun dismissGoalEditSuccess() {
        _dashboardState.update { it.copy(goalEditSuccessMessage = null) }
    }

    fun submitNewGoalAndRecalculate(submission: GoalEditSubmission) {
        val currentState = _dashboardState.value
        val currentDashboard = currentState.dashboard ?: return
        val currentCalc = currentDashboard.calculation ?: CalculationResponse()

        if (isLocalPreviewMode) {
            val updatedCalc = GoalEditHelper.applyLocalPreviewAddGoal(currentCalc, submission)
            applyFullPlanUpdate(
                newCalculation = updatedCalc,
                successBanner = "Цель «${submission.name}» добавлена — план пересчитан (${updatedCalc.goals.size})",
                closeGoalModal = true
            )
            return
        }

        val isClientRole = isCurrentUserClientRole(_formState.value.currentAgentProfile)
        val singlePayload = GoalEditHelper.buildSingleGoalPayload(submission, null, currentDashboard)
        val request = GoalEditHelper.buildAddGoalCalculationRequest(currentDashboard, submission)
        viewModelScope.launch {
            _dashboardState.update {
                it.copy(isRecalculatingGoal = true, goalEditError = null)
            }
            val finalRes: ApiResult<CalculationResponse> = if (isClientRole) {
                when (val addRes = repository.addMyPlanGoal(singlePayload)) {
                    is ApiResult.Success -> addRes
                    is ApiResult.Error -> {
                        if (addRes.code == 404 || addRes.code == 405) {
                            executePersistentClientFallback(request)
                        } else {
                            addRes
                        }
                    }
                }
            } else {
                repository.calculateClientPlan(request)
            }

            when (finalRes) {
                is ApiResult.Success -> {
                    val serverCalc = finalRes.data
                    if (serverCalc.goals.isEmpty()) {
                        _dashboardState.update {
                            it.copy(
                                isRecalculatingGoal = false,
                                goalEditError = "Сервер вернул пустой список целей"
                            )
                        }
                        return@launch
                    }
                    applyFullPlanUpdate(
                        newCalculation = serverCalc,
                        successBanner = "Цель «${submission.name}» добавлена — план пересчитан (${serverCalc.goals.size})",
                        closeGoalModal = true
                    )
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            isRecalculatingGoal = false,
                            goalEditError = finalRes.message
                        )
                    }
                }
            }
        }
    }

    fun deleteEditingGoal() {
        val currentState = _dashboardState.value
        val deleteIndex = currentState.editingGoalIndex ?: return
        val currentDashboard = currentState.dashboard ?: return
        val currentCalc = currentDashboard.calculation ?: return
        if (currentCalc.goals.size <= 1) {
            _dashboardState.update {
                it.copy(goalEditError = "В финансовом плане должна оставаться хотя бы одна цель")
            }
            return
        }

        val targetGoal = currentCalc.goals.getOrNull(deleteIndex)
        val deletedName = targetGoal?.goalName ?: "Цель"

        if (isLocalPreviewMode) {
            val updatedCalc = GoalEditHelper.applyLocalPreviewDeleteGoal(currentCalc, deleteIndex)
            applyFullPlanUpdate(
                newCalculation = updatedCalc,
                successBanner = "Цель «$deletedName» удалена — план пересчитан (${updatedCalc.goals.size})",
                closeGoalModal = true
            )
            return
        }

        val request = GoalEditHelper.buildDeleteGoalCalculationRequest(currentDashboard, deleteIndex)
        if (request == null) {
            _dashboardState.update {
                it.copy(goalEditError = "Невозможно удалить единственную цель в плане")
            }
            return
        }

        val isClientRole = isCurrentUserClientRole(_formState.value.currentAgentProfile)
        val goalId = targetGoal?.goalId

        viewModelScope.launch {
            _dashboardState.update {
                it.copy(isRecalculatingGoal = true, goalEditError = null)
            }
            if (isClientRole && goalId != null) {
                val delRes = repository.deleteMyPlanGoal(goalId)
                if (delRes is ApiResult.Error && delRes.code != 404 && delRes.code != 405) {
                    _dashboardState.update {
                        it.copy(
                            isRecalculatingGoal = false,
                            goalEditError = delRes.message
                        )
                    }
                    return@launch
                }
            }
            when (val res = repository.calculateClientPlan(request)) {
                is ApiResult.Success -> {
                    val serverCalc = res.data
                    applyFullPlanUpdate(
                        newCalculation = serverCalc,
                        successBanner = "Цель «$deletedName» удалена — план пересчитан (${serverCalc.goals.size})",
                        closeGoalModal = true
                    )
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            isRecalculatingGoal = false,
                            goalEditError = res.message
                        )
                    }
                }
            }
        }
    }

    fun submitGoalEditAndRecalculate(submission: GoalEditSubmission) {
        val currentState = _dashboardState.value
        val currentDashboard = currentState.dashboard ?: return
        val currentCalc = currentDashboard.calculation ?: return
        val existingGoals = currentCalc.goals
        val originalGoal = existingGoals.getOrNull(submission.goalIndex) ?: return

        if (isLocalPreviewMode) {
            val localRecalc = GoalEditHelper.applyLocalPreviewRecalculation(currentCalc, submission)
            applyRecalculatedPlanToDashboard(
                newCalculation = localRecalc,
                submission = submission,
                noticePrefix = "План пересчитан по всем целям"
            )
            return
        }

        val profile = _formState.value.currentAgentProfile
        val isClientRole = isCurrentUserClientRole(profile)

        viewModelScope.launch {
            _dashboardState.update {
                it.copy(
                    isRecalculatingGoal = true,
                    goalEditError = null
                )
            }

            val singlePayload = GoalEditHelper.buildSingleGoalPayload(
                submission = submission,
                originalGoal = originalGoal,
                dashboard = currentDashboard
            )
            val fullPlanRequest = GoalEditHelper.buildFullPlanCalculationRequest(
                dashboard = currentDashboard,
                submission = submission
            )

            var result: ApiResult<CalculationResponse>? = null

            if (isClientRole && submission.goalId != null) {
                val goalRecalcResult = repository.recalculateGoal(
                    goalId = submission.goalId,
                    goal = singlePayload
                )
                result = when {
                    goalRecalcResult is ApiResult.Success -> goalRecalcResult
                    goalRecalcResult is ApiResult.Error &&
                        (goalRecalcResult.code == 404 || goalRecalcResult.code == 405) -> {
                        executePersistentClientFallback(fullPlanRequest)
                    }
                    else -> goalRecalcResult
                }
            } else {
                result = repository.calculateClientPlan(fullPlanRequest)
            }

            when (val finalRes = result) {
                is ApiResult.Success -> {
                    val serverCalc = finalRes.data
                    if (serverCalc.goals.isEmpty() && existingGoals.isNotEmpty()) {
                        _dashboardState.update {
                            it.copy(
                                isRecalculatingGoal = false,
                                goalEditError = "Сервер вернул пустой список целей при пересчёте"
                            )
                        }
                        return@launch
                    }

                    // Keep lastSubmittedFirstRunRequest in sync if it exists in memory
                    lastSubmittedFirstRunRequest = lastSubmittedFirstRunRequest?.let { prev ->
                        val prevGoals = prev.goals.orEmpty()
                        if (submission.goalIndex in prevGoals.indices) {
                            val updatedGoals = prevGoals.mapIndexed { idx, item ->
                                if (idx != submission.goalIndex) {
                                    item
                                } else {
                                    item.copy(
                                        name = singlePayload.name,
                                        targetAmount = singlePayload.targetAmount,
                                        desiredMonthlyIncome = singlePayload.desiredMonthlyIncome,
                                        termMonths = singlePayload.termMonths,
                                        riskProfile = singlePayload.riskProfile,
                                        riskProfileExtended = singlePayload.riskProfileExtended,
                                        initialCapital = singlePayload.initialCapital,
                                        monthlyReplenishment = singlePayload.monthlyReplenishment
                                    )
                                }
                            }
                            prev.copy(goals = updatedGoals)
                        } else {
                            prev
                        }
                    }

                    applyRecalculatedPlanToDashboard(
                        newCalculation = serverCalc,
                        submission = submission,
                        noticePrefix = "План пересчитан по всем целям"
                    )
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            isRecalculatingGoal = false,
                            goalEditError = finalRes.message
                        )
                    }
                }
            }
        }
    }

    private fun applyRecalculatedPlanToDashboard(
        newCalculation: CalculationResponse,
        submission: GoalEditSubmission,
        noticePrefix: String
    ) {
        _dashboardState.update { state ->
            val dash = state.dashboard ?: return@update state
            val updatedRawGoals = dash.rawGoals.mapIndexed { idx, raw ->
                val matchesById = submission.goalId != null && raw.id == submission.goalId
                val matchesByIdx = submission.goalId == null && idx == submission.goalIndex
                if (!matchesById && !matchesByIdx) {
                    raw
                } else {
                    raw.copy(
                        name = submission.name,
                        targetAmount = submission.desiredMonthlyIncome ?: submission.targetAmount ?: raw.targetAmount,
                        initialCapital = submission.initialCapital,
                        monthlyReplenishment = submission.monthlyReplenishment ?: raw.monthlyReplenishment,
                        termMonths = submission.termMonths,
                        riskProfile = submission.riskProfile
                    )
                }
            }

            val savedAtIso = nowUtcIso()
            val stampedCalc = newCalculation.copy(generatedAt = savedAtIso)
            val updatedDashboard = dash.copy(
                calculation = stampedCalc,
                rawGoals = updatedRawGoals,
                lastRebalanceAt = savedAtIso,
                rawDebugExchange = newCalculation.rawDebugExchange ?: dash.rawDebugExchange
            )

            if (isLocalPreviewMode) {
                localPreviewDashboards[updatedDashboard.clientId] = updatedDashboard
            }
            recordLatestPlanActivity(
                clientId = updatedDashboard.clientId,
                calculation = stampedCalc,
                isRecalculation = true,
                savedAtIso = savedAtIso
            )

            val rebuiltWizard = ReviewWizardCalculator.buildInitialState(
                dashboard = updatedDashboard,
                calculation = stampedCalc,
                autoOpen = false
            )

            val goalsCount = stampedCalc.goals.size
            state.copy(
                dashboard = updatedDashboard,
                editingGoalIndex = null,
                isRecalculatingGoal = false,
                goalEditError = null,
                goalEditSuccessMessage = "$noticePrefix ($goalsCount)",
                reviewWizard = rebuiltWizard.copy(
                    selectedProductIds = state.reviewWizard.selectedProductIds
                        .ifEmpty { rebuiltWizard.selectedProductIds },
                    submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds
                )
            )
        }
    }

    fun dismissAutoRolloverBanner() {
        _dashboardState.update { it.copy(autoRolloverSummaryBanner = null) }
    }

    fun openRebalanceDialog() {
        if (_dashboardState.value.rebalancePrompt == null) return
        _dashboardState.update {
            it.copy(
                isRebalanceDialogOpen = true,
                rebalanceError = null
            )
        }
    }

    fun dismissRebalanceDialog() {
        if (_dashboardState.value.isApplyingRebalance) return
        _dashboardState.update {
            it.copy(
                isRebalanceDialogOpen = false,
                rebalanceError = null
            )
        }
    }

    fun dismissRebalancePromptForNow() {
        val clientId = _dashboardState.value.dashboard?.clientId ?: _dashboardState.value.clientId
        val currentMonthIso = YearMonthValue.current().toIsoString()
        _dashboardState.update {
            it.copy(
                rebalancePrompt = null,
                isRebalanceDialogOpen = false,
                rebalanceError = null
            )
        }
        if (clientId != null && clientId > 0) {
            viewModelScope.launch {
                sessionPreferences.saveRebalanceDismissedMonth(clientId, currentMonthIso)
            }
        }
    }

    fun keepGoalsAsIsForRebalance() {
        val clientId = _dashboardState.value.dashboard?.clientId ?: _dashboardState.value.clientId
        val currentMonthIso = YearMonthValue.current().toIsoString()
        _dashboardState.update {
            it.copy(
                rebalancePrompt = null,
                isRebalanceDialogOpen = false,
                rebalanceError = null,
                goalEditSuccessMessage = "Сверка завершена — параметры целей оставлены без изменений"
            )
        }
        if (clientId != null && clientId > 0) {
            viewModelScope.launch {
                sessionPreferences.saveRebalanceCompletedMonth(clientId, currentMonthIso)
            }
        }
    }

    fun editGoalFromRebalance(goalIndex: Int) {
        _dashboardState.update {
            it.copy(
                isRebalanceDialogOpen = false,
                rebalanceError = null
            )
        }
        openGoalEditModal(goalIndex)
    }

    fun applySemiAnnualRebalance() {
        val currentState = _dashboardState.value
        val dash = currentState.dashboard ?: return
        val prompt = currentState.rebalancePrompt ?: return
        val currentMonthIso = YearMonthValue.current().toIsoString()

        if (isLocalPreviewMode) {
            val calc = dash.calculation ?: return
            var updatedCalc = calc
            prompt.recommendations.forEach { rec ->
                val newRisk = rec.recommendedRiskProfile ?: return@forEach
                val goal = updatedCalc.goals.getOrNull(rec.goalIndex) ?: return@forEach
                val sub = GoalEditSubmission(
                    goalIndex = rec.goalIndex,
                    goalId = goal.goalId,
                    goalTypeId = GoalEditHelper.resolveGoalTypeId(goal, null),
                    name = rec.goalName,
                    initialCapital = PortfolioAnalytics.effectiveInitialCapital(goal),
                    targetAmount = PortfolioAnalytics.effectiveGoalCostInitial(goal),
                    desiredMonthlyIncome = goal.summary?.desiredMonthlyIncome,
                    termMonths = rec.remainingTermMonths,
                    monthlyReplenishment = null,
                    monthlyReplenishmentManuallyEdited = false,
                    riskProfile = newRisk,
                    riskProfileExtended = newRisk
                )
                updatedCalc = GoalEditHelper.applyLocalPreviewRecalculation(updatedCalc, sub)
            }
            viewModelScope.launch {
                sessionPreferences.saveRebalanceCompletedMonth(dash.clientId, currentMonthIso)
            }
            applyFullPlanUpdate(
                newCalculation = updatedCalc,
                successBanner = "Полугодовая ребалансировка выполнена",
                clearRebalancePrompt = true
            )
            return
        }

        val profile = _formState.value.currentAgentProfile
        val isClientRole = isCurrentUserClientRole(profile)
        val request = PlanLifecycleEngine.buildRebalanceCalculationRequest(
            dashboard = dash,
            prompt = prompt,
            applyGlidePath = true
        )

        viewModelScope.launch {
            _dashboardState.update {
                it.copy(isApplyingRebalance = true, rebalanceError = null)
            }

            val result: ApiResult<CalculationResponse> = if (isClientRole) {
                var latestSuccess: ApiResult.Success<CalculationResponse>? = null
                var fallbackNeeded = false
                val goals = dash.calculation?.goals.orEmpty()
                for ((idx, payload) in request.goals.withIndex()) {
                    val goalId = goals.getOrNull(idx)?.goalId
                    if (goalId == null) {
                        fallbackNeeded = true
                        break
                    }
                    when (val r = repository.recalculateGoal(goalId, payload)) {
                        is ApiResult.Success -> latestSuccess = r
                        is ApiResult.Error -> {
                            if (r.code == 404 || r.code == 405) {
                                fallbackNeeded = true
                                break
                            }
                            _dashboardState.update {
                                it.copy(isApplyingRebalance = false, rebalanceError = r.message)
                            }
                            return@launch
                        }
                    }
                }
                if (fallbackNeeded || latestSuccess == null) {
                    executePersistentClientFallback(request)
                } else {
                    latestSuccess
                }
            } else {
                repository.calculateClientPlan(request)
            }

            when (result) {
                is ApiResult.Success -> {
                    sessionPreferences.saveRebalanceCompletedMonth(dash.clientId, currentMonthIso)
                    sessionPreferences.saveLastRolloverMonth(dash.clientId, currentMonthIso)
                    applyFullPlanUpdate(
                        newCalculation = result.data,
                        successBanner = "Полугодовая ребалансировка выполнена по всем целям",
                        clearRebalancePrompt = true
                    )
                }
                is ApiResult.Error -> {
                    _dashboardState.update {
                        it.copy(
                            isApplyingRebalance = false,
                            rebalanceError = result.message
                        )
                    }
                }
            }
        }
    }

    private fun evaluateAndRunPlanLifecycleIfNeeded(
        dashboard: ClientDashboardData,
        openedFromFirstRun: Boolean
    ) {
        if (dashboard.clientId <= 0 || dashboard.calculation?.goals.isNullOrEmpty()) return
        viewModelScope.launch {
            val currentMonth = YearMonthValue.current()
            if (openedFromFirstRun) {
                sessionPreferences.saveLastRolloverMonth(dashboard.clientId, currentMonth.toIsoString())
                sessionPreferences.saveRebalanceCompletedMonth(dashboard.clientId, currentMonth.toIsoString())
                return@launch
            }

            val lastRollover = sessionPreferences.getLastRolloverMonth(dashboard.clientId)
            val dismissedRebalance = sessionPreferences.getRebalanceDismissedMonth(dashboard.clientId)
            val completedRebalance = sessionPreferences.getRebalanceCompletedMonth(dashboard.clientId)

            val evaluation = PlanLifecycleEngine.evaluate(
                dashboard = dashboard,
                currentMonth = currentMonth,
                lastStoredRolloverMonth = lastRollover,
                lastRebalanceDismissedMonth = dismissedRebalance,
                lastRebalanceCompletedMonth = completedRebalance,
                openedFromFirstRun = false
            )

            if (evaluation.rebalancePrompt != null) {
                _dashboardState.update { state ->
                    if (state.clientId == dashboard.clientId && state.isOpen) {
                        state.copy(rebalancePrompt = evaluation.rebalancePrompt)
                    } else {
                        state
                    }
                }
            }

            val rolloverPlan = evaluation.rolloverPlan
            if (evaluation.shouldRunMonthlyRollover && rolloverPlan != null) {
                executeAutomaticMonthlyRollover(dashboard = dashboard, plan = rolloverPlan)
            }
        }
    }

    private suspend fun executeAutomaticMonthlyRollover(
        dashboard: ClientDashboardData,
        plan: MonthlyRolloverPlan
    ) {
        val currentCalc = dashboard.calculation ?: return
        _dashboardState.update { state ->
            if (state.clientId == dashboard.clientId && state.isOpen) {
                state.copy(isRunningAutoRollover = true)
            } else {
                state
            }
        }

        val updatedCalc: CalculationResponse? = if (isLocalPreviewMode) {
            PlanLifecycleEngine.applyLocalPreviewRollover(currentCalc, plan)
        } else {
            val profile = _formState.value.currentAgentProfile
            val isClientRole = isCurrentUserClientRole(profile)

            val apiRes: ApiResult<CalculationResponse> = if (isClientRole && plan.perGoalRecalcPayloads.isNotEmpty()) {
                var lastSuccess: ApiResult.Success<CalculationResponse>? = null
                var needsFallback = false
                for ((goalId, payload) in plan.perGoalRecalcPayloads) {
                    when (val r = repository.recalculateGoal(goalId, payload)) {
                        is ApiResult.Success -> lastSuccess = r
                        is ApiResult.Error -> {
                            needsFallback = true
                            break
                        }
                    }
                }
                if (needsFallback || lastSuccess == null) {
                    executePersistentClientFallback(plan.fullCalculationRequest)
                } else {
                    lastSuccess
                }
            } else {
                repository.calculateClientPlan(plan.fullCalculationRequest)
            }

            (apiRes as? ApiResult.Success)?.data
        }

        if (updatedCalc == null || updatedCalc.goals.isEmpty()) {
            _dashboardState.update { state ->
                if (state.clientId == dashboard.clientId) {
                    state.copy(isRunningAutoRollover = false)
                } else {
                    state
                }
            }
            return
        }

        sessionPreferences.saveLastRolloverMonth(
            clientId = dashboard.clientId,
            yearMonth = plan.targetYearMonth.toIsoString()
        )

        val monthsLabel = if (plan.monthsElapsed == 1) "прошедший месяц" else "${plan.monthsElapsed} мес."
        val deltaText = if (plan.capitalDeltaTotal > 0.0) {
            " (+${OnboardingFormatters.formatRub(plan.capitalDeltaTotal)} с учётом доходности и пополнений)"
        } else {
            ""
        }
        val bannerText = "План автоматически актуализирован за $monthsLabel$deltaText"

        applyFullPlanUpdate(
            newCalculation = updatedCalc,
            rolloverBanner = bannerText,
            clearRebalancePrompt = false
        )
    }

    fun simulateMonthlyRolloverOneMonth() {
        val dash = _dashboardState.value.dashboard ?: return
        if (dash.calculation?.goals.isNullOrEmpty()) return
        val plan = PlanLifecycleEngine.buildMonthlyRolloverPlan(
            dashboard = dash,
            monthsElapsed = 1,
            targetYearMonth = YearMonthValue.current()
        )
        viewModelScope.launch {
            executeAutomaticMonthlyRollover(dashboard = dash, plan = plan)
        }
    }

    fun simulateSixMonthRebalance() {
        val dash = _dashboardState.value.dashboard ?: return
        val goals = dash.calculation?.goals.orEmpty()
        if (goals.isEmpty()) return
        val prompt = PlanLifecycleEngine.buildRebalancePrompt(
            goals = goals,
            monthsSinceLastRebalance = PlanLifecycleEngine.REBALANCE_INTERVAL_MONTHS,
            defaultRiskProfile = dash.riskProfileResult?.riskProfile
        )
        _dashboardState.update {
            it.copy(
                rebalancePrompt = prompt,
                isRebalanceDialogOpen = true,
                rebalanceError = null
            )
        }
    }

    fun resetLifecycleMarksForActiveClient() {
        val clientId = _dashboardState.value.dashboard?.clientId ?: _dashboardState.value.clientId
        _dashboardState.update {
            it.copy(
                autoRolloverSummaryBanner = null,
                rebalancePrompt = null,
                isRebalanceDialogOpen = false,
                rebalanceError = null,
                goalEditSuccessMessage = "Отметки жизненного цикла (автосдвиг и сверка) сброшены"
            )
        }
        if (clientId != null && clientId > 0) {
            viewModelScope.launch {
                sessionPreferences.clearLifecycleMarks(clientId)
            }
        }
    }

    private fun applyFullPlanUpdate(
        newCalculation: CalculationResponse,
        successBanner: String? = null,
        rolloverBanner: String? = null,
        clearRebalancePrompt: Boolean = false,
        closeGoalModal: Boolean = false
    ) {
        _dashboardState.update { state ->
            val dash = state.dashboard ?: return@update state
            val savedAtIso = nowUtcIso()
            val stampedCalc = newCalculation.copy(generatedAt = savedAtIso)
            val updatedDashboard = dash.copy(
                calculation = stampedCalc,
                lastRebalanceAt = savedAtIso,
                rawDebugExchange = newCalculation.rawDebugExchange ?: dash.rawDebugExchange
            )
            if (isLocalPreviewMode) {
                localPreviewDashboards[updatedDashboard.clientId] = updatedDashboard
            }
            recordLatestPlanActivity(
                clientId = updatedDashboard.clientId,
                calculation = stampedCalc,
                isRecalculation = true,
                savedAtIso = savedAtIso
            )
            val rebuiltWizard = ReviewWizardCalculator.buildInitialState(
                dashboard = updatedDashboard,
                calculation = stampedCalc,
                autoOpen = false
            )
            state.copy(
                dashboard = updatedDashboard,
                editingGoalIndex = if (closeGoalModal) null else state.editingGoalIndex,
                isAddingGoal = if (closeGoalModal) false else state.isAddingGoal,
                isRecalculatingGoal = if (closeGoalModal) false else state.isRecalculatingGoal,
                goalEditError = if (closeGoalModal) null else state.goalEditError,
                isRunningAutoRollover = false,
                isApplyingRebalance = false,
                isRebalanceDialogOpen = if (clearRebalancePrompt) false else state.isRebalanceDialogOpen,
                rebalancePrompt = if (clearRebalancePrompt) null else state.rebalancePrompt,
                rebalanceError = null,
                autoRolloverSummaryBanner = rolloverBanner ?: state.autoRolloverSummaryBanner,
                goalEditSuccessMessage = successBanner ?: state.goalEditSuccessMessage,
                reviewWizard = rebuiltWizard.copy(
                    selectedProductIds = state.reviewWizard.selectedProductIds
                        .ifEmpty { rebuiltWizard.selectedProductIds },
                    submittedCheckoutIds = state.reviewWizard.submittedCheckoutIds
                )
            )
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
            val parts = existing.displayName.split(Regex("\\s+")).filter { it.isNotBlank() }
            val resolvedFirst = existing.firstName?.trim()?.takeIf { it.isNotBlank() }
                ?: existing.greetingFirstName
            val resolvedLast = existing.lastName?.trim()?.takeIf { it.isNotBlank() }
                ?: parts.firstOrNull { !it.equals(resolvedFirst, ignoreCase = true) }
            val resolvedMiddle = existing.middleName?.trim()?.takeIf { it.isNotBlank() }
                ?: parts.getOrNull(2)
            val birthIso = existing.birthDate?.let { OnboardingFormatters.parseDisplayOrIsoToIso(it) }
            _formState.update { f ->
                f.copy(
                    lastName = resolvedLast ?: f.lastName,
                    firstName = resolvedFirst ?: f.firstName,
                    middleName = resolvedMiddle ?: f.middleName,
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

    fun selectBottomTab(
        tab: DashboardBottomTab,
        portfolioTab: PortfolioSubTab? = null,
        moreSubScreen: MoreSubScreen? = null
    ) {
        _dashboardState.update { current ->
            current.copy(
                selectedTab = tab,
                selectedPortfolioTab = portfolioTab ?: current.selectedPortfolioTab,
                activeMoreSubScreen = if (tab == DashboardBottomTab.MORE) moreSubScreen else null
            )
        }
    }

    fun selectPortfolioSubTab(tab: PortfolioSubTab) {
        _dashboardState.update {
            it.copy(
                selectedTab = DashboardBottomTab.PORTFOLIO,
                selectedPortfolioTab = tab,
                activeMoreSubScreen = null
            )
        }
    }

    fun openMoreSubScreen(subScreen: MoreSubScreen?) {
        _dashboardState.update {
            it.copy(
                selectedTab = DashboardBottomTab.MORE,
                activeMoreSubScreen = subScreen
            )
        }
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
                    val parsedStrategies = com.example.ui.dashboard.review.ReportHtmlStrategyParser
                        .parseAutofollowStrategies(res.data.html)
                    _dashboardState.update {
                        it.copy(
                            report = it.report.copy(
                                isLoadingHtml = false,
                                htmlContent = res.data.html,
                                htmlBaseUrl = res.data.baseUrl,
                                errorMessage = null
                            ),
                            reviewWizard = it.reviewWizard.copy(
                                autofollowStrategies = parsedStrategies.ifEmpty { it.reviewWizard.autofollowStrategies },
                                isLoadingAutofollowHtml = false,
                                autofollowHtmlLoaded = true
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
        calculation: CalculationResponse?,
        overrideRiskResult: RiskProfileResultDto? = null,
        overrideRiskExplanation: RiskProfileExplanationDto? = null,
        rawDebugExchange: String? = null
    ): ClientDashboardData {
        val fullName = listOf(state.lastName, state.firstName, state.middleName)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .ifBlank { state.email.ifBlank { "Новый клиент" } }

        val effectiveExp = overrideRiskExplanation
            ?: overrideRiskResult?.explanation
            ?: state.evaluatedRiskExplanation
            ?: state.evaluatedRiskResult?.explanation
        val effectiveRiskDto = (overrideRiskResult ?: state.evaluatedRiskResult)?.let { dto ->
            if (dto.explanation == null && effectiveExp != null) dto.copy(explanation = effectiveExp) else dto
        } ?: RiskProfileResultDto(
            riskProfile = state.selectedRiskProfile,
            riskProfileExtended = state.selectedRiskExtended,
            explanation = effectiveExp
        )

        return ClientDashboardData(
            clientId = clientId,
            displayName = fullName,
            firstName = state.firstName.trim().takeIf { it.isNotBlank() },
            lastName = state.lastName.trim().takeIf { it.isNotBlank() },
            middleName = state.middleName.trim().takeIf { it.isNotBlank() },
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
            riskProfileResult = effectiveRiskDto,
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
            },
            rawDebugExchange = rawDebugExchange
        )
    }

    private fun buildLocalPreviewInstruments(
        goalTypeId: Int,
        riskExtended: String,
        baseAmount: Double,
        isMonthly: Boolean
    ): List<com.example.data.model.PortfolioInstrumentLine> {
        val shares: List<Triple<String, Double, Pair<Double, String>>> = when {
            goalTypeId == 7 -> listOf(
                Triple("Фонд денежного рынка (LQDT)", 60.0, 15.5 to "MONEY_MARKET"),
                Triple("Накопительный счёт / депозит", 40.0, 14.0 to "DEPOSIT")
            )
            goalTypeId == 5 -> listOf(
                Triple("Накопительное страхование жизни (НСЖ)", 100.0, 10.5 to "NSJ")
            )
            goalTypeId == 11 -> listOf(
                Triple("Инвестиционное страхование (ИСЖ Наследство)", 65.0, 12.0 to "ISJ"),
                Triple("ОФЗ длинного срока", 35.0, 14.5 to "BOND")
            )
            goalTypeId == 8 -> listOf(
                Triple("ЗПИФ Коммерческая недвижимость", 70.0, 17.0 to "REAL_ESTATE"),
                Triple("Дивидендные акции и ОФЗ", 30.0, 15.0 to "EQUITY")
            )
            riskExtended.uppercase() == "CONSERVATIVE" -> listOf(
                Triple("ОФЗ и корпоративные облигации", 55.0, 15.0 to "BOND"),
                Triple("ПДС (Программа долгосрочных сбережений)", 30.0, 16.2 to "PDS"),
                Triple("Фонд денежного рынка", 15.0, 15.5 to "MONEY_MARKET")
            )
            riskExtended.uppercase() == "MODERATELY_CONSERVATIVE" -> listOf(
                Triple("ОФЗ и облигации надёжных эмитентов", 45.0, 15.2 to "BOND"),
                Triple("ПДС с господдержкой", 35.0, 16.5 to "PDS"),
                Triple("Дивидендные акции РФ (ИИС-3)", 20.0, 17.5 to "EQUITY")
            )
            riskExtended.uppercase() == "MODERATELY_AGGRESSIVE" -> listOf(
                Triple("Дивидендные и ростовые акции (ИИС-3)", 45.0, 18.5 to "EQUITY"),
                Triple("ПДС Баланс", 30.0, 16.5 to "PDS"),
                Triple("ОФЗ и замещающие облигации", 25.0, 15.0 to "BOND")
            )
            riskExtended.uppercase() == "AGGRESSIVE" -> listOf(
                Triple("Акции роста и индексные ETF (ИИС-3)", 60.0, 19.5 to "EQUITY"),
                Triple("ПДС с высокой долей акций", 25.0, 17.0 to "PDS"),
                Triple("Корпоративные облигации", 15.0, 15.5 to "BOND")
            )
            else -> listOf(
                Triple("ОФЗ и корпоративные облигации", 40.0, 15.2 to "BOND"),
                Triple("ПДС с софинансированием", 35.0, 16.5 to "PDS"),
                Triple("Дивидендные акции (ИИС-3)", 25.0, 17.8 to "EQUITY")
            )
        }
        return shares.mapIndexed { idx, (name, sharePct, yieldAndType) ->
            val calcAmount = if (baseAmount > 0.0) {
                if (isMonthly) ((baseAmount * sharePct / 100.0).roundToLong().toDouble())
                else baseAmount * sharePct / 100.0
            } else {
                null
            }
            com.example.data.model.PortfolioInstrumentLine(
                name = name,
                share = sharePct,
                yield = yieldAndType.first,
                amount = calcAmount,
                productType = yieldAndType.second,
                productId = idx + 1
            )
        }
    }

    fun reset() {
        checkedForUserId = null
        isLocalPreviewMode = false
        lastSubmittedFirstRunRequest = null
        localPreviewClients.clear()
        localPreviewDashboards.clear()
        syncedMortgageCreditIds.clear()
        dismissedExpenseCreditAmounts.clear()
        _dashboardState.value = DashboardUiState()
        _workspaceState.value = WorkspaceLoadState.Idle
        _formState.value = OnboardingFormState()
        _searchQuery.value = ""
    }

    companion object {
        const val MIN_PLAN_CALC_DURATION_MS = 4_000L
        const val MAX_PLAN_CALC_DURATION_MS = 6_000L
        const val EXPENSE_SOURCE_MORTGAGE = "MORTGAGE"
        const val EXPENSE_SOURCE_CREDITS = "CREDITS"

        fun randomCalculationMinimumDurationMs(
            random: kotlin.random.Random = kotlin.random.Random
        ): Long = random.nextLong(MIN_PLAN_CALC_DURATION_MS, MAX_PLAN_CALC_DURATION_MS + 1L)

        fun nowUtcIso(): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            return fmt.format(Date())
        }

        private val FRACTIONAL_SECONDS_REGEX = Regex("""(\d{2}:\d{2}:\d{2})\.(\d+)""")
        private val SHORT_TZ_HOURS_REGEX = Regex("""([+-]\d{2})$""")
        private val COMPACT_TZ_REGEX = Regex("""([+-]\d{2})(\d{2})$""")

        private fun normalizeTimestampForSort(raw: String?): String? {
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            var result = if (trimmed.length >= 11 && trimmed[10] == ' ') {
                trimmed.substring(0, 10) + "T" + trimmed.substring(11)
            } else {
                trimmed
            }
            // Normalize fractional seconds to exactly 3 digits so SimpleDateFormat("SSS")
            // never misparses microseconds (e.g. .123456Z) or 1-2 digit fractions (.5Z).
            result = FRACTIONAL_SECONDS_REGEX.replace(result) { m ->
                val base = m.groupValues[1]
                val frac = m.groupValues[2].padEnd(3, '0').take(3)
                "$base.$frac"
            }
            result = SHORT_TZ_HOURS_REGEX.replace(result) { m -> "${m.groupValues[1]}:00" }
            result = COMPACT_TZ_REGEX.replace(result) { m -> "${m.groupValues[1]}:${m.groupValues[2]}" }
            return result
        }

        fun parseTimestampEpochMillis(raw: String?): Long? {
            val normalized = normalizeTimestampForSort(raw) ?: return null
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
            )
            for (pattern in patterns) {
                val parsed = runCatching {
                    val sdf = SimpleDateFormat(pattern, Locale.US)
                    sdf.isLenient = false
                    if (!pattern.contains("XXX")) {
                        sdf.timeZone = TimeZone.getTimeZone("UTC")
                    }
                    sdf.parse(normalized)?.time
                }.getOrNull()
                if (parsed != null) return parsed
            }
            return null
        }

        fun latestTimestampOf(vararg candidates: String?): String? {
            return candidates
                .mapNotNull { normalizeTimestampForSort(it) }
                .maxWithOrNull(
                    compareBy<String> { parseTimestampEpochMillis(it) ?: Long.MIN_VALUE }
                        .thenBy { it }
                )
        }

        fun isTimestampNewer(candidateIso: String?, baselineIso: String?): Boolean {
            val candidate = normalizeTimestampForSort(candidateIso) ?: return false
            val baseline = normalizeTimestampForSort(baselineIso) ?: return true
            val candidateMs = parseTimestampEpochMillis(candidate)
            val baselineMs = parseTimestampEpochMillis(baseline)
            return if (candidateMs != null && baselineMs != null) {
                candidateMs > baselineMs
            } else {
                candidate > baseline
            }
        }

        fun selectLatestPlanClient(
            clients: List<AgentClientRow>,
            preferredLatestClientId: Int? = null,
            preferredSavedAtIso: String? = null,
            preferredKnownMaxClientId: Int? = null
        ): AgentClientRow? {
            val allWithPlan = clients.filter { it.hasAnyPfp }
            if (allWithPlan.isEmpty()) return null
            val confirmedPlans = allWithPlan.filter {
                it.hasPlan == true || !it.lastRebalanceAt.isNullOrBlank() || it.hasPlanSummary
            }
            val withPlan = if (confirmedPlans.isNotEmpty()) confirmedPlans else allWithPlan

            // Backend contract for GET /api/pfp/clients (attachCrmClientDates):
            // - last_rebalance_at = last recalculation or first-run (goals_summary.generated_at, or
            //   clients.updated_at for legacy snapshots lacking generated_at; null if no plan).
            // - created_at = client card creation timestamp.
            // - updated_at = ANY card save (not plan recalculation) — MUST NOT override last_rebalance_at!
            fun serverPlanTimestampOf(row: AgentClientRow): String? {
                return latestTimestampOf(row.lastRebalanceAt, row.planGeneratedAt)
                    ?: normalizeTimestampForSort(row.createdAt)
                    ?: normalizeTimestampForSort(row.updatedAt)
            }

            fun effectiveTimestampOf(row: AgentClientRow): String? {
                val preferredIso = if (preferredLatestClientId != null && row.id == preferredLatestClientId) {
                    preferredSavedAtIso
                } else {
                    null
                }
                return latestTimestampOf(serverPlanTimestampOf(row), preferredIso)
            }

            val highestIdRow = withPlan.maxBy { it.id }
            val highestIdServerTs = serverPlanTimestampOf(highestIdRow)

            // If this device recorded a newly created or locally recalculated plan, prefer it unless
            // the server has a strictly newer plan calculation/recalculation (by last_rebalance_at / created_at)
            // or a brand-new client id that did not exist when this plan was saved.
            val preferredRow = preferredLatestClientId?.let { id -> withPlan.firstOrNull { it.id == id } }
            if (preferredRow != null && !preferredSavedAtIso.isNullOrBlank()) {
                val knownMaxId = maxOf(preferredRow.id, preferredKnownMaxClientId ?: preferredRow.id)
                val hasNewerServerPlan = withPlan.any { other ->
                    if (other.id == preferredRow.id) return@any false
                    val otherServerTs = serverPlanTimestampOf(other)
                    if (otherServerTs != null) {
                        isTimestampNewer(otherServerTs, preferredSavedAtIso)
                    } else {
                        other.id > knownMaxId
                    }
                }
                if (!hasNewerServerPlan) {
                    return preferredRow
                }
            }

            // Fallback guard if a brand-new row lacks server timestamps completely.
            if (highestIdServerTs == null) {
                return highestIdRow
            }

            return withPlan
                .filter { effectiveTimestampOf(it) != null }
                .maxWithOrNull(
                    compareBy<AgentClientRow> { row ->
                        parseTimestampEpochMillis(effectiveTimestampOf(row)) ?: Long.MIN_VALUE
                    }.thenBy { row ->
                        effectiveTimestampOf(row).orEmpty()
                    }.thenBy { it.id }
                ) ?: highestIdRow
        }

        fun syncCreditsFromExpenses(
            expenseMortgage: Double,
            expenseCredits: Double,
            existingCredits: List<DraftCredit>,
            dismissedExpenseAmounts: MutableMap<String, Double>,
            allocateId: () -> Long
        ): List<DraftCredit> {
            val result = existingCredits.toMutableList()

            fun syncCategory(
                sourceKey: String,
                amount: Double,
                creditType: String,
                defaultName: String,
                defaultRate: String,
                matchesExistingType: (DraftCredit) -> Boolean
            ) {
                val existingSyncedIdx = result.indexOfFirst { it.sourceExpenseKey == sourceKey }
                if (amount <= 0.0) {
                    dismissedExpenseAmounts.remove(sourceKey)
                    if (existingSyncedIdx >= 0 && result[existingSyncedIdx].balanceText.isBlank()) {
                        result.removeAt(existingSyncedIdx)
                    }
                    return
                }

                val paymentDigits = amount.roundToLong().toString()
                if (existingSyncedIdx >= 0) {
                    dismissedExpenseAmounts.remove(sourceKey)
                    val existing = result[existingSyncedIdx]
                    result[existingSyncedIdx] = existing.copy(monthlyPaymentText = paymentDigits)
                    return
                }

                val dismissedAmount = dismissedExpenseAmounts[sourceKey]
                if (dismissedAmount != null && kotlin.math.abs(dismissedAmount - amount) < 1.0) {
                    return
                }
                dismissedExpenseAmounts.remove(sourceKey)

                // Do not duplicate if the user already added a matching credit manually
                if (result.any(matchesExistingType)) return

                result.add(
                    DraftCredit(
                        id = allocateId(),
                        type = creditType,
                        name = defaultName,
                        balanceText = "",
                        monthlyPaymentText = paymentDigits,
                        rateText = defaultRate,
                        sourceExpenseKey = sourceKey
                    )
                )
            }

            syncCategory(
                sourceKey = EXPENSE_SOURCE_MORTGAGE,
                amount = expenseMortgage,
                creditType = "MORTGAGE",
                defaultName = "Ипотека",
                defaultRate = "12",
                matchesExistingType = { it.type == "MORTGAGE" }
            )
            syncCategory(
                sourceKey = EXPENSE_SOURCE_CREDITS,
                amount = expenseCredits,
                creditType = "CONSUMER_LOAN",
                defaultName = "Кредит",
                defaultRate = "21",
                matchesExistingType = { it.type != "MORTGAGE" }
            )

            return result
        }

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
