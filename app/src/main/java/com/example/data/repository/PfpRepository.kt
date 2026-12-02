package com.example.data.repository

import android.util.Base64
import com.example.data.local.SessionPreferences
import com.example.data.model.AgentClientRow
import com.example.data.model.AgentClientsListResponse
import com.example.data.model.AuthMeResponse
import com.example.data.model.CalculationGoalPayload
import com.example.data.model.CalculationRequest
import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.data.model.EvaluateRiskProfileRequest
import com.example.data.model.EvaluateRiskProfileResponse
import com.example.data.model.FirstRunResponse
import com.example.data.model.FullClientRequest
import com.example.data.model.MyPlanClientData
import com.example.data.model.PortfolioClassDto
import com.example.data.model.RiskQuestionnaireV2
import com.example.data.model.SaveRiskProfileAnswersRequest
import com.example.data.model.SaveRiskProfileAnswersResponse
import com.example.data.model.SendBrokerAccountEmailRequest
import com.example.data.model.SendBrokerAccountEmailResponse
import com.example.data.model.SendLifeInsuranceEmailRequest
import com.example.data.model.SendLifeInsuranceEmailResponse
import com.example.data.model.SendReportEmailRequest
import com.example.data.model.SendReportEmailResponse
import com.example.data.remote.PfpApi
import com.example.data.remote.RetrofitClientFactory
import com.example.util.AuthValidators
import com.example.util.OnboardingFormatters
import com.squareup.moshi.Types
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response

data class ReportHtmlResult(
    val html: String,
    val baseUrl: String
)

data class ReportPdfFileResult(
    val file: File,
    val fileName: String
)

