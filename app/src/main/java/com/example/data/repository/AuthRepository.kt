package com.example.data.repository

import com.example.data.local.SessionPreferences
import com.example.data.local.StoredSessionConfig
import com.example.data.model.ActivateAgentInviteRequest
import com.example.data.model.AgentAuthResponse
import com.example.data.model.AgentInvitePreviewResponse
import com.example.data.model.AgentRegisterStep1Request
import com.example.data.model.AuthMeResponse
import com.example.data.model.FamilyOfficeRegisterStep1Request
import com.example.data.model.ForgotPasswordRequest
import com.example.data.model.ForgotPasswordResponse
import com.example.data.model.LoginRequest
import com.example.data.model.ParsePartnerAgentRequest
import com.example.data.model.ParsePartnerAgentResponse
import com.example.data.model.PartnerIdWizardRequest
import com.example.data.model.PartnerIdWizardResponse
import com.example.data.model.VerificationCodeSentResponse
import com.example.data.model.VerifyRegistrationRequest
import com.example.data.remote.AgentAuthApi
import com.example.data.remote.RetrofitClientFactory
import com.example.util.AuthValidators
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
}

class AuthRepository(
    private val preferences: SessionPreferences
) {
    @Volatile
    private var inMemoryToken: String? = null

    private val clientFactory = RetrofitClientFactory { inMemoryToken }

    val sessionFlow: Flow<StoredSessionConfig> = preferences.sessionFlow

    suspend fun syncInMemoryTokenFromStore(): StoredSessionConfig {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        return config
    }

    suspend fun saveServerConfig(rawUrl: String, projectKey: String): ApiResult<String> {
        val normalized = AuthValidators.normalizeBaseUrl(rawUrl)
            ?: return ApiResult.Error("Введите корректный URL, начинающийся с http:// или https://")
        preferences.saveServerConfig(normalized, projectKey.trim())
        return ApiResult.Success(normalized)
    }

    suspend fun login(email: String, password: String, projectKey: String?): ApiResult<AgentAuthResponse> {
        val result = executeApiCall { api ->
            api.login(
                LoginRequest(
                    email = email.trim(),
                    password = password,
                    projectKey = projectKey?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }
        if (result is ApiResult.Success) {
            val token = result.data.token
            if (!token.isNullOrBlank()) {
                inMemoryToken = token
                preferences.saveAuthToken(token, email.trim())
            } else {
                return ApiResult.Error("Сервер не вернул JWT-токен")
            }
        }
        return result
    }

    suspend fun requestPasswordReset(
        email: String,
        projectKey: String?
    ): ApiResult<ForgotPasswordResponse> {
        return executeApiCall { api ->
            api.forgotPassword(
                ForgotPasswordRequest(
                    email = email.trim(),
                    projectKey = projectKey?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    suspend fun registerAgentStep1(request: AgentRegisterStep1Request): ApiResult<VerificationCodeSentResponse> {
        return executeApiCall { api -> api.registerAgentStep1(request) }
    }

    suspend fun verifyAgentRegistration(
        email: String,
        code: String,
        password: String
    ): ApiResult<AgentAuthResponse> {
        val result = executeApiCall { api ->
            api.verifyAgentRegistration(VerifyRegistrationRequest(email.trim(), code.trim(), password))
        }
        if (result is ApiResult.Success) {
            val token = result.data.token
            if (!token.isNullOrBlank()) {
                inMemoryToken = token
                preferences.saveAuthToken(token, email.trim())
            } else {
                return ApiResult.Error("Сервер не вернул JWT-токен")
            }
        }
        return result
    }

    suspend fun registerFamilyOfficeStep1(
        request: FamilyOfficeRegisterStep1Request
    ): ApiResult<VerificationCodeSentResponse> {
        return executeApiCall { api -> api.registerFamilyOfficeStep1(request) }
    }

    suspend fun verifyFamilyOfficeRegistration(
        email: String,
        code: String,
        password: String
    ): ApiResult<AgentAuthResponse> {
        val result = executeApiCall { api ->
            api.verifyFamilyOfficeRegistration(VerifyRegistrationRequest(email.trim(), code.trim(), password))
        }
        if (result is ApiResult.Success) {
            val token = result.data.token
            if (!token.isNullOrBlank()) {
                inMemoryToken = token
                preferences.saveAuthToken(token, email.trim())
            } else {
                return ApiResult.Error("Сервер не вернул JWT-токен")
            }
        }
        return result
    }

    suspend fun parsePartnerAgent(
        projectKey: String,
        partnerAgentId: String?,
        partnerRefUrl: String?
    ): ApiResult<ParsePartnerAgentResponse> {
        return executeApiCall { api ->
            api.parsePartnerAgent(
                ParsePartnerAgentRequest(
                    projectKey = projectKey.trim(),
                    partnerAgentId = partnerAgentId?.trim()?.takeIf { it.isNotBlank() },
                    partnerRefUrl = partnerRefUrl?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    suspend fun fetchMe(): ApiResult<AuthMeResponse> {
        return executeApiCall { api -> api.getMe() }
    }

    suspend fun previewInvite(token: String): ApiResult<AgentInvitePreviewResponse> {
        return executeApiCall { api -> api.previewAgentInvite(token.trim()) }
    }

    suspend fun activateInvite(token: String, password: String): ApiResult<AgentAuthResponse> {
        val result = executeApiCall { api ->
            api.activateAgentInvite(ActivateAgentInviteRequest(token = token.trim(), password = password))
        }
        if (result is ApiResult.Success) {
            val jwt = result.data.token
            if (!jwt.isNullOrBlank()) {
                inMemoryToken = jwt
                preferences.saveAuthToken(jwt, result.data.user?.email)
            } else {
                return ApiResult.Error("Сервер не вернул JWT-токен")
            }
        }
        return result
    }

    suspend fun submitPartnerIdWizard(
        action: String,
        partnerAgentId: String? = null,
        partnerRefUrl: String? = null
    ): ApiResult<PartnerIdWizardResponse> {
        return executeApiCall { api ->
            api.submitPartnerIdWizard(
                PartnerIdWizardRequest(
                    action = action,
                    partnerAgentId = partnerAgentId?.trim()?.takeIf { it.isNotBlank() },
                    partnerRefUrl = partnerRefUrl?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    suspend fun logout() {
        inMemoryToken = null
        preferences.clearAuthToken()
    }

    private suspend fun <T> executeApiCall(call: suspend (AgentAuthApi) -> Response<T>): ApiResult<T> {
        val config = preferences.sessionFlow.first()
        inMemoryToken = config.jwtToken
        val baseUrl = AuthValidators.normalizeBaseUrl(config.baseUrl)
            ?: return ApiResult.Error("Сначала укажите базовый URL сервера API")

        return try {
            val api = clientFactory.getApi(baseUrl)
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
        } catch (e: java.net.SocketTimeoutException) {
            ApiResult.Error(
                "Сервер не ответил за 30 сек (${e.localizedMessage ?: "таймаут TCP 443"}). " +
                    "Если API открывается с вашего устройства, проверьте на сервере доступ для зарубежных IP (облачный эмулятор работает из europe-west2) или фаервол/GeoIP."
            )
        } catch (e: IOException) {
            ApiResult.Error("Нет соединения с сервером: ${e.localizedMessage ?: "проверьте URL и интернет"}")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Непредвиденная ошибка запроса")
        }
    }
}
