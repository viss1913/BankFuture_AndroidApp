package com.example.data.repository

import com.example.data.local.SessionPreferences
import com.example.data.model.AiAssistantBranding
import com.example.data.model.AiChatMessageUi
import com.example.data.model.AiChatStreamEvent
import com.example.data.remote.AthenaSseParser
import com.example.data.remote.RetrofitClientFactory
import com.example.data.remote.SseLineResult
import com.example.util.AuthValidators
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.squareup.moshi.Moshi
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class AthenaChatRepository(
    private val preferences: SessionPreferences
) {
    @Volatile
    private var inMemoryToken: String? = null

    private val clientFactory = RetrofitClientFactory { inMemoryToken }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private data class ResolvedConfig(
        val baseUrl: String,
        val projectKey: String
    )

    private suspend fun resolveConfig(): ResolvedConfig? {
        val session = preferences.sessionFlow.first()
        inMemoryToken = session.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(session.baseUrl) ?: return null
        val projectKey = session.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return ResolvedConfig(baseUrl = baseUrl, projectKey = projectKey)
    }

    fun defaultBranding(isClientRole: Boolean): AiAssistantBranding = AiAssistantBranding(
        displayName = AiAssistantBranding.DEFAULT_NAME,
        tagline = if (isClientRole) AiAssistantBranding.DEFAULT_TAGLINE else AiAssistantBranding.AGENT_TAGLINE
    )

    /**
     * Loads unified advisor history for the open financial plan:
     * GET /api/pfp/ai/advisor/history?client_id=<id> (agent)
     * GET /api/pfp/ai/advisor/history (client — resolved from Bearer token)
     */
    suspend fun loadHistory(
        clientId: Int?,
        isClientRole: Boolean
    ): ApiResult<List<AiChatMessageUi>> {
        val config = resolveConfig()
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")

        val url = buildAdvisorHistoryUrl(
            baseUrl = config.baseUrl,
            clientId = clientId,
            isClientRole = isClientRole
        ) ?: return ApiResult.Success(emptyList())

        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("x-project-key", config.projectKey)
                    .get()
                    .build()
                clientFactory.streamingOkHttpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        ApiResult.Success(AthenaSseParser.parseHistoryJson(raw))
                    } else if (resp.code == 404) {
                        ApiResult.Success(emptyList())
                    } else {
                        val err = resp.body?.string()
                        val msg = formatAdvisorHttpError(
                            code = resp.code,
                            parsedMessage = clientFactory.parseErrorMessage(err, resp.code)
                        )
                        ApiResult.Error(msg, resp.code)
                    }
                }
            } catch (e: IOException) {
                ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
            } catch (e: Exception) {
                ApiResult.Error(e.localizedMessage ?: "Не удалось загрузить историю чата")
            }
        }
    }

    /**
     * Streams advisor reply over SSE:
     * POST /api/pfp/ai/advisor/chat/stream
     * Body: { "message": "...", "client_id": 15 (agent), "goal_id": 3 (optional) }
     */
    fun streamMessage(
        message: String,
        clientId: Int?,
        goalId: Int? = null,
        isClientRole: Boolean
    ): Flow<AiChatStreamEvent> = callbackFlow {
        var activeCall: Call? = null
        val job = launch(Dispatchers.IO) {
            val config = resolveConfig()
            if (config == null) {
                trySend(AiChatStreamEvent.Error("Сначала укажите базовый URL сервера API"))
                close()
                return@launch
            }

            val jsonBody = buildAdvisorStreamBody(
                message = message,
                clientId = clientId,
                goalId = goalId,
                isClientRole = isClientRole
            )
            if (jsonBody == null) {
                trySend(AiChatStreamEvent.Error("Не удалось определить клиента для чата по финансовому плану"))
                close()
                return@launch
            }

            val url = buildAdvisorStreamUrl(config.baseUrl)

            try {
                val req = Request.Builder()
                    .url(url)
                    .header("x-project-key", config.projectKey)
                    .header("Accept", "text/event-stream, application/json")
                    .header("Cache-Control", "no-cache")
                    .post(jsonBody.toRequestBody(jsonMediaType))
                    .build()

                val call = clientFactory.streamingOkHttpClient.newCall(req)
                activeCall = call
                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val code = resp.code
                        val errBody = resp.body?.string()
                        val errMsg = formatAdvisorHttpError(
                            code = code,
                            parsedMessage = clientFactory.parseErrorMessage(errBody, code)
                        )
                        trySend(AiChatStreamEvent.Error(errMsg, code))
                        close()
                        return@launch
                    }

                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    val body = resp.body
                    if (body == null) {
                        trySend(AiChatStreamEvent.Error("Сервер вернул пустой ответ"))
                        close()
                        return@launch
                    }

                    if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                        val raw = body.string()
                        val reply = AthenaSseParser.parseNonStreamingJsonReply(raw)
                        if (!reply.isNullOrBlank()) {
                            trySend(AiChatStreamEvent.Delta(reply))
                            trySend(AiChatStreamEvent.Completed)
                        } else {
                            trySend(AiChatStreamEvent.Error("Ассистент вернул пустой ответ"))
                        }
                        close()
                        return@launch
                    }

                    var emittedAny = false
                    body.charStream().buffered().use { reader ->
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            when (val parsed = AthenaSseParser.parseSseLine(line)) {
                                SseLineResult.Ignore -> Unit
                                SseLineResult.Done -> break
                                is SseLineResult.ClassifierCommand -> {
                                    trySend(
                                        AiChatStreamEvent.ClassifierCommand(
                                            command = parsed.command,
                                            stageKey = parsed.stageKey,
                                            classifierSkipped = parsed.classifierSkipped
                                        )
                                    )
                                }
                                is SseLineResult.UiActions -> {
                                    trySend(AiChatStreamEvent.UiActions(parsed.actions))
                                }
                                is SseLineResult.Delta -> {
                                    emittedAny = true
                                    trySend(AiChatStreamEvent.Delta(parsed.text))
                                }
                                is SseLineResult.Error -> {
                                    trySend(AiChatStreamEvent.Error(parsed.message))
                                    close()
                                    return@launch
                                }
                            }
                        }
                    }

                    if (isActive) {
                        if (emittedAny) {
                            trySend(AiChatStreamEvent.Completed)
                        } else {
                            trySend(AiChatStreamEvent.Error("Ответ ассистента оказался пустым"))
                        }
                    }
                    close()
                }
            } catch (e: IOException) {
                if (!isActive) {
                    close()
                    return@launch
                }
                trySend(
                    AiChatStreamEvent.Error(
                        "Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}"
                    )
                )
                close()
            } catch (e: Exception) {
                if (!isActive) {
                    close()
                    return@launch
                }
                trySend(AiChatStreamEvent.Error(e.localizedMessage ?: "Ошибка AI-чата"))
                close()
            }
        }

        awaitClose {
            activeCall?.cancel()
            job.cancel()
        }
    }.flowOn(Dispatchers.IO)

    private fun formatAdvisorHttpError(code: Int, parsedMessage: String): String {
        val clean = parsedMessage.trim()
        return when {
            code == 403 && (clean.isEmpty() || clean.startsWith("Ошибка сервера")) ->
                "Нет доступа к этому финансовому плану (403)"
            code == 401 && (clean.isEmpty() || clean.startsWith("Ошибка сервера")) ->
                "Сессия истекла — войдите снова (401)"
            clean.isNotEmpty() -> clean
            else -> "Ошибка сервера ($code)"
        }
    }

    companion object {
        private val streamBodyMoshi: Moshi = Moshi.Builder().build()
        private val mapAdapter = streamBodyMoshi.adapter(Map::class.java)

        fun buildAdvisorStreamUrl(baseUrl: String): String {
            val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            return "${normalized}pfp/ai/advisor/chat/stream"
        }

        fun buildAdvisorHistoryUrl(
            baseUrl: String,
            clientId: Int?,
            isClientRole: Boolean
        ): String? {
            val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            return if (isClientRole) {
                "${normalized}pfp/ai/advisor/history"
            } else {
                val resolvedId = clientId?.takeIf { it > 0 } ?: return null
                "${normalized}pfp/ai/advisor/history?client_id=$resolvedId"
            }
        }

        fun buildAdvisorStreamBody(
            message: String,
            clientId: Int?,
            goalId: Int?,
            isClientRole: Boolean
        ): String? {
            val trimmed = message.trim()
            if (trimmed.isEmpty()) return null
            val payload = linkedMapOf<String, Any>("message" to trimmed)
            if (!isClientRole) {
                val resolvedId = clientId?.takeIf { it > 0 } ?: return null
                payload["client_id"] = resolvedId
            }
            if (goalId != null && goalId > 0) {
                payload["goal_id"] = goalId
            }
            return mapAdapter.toJson(payload)
        }
    }
}
