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
    val isError: Boolean = false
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

    data class Delta(val text: String) : AiChatStreamEvent
    data object Completed : AiChatStreamEvent
    data class Error(val message: String, val httpCode: Int? = null) : AiChatStreamEvent
}