class PfpRepository(
    private val preferences: SessionPreferences
) {
    @Volatile
    private var inMemoryToken: String? = null

    private val clientFactory = RetrofitClientFactory { inMemoryToken }

    private val unsignedDownloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchPlansForProfile(
        profile: AuthMeResponse?,
        page: Int = 1,
        limit: Int = 100,
        knownLatestClientId: Int? = null
    ): ApiResult<AgentClientsListResponse> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)

        val role = profile?.role?.trim()?.lowercase()
        val isClientRole = role == "client" ||
            (profile != null && profile.agentId == null && role !in setOf("agent", "admin", "super_admin"))

        if (isClientRole) {
            return fetchClientRolePlans(
                api = api,
                projectKey = projectKey,
                primaryClientId = profile?.clientId,
                knownLatestClientId = knownLatestClientId
            )
        }

        suspend fun enrichWithLatestClientAndTailPages(
            firstPage: AgentClientsListResponse,
            fetchPage: suspend (Int) -> retrofit2.Response<okhttp3.ResponseBody>
        ): AgentClientsListResponse {
            val mergedById = linkedMapOf<Int, AgentClientRow>()
            firstPage.data.forEach { mergedById[it.id] = it }

            val pagination = firstPage.pagination
            val effectiveLimit = (pagination?.limit ?: limit).coerceAtLeast(1)
            val computedPagesFromTotal = if ((pagination?.total ?: 0) > firstPage.data.size) {
                ((pagination!!.total + effectiveLimit - 1) / effectiveLimit)
            } else {
                0
            }
            val effectiveTotalPages = maxOf(pagination?.totalPages ?: 0, computedPagesFromTotal)

            if (page == 1 && effectiveTotalPages > 1) {
                val pagesToFetch = if (effectiveTotalPages <= 10) {
                    (2..effectiveTotalPages).toList()
                } else {
                    buildList {
                        addAll(2..4)
                        addAll((effectiveTotalPages - 2)..effectiveTotalPages)
                    }.filter { it in 2..effectiveTotalPages }.distinct()
                }
                for (targetPage in pagesToFetch) {
                    val pageResp = runCatching { fetchPage(targetPage) }.getOrNull()
                    if (pageResp != null && pageResp.isSuccessful) {
                        val rawPage = pageResp.body()?.string().orEmpty()
                        PfpDashboardParser.parseClientsListJson(rawPage).data.forEach {
                            mergedById[it.id] = it
                        }
                    }
                }
            } else if (page == 1 && firstPage.data.size >= limit) {
                // Backend returned a full page without totalPages metadata — probe subsequent pages up to a safe cap
                var probePage = 2
                while (probePage <= 10) {
                    val pageResp = runCatching { fetchPage(probePage) }.getOrNull()
                    if (pageResp == null || !pageResp.isSuccessful) break
                    val rawPage = pageResp.body()?.string().orEmpty()
                    val parsedPage = PfpDashboardParser.parseClientsListJson(rawPage)
                    if (parsedPage.data.isEmpty()) break
                    val beforeSize = mergedById.size
                    parsedPage.data.forEach { mergedById[it.id] = it }
                    if (mergedById.size == beforeSize || parsedPage.data.size < limit) break
                    probePage += 1
                }
            }

            if (knownLatestClientId != null && knownLatestClientId > 0 && !mergedById.containsKey(knownLatestClientId)) {
                val latestCard = fetchClientCard(knownLatestClientId)
                if (latestCard != null) {
                    mergedById[latestCard.id] = latestCard
                }
            }

            return firstPage.copy(data = mergedById.values.toList())
        }

        return try {
            val primaryResponse = api.getClientsRaw(
                projectKey = projectKey,
                page = page,
                limit = limit,
                includeChatAi = "0"
            )
            if (primaryResponse.isSuccessful) {
                val raw = primaryResponse.body()?.string().orEmpty()
                val firstPage = PfpDashboardParser.parseClientsListJson(raw)
                val enriched = enrichWithLatestClientAndTailPages(firstPage) { targetPage ->
                    api.getClientsRaw(
                        projectKey = projectKey,
                        page = targetPage,
                        limit = limit,
                        includeChatAi = "0"
                    )
                }
                return ApiResult.Success(enriched)
            }

            val code = primaryResponse.code()
            val errorBody = primaryResponse.errorBody()?.string()

            if (code != 401) {
                val fallbackResponse = api.getAgentClientsFallbackRaw(
                    projectKey = projectKey,
                    page = page,
                    limit = limit
                )
                if (fallbackResponse.isSuccessful) {
                    val raw = fallbackResponse.body()?.string().orEmpty()
                    val firstPage = PfpDashboardParser.parseClientsListJson(raw)
                    val enriched = enrichWithLatestClientAndTailPages(firstPage) { targetPage ->
                        api.getAgentClientsFallbackRaw(
                            projectKey = projectKey,
                            page = targetPage,
                            limit = limit
                        )
                    }
                    return ApiResult.Success(enriched)
                }
            }

            val lowerError = errorBody.orEmpty().lowercase()
            val missingAgentInToken = code == 400 && (
                lowerError.contains("agent") || lowerError.contains("агент")
                )
            if (missingAgentInToken || (code == 403 && (profile?.clientId != null || knownLatestClientId != null))) {
                return fetchClientRolePlans(
                    api = api,
                    projectKey = projectKey,
                    primaryClientId = profile?.clientId,
                    knownLatestClientId = knownLatestClientId
                )
            }

            ApiResult.Error(clientFactory.parseErrorMessage(errorBody, code), code)
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Не удалось обработать список планов")
        }
    }

    private suspend fun fetchClientRolePlans(
        api: PfpApi,
        projectKey: String,
        primaryClientId: Int?,
        knownLatestClientId: Int?
    ): ApiResult<AgentClientsListResponse> {
        val candidateIds = listOfNotNull(
            primaryClientId?.takeIf { it > 0 },
            knownLatestClientId?.takeIf { it > 0 }
        ).distinct()
        if (candidateIds.isEmpty()) {
            return ApiResult.Success(AgentClientsListResponse(data = emptyList()))
        }
        val rows = linkedMapOf<Int, AgentClientRow>()
        var firstError: ApiResult.Error? = null
        for (id in candidateIds) {
            when (val single = fetchSingleClientPlan(api, projectKey, id)) {
                is ApiResult.Success -> single.data.data.forEach { rows[it.id] = it }
                is ApiResult.Error -> if (firstError == null) firstError = single
            }
        }
        return if (rows.isNotEmpty() || firstError == null) {
            ApiResult.Success(AgentClientsListResponse(data = rows.values.toList()))
        } else {
            firstError
        }
    }

    private suspend fun fetchSingleClientPlan(
        api: PfpApi,
        projectKey: String,
        clientId: Int?
    ): ApiResult<AgentClientsListResponse> {
        if (clientId == null || clientId <= 0) {
            return ApiResult.Success(AgentClientsListResponse(data = emptyList()))
        }
        return try {
            val response = api.getClientByIdRaw(projectKey = projectKey, clientId = clientId)
            if (response.isSuccessful) {
                val raw = response.body()?.string()?.trim().orEmpty()
                if (raw.isBlank()) {
                    ApiResult.Success(AgentClientsListResponse(data = emptyList()))
                } else {
                    val obj = JSONObject(raw)
                    val targetObj = obj.optJSONObject("client")
                        ?: obj.optJSONObject("data")
                        ?: obj
                    val row = PfpDashboardParser.parseClientRow(targetObj)
                    val list = if (row != null) listOf(row) else emptyList()
                    ApiResult.Success(AgentClientsListResponse(data = list))
                }
            } else if (response.code() == 404) {
                ApiResult.Success(AgentClientsListResponse(data = emptyList()))
            } else {
                val errorBody = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorBody, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Не удалось загрузить профиль планов клиента")
        }
    }

    suspend fun fetchClientCard(clientId: Int): AgentClientRow? {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl) ?: return null
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return try {
            val response = clientFactory.getPfpApi(baseUrl).getClientByIdRaw(projectKey, clientId)
            if (!response.isSuccessful) return null
            val raw = response.body()?.string()?.trim().orEmpty()
            if (raw.isBlank()) return null
            val obj = JSONObject(raw)
            val targetObj = obj.optJSONObject("client")
                ?: obj.optJSONObject("data")
                ?: obj
            PfpDashboardParser.parseClientRow(targetObj)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchClientDashboard(
        clientId: Int,
        fallbackRow: AgentClientRow? = null,
        isClientRole: Boolean = false
    ): ApiResult<ClientDashboardData> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)

        return try {
            val firstEndpoint = if (!isClientRole) {
                "GET ${baseUrl}pfp/clients/$clientId/plans?include_chat_ai=0"
            } else {
                "GET ${baseUrl}client/$clientId?include_chat_ai=0"
            }
            val firstResp = if (!isClientRole) {
                api.getClientPlansRaw(projectKey = projectKey, clientId = clientId, includeChatAi = "0")
            } else {
                api.getClientByIdRaw(projectKey = projectKey, clientId = clientId, includeChatAi = "0")
            }
            if (firstResp.isSuccessful) {
                val raw = firstResp.body()?.string().orEmpty()
                val parsed = PfpDashboardParser.parseClientDashboardJson(raw, fallbackRow)
                if (parsed != null) {
                    val debugText = formatDebugExchange(
                        endpoint = firstEndpoint,
                        projectKey = projectKey,
                        requestJson = null,
                        responseJson = raw
                    )
                    return ApiResult.Success(
                        enrichRiskProfileExplanationIfNeeded(api, projectKey, parsed, isClientRole)
                            .copy(rawDebugExchange = debugText)
                    )
                }
            }

            // Fallback to the alternative endpoint
            val altEndpoint = if (!isClientRole) {
                "GET ${baseUrl}client/$clientId?include_chat_ai=0"
            } else {
                "GET ${baseUrl}pfp/clients/$clientId/plans?include_chat_ai=0"
            }
            val altResp = if (!isClientRole) {
                api.getClientByIdRaw(projectKey = projectKey, clientId = clientId, includeChatAi = "0")
            } else {
                api.getClientPlansRaw(projectKey = projectKey, clientId = clientId, includeChatAi = "0")
            }
            if (altResp.isSuccessful) {
                val raw = altResp.body()?.string().orEmpty()
                val parsed = PfpDashboardParser.parseClientDashboardJson(raw, fallbackRow)
                if (parsed != null) {
                    val debugText = formatDebugExchange(
                        endpoint = altEndpoint,
                        projectKey = projectKey,
                        requestJson = null,
                        responseJson = raw
                    )
                    return ApiResult.Success(
                        enrichRiskProfileExplanationIfNeeded(api, projectKey, parsed, isClientRole)
                            .copy(rawDebugExchange = debugText)
                    )
                }
            }

            if (fallbackRow != null) {
                val fallbackCalc = PfpDashboardParser.parseCalculationResponseJson(fallbackRow.goalsSummary)
                return ApiResult.Success(
                    ClientDashboardData(
                        clientId = fallbackRow.id,
                        displayName = fallbackRow.displayName,
                        firstName = fallbackRow.firstName,
                        lastName = fallbackRow.lastName,
                        middleName = fallbackRow.middleName,
                        email = fallbackRow.email,
                        phone = fallbackRow.phone,
                        birthDate = fallbackRow.birthDate,
                        gender = fallbackRow.gender,
                        maritalStatus = fallbackRow.maritalStatus,
                        avgMonthlyIncome = fallbackRow.avgMonthlyIncome,
                        assetsTotal = fallbackRow.assetsTotal,
                        liabilitiesTotal = fallbackRow.liabilitiesTotal,
                        netWorth = fallbackRow.netWorth,
                        lastRebalanceAt = fallbackRow.lastRebalanceAt,
                        hasPlan = fallbackRow.hasAnyPfp,
                        riskProfileResult = fallbackRow.riskProfileResult,
                        calculation = fallbackCalc
                    )
                )
            }

            val code = altResp.code()
            val errorText = altResp.errorBody()?.string()
            ApiResult.Error(clientFactory.parseErrorMessage(errorText, code), code)
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Не удалось загрузить дашборд клиента")
        }
    }

    suspend fun fetchReportHtml(
        clientId: Int,
        includeCover: Boolean = true,
        includeSummary: Boolean = true,
        isClientRole: Boolean = false
    ): ApiResult<ReportHtmlResult> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)

        val query = "includeCover=${if (includeCover) "true" else "false"}&includeSummary=${if (includeSummary) "true" else "false"}"
        val candidates = if (isClientRole) {
            listOf(
                "my/plan/report/html?$query",
                "my/reports/html?$query",
                "my/plan/report?format=html&$query",
                "pfp/reports/$clientId/html?$query",
                "pfp/reports/$clientId?format=html&$query",
                "pfp/reports/$clientId?$query"
            )
        } else {
            listOf(
                "pfp/reports/$clientId/html?$query",
                "pfp/reports/$clientId?format=html&$query",
                "pfp/reports/$clientId?$query",
                "my/plan/report/html?$query"
            )
        }

        var lastCode = 404
        var lastErrorMsg: String? = null

        for (endpoint in candidates) {
            try {
                val response = api.fetchRawEndpoint(projectKey = projectKey, relativeOrAbsoluteUrl = endpoint)
                if (response.isSuccessful) {
                    val contentType = response.headers()["Content-Type"].orEmpty().lowercase()
                    val bodyStr = withContext(Dispatchers.IO) {
                        response.body()?.string().orEmpty()
                    }
                    val trimmed = bodyStr.trim()
                    if (contentType.contains("text/html") ||
                        trimmed.startsWith("<!doctype", ignoreCase = true) ||
                        trimmed.startsWith("<html", ignoreCase = true) ||
                        trimmed.startsWith("<div", ignoreCase = true)
                    ) {
                        return ApiResult.Success(ReportHtmlResult(html = bodyStr, baseUrl = baseUrl))
                    }
                    if (trimmed.startsWith("{")) {
                        val obj = JSONObject(trimmed)
                        val htmlInline = obj.optString("html", "").ifBlank {
                            obj.optString("report_html", "")
                        }.ifBlank {
                            obj.optString("content", "")
                        }
                        if (htmlInline.isNotBlank()) {
                            return ApiResult.Success(ReportHtmlResult(html = htmlInline, baseUrl = baseUrl))
                        }
                        val remoteUrl = obj.optString("url", "").ifBlank {
                            obj.optString("report_url", "")
                        }.ifBlank {
                            obj.optString("html_url", "")
                        }
                        if (remoteUrl.startsWith("http")) {
                            val downloadedHtml = downloadTextFromExternalUrl(remoteUrl)
                            if (!downloadedHtml.isNullOrBlank()) {
                                return ApiResult.Success(ReportHtmlResult(html = downloadedHtml, baseUrl = baseUrl))
                            }
                        }
                    }
                } else {
                    lastCode = response.code()
                    lastErrorMsg = response.errorBody()?.string()
                    if (lastCode == 401) {
                        return ApiResult.Error(clientFactory.parseErrorMessage(lastErrorMsg, lastCode), lastCode)
                    }
                }
            } catch (e: IOException) {
                return ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
            } catch (_: Exception) {
                // try next candidate
            }
        }
        return ApiResult.Error(clientFactory.parseErrorMessage(lastErrorMsg, lastCode), lastCode)
    }

    suspend fun fetchReportPdfToFile(
        cacheDir: File,
        clientId: Int,
        includeCover: Boolean = true,
        includeSummary: Boolean = true,
        isClientRole: Boolean = false
    ): ApiResult<ReportPdfFileResult> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)

        val query = "includeCover=${if (includeCover) "true" else "false"}&includeSummary=${if (includeSummary) "true" else "false"}"
        val candidates = if (isClientRole) {
            listOf(
                "my/reports/pdf?$query",
                "my/plan/report/pdf?$query",
                "pfp/reports/$clientId/pdf?$query"
            )
        } else {
            listOf(
                "pfp/reports/$clientId/pdf?$query",
                "my/reports/pdf?$query"
            )
        }

        var lastCode = 404
        var lastErrorMsg: String? = null

        for (endpoint in candidates) {
            try {
                val response = api.fetchRawEndpoint(projectKey = projectKey, relativeOrAbsoluteUrl = endpoint)
                if (response.isSuccessful) {
                    val bytes = withContext(Dispatchers.IO) {
                        response.body()?.bytes() ?: ByteArray(0)
                    }
                    val disposition = response.headers()["Content-Disposition"]
                    val suggestedName = parseFilenameFromHeader(disposition)
                        ?: "Finplan-otchyot-$clientId.pdf"

                    val resolvedBytes = resolvePdfBytesFromPayload(bytes)
                    if (resolvedBytes != null && resolvedBytes.isNotEmpty()) {
                        val file = withContext(Dispatchers.IO) {
                            val dir = File(cacheDir, "reports").apply { mkdirs() }
                            val target = File(dir, suggestedName)
                            target.writeBytes(resolvedBytes)
                            target
                        }
                        return ApiResult.Success(ReportPdfFileResult(file = file, fileName = suggestedName))
                    }
                } else {
                    lastCode = response.code()
                    lastErrorMsg = response.errorBody()?.string()
                    if (lastCode == 401) {
                        return ApiResult.Error(clientFactory.parseErrorMessage(lastErrorMsg, lastCode), lastCode)
                    }
                }
            } catch (e: IOException) {
                return ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
            } catch (_: Exception) {
                // try next candidate
            }
        }
        return ApiResult.Error(clientFactory.parseErrorMessage(lastErrorMsg, lastCode), lastCode)
    }

    private suspend fun resolvePdfBytesFromPayload(rawBytes: ByteArray): ByteArray? {
        if (rawBytes.size >= 4 &&
            rawBytes[0] == '%'.code.toByte() &&
            rawBytes[1] == 'P'.code.toByte() &&
            rawBytes[2] == 'D'.code.toByte() &&
            rawBytes[3] == 'F'.code.toByte()
        ) {
            return rawBytes
        }
        val text = rawBytes.toString(Charsets.UTF_8).trim()
        if (!text.startsWith("{")) return null
        val obj = JSONObject(text)
        val b64 = obj.optString("pdf_base64", "").ifBlank { obj.optString("base64", "") }
        if (b64.isNotBlank()) {
            val cleaned = b64.substringAfter("base64,", b64).trim()
            return Base64.decode(cleaned, Base64.DEFAULT)
        }
        val signedUrl = obj.optString("url", "")
            .ifBlank { obj.optString("pdf_url", "") }
            .ifBlank { obj.optString("download_url", "") }
        if (signedUrl.startsWith("http")) {
            return withContext(Dispatchers.IO) {
                unsignedDownloadClient.newCall(Request.Builder().url(signedUrl).get().build()).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.bytes() else null
                }
            }
        }
        return null
    }

    private suspend fun downloadTextFromExternalUrl(url: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                unsignedDownloadClient.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun parseFilenameFromHeader(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val match = Regex("""filename\*?=(?:UTF-8''|"?)([^";]+)""", RegexOption.IGNORE_CASE)
            .find(disposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.trim('"')
    }

    suspend fun sendReportPdfEmail(
        clientId: Int,
        includeCover: Boolean = true,
        includeSummary: Boolean = true
    ): ApiResult<SendReportEmailResponse> {
        val config = preferences.sessionFlow.first()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return executeApiCall { api ->
            api.sendReportPdfEmail(
                projectKey = projectKey,
                clientId = clientId,
                body = SendReportEmailRequest(
                    includeCover = includeCover,
                    includeSummary = includeSummary
                )
            )
        }
    }

    suspend fun fetchPortfolioClasses(): List<PortfolioClassDto> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return defaultPortfolioClasses()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }

        return try {
            val response = clientFactory.getPfpApi(baseUrl).getPortfolioClassesRaw(projectKey)
            if (response.isSuccessful) {
                val raw = response.body()?.string()?.trim().orEmpty()
                parsePortfolioClassesJson(raw).ifEmpty { defaultPortfolioClasses() }
            } else {
                defaultPortfolioClasses()
            }
        } catch (_: Exception) {
            defaultPortfolioClasses()
        }
    }

    suspend fun fetchRiskQuestionnaire(): ApiResult<RiskQuestionnaireV2?> {
        val config = preferences.sessionFlow.first()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val primary = executeApiCall { api -> api.getRiskQuestionnaireV2(projectKey) }
        if (primary is ApiResult.Success && primary.data.questionnaire != null) {
            return ApiResult.Success(primary.data.questionnaire)
        }
        return when (val guest = executeApiCall { api -> api.getClientRiskQuestionnaireV2(projectKey) }) {
            is ApiResult.Success -> ApiResult.Success(guest.data.questionnaire)
            is ApiResult.Error -> {
                if (primary is ApiResult.Error) ApiResult.Error(primary.message, primary.code)
                else ApiResult.Error(guest.message, guest.code)
            }
        }
    }

    suspend fun evaluateRiskProfile(
        request: EvaluateRiskProfileRequest
    ): ApiResult<EvaluateRiskProfileResponse> {
        val config = preferences.sessionFlow.first()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return executeApiCall { api -> api.evaluateRiskProfile(projectKey = projectKey, body = request) }
    }

    suspend fun saveRiskProfileAnswers(
        clientId: Int?,
        answers: Map<String, String>,
        versionId: Int
    ): ApiResult<SaveRiskProfileAnswersResponse> {
        val config = preferences.sessionFlow.first()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return executeApiCall { api ->
            api.saveRiskProfileAnswers(
                projectKey = projectKey,
                clientId = clientId,
                body = SaveRiskProfileAnswersRequest(
                    riskProfileAnswers = answers,
                    riskQuestionnaireVersionId = versionId
                )
            )
        }
    }

    suspend fun fetchRiskProfileAnswers(
        clientId: Int?
    ): ApiResult<SaveRiskProfileAnswersResponse> {
        val config = preferences.sessionFlow.first()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return executeApiCall { api -> api.getRiskProfileAnswers(projectKey = projectKey, clientId = clientId) }
    }

    suspend fun sendBrokerAccountEmail(
        clientId: Int,
        openUrl: String? = null,
        shortDescription: String? = null
    ): ApiResult<SendBrokerAccountEmailResponse> {
        val config = preferences.sessionFlow.first()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return executeApiCall { api ->
            api.sendBrokerAccountEmail(
                projectKey = projectKey,
                clientId = clientId,
                body = SendBrokerAccountEmailRequest(
                    openUrl = openUrl,
                    shortDescription = shortDescription
                )
            )
        }
    }

    suspend fun sendLifeInsuranceEmail(
        clientId: Int,
        offerUrl: String? = null,
        shortDescription: String? = null
    ): ApiResult<SendLifeInsuranceEmailResponse> {
        val config = preferences.sessionFlow.first()
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        return executeApiCall { api ->
            api.sendLifeInsuranceEmail(
                projectKey = projectKey,
                clientId = clientId,
                body = SendLifeInsuranceEmailRequest(
                    offerUrl = offerUrl,
                    shortDescription = shortDescription
                )
            )
        }
    }

    suspend fun calculateClientPlan(
        request: CalculationRequest
    ): ApiResult<CalculationResponse> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)
        // POST /api/client/calculate is a public stateless endpoint: passing an already-registered
        // client's email triggers a duplicate-email rejection on backend even when authenticated.
        val sanitizedRequest = request.copy(
            client = request.client?.copy(
                email = null,
                phone = null
            )
        )
        return try {
            val response = api.calculateClientPlanRaw(projectKey = projectKey, body = sanitizedRequest)
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                val parsed = parseCalculationEnvelope(raw)
                if (parsed != null) {
                    val reqJson = runCatching {
                        clientFactory.moshi.adapter(CalculationRequest::class.java).toJson(sanitizedRequest)
                    }.getOrNull()
                    ApiResult.Success(
                        parsed.copy(
                            rawDebugExchange = formatDebugExchange(
                                endpoint = "POST ${baseUrl}client/calculate",
                                projectKey = projectKey,
                                requestJson = reqJson,
                                responseJson = raw
                            )
                        )
                    )
                } else {
                    ApiResult.Error("Не удалось разобрать ответ пересчёта плана", response.code())
                }
            } else {
                val errorText = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorText, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка пересчёта")
        }
    }

    suspend fun submitMyPlanCalculation(
        request: CalculationRequest
    ): ApiResult<CalculationResponse> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)
        return try {
            val response = api.submitMyPlanFirstRunRaw(projectKey = projectKey, body = request)
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                val parsed = parseCalculationEnvelope(raw)
                if (parsed != null) {
                    val reqJson = runCatching {
                        clientFactory.moshi.adapter(CalculationRequest::class.java).toJson(request)
                    }.getOrNull()
                    ApiResult.Success(
                        parsed.copy(
                            rawDebugExchange = formatDebugExchange(
                                endpoint = "POST ${baseUrl}my/plan/first-run",
                                projectKey = projectKey,
                                requestJson = reqJson,
                                responseJson = raw
                            )
                        )
                    )
                } else {
                    ApiResult.Error("Не удалось разобрать ответ сохранения пересчёта плана", response.code())
                }
            } else {
                val errorText = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorText, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка сохранения пересчёта")
        }
    }

    fun serializeCalculation(calculation: CalculationResponse): String? {
        return runCatching {
            clientFactory.moshi.adapter(CalculationResponse::class.java).toJson(calculation)
        }.getOrNull()
    }

    fun deserializeCalculation(rawJson: String): CalculationResponse? {
        return runCatching {
            clientFactory.moshi.adapter(CalculationResponse::class.java).fromJson(rawJson)
        }.getOrNull() ?: PfpDashboardParser.parseCalculationResponseJson(rawJson)
    }

    suspend fun recalculateGoal(
        goalId: Int,
        goal: CalculationGoalPayload
    ): ApiResult<CalculationResponse> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)
        return try {
            val response = api.recalculateMyGoalRaw(
                projectKey = projectKey,
                goalId = goalId,
                body = goal
            )
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                val parsed = parseCalculationEnvelope(raw)
                if (parsed != null) {
                    val reqJson = runCatching {
                        clientFactory.moshi.adapter(CalculationGoalPayload::class.java).toJson(goal)
                    }.getOrNull()
                    ApiResult.Success(
                        parsed.copy(
                            rawDebugExchange = formatDebugExchange(
                                endpoint = "POST ${baseUrl}my/plan/$goalId/recalculate",
                                projectKey = projectKey,
                                requestJson = reqJson,
                                responseJson = raw
                            )
                        )
                    )
                } else {
                    ApiResult.Error("Не удалось разобрать ответ пересчёта цели", response.code())
                }
            } else {
                val errorText = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorText, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка пересчёта")
        }
    }

    suspend fun addMyPlanGoal(
        goal: CalculationGoalPayload
    ): ApiResult<CalculationResponse> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)
        return try {
            val response = api.addMyPlanGoalRaw(projectKey = projectKey, body = goal)
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                val parsed = parseCalculationEnvelope(raw)
                if (parsed != null) {
                    val reqJson = runCatching {
                        clientFactory.moshi.adapter(CalculationGoalPayload::class.java).toJson(goal)
                    }.getOrNull()
                    ApiResult.Success(
                        parsed.copy(
                            rawDebugExchange = formatDebugExchange(
                                endpoint = "POST ${baseUrl}my/plan/goals",
                                projectKey = projectKey,
                                requestJson = reqJson,
                                responseJson = raw
                            )
                        )
                    )
                } else {
                    ApiResult.Error("Не удалось разобрать ответ добавления цели", response.code())
                }
            } else {
                val errorText = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorText, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка добавления цели")
        }
    }

    suspend fun deleteMyPlanGoal(
        goalId: Int
    ): ApiResult<Unit> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)
        return try {
            val response = api.deleteMyPlanGoal(projectKey = projectKey, goalId = goalId)
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                val errorText = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorText, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка удаления цели")
        }
    }

    private fun parseCalculationEnvelope(raw: String): CalculationResponse? {
        return PfpDashboardParser.parseFirstRunResponseJson(raw)?.calculation
            ?: PfpDashboardParser.parseCalculationResponseJson(raw)
            ?: runCatching {
                clientFactory.moshi.adapter(CalculationResponse::class.java).fromJson(raw)
            }.getOrNull()
    }

    suspend fun submitFirstRun(
        request: FullClientRequest,
        isClientRole: Boolean = false,
        knownClientId: Int? = null
    ): ApiResult<FirstRunResponse> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")
        val projectKey = config.projectKey.ifBlank { SessionPreferences.DEFAULT_PROJECT_KEY }
        val api = clientFactory.getPfpApi(baseUrl)

        if (isClientRole) {
            val fullName = listOf(
                request.client.lastName,
                request.client.firstName,
                request.client.middleName.orEmpty()
            ).filter { it.isNotBlank() }.joinToString(" ")

            val calcGoals = request.goals.orEmpty().map { g ->
                CalculationGoalPayload(
                    goalTypeId = g.goalTypeId,
                    name = g.name,
                    targetAmount = g.targetAmount,
                    desiredMonthlyIncome = g.desiredMonthlyIncome,
                    termMonths = g.termMonths,
                    riskProfile = g.riskProfile,
                    riskProfileExtended = g.riskProfileExtended,
                    initialCapital = g.initialCapital,
                    inflationRate = g.inflationRate,
                    avgMonthlyIncome = g.avgMonthlyIncome,
                    monthlyReplenishment = g.monthlyReplenishment,
                    paymentVariant = if (g.goalTypeId == 5) 12 else null,
                    program = if (g.goalTypeId == 5) "base" else null
                )
            }
            val myPlanBody = CalculationRequest(
                goals = calcGoals,
                client = MyPlanClientData(
                    birthDate = request.client.birthDate,
                    sex = request.client.sex ?: request.client.gender,
                    fio = fullName.takeIf { it.isNotBlank() },
                    phone = request.client.phone,
                    email = request.client.email,
                    avgMonthlyIncome = request.client.avgMonthlyIncome?.takeIf { it > 0.0 }
                        ?: request.goals?.firstNotNullOfOrNull { it.avgMonthlyIncome?.takeIf { v -> v > 0.0 } },
                    totalLiquidCapital = request.client.totalLiquidCapital,
                    riskProfileAnswers = request.client.riskProfileAnswers,
                    riskQuestionnaireVersionId = request.client.riskQuestionnaireVersionId,
                    familyProfile = request.client.familyProfile,
                    enableChildrenTaxDeduction = request.client.enableChildrenTaxDeduction,
                    taxChildren = request.client.taxChildren
                )
            )
            try {
                val myPlanResp = api.submitMyPlanFirstRunRaw(projectKey = projectKey, body = myPlanBody)
                if (myPlanResp.isSuccessful) {
                    val raw = myPlanResp.body()?.string().orEmpty()
                    val parsed = PfpDashboardParser.parseFirstRunResponseJson(raw)
                        ?: FirstRunResponse(
                            clientId = knownClientId,
                            calculation = PfpDashboardParser.parseCalculationResponseJson(raw)
                        )
                    val reqJson = runCatching {
                        clientFactory.moshi.adapter(CalculationRequest::class.java).toJson(myPlanBody)
                    }.getOrNull()
                    return ApiResult.Success(
                        parsed.copy(
                            clientId = parsed.clientId ?: knownClientId,
                            rawDebugExchange = formatDebugExchange(
                                endpoint = "POST ${baseUrl}my/plan/first-run",
                                projectKey = projectKey,
                                requestJson = reqJson,
                                responseJson = raw
                            )
                        )
                    )
                }
                val code = myPlanResp.code()
                if (code != 404 && code != 403 && code != 400) {
                    val errorText = myPlanResp.errorBody()?.string()
                    return ApiResult.Error(clientFactory.parseErrorMessage(errorText, code), code)
                }
            } catch (e: IOException) {
                return ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
            } catch (_: Exception) {
                // Fall through to /client/first-run
            }
        }

        return try {
            val response = api.submitFirstRunRaw(projectKey = projectKey, body = request)
            if (response.isSuccessful) {
                val raw = response.body()?.string().orEmpty()
                val parsed = PfpDashboardParser.parseFirstRunResponseJson(raw)
                    ?: runCatching {
                        clientFactory.moshi.adapter(FirstRunResponse::class.java).fromJson(raw)
                    }.getOrNull()
                if (parsed != null) {
                    val reqJson = runCatching {
                        clientFactory.moshi.adapter(FullClientRequest::class.java).toJson(request)
                    }.getOrNull()
                    ApiResult.Success(
                        parsed.copy(
                            rawDebugExchange = formatDebugExchange(
                                endpoint = "POST ${baseUrl}client/first-run",
                                projectKey = projectKey,
                                requestJson = reqJson,
                                responseJson = raw
                            )
                        )
                    )
                } else {
                    ApiResult.Error("Не удалось разобрать ответ расчёта сервера", response.code())
                }
            } else {
                val errorText = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorText, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка расчёта")
        }
    }

    private fun formatDebugExchange(
        endpoint: String,
        projectKey: String,
        requestJson: String?,
        responseJson: String
    ): String {
        val prettyReq = requestJson?.let(::prettyPrintJson)
        val prettyResp = prettyPrintJson(responseJson)
        return buildString {
            appendLine("=== ENDPOINT ===")
            appendLine(endpoint)
            appendLine("x-project-key: $projectKey")
            if (!prettyReq.isNullOrBlank()) {
                appendLine()
                appendLine("=== REQUEST JSON ===")
                appendLine(prettyReq)
            }
            appendLine()
            appendLine("=== RESPONSE JSON ===")
            appendLine(prettyResp)
        }
    }

    private fun prettyPrintJson(raw: String): String {
        val trimmed = raw.trim()
        return try {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> trimmed
            }
        } catch (_: Exception) {
            trimmed
        }
    }

    private suspend fun enrichRiskProfileExplanationIfNeeded(
        api: PfpApi,
        projectKey: String,
        dashboard: ClientDashboardData,
        isClientRole: Boolean
    ): ClientDashboardData {
        if (dashboard.riskProfileResult?.explanation != null) return dashboard
        return try {
            val resp = api.getRiskProfileAnswers(
                projectKey = projectKey,
                clientId = if (isClientRole) null else dashboard.clientId
            )
            if (!resp.isSuccessful) return dashboard
            val body = resp.body() ?: return dashboard
            val mergedExplanation = body.riskProfileExplanation ?: body.riskProfileResult?.explanation
            val serverResult = body.riskProfileResult?.let { r ->
                if (r.explanation == null && mergedExplanation != null) r.copy(explanation = mergedExplanation) else r
            } ?: dashboard.riskProfileResult?.copy(explanation = mergedExplanation)
            if (serverResult != null) dashboard.copy(riskProfileResult = serverResult) else dashboard
        } catch (_: Exception) {
            dashboard
        }
    }

    private fun parsePortfolioClassesJson(raw: String): List<PortfolioClassDto> {
        if (raw.isBlank()) return emptyList()
        return try {
            val listType = Types.newParameterizedType(List::class.java, PortfolioClassDto::class.java)
            val adapter = clientFactory.moshi.adapter<List<PortfolioClassDto>>(listType)
            when {
                raw.startsWith("[") -> adapter.fromJson(raw).orEmpty()
                raw.startsWith("{") -> {
                    val obj = JSONObject(raw)
                    val arr: JSONArray? = obj.optJSONArray("data")
                        ?: obj.optJSONArray("classes")
                        ?: obj.optJSONArray("items")
                    if (arr != null) adapter.fromJson(arr.toString()).orEmpty() else emptyList()
                }
                else -> emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun <T> executeApiCall(call: suspend (PfpApi) -> Response<T>): ApiResult<T> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")

        return try {
            val api = clientFactory.getPfpApi(baseUrl)
            val response = call(api)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error("Пустой ответ сервера", response.code())
                }
            } else {
                val errorText = response.errorBody()?.string()
                ApiResult.Error(
                    clientFactory.parseErrorMessage(errorText, response.code()),
                    response.code()
                )
            }
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка запроса")
        }
    }

    companion object {
        fun parseClientsListJson(raw: String): AgentClientsListResponse =
            PfpDashboardParser.parseClientsListJson(raw)

        fun parseClientRow(obj: JSONObject): AgentClientRow? =
            PfpDashboardParser.parseClientRow(obj)

        fun defaultPortfolioClasses(): List<PortfolioClassDto> = listOf(
            PortfolioClassDto(id = 1, code = "PENSION", name = "Пенсия"),
            PortfolioClassDto(id = 2, code = "PASSIVE_INCOME", name = "Пассивный доход"),
            PortfolioClassDto(id = 3, code = "INVESTMENT", name = "Сохранить и приумножить"),
            PortfolioClassDto(id = 4, code = "OTHER", name = "Прочие цели"),
            PortfolioClassDto(id = 5, code = "LIFE", name = "Защита семьи (НСЖ)"),
            PortfolioClassDto(id = 7, code = "FIN_RESERVE", name = "Финансовый резерв"),
            PortfolioClassDto(id = 8, code = "RENT", name = "Рентный доход"),
            PortfolioClassDto(id = 11, code = "INHERITANCE", name = "Наследство и передача капитала")
        )

        /**
         * Used strictly in offline local preview mode (when user clicked "Пройти без авторизации").
         * Live authenticated sessions always fetch real server HTML/PDF via API.
         */
        fun buildLocalPreviewReportHtml(dashboard: ClientDashboardData): String {
            val summary = dashboard.calculation?.summary
            val goalsRows = dashboard.calculation?.goals.orEmpty().joinToString("\n") { g ->
                val cap = g.summary?.projectedCapitalAtEnd?.takeIf { it > 0.0 }
                    ?: g.summary?.totalCapitalAtEnd?.takeIf { it > 0.0 }
                    ?: g.summary?.requiredCapitalAtEnd?.takeIf { it > 0.0 }
                    ?: g.passiveIncomeCalculation?.requiredCapital?.takeIf { it > 0.0 }
                    ?: g.details?.targetCapitalRequired?.takeIf { it > 0.0 }
                    ?: g.financials?.costWithInflation?.takeIf { it > 0.0 }
                    ?: g.summary?.initialCapital
                    ?: 0.0
                val monthly = g.summary?.monthlyReplenishment ?: 0.0
                """
                <tr>
                    <td>${escapeHtml(g.goalName ?: "Цель")}</td>
                    <td>${OnboardingFormatters.formatRub(g.summary?.initialCapital)}</td>
                    <td>${OnboardingFormatters.formatRub(monthly)}</td>
                    <td><strong>${OnboardingFormatters.formatRub(cap)}</strong></td>
                </tr>
                """.trimIndent()
            }
            return """
                <!DOCTYPE html>
                <html lang="ru">
                <head>
                    <meta charset="utf-8" />
                    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                    <style>
                        body { font-family: -apple-system, Roboto, sans-serif; background:#F8F7F2; color:#18241F; margin:0; padding:20px; }
                        .hero { background:linear-gradient(135deg,#0A3025,#144B3A); color:#FAF9F5; padding:24px; border-radius:16px; }
                        .gold { color:#E5BE6D; font-size:12px; letter-spacing:1px; text-transform:uppercase; }
                        h1 { margin:8px 0 4px; font-size:24px; }
                        .kpi { font-size:28px; font-weight:700; color:#E5BE6D; margin-top:12px; }
                        .card { background:#FFFFFF; border:1px solid #DCE3DF; border-radius:14px; padding:16px; margin-top:16px; }
                        table { width:100%; border-collapse:collapse; margin-top:8px; font-size:13px; }
                        th, td { text-align:left; padding:10px 6px; border-bottom:1px solid #EAECEB; }
                        th { color:#556B62; font-weight:600; }
                    </style>
                </head>
                <body>
                    <div class="hero">
                        <div class="gold">Персональный финансовый план • Демо-отчёт</div>
                        <h1>${escapeHtml(dashboard.displayName)}</h1>
                        <div>Совокупный прогнозный капитал</div>
                        <div class="kpi">${OnboardingFormatters.formatRub(summary?.totalCapital)}</div>
                    </div>
                    <div class="card">
                        <h3>Цели финансового плана (${dashboard.calculation?.goals?.size ?: 0})</h3>
                        <table>
                            <thead>
                                <tr><th>Цель</th><th>Старт</th><th>Взнос/мес</th><th>Итог</th></tr>
                            </thead>
                            <tbody>$goalsRows</tbody>
                        </table>
                    </div>
                </body>
                </html>
            """.trimIndent()
        }

        private fun escapeHtml(text: String): String =
            text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
    }
}
