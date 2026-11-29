package com.example.data.remote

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
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface AgentAuthApi {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<AgentAuthResponse>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(
        @Body body: ForgotPasswordRequest
    ): Response<ForgotPasswordResponse>

    @POST("auth/register-agent")
    suspend fun registerAgentStep1(
        @Body body: AgentRegisterStep1Request
    ): Response<VerificationCodeSentResponse>

    @POST("auth/verify-agent-registration")
    suspend fun verifyAgentRegistration(
        @Body body: VerifyRegistrationRequest
    ): Response<AgentAuthResponse>

    @POST("auth/register-family-office")
    suspend fun registerFamilyOfficeStep1(
        @Body body: FamilyOfficeRegisterStep1Request
    ): Response<VerificationCodeSentResponse>

    @POST("auth/verify-family-office-registration")
    suspend fun verifyFamilyOfficeRegistration(
        @Body body: VerifyRegistrationRequest
    ): Response<AgentAuthResponse>

    @POST("auth/parse-partner-agent")
    suspend fun parsePartnerAgent(
        @Body body: ParsePartnerAgentRequest
    ): Response<ParsePartnerAgentResponse>

    @GET("auth/me")
    suspend fun getMe(): Response<AuthMeResponse>

    @GET("auth/agent-invite/preview")
    suspend fun previewAgentInvite(
        @Query("token") token: String
    ): Response<AgentInvitePreviewResponse>

    @POST("auth/activate-agent-invite")
    suspend fun activateAgentInvite(
        @Body body: ActivateAgentInviteRequest
    ): Response<AgentAuthResponse>

    @POST("pfp/agents/me/partner-id-wizard")
    suspend fun submitPartnerIdWizard(
        @Body body: PartnerIdWizardRequest
    ): Response<PartnerIdWizardResponse>
}
