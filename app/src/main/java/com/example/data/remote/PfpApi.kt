package com.example.data.remote

import com.example.data.model.CalculationGoalPayload
import com.example.data.model.CalculationRequest
import com.example.data.model.CalculationResponse
import com.example.data.model.EvaluateRiskProfileRequest
import com.example.data.model.EvaluateRiskProfileResponse
import com.example.data.model.FirstRunResponse
import com.example.data.model.FullClientRequest
import com.example.data.model.RiskQuestionnaireV2Envelope
import com.example.data.model.SaveRiskProfileAnswersRequest
import com.example.data.model.SaveRiskProfileAnswersResponse
import com.example.data.model.SendBrokerAccountEmailRequest
import com.example.data.model.SendBrokerAccountEmailResponse
import com.example.data.model.SendLifeInsuranceEmailRequest
import com.example.data.model.SendLifeInsuranceEmailResponse
import com.example.data.model.SendReportEmailRequest
import com.example.data.model.SendReportEmailResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface PfpApi {

    @GET("pfp/clients")
    suspend fun getClientsRaw(
        @Header("x-project-key") projectKey: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("include_chat_ai") includeChatAi: String = "0"
    ): Response<ResponseBody>

    @GET("client/agent-clients")
    suspend fun getAgentClientsFallbackRaw(
        @Header("x-project-key") projectKey: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ResponseBody>

    @GET("pfp/clients/{clientId}/plans")
    suspend fun getClientPlansRaw(
        @Header("x-project-key") projectKey: String,
        @Path("clientId") clientId: Int,
        @Query("include_chat_ai") includeChatAi: String = "0"
    ): Response<ResponseBody>

    @GET("client/{id}")
    suspend fun getClientByIdRaw(
        @Header("x-project-key") projectKey: String,
        @Path("id") clientId: Int,
        @Query("include_chat_ai") includeChatAi: String = "0"
    ): Response<ResponseBody>

    @GET("pfp/portfolios/classes")
    suspend fun getPortfolioClassesRaw(
        @Header("x-project-key") projectKey: String
    ): Response<ResponseBody>

    @GET("my/risk-profile/questionnaire-v2")
    suspend fun getRiskQuestionnaireV2(
        @Header("x-project-key") projectKey: String
    ): Response<RiskQuestionnaireV2Envelope>

    @GET("client/risk-profile/questionnaire-v2")
    suspend fun getClientRiskQuestionnaireV2(
        @Header("x-project-key") projectKey: String
    ): Response<RiskQuestionnaireV2Envelope>

    @POST("client/risk-profile/evaluate")
    suspend fun evaluateRiskProfile(
        @Header("x-project-key") projectKey: String,
        @Body body: EvaluateRiskProfileRequest
    ): Response<EvaluateRiskProfileResponse>

    @POST("my/risk-profile/answers")
    suspend fun saveRiskProfileAnswers(
        @Header("x-project-key") projectKey: String,
        @Query("client_id") clientId: Int? = null,
        @Body body: SaveRiskProfileAnswersRequest
    ): Response<SaveRiskProfileAnswersResponse>

    @GET("my/risk-profile/answers")
    suspend fun getRiskProfileAnswers(
        @Header("x-project-key") projectKey: String,
        @Query("client_id") clientId: Int? = null
    ): Response<SaveRiskProfileAnswersResponse>

    @POST("client/first-run")
    suspend fun submitFirstRun(
        @Header("x-project-key") projectKey: String,
        @Body body: FullClientRequest
    ): Response<FirstRunResponse>

    @POST("client/first-run")
    suspend fun submitFirstRunRaw(
        @Header("x-project-key") projectKey: String,
        @Body body: FullClientRequest
    ): Response<ResponseBody>

    @POST("client/calculate")
    suspend fun calculateClientPlan(
        @Header("x-project-key") projectKey: String,
        @Body body: CalculationRequest
    ): Response<CalculationResponse>

    @POST("client/calculate")
    suspend fun calculateClientPlanRaw(
        @Header("x-project-key") projectKey: String,
        @Body body: CalculationRequest
    ): Response<ResponseBody>

    @POST("my/plan/first-run")
    suspend fun submitMyPlanFirstRun(
        @Header("x-project-key") projectKey: String,
        @Body body: CalculationRequest
    ): Response<CalculationResponse>

    @POST("my/plan/first-run")
    suspend fun submitMyPlanFirstRunRaw(
        @Header("x-project-key") projectKey: String,
        @Body body: CalculationRequest
    ): Response<ResponseBody>

    @POST("my/plan/{goalId}/recalculate")
    suspend fun recalculateMyGoal(
        @Header("x-project-key") projectKey: String,
        @Path("goalId") goalId: Int,
        @Body body: CalculationGoalPayload
    ): Response<CalculationResponse>

    @POST("my/plan/{goalId}/recalculate")
    suspend fun recalculateMyGoalRaw(
        @Header("x-project-key") projectKey: String,
        @Path("goalId") goalId: Int,
        @Body body: CalculationGoalPayload
    ): Response<ResponseBody>

    @POST("my/plan/goals")
    suspend fun addMyPlanGoalRaw(
        @Header("x-project-key") projectKey: String,
        @Body body: CalculationGoalPayload
    ): Response<ResponseBody>

    @DELETE("my/plan/goals/{goalId}")
    suspend fun deleteMyPlanGoal(
        @Header("x-project-key") projectKey: String,
        @Path("goalId") goalId: Int
    ): Response<ResponseBody>

    @Streaming
    @GET
    suspend fun fetchRawEndpoint(
        @Header("x-project-key") projectKey: String,
        @Url relativeOrAbsoluteUrl: String
    ): Response<ResponseBody>

    @POST("pfp/reports/{clientId}/pdf/send-email")
    suspend fun sendReportPdfEmail(
        @Header("x-project-key") projectKey: String,
        @Path("clientId") clientId: Int,
        @Body body: SendReportEmailRequest
    ): Response<SendReportEmailResponse>

    @POST("pfp/clients/{clientId}/broker-account/send-email")
    suspend fun sendBrokerAccountEmail(
        @Header("x-project-key") projectKey: String,
        @Path("clientId") clientId: Int,
        @Body body: SendBrokerAccountEmailRequest
    ): Response<SendBrokerAccountEmailResponse>

    @POST("pfp/clients/{clientId}/life-insurance/send-email")
    suspend fun sendLifeInsuranceEmail(
        @Header("x-project-key") projectKey: String,
        @Path("clientId") clientId: Int,
        @Body body: SendLifeInsuranceEmailRequest
    ): Response<SendLifeInsuranceEmailResponse>
}
