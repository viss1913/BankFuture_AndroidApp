package com.example.data.remote

import com.example.data.model.AdvisorUiAction
import com.example.data.model.AdvisorUiActionType
import com.example.data.model.AiAssistantBranding
import com.example.data.model.AiChatMessageUi
import com.example.data.model.AiChatRole
import com.squareup.moshi.Moshi

sealed interface SseLineResult {
    data object Ignore : SseLineResult
    data object Done : SseLineResult
    data class ClassifierCommand(
        val command: String,
        val stageKey: String?,
        val classifierSkipped: Boolean
    ) : SseLineResult
    data class UiActions(
        val actions: List<AdvisorUiAction>
    ) : SseLineResult
    data class Delta(val text: String) : SseLineResult
    data class Error(val message: String) : SseLineResult
}

object AthenaSseParser {

    private val moshi: Moshi = Moshi.Builder().build()
    private val anyAdapter = moshi.adapter(Any::class.java)

    private fun parseJsonAny(raw: String): Any? = runCatching { anyAdapter.fromJson(raw) }.getOrNull()

    fun parseSseLine(rawLine: String): SseLineResult {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty() ||
            trimmed.startsWith(":") ||
            trimmed.startsWith("event:") ||
            trimmed.startsWith("id:") ||
            trimmed.startsWith("retry:")
        ) {
            return SseLineResult.Ignore
        }

        val payload = when {
            trimmed.startsWith("data:") -> trimmed.removePrefix("data:").trim()
            trimmed.startsWith("{") -> trimmed
            else -> return SseLineResult.Ignore
        }

        if (payload.isEmpty()) return SseLineResult.Ignore
        if (payload == "[DONE]" || payload.equals("done", ignoreCase = true)) {
            return SseLineResult.Done
        }

        if (!payload.startsWith("{")) {
            return SseLineResult.Delta(payload)
        }

        val map = parseJsonAny(payload) as? Map<*, *> ?: return SseLineResult.Ignore

        // Advisor SSE typed protocol: classifier_command | text | done | error
        when (map.str("type").trim().lowercase()) {
            "classifier_command" -> {
                val cmd = map.str("command").trim().ifBlank { map.str("stage_key").trim() }
                val stageKey = map.str("stage_key").trim().takeIf { it.isNotEmpty() }
                    ?: cmd.takeIf { it.isNotEmpty() }
                val skipped = (map["classifierSkipped"] == true) || (map["classifier_skipped"] == true)
                return if (cmd.isNotEmpty()) {
                    SseLineResult.ClassifierCommand(
                        command = cmd,
                        stageKey = stageKey,
                        classifierSkipped = skipped
                    )
                } else {
                    SseLineResult.Ignore
                }
            }
            "ui_actions" -> {
                val actions = parseUiActionsList(map["actions"] as? List<*>)
                return if (actions.isNotEmpty()) {
                    SseLineResult.UiActions(actions)
                } else {
                    SseLineResult.Ignore
                }
            }
            "text" -> {
                val chunk = map["text"] as? String
                return if (!chunk.isNullOrEmpty()) SseLineResult.Delta(chunk) else SseLineResult.Ignore
            }
            "done" -> {
                return SseLineResult.Done
            }
            "error" -> {
                val msg = extractErrorFromMap(map)
                    ?: map.str("message").takeIf { it.isNotBlank() }
                    ?: "Ошибка генерации ответа"
                return SseLineResult.Error(msg)
            }
        }

        extractErrorFromMap(map)?.let { err ->
            return SseLineResult.Error(err)
        }

        if (map["done"] == true) {
            val tail = extractTextFromMap(map)
            return if (!tail.isNullOrEmpty()) SseLineResult.Delta(tail) else SseLineResult.Done
        }

