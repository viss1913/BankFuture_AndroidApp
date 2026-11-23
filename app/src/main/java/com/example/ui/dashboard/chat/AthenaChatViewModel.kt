package com.example.ui.dashboard.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.model.AiAssistantBranding
import com.example.data.model.AiChatMessageUi
import com.example.data.model.AiChatRole
import com.example.data.model.AiChatStreamEvent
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

    private var activeDashboard: ClientDashboardData? = null
    private var loadedSessionKey: String? = null
    private var streamingJob: Job? = null
    private var historyJob: Job? = null

    fun openChat(
        dashboard: ClientDashboardData,
        isClientRole: Boolean,
        isLocalPreviewMode: Boolean,
        initialQuestion: String? = null
    ) {
        activeDashboard = dashboard
        val goals = dashboard.calculation?.goals.orEmpty()
        val totalMonthly = dashboard.calculation?.summary?.consolidatedPortfolio?.totalMonthlyReplenishment
            ?.takeIf { it > 0.0 }
            ?: goals.sumOf { com.example.ui.dashboard.PortfolioAnalytics.effectiveMonthlyReplenishment(it) }
        val prompts = AthenaChatQuickPrompts.buildPrompts(dashboard, isClientRole)
        val sessionKey = "${dashboard.clientId}_${isClientRole}_${isLocalPreviewMode}"
        val sessionChanged = loadedSessionKey != sessionKey

        _uiState.update { prev ->
            prev.copy(
                isOpen = true,
                activeClientId = dashboard.clientId,
                activeClientName = dashboard.displayName,
                goalsCount = goals.size,
                totalMonthlyReplenishment = totalMonthly,
                isClientRole = isClientRole,
                isLocalPreviewMode = isLocalPreviewMode,
                quickPrompts = prompts,
                errorMessage = null,
                messages = if (sessionChanged) emptyList() else prev.messages,
                branding = if (sessionChanged) {
                    AiAssistantBranding(
                        displayName = AiAssistantBranding.DEFAULT_NAME,
                        tagline = if (isClientRole) AiAssistantBranding.DEFAULT_TAGLINE else AiAssistantBranding.AGENT_TAGLINE
                    )
                } else {
                    prev.branding
                }
            )
        }

        if (sessionChanged) {
            loadedSessionKey = sessionKey
            if (!isLocalPreviewMode) {
                loadBrandingAndHistory(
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

    fun closeChat() {
        _uiState.update { it.copy(isOpen = false) }
    }

    fun onInputChanged(value: String) {
        _uiState.update { it.copy(inputText = value, errorMessage = null) }
    }

    fun refreshHistory() {
        val st = _uiState.value
        if (st.isLocalPreviewMode || st.isStreaming) return
        loadBrandingAndHistory(
            clientId = st.activeClientId,
            isClientRole = st.isClientRole,
            pendingQuestion = null
        )
    }

    private fun loadBrandingAndHistory(
        clientId: Int?,
        isClientRole: Boolean,
        pendingQuestion: String?
    ) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true, errorMessage = null) }

            val brandingJob = launch {
                val loaded = repository.loadBranding(isClientRole = isClientRole)
                _uiState.update { it.copy(branding = loaded) }
            }

            when (val res = repository.loadHistory(clientId = clientId, isClientRole = isClientRole)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoadingHistory = false,
                            messages = res.data,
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
            brandingJob.join()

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
                isClientRole = st.isClientRole
            )
            return
        }

        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            val buffer = StringBuilder()
            try {
                repository.streamMessage(
                    message = text,
                    clientId = st.activeClientId,
                    isClientRole = st.isClientRole
                ).collect { event ->
                    when (event) {
                        is AiChatStreamEvent.Delta -> {
                            buffer.append(event.text)
                            val updatedText = buffer.toString()
                            updateAssistantMessage(assistantMsgId) { msg ->
                                msg.copy(content = updatedText, isStreaming = true, isError = false)
                            }
                        }
                        AiChatStreamEvent.Completed -> {
                            val finalText = buffer.toString().trim()
                            updateAssistantMessage(assistantMsgId) { msg ->
                                msg.copy(
                                    content = finalText.ifEmpty { "Готово." },
                                    isStreaming = false,
                                    isError = false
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
        isClientRole: Boolean
    ) {
        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            try {
                delay(320L)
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
                updateAssistantMessage(assistantMsgId) { msg ->
                    msg.copy(content = fullText, isStreaming = false)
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

    fun stopStreaming() {
        streamingJob?.cancel()
        streamingJob = null
    }

    fun retryLastMessage() {
        val st = _uiState.value
        if (st.isStreaming) return
        val lastPrompt = st.lastUserPrompt ?: return
        // Remove trailing error assistant message and duplicate user prompt before resending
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
            _uiState.update { it.copy(messages = emptyList(), errorMessage = null, lastUserPrompt = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isClearingHistory = true, errorMessage = null) }
            when (val res = repository.clearHistory(clientId = st.activeClientId, isClientRole = st.isClientRole)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isClearingHistory = false,
                            messages = emptyList(),
                            errorMessage = null,
                            lastUserPrompt = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isClearingHistory = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun reset() {
        streamingJob?.cancel()
        historyJob?.cancel()
        activeDashboard = null
        loadedSessionKey = null
        _uiState.value = AthenaChatUiState()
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
