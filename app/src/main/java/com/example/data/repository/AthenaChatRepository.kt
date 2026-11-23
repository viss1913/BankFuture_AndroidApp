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
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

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

    suspend fun loadBranding(isClientRole: Boolean): AiAssistantBranding {
        if (!isClientRole) {
            return AiAssistantBranding(
                displayName = AiAssistantBranding.DEFAULT_NAME,
                tagline = AiAssistantBranding.AGENT_TAGLINE
            )
        }
        val config = resolveConfig() ?: return AiAssistantBranding()
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("${config.baseUrl}my/ai-b2c/settings")
                    .header("x-project-key", config.projectKey)
                    .get()
                    .build()
                clientFactory.streamingOkHttpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        AthenaSseParser.parseBrandingJson(raw) ?: AiAssistantBranding()
                    } else {
                        AiAssistantBranding()
                    }
                }
            } catch (_: Exception) {
                AiAssistantBranding()
            }
        }
    }

    suspend fun loadHistory(
        clientId: Int?,
        isClientRole: Boolean
    ): ApiResult<List<AiChatMessageUi>> {
        val config = resolveConfig()
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")

        val url = if (isClientRole) {
            "${config.baseUrl}my/ai-b2c/history"
        } else {
            if (clientId == null || clientId <= 0) {
                return ApiResult.Success(emptyList())
            }
            "${config.baseUrl}pfp/ai/agent-client/history/$clientId"
        }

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
                        ApiResult.Error(clientFactory.parseErrorMessage(err, resp.code), resp.code)
                    }
                }
            } catch (e: IOException) {
                ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
            } catch (e: Exception) {
                ApiResult.Error(e.localizedMessage ?: "Не удалось загрузить историю чата")
            }
        }
    }

    suspend fun clearHistory(
        clientId: Int?,
        isClientRole: Boolean
    ): ApiResult<Unit> {
        val config = resolveConfig()
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")

        val url = if (isClientRole) {
            "${config.baseUrl}my/ai-b2c/history"
        } else {
            if (clientId == null || clientId <= 0) {
                return ApiResult.Success(Unit)
            }
            "${config.baseUrl}pfp/ai/agent-client/history/$clientId"
        }

        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("x-project-key", config.projectKey)
                    .delete()
                    .build()
                clientFactory.streamingOkHttpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful || resp.code == 404) {
                        ApiResult.Success(Unit)
                    } else {
                        val err = resp.body?.string()
                        ApiResult.Error(clientFactory.parseErrorMessage(err, resp.code), resp.code)
                    }
                }
            } catch (e: IOException) {
                ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
            } catch (e: Exception) {
                ApiResult.Error(e.localizedMessage ?: "Не удалось очистить историю чата")
            }
        }
    }

    fun streamMessage(
        message: String,
        clientId: Int?,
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

            val attempts = buildEndpointAttempts(
                config = config,
                message = message,
                clientId = clientId,
                isClientRole = isClientRole
            )
            if (attempts.isEmpty()) {
                trySend(AiChatStreamEvent.Error("Не удалось определить клиента для AI-чата"))
                close()
                return@launch
            }

            var lastErrorMsg = "Не удалось получить ответ от ассистента"
            var lastErrorCode: Int? = null

            for ((index, attempt) in attempts.withIndex()) {
                if (!isActive) break
                val isLastAttempt = index == attempts.lastIndex
                try {
                    val req = Request.Builder()
                        .url(attempt.url)
                        .header("x-project-key", config.projectKey)
                        .header("Accept", "text/event-stream, application/json")
                        .header("Cache-Control", "no-cache")
                        .post(attempt.jsonBody.toRequestBody(jsonMediaType))
                        .build()

                    val call = clientFactory.streamingOkHttpClient.newCall(req)
                    activeCall = call
                    call.execute().use { resp ->
                        if (!resp.isSuccessful) {
                            val code = resp.code
                            val errBody = resp.body?.string()
                            lastErrorCode = code
                            lastErrorMsg = clientFactory.parseErrorMessage(errBody, code)
                            val canFallback = !isLastAttempt && (code == 404 || code == 405 || code == 501)
                            if (canFallback) {
                                return@use
                            } else {
                                trySend(AiChatStreamEvent.Error(lastErrorMsg, code))
                                close()
                                return@launch
                            }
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
                        return@launch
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
                    return@launch
                } catch (e: Exception) {
                    if (!isActive) {
                        close()
                        return@launch
                    }
                    trySend(AiChatStreamEvent.Error(e.localizedMessage ?: "Ошибка AI-чата"))
                    close()
                    return@launch
                }
            }

            trySend(AiChatStreamEvent.Error(lastErrorMsg, lastErrorCode))
            close()
        }

        awaitClose {
            activeCall?.cancel()
            job.cancel()
        }
    }.flowOn(Dispatchers.IO)

    private data class EndpointAttempt(
        val url: String,
        val jsonBody: String
    )

    private fun buildEndpointAttempts(
        config: ResolvedConfig,
        message: String,
        clientId: Int?,
        isClientRole: Boolean
    ): List<EndpointAttempt> {
        if (isClientRole) {
            val dynamicBody = JSONObject().apply {
                put("message", message)
            }.toString()
            val stageKey = resolveClientB2cStageKey(config)
            val stagedBody = JSONObject().apply {
                put("stage", stageKey)
                put("message", message)
            }.toString()
            return listOf(
                EndpointAttempt("${config.baseUrl}my/ai-b2c/chat/dynamic/stream", dynamicBody),
                EndpointAttempt("${config.baseUrl}my/ai-b2c/chat/stream", stagedBody),
                EndpointAttempt("${config.baseUrl}my/ai-b2c/chat", stagedBody)
            )
        }

        val resolvedClientId = clientId?.takeIf { it > 0 } ?: return emptyList()
        val agentBody = JSONObject().apply {
            put("client_id", resolvedClientId)
            put("message", message)
        }.toString()

        return listOf(
            EndpointAttempt("${config.baseUrl}pfp/ai/agent-client/chat/stream", agentBody),
            EndpointAttempt("${config.baseUrl}pfp/ai/plan-assistant/chat", agentBody)
        )
    }

    private fun resolveClientB2cStageKey(config: ResolvedConfig): String {
        return try {
            val request = Request.Builder()
                .url("${config.baseUrl}my/ai-b2c/stages")
                .header("x-project-key", config.projectKey)
                .get()
                .build()
            clientFactory.streamingOkHttpClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    AthenaSseParser.parseFirstStageKey(raw) ?: "consulting"
                } else {
                    "consulting"
                }
            }
        } catch (_: Exception) {
            "consulting"
        }
    }
}
