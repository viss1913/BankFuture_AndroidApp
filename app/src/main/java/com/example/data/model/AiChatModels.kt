package com.example.data.model

enum class AiChatRole {
    USER,
    ASSISTANT
}

enum class AdvisorCommandSection(
    val command: String,
    val shortLabel: String,
    val topicDescription: String
) {
    START("/start", "Приветствие", "Приветствие"),
    PLAN("/plan", "План", "Цифры открытого плана"),
    TAXES("/taxes", "Налоги", "Налоги, ИИС, вычеты, НДФЛ"),
    SBER("/sber", "Сбер", "Продукт Сбера, подушка"),
    FINAM("/finam", "Финам", "Продукты Финама и Comon"),
    NEWS("/news", "Новости", "Новости из ленты");

    companion object {
        fun fromCommandOrStage(raw: String?): AdvisorCommandSection? {
            val normalized = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            val withSlash = if (normalized.startsWith("/")) normalized else "/$normalized"
            return entries.firstOrNull { it.command == withSlash }
        }
    }
}

enum class AdvisorUiActionType(val wireType: String) {
    OPEN_BUDGET_BALANCER("open_budget_balancer"),
    OPEN_GOAL_EDIT("open_goal_edit"),
    OPEN_REVIEW_WIZARD("open_review_wizard"),
    OPEN_TAXES("open_taxes"),
    OPEN_DEPOSITS("open_deposits"),
    OPEN_PRODUCTS("open_products"),
    OPEN_PORTFOLIO("open_portfolio"),
    OPEN_BUDGET_CHECKIN("open_budget_checkin"),
    OPEN_CREDITS("open_credits"),
    OPEN_PDF_REPORT("open_pdf_report"),
    SEND_PROMPT("send_prompt");

    companion object {
        fun fromWire(raw: String?): AdvisorUiActionType? {
            val normalized = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
            return entries.firstOrNull { it.wireType == normalized }
        }
    }
}

data class AdvisorUiAction(
    val type: AdvisorUiActionType,
    val label: String,
    val subtitle: String? = null,
    val goalId: Int? = null,
    val prompt: String? = null,
    val primary: Boolean = false
)

data class AiChatGoalContext(
    val goalId: Int,
    val goalName: String
)

data class AiChatMessageUi(
    val id: String,
    val role: AiChatRole,
    val content: String,
    val createdAt: String? = null,
    val stageKey: String? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val uiActions: List<AdvisorUiAction> = emptyList()
)

data class AiAssistantBranding(
    val displayName: String = DEFAULT_NAME,
    val tagline: String = DEFAULT_TAGLINE,
    val avatarUrl: String? = null
) {
    companion object {
        const val DEFAULT_NAME = "Афина"
        const val DEFAULT_TAGLINE = "Советник по финансовому плану"
        const val AGENT_TAGLINE = "AI-советник по плану клиента"
    }
}

sealed interface AiChatStreamEvent {
    data class ClassifierCommand(
        val command: String,
        val stageKey: String? = null,
        val classifierSkipped: Boolean = false
    ) : AiChatStreamEvent

    data class UiActions(
        val actions: List<AdvisorUiAction>
    ) : AiChatStreamEvent

    data class Delta(val text: String) : AiChatStreamEvent
    data object Completed : AiChatStreamEvent
    data class Error(val message: String, val httpCode: Int? = null) : AiChatStreamEvent
}

data class AthenaHomeBriefingPayload(
    val text: String,
    val headline: String? = null,
    val ctaLabel: String? = null,
    val ctaPrompt: String? = null
)

data class AthenaHomeBriefingState(
    val isLoading: Boolean = false,
    val isFromBackend: Boolean = false,
    val headline: String? = null,
    val text: String? = null,
    val ctaLabel: String? = null,
    val ctaPrompt: String? = null
)