        val deltaText = extractTextFromMap(map)
        return if (!deltaText.isNullOrEmpty()) {
            SseLineResult.Delta(deltaText)
        } else {
            SseLineResult.Ignore
        }
    }

    fun parseNonStreamingJsonReply(rawBody: String): String? {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("{")) return trimmed
        val map = parseJsonAny(trimmed) as? Map<*, *> ?: return null
        return extractTextFromMap(map)?.takeIf { it.isNotBlank() }
            ?: (map["data"] as? Map<*, *>)?.let(::extractTextFromMap)?.takeIf { it.isNotBlank() }
    }

    fun parseHistoryJson(rawJson: String): List<AiChatMessageUi> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val parsed = parseJsonAny(trimmed) ?: return emptyList()

        val items: List<*> = when (parsed) {
            is List<*> -> parsed
            is Map<*, *> -> {
                (parsed["messages"] as? List<*>)
                    ?: (parsed["history"] as? List<*>)
                    ?: (parsed["data"] as? List<*>)
                    ?: (parsed["items"] as? List<*>)
                    ?: (parsed["data"] as? Map<*, *>)?.let { inner ->
                        (inner["messages"] as? List<*>)
                            ?: (inner["history"] as? List<*>)
                            ?: (inner["items"] as? List<*>)
                    }
                    ?: emptyList<Any>()
            }
            else -> emptyList<Any>()
        }

        return buildList {
            items.forEachIndexed { i, entry ->
                val item = entry as? Map<*, *> ?: return@forEachIndexed
                val roleRaw = (item.str("role").ifBlank { item.str("sender") })
                    .trim()
                    .lowercase()
                val role = when (roleRaw) {
                    "user", "client", "human" -> AiChatRole.USER
                    "assistant", "ai", "bot", "model" -> AiChatRole.ASSISTANT
                    else -> return@forEachIndexed
                }
                val content = item.str("content")
                    .ifBlank { item.str("message") }
                    .ifBlank { item.str("text") }
                    .trim()
                if (content.isEmpty()) return@forEachIndexed

                val idVal = item.str("id").ifBlank { "hist_${i}_${role.name}" }
                val createdAt = item.str("created_at")
                    .ifBlank { item.str("createdAt") }
                    .ifBlank { item.str("timestamp") }
                    .takeIf { it.isNotBlank() }
                val stageKey = item.str("stage_key")
                    .ifBlank { item.str("stage") }
                    .takeIf { it.isNotBlank() }

                val uiActions = if (role == AiChatRole.ASSISTANT) {
                    parseUiActionsList(
                        (item["ui_actions"] as? List<*>) ?: (item["actions"] as? List<*>)
                    )
                } else {
                    emptyList()
                }

                add(
                    AiChatMessageUi(
                        id = idVal,
                        role = role,
                        content = content,
                        createdAt = createdAt,
                        stageKey = stageKey,
                        uiActions = uiActions
                    )
                )
            }
        }
    }

    internal fun parseUiActionsList(rawList: List<*>?): List<AdvisorUiAction> {
        if (rawList.isNullOrEmpty()) return emptyList()
        return rawList.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val type = AdvisorUiActionType.fromWire(
                obj.str("type").ifBlank { obj.str("action") }
            ) ?: return@mapNotNull null
            val label = obj.str("label")
                .ifBlank { obj.str("title") }
                .trim()
                .takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            val subtitle = obj.str("subtitle")
                .ifBlank { obj.str("description") }
                .trim()
                .takeIf { it.isNotEmpty() }
            val goalId = obj.intOrNull("goal_id") ?: obj.intOrNull("goalId")
            val prompt = obj.str("prompt")
                .ifBlank { obj.str("message") }
                .trim()
                .takeIf { it.isNotEmpty() }
            val primary = obj["primary"] == true

            AdvisorUiAction(
                type = type,
                label = label,
                subtitle = subtitle,
                goalId = goalId?.takeIf { it > 0 },
                prompt = prompt,
                primary = primary
            )
        }.take(4)
    }

    fun parseBrandingJson(
        rawJson: String,
        fallbackTagline: String = AiAssistantBranding.DEFAULT_TAGLINE
    ): AiAssistantBranding? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null" || !trimmed.startsWith("{")) return null
        val root = parseJsonAny(trimmed) as? Map<*, *> ?: return null
        val obj = (root["data"] as? Map<*, *>)
            ?: (root["settings"] as? Map<*, *>)
            ?: root
        val name = obj.str("display_name")
            .ifBlank { obj.str("name") }
            .takeIf { it.isNotBlank() }
            ?: AiAssistantBranding.DEFAULT_NAME
        val tagline = obj.str("tagline")
            .ifBlank { obj.str("description") }
            .takeIf { it.isNotBlank() }
            ?: fallbackTagline
        val avatarUrl = obj.str("avatar_url").takeIf { it.isNotBlank() }
        return AiAssistantBranding(
            displayName = name,
            tagline = tagline,
            avatarUrl = avatarUrl
        )
    }

    fun parseFirstStageKey(rawJson: String): String? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        val parsed = parseJsonAny(trimmed) ?: return null
        val arr: List<*> = when (parsed) {
            is List<*> -> parsed
            is Map<*, *> -> (parsed["stages"] as? List<*>) ?: (parsed["data"] as? List<*>) ?: emptyList<Any>()
            else -> emptyList<Any>()
        }
        val keys = arr.mapNotNull { entry ->
            when (entry) {
                is Map<*, *> -> entry.str("stage_key")
                    .ifBlank { entry.str("key") }
                    .ifBlank { entry.str("name") }
                    .trim()
                    .takeIf { it.isNotEmpty() }
                is String -> entry.trim().takeIf { it.isNotEmpty() && it != "null" }
                else -> null
            }
        }
        return keys.firstOrNull { it.equals("consulting", ignoreCase = true) }
            ?: keys.firstOrNull { it.contains("pfp", ignoreCase = true) }
            ?: keys.firstOrNull()
    }

    private fun extractErrorFromMap(map: Map<*, *>): String? {
        val errVal = map["error"] ?: return null
        return when (errVal) {
            is Map<*, *> -> errVal.str("message")
                .ifBlank { errVal.str("error") }
                .takeIf { it.isNotBlank() }
            is String -> errVal.takeIf { it.isNotBlank() && it != "null" }
            else -> null
        }
    }

    private fun extractTextFromMap(map: Map<*, *>): String? {
        // Standard OpenAI / OpenRouter SSE format: {"choices":[{"delta":{"content":"..."}}]}
        val choices = map["choices"] as? List<*>
        val firstChoice = choices?.firstOrNull() as? Map<*, *>
        if (firstChoice != null) {
            val deltaObj = firstChoice["delta"] as? Map<*, *>
            val deltaContent = deltaObj?.get("content") as? String
            if (!deltaContent.isNullOrEmpty()) return deltaContent

            val msgObj = firstChoice["message"] as? Map<*, *>
            val msgContent = msgObj?.get("content") as? String
            if (!msgContent.isNullOrEmpty()) return msgContent

            val choiceText = firstChoice["text"] as? String
            if (!choiceText.isNullOrEmpty()) return choiceText
        }

        // Direct fields used by custom SSE/JSON endpoints
        val directKeys = listOf("delta", "content", "chunk", "text", "response", "reply", "answer", "message")
        for (key in directKeys) {
            val value = map[key] ?: continue
            when (value) {
                is String -> if (value.isNotEmpty()) return value
                is Map<*, *> -> {
                    val inner = (value["content"] as? String).orEmpty()
                        .ifEmpty { (value["text"] as? String).orEmpty() }
                    if (inner.isNotEmpty()) return inner
                }
            }
        }
        return null
    }

    private fun Map<*, *>.str(key: String): String {
        val v = this[key] ?: return ""
        return when (v) {
            is String -> if (v == "null") "" else v
            is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
            else -> v.toString().takeIf { it != "null" }.orEmpty()
        }
    }

    private fun Map<*, *>.intOrNull(key: String): Int? {
        val v = this[key] ?: return null
        return when (v) {
            is Number -> v.toInt()
            is String -> v.trim().toIntOrNull()
            else -> null
        }
    }
}
