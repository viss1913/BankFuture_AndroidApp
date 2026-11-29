package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String,
    @Json(name = "project_key") val projectKey: String? = null
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordRequest(
    val email: String,
    @Json(name = "project_key") val projectKey: String? = null
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordResponse(
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class AgentRegisterStep1Request(
    val email: String,
    @Json(name = "project_key") val projectKey: String,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    val phone: String? = null,
    @Json(name = "partner_agent_id") val partnerAgentId: String? = null,
    @Json(name = "partner_ref_url") val partnerRefUrl: String? = null,
    val ref: String? = null
)

@JsonClass(generateAdapter = true)
data class FamilyOfficeRegisterStep1Request(
    val email: String,
    @Json(name = "first_name") val firstName: String,
    @Json(name = "last_name") val lastName: String,
    @Json(name = "middle_name") val middleName: String? = null,
    val phone: String,
    val gender: String,
    @Json(name = "project_key") val projectKey: String
)

@JsonClass(generateAdapter = true)
data class VerifyRegistrationRequest(
    val email: String,
    val code: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class VerificationCodeSentResponse(
    val message: String? = null,
    val email: String? = null,
    @Json(name = "expires_in_minutes") val expiresInMinutes: Int? = null
)

@JsonClass(generateAdapter = true)
data class ParsePartnerAgentRequest(
    @Json(name = "project_key") val projectKey: String,
    @Json(name = "partner_agent_id") val partnerAgentId: String? = null,
    @Json(name = "partner_ref_url") val partnerRefUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class ParsePartnerAgentResponse(
    @Json(name = "partner_agent_id") val partnerAgentId: String? = null,
    val label: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: Int? = null,
    val email: String? = null,
    val name: String? = null,
    val role: String? = null,
    val agentId: Int? = null,
    val projectId: Int? = null
)

@JsonClass(generateAdapter = true)
data class AgentAuthResponse(
    val token: String? = null,
    val user: AuthUserDto? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "partner_agent_id") val partnerAgentId: String? = null,
    @Json(name = "effective_partner_agent_id") val effectivePartnerAgentId: String? = null,
    @Json(name = "partner_agent_id_mode") val partnerAgentIdMode: String? = null,
    @Json(name = "inherit_parent_partner_agent_id") val inheritParentPartnerAgentId: Boolean? = null,
    @Json(name = "partner_agent_id_label") val partnerAgentIdLabel: String? = null,
    @Json(name = "partner_agent_id_required") val partnerAgentIdRequired: Boolean? = null,
    @Json(name = "has_partner_full_access") val hasPartnerFullAccess: Boolean? = null,
    @Json(name = "parent_agent_id") val parentAgentId: Int? = null,
    @Json(name = "finam_agent_registration_url") val finamAgentRegistrationUrl: String? = null,
    @Json(name = "finam_agent_referral_url") val finamAgentReferralUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthMeResponse(
    val id: Int? = null,
    val uuid: String? = null,
    val email: String? = null,
    val role: String? = null,
    val agentId: Int? = null,
    val projectId: Int? = null,
    val clientId: Int? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "middle_name") val middleName: String? = null,
    val phone: String? = null,
    @Json(name = "birth_date") val birthDate: String? = null,
    val gender: String? = null,
    @Json(name = "partner_agent_id") val partnerAgentId: String? = null,
    @Json(name = "effective_partner_agent_id") val effectivePartnerAgentId: String? = null,
    @Json(name = "partner_agent_id_mode") val partnerAgentIdMode: String? = null,
    @Json(name = "inherit_parent_partner_agent_id") val inheritParentPartnerAgentId: Boolean? = null,
    @Json(name = "partner_agent_id_label") val partnerAgentIdLabel: String? = null,
    @Json(name = "partner_agent_id_required") val partnerAgentIdRequired: Boolean? = null,
    @Json(name = "has_partner_full_access") val hasPartnerFullAccess: Boolean? = null,
    @Json(name = "parent_agent_id") val parentAgentId: Int? = null,
    @Json(name = "finam_agent_registration_url") val finamAgentRegistrationUrl: String? = null,
    @Json(name = "finam_agent_referral_url") val finamAgentReferralUrl: String? = null
) {
    val displayName: String
        get() = listOfNotNull(lastName, firstName, middleName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { email ?: "Агент" }
}

@JsonClass(generateAdapter = true)
data class AgentInvitePreviewResponse(
    val valid: Boolean = false,
    val expired: Boolean = false,
    val used: Boolean = false,
    val email: String? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null
)

@JsonClass(generateAdapter = true)
data class ActivateAgentInviteRequest(
    val token: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class PartnerIdWizardRequest(
    val action: String,
    @Json(name = "partner_agent_id") val partnerAgentId: String? = null,
    @Json(name = "partner_ref_url") val partnerRefUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class PartnerIdWizardResponse(
    val message: String? = null,
    val action: String? = null,
    @Json(name = "first_name") val firstName: String? = null,
    @Json(name = "last_name") val lastName: String? = null,
    @Json(name = "partner_agent_id") val partnerAgentId: String? = null,
    @Json(name = "effective_partner_agent_id") val effectivePartnerAgentId: String? = null,
    @Json(name = "partner_agent_id_mode") val partnerAgentIdMode: String? = null,
    @Json(name = "inherit_parent_partner_agent_id") val inheritParentPartnerAgentId: Boolean? = null,
    @Json(name = "partner_agent_id_label") val partnerAgentIdLabel: String? = null,
    @Json(name = "partner_agent_id_required") val partnerAgentIdRequired: Boolean? = null,
    @Json(name = "has_partner_full_access") val hasPartnerFullAccess: Boolean? = null,
    @Json(name = "parent_agent_id") val parentAgentId: Int? = null,
    @Json(name = "finam_agent_registration_url") val finamAgentRegistrationUrl: String? = null,
    @Json(name = "finam_agent_referral_url") val finamAgentReferralUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiErrorResponse(
    val error: String? = null,
    val message: String? = null
)
