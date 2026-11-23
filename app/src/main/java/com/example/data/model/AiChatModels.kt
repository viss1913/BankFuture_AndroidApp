package com.example.data.model

enum class AiChatRole {
    USER,
    ASSISTANT
}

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
        const val DEFAULT_TAGLINE = "AI-советник Family Office"
        const val AGENT_TAGLINE = "AI-ассистент по плану клиента"
    }
}

sealed interface AiChatStreamEvent {
    data class Delta(val text: String) : AiChatStreamEvent
    data object Completed : AiChatStreamEvent
    data class Error(val message: String, val httpCode: Int? = null) : AiChatStreamEvent
}
