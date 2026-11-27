package com.example.ui.dashboard.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.AdvisorCommandSection
import com.example.data.model.AdvisorUiAction
import com.example.data.model.AiAssistantBranding
import com.example.data.model.AiChatGoalContext
import com.example.data.model.AiChatMessageUi
import com.example.data.model.AiChatRole
import com.example.data.model.AiChatStreamEvent
import com.example.data.model.AthenaHomeBriefingState
import com.example.data.model.ClientDashboardData
import com.example.data.repository.ApiResult
import com.example.data.repository.AthenaChatRepository
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AthenaChatUiState(
    val isOpen: Boolean = false,
    val activeClientId: Int? = null,
    val activeClientName: String = "",
    val activeGoalId: Int? = null,
    val activeGoalName: String? = null,
    val availableGoals: List<AiChatGoalContext> = emptyList(),
    val activeCommand: AdvisorCommandSection? = null,
    val lastClassifierSkipped: Boolean = false,
    val goalsCount: Int = 0,
    val totalMonthlyReplenishment: Double = 0.0,
    val isClientRole: Boolean = false,
    val isLocalPreviewMode: Boolean = false,
    val branding: AiAssistantBranding = AiAssistantBranding(),
    val messages: List<AiChatMessageUi> = emptyList(),
    val inputText: String = "",
    val isLoadingHistory: Boolean = false,
    val isStreaming: Boolean = false,
    val isClearingHistory: Boolean = false,
    val errorMessage: String? = null,
    val quickPrompts: List<String> = emptyList(),
    val lastUserPrompt: String? = null
)

class AthenaChatViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = SessionPreferences(application.applicationContext)
    private val repository = AthenaChatRepository(preferences)

    private val _uiState = MutableStateFlow(AthenaChatUiState())
    val uiState: StateFlow<AthenaChatUiState> = _uiState.asStateFlow()

    private val _homeBriefing = MutableStateFlow(AthenaHomeBriefingState())
    val homeBriefing: StateFlow<AthenaHomeBriefingState> = _homeBriefing.asStateFlow()

    private var activeDashboard: ClientDashboardData? = null
    private var loadedSessionKey: String? = null
    private var loadedBriefingKey: String? = null
    private var streamingJob: Job? = null
    private var historyJob: Job? = null
    private var briefingJob: Job? = null

    fun ensureHomeBriefingLoaded(
        dashboard: ClientDashboardData,
        isClientRole: Boolean,
        isLocalPreviewMode: Boolean,
        forceRefresh: Boolean = false
    ) {
        val goals = dashboard.calculation?.goals.orEmpty()
        val totalMonthly = goals.sumOf {
            com.example.ui.dashboard.PortfolioAnalytics.effectiveMonthlyReplenishment(it)
        }.toLong()
        val key = "${dashboard.clientId}_${goals.size}_${totalMonthly}_${isClientRole}_${isLocalPreviewMode}"
        if (!forceRefresh && loadedBriefingKey == key) return
        loadedBriefingKey = key

        if (isLocalPreviewMode) {
            briefingJob?.cancel()
            _homeBriefing.value = AthenaHomeBriefingState(isLoading = false, isFromBackend = false)
            return
        }

        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            _homeBriefing.update { it.copy(isLoading = true) }
            when (
                val res = repository.loadHomeBriefing(
                    clientId = dashboard.clientId,
                    isClientRole = isClientRole,
                    command = "/home"
                )
            ) {
                is ApiResult.Success -> {
                    _homeBriefing.value = AthenaHomeBriefingState(
                        isLoading = false,
                        isFromBackend = true,
                        headline = res.data.headline,
                        text = res.data.text,
                        ctaLabel = res.data.ctaLabel,
                        ctaPrompt = res.data.ctaPrompt
                    )
                }
                is ApiResult.Error -> {
                    // Graceful silent fallback to rich local analytical briefing on Home
                    _homeBriefing.update {
                        it.copy(
                            isLoading = false,
                            isFromBackend = false
                        )
                    }
                }
            }
        }
    }

    fun openChat(
        dashboard: ClientDashboardData,
        isClientRole: Boolean,
        isLocalPreviewMode: Boolean,
        initialQuestion: String? = null,
        activeGoalId: Int? = null,
        activeGoalName: String? = null
    ) {
        activeDashboard = dashboard
        val goals = dashboard.calculation?.goals.orEmpty()
        val totalMonthly = dashboard.calculation?.summary?.consolidatedPortfolio?.totalMonthlyReplenishment
            ?.takeIf { it > 0.0 }
            ?: goals.sumOf { com.example.ui.dashboard.PortfolioAnalytics.effectiveMonthlyReplenishment(it) }
        val prompts = AthenaChatQuickPrompts.buildPrompts(dashboard, isClientRole)
        val availableGoals = goals.mapNotNull { g ->
            val id = g.goalId?.takeIf { it > 0 } ?: return@mapNotNull null
            val title = g.goalName?.takeIf { it.isNotBlank() } ?: "Цель #$id"
            AiChatGoalContext(goalId = id, goalName = title)
        }
        val resolvedGoalId = activeGoalId?.takeIf { it > 0 }
        val resolvedGoalName = resolvedGoalId?.let { id ->
            activeGoalName?.takeIf { it.isNotBlank() }
                ?: availableGoals.firstOrNull { it.goalId == id }?.goalName
        }

        val sessionKey = "${dashboard.clientId}_${isClientRole}_${isLocalPreviewMode}"
        val sessionChanged = loadedSessionKey != sessionKey

        _uiState.update { prev ->
            prev.copy(
                isOpen = true,
                activeClientId = dashboard.clientId,
                activeClientName = dashboard.displayName,
                activeGoalId = resolvedGoalId,
                activeGoalName = resolvedGoalName,
                availableGoals = availableGoals,
                goalsCount = goals.size,
                totalMonthlyReplenishment = totalMonthly,
                isClientRole = isClientRole,
                isLocalPreviewMode = isLocalPreviewMode,
                quickPrompts = prompts,
                errorMessage = null,
                messages = if (sessionChanged) emptyList() else prev.messages,
                activeCommand = if (sessionChanged) null else prev.activeCommand,
                lastClassifierSkipped = if (sessionChanged) false else prev.lastClassifierSkipped,
                branding = repository.defaultBranding(isClientRole)
            )
        }

        if (sessionChanged) {
            loadedSessionKey = sessionKey
            if (!isLocalPreviewMode) {
                loadAdvisorHistory(
                    clientId = dashboard.clientId,
                    isClientRole = isClientRole,
                    pendingQuestion = initialQuestion
                )
            } else if (!initialQuestion.isNullOrBlank()) {
                sendMessage(initialQuestion)
            }
        } else if (!initialQuestion.isNullOrBlank()) {
            sendMessage(initialQuestion)
        }
    }

    /**
     * Switches or clears the focused goal_id for subsequent messages without sending a separate event.
     */
    fun selectGoalContext(goalId: Int?) {
        _uiState.update { prev ->
            val resolvedId = goalId?.takeIf { it > 0 }
            val resolvedName = resolvedId?.let { id ->
                prev.availableGoals.firstOrNull { it.goalId == id }?.goalName
            }
            prev.copy(
                activeGoalId = resolvedId,
                activeGoalName = resolvedName
            )
        }
    }

    fun closeChat() {
        _uiState.update { it.copy(isOpen = false) }
    }

    fun onInputChanged(value: String) {
        _uiState.update { it.copy(inputText = value, errorMessage = null) }
    }

    fun refreshHistory() {
        val st = _uiState.value
        if (st.isLocalPreviewMode || st.isStreaming) return
        loadAdvisorHistory(
            clientId = st.activeClientId,
            isClientRole = st.isClientRole,
            pendingQuestion = null
        )
    }

    private fun loadAdvisorHistory(
        clientId: Int?,
        isClientRole: Boolean,
        pendingQuestion: String?
    ) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true, errorMessage = null) }

            when (val res = repository.loadHistory(clientId = clientId, isClientRole = isClientRole)) {
                is ApiResult.Success -> {
                    val rawMessages = res.data
                    val lastTopic = rawMessages
                        .lastOrNull { !it.stageKey.isNullOrBlank() }
                        ?.stageKey
                        ?.let(AdvisorCommandSection::fromCommandOrStage)
                    val curState = _uiState.value
                    val enrichedMessages = enrichHistoryWithActions(
                        messages = rawMessages,
                        activeGoalId = curState.activeGoalId,
                        activeGoalName = curState.activeGoalName
                    )
                    _uiState.update {
                        it.copy(
                            isLoadingHistory = false,
                            messages = enrichedMessages,
                            activeCommand = lastTopic ?: it.activeCommand,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingHistory = false,
                            errorMessage = res.message
                        )
                    }
                }
            }

            if (!pendingQuestion.isNullOrBlank()) {
                sendMessage(pendingQuestion)
            }
        }
    }

    fun sendMessage(overrideText: String? = null) {
        val st = _uiState.value
        if (st.isStreaming) return

        val text = (overrideText ?: st.inputText).trim()
        if (text.isEmpty()) return

        val isFirstTurnInHistory = st.messages.isEmpty()
        val userMsg = AiChatMessageUi(
            id = "user_${UUID.randomUUID()}",
            role = AiChatRole.USER,
            content = text
        )
        val assistantMsgId = "ai_${UUID.randomUUID()}"
        val placeholderAiMsg = AiChatMessageUi(
            id = assistantMsgId,
            role = AiChatRole.ASSISTANT,
            content = "",
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                inputText = if (overrideText == null) "" else it.inputText,
                messages = it.messages + userMsg + placeholderAiMsg,
                isStreaming = true,
                errorMessage = null,
                lastUserPrompt = text
            )
        }

        if (st.isLocalPreviewMode) {
            streamLocalPreviewReply(
                question = text,
                assistantMsgId = assistantMsgId,
                isClientRole = st.isClientRole,
                isFirstTurn = isFirstTurnInHistory
            )
            return
        }

        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            val buffer = StringBuilder()
            var turnSection: AdvisorCommandSection? = null
            var backendUiActions: List<AdvisorUiAction> = emptyList()
            try {
                repository.streamMessage(
                    message = text,
                    clientId = st.activeClientId,
                    goalId = st.activeGoalId,
                    isClientRole = st.isClientRole
                ).collect { event ->
                    when (event) {
                        is AiChatStreamEvent.ClassifierCommand -> {
                            val section = AdvisorCommandSection.fromCommandOrStage(event.command)
                                ?: AdvisorCommandSection.fromCommandOrStage(event.stageKey)
                            turnSection = section ?: turnSection
                            val stageKey = event.stageKey ?: event.command
                            _uiState.update { cur ->
                                cur.copy(
                                    activeCommand = section ?: cur.activeCommand,
                                    lastClassifierSkipped = event.classifierSkipped
                                )
                            }
                            updateAssistantMessage(assistantMsgId) { msg ->
                                msg.copy(stageKey = stageKey)
                            }
                        }
                        is AiChatStreamEvent.UiActions -> {
                            val sanitized = AthenaChatActionResolver.sanitizeBackendActions(
                                rawActions = event.actions,
                                dashboard = activeDashboard,
                                activeGoalId = _uiState.value.activeGoalId
                            )
                            if (sanitized.isNotEmpty()) {
                                backendUiActions = sanitized
                                updateAssistantMessage(assistantMsgId) { msg ->
                                    msg.copy(uiActions = sanitized)
                                }
                            }
                        }
                        is AiChatStreamEvent.Delta -> {
                            buffer.append(event.text)
                            val updatedText = buffer.toString()
                            updateAssistantMessage(assistantMsgId) { msg ->
                                msg.copy(content = updatedText, isStreaming = true, isError = false)
                            }
                        }
                        AiChatStreamEvent.Completed -> {
                            val finalText = buffer.toString().trim()
                            val curSt = _uiState.value
                            val finalActions = if (backendUiActions.isNotEmpty()) {
                                backendUiActions
                            } else {
                                AthenaChatActionResolver.resolveFallbackActions(
                                    section = turnSection ?: curSt.activeCommand,
                                    userQuestion = text,
                                    assistantReply = finalText,
                                    dashboard = activeDashboard,
                                    activeGoalId = curSt.activeGoalId,
                                    activeGoalName = curSt.activeGoalName
                                )
                            }
                            updateAssistantMessage(assistantMsgId) { msg ->
                                msg.copy(
                                    content = finalText.ifEmpty { "Готово." },
                                    isStreaming = false,
                                    isError = false,
                                    uiActions = finalActions
                                )
                            }
                            _uiState.update { it.copy(isStreaming = false) }
                        }
                        is AiChatStreamEvent.Error -> {
                            val partial = buffer.toString().trim()
                            if (partial.isNotEmpty()) {
                                updateAssistantMessage(assistantMsgId) { msg ->
                                    msg.copy(content = partial, isStreaming = false, isError = false)
                                }
                                _uiState.update {
                                    it.copy(isStreaming = false, errorMessage = event.message)
                                }
                            } else {
                                updateAssistantMessage(assistantMsgId) { msg ->
                                    msg.copy(
                                        content = event.message,
                                        isStreaming = false,
                                        isError = true
                                    )
                                }
                                _uiState.update { it.copy(isStreaming = false) }
                            }
                        }
                    }
                }
            } catch (_: CancellationException) {
                val partial = buffer.toString().trim()
                if (partial.isNotEmpty()) {
                    updateAssistantMessage(assistantMsgId) { msg ->
                        msg.copy(content = partial, isStreaming = false, isError = false)
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(messages = state.messages.filterNot { it.id == assistantMsgId })
                    }
                }
                _uiState.update { it.copy(isStreaming = false) }
            } finally {
                _uiState.update { state ->
                    if (state.isStreaming) {
                        state.copy(
                            isStreaming = false,
                            messages = state.messages.map { m ->
                                if (m.id == assistantMsgId) m.copy(isStreaming = false) else m
                            }
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun streamLocalPreviewReply(
        question: String,
        assistantMsgId: String,
        isClientRole: Boolean,
        isFirstTurn: Boolean
    ) {
        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            try {
                val previewSection = if (isFirstTurn) {
                    AdvisorCommandSection.START
                } else {
                    inferLocalPreviewSection(question)
                }
                _uiState.update {
                    it.copy(
                        activeCommand = previewSection,
                        lastClassifierSkipped = isFirstTurn
                    )
                }
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(stageKey = previewSection.command)
                }

                delay(280L)
                val fullText = AthenaChatQuickPrompts.buildLocalPreviewReply(
                    question = question,
                    dashboard = activeDashboard,
                    isClientRole = isClientRole
                )
                val words = fullText.split(" ")
                val sb = StringBuilder()
                words.forEachIndexed { idx, word ->
                    if (idx > 0) sb.append(' ')
                    sb.append(word)
                    val snapshot = sb.toString()
                    updateAssistantMessage(assistantMsgId) { msg ->
                        msg.copy(content = snapshot, isStreaming = true)
                    }
                    delay(22L)
                }
                val curSt = _uiState.value
                val previewActions = AthenaChatActionResolver.resolveFallbackActions(
                    section = previewSection,
                    userQuestion = question,
                    assistantReply = fullText,
                    dashboard = activeDashboard,
                    activeGoalId = curSt.activeGoalId,
                    activeGoalName = curSt.activeGoalName
                )
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(content = fullText, isStreaming = false, uiActions = previewActions)
                }
                _uiState.update { it.copy(isStreaming = false) }
            } catch (_: CancellationException) {
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(isStreaming = false)
                }
                _uiState.update { it.copy(isStreaming = false) }
            }
        }
    }

    private fun enrichHistoryWithActions(
        messages: List<AiChatMessageUi>,
        activeGoalId: Int?,
        activeGoalName: String?
    ): List<AiChatMessageUi> {
        val lastAssistantIdx = messages.indexOfLast { it.role == AiChatRole.ASSISTANT && !it.isError }
        return messages.mapIndexed { idx, msg ->
            if (msg.role != AiChatRole.ASSISTANT || msg.isError) return@mapIndexed msg
            if (msg.uiActions.isNotEmpty()) {
                msg.copy(
                    uiActions = AthenaChatActionResolver.sanitizeBackendActions(
                        rawActions = msg.uiActions,
                        dashboard = activeDashboard,
                        activeGoalId = activeGoalId
                    )
                )
            } else if (idx == lastAssistantIdx) {
                val prevUserText = messages.getOrNull(idx - 1)
                    ?.takeIf { it.role == AiChatRole.USER }
                    ?.content
                val section = AdvisorCommandSection.fromCommandOrStage(msg.stageKey)
                msg.copy(
                    uiActions = AthenaChatActionResolver.resolveFallbackActions(
                        section = section,
                        userQuestion = prevUserText,
                        assistantReply = msg.content,
                        dashboard = activeDashboard,
                        activeGoalId = activeGoalId,
                        activeGoalName = activeGoalName
                    )
                )
            } else {
                msg
            }
        }
    }

    private fun inferLocalPreviewSection(question: String): AdvisorCommandSection {
        val q = question.lowercase()
        return when {
            "налог" in q || "иис" in q || "вычет" in q || "ндфл" in q -> AdvisorCommandSection.TAXES
            "сбер" in q || "подушк" in q || "резерв" in q || "нсж" in q -> AdvisorCommandSection.SBER
            "финам" in q || "comon" in q || "брокер" in q -> AdvisorCommandSection.FINAM
            "новост" in q || "рынок" in q || "ставка цб" in q -> AdvisorCommandSection.NEWS
            else -> AdvisorCommandSection.PLAN
        }
    }

    fun stopStreaming() {
        streamingJob?.cancel()
        streamingJob = null
    }

    fun retryLastMessage() {
        val st = _uiState.value
        if (st.isStreaming) return
        val lastPrompt = st.lastUserPrompt ?: return
        _uiState.update { state ->
            var list = state.messages
            if (list.lastOrNull()?.isError == true) {
                list = list.dropLast(1)
            }
            if (list.lastOrNull()?.role == AiChatRole.USER && list.lastOrNull()?.content == lastPrompt) {
                list = list.dropLast(1)
            }
            state.copy(messages = list, errorMessage = null)
        }
        sendMessage(lastPrompt)
    }

    fun clearHistory() {
        val st = _uiState.value
        if (st.isStreaming || st.isClearingHistory) return
        if (st.isLocalPreviewMode) {
            _uiState.update {
                it.copy(
                    messages = emptyList(),
                    activeCommand = null,
                    lastClassifierSkipped = false,
                    errorMessage = null,
                    lastUserPrompt = null
                )
            }
        }
    }

    fun reset() {
        streamingJob?.cancel()
        historyJob?.cancel()
        briefingJob?.cancel()
        activeDashboard = null
        loadedSessionKey = null
        loadedBriefingKey = null
        _uiState.value = AthenaChatUiState()
        _homeBriefing.value = AthenaHomeBriefingState()
    }

    private fun updateAssistantMessage(
        id: String,
        transform: (AiChatMessageUi) -> AiChatMessageUi
    ) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == id) transform(msg) else msg
                }
            )
        }
    }
}
