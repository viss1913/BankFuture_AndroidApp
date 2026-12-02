package com.example.ui.dashboard

import com.example.data.model.AuthMeResponse
import com.example.ui.dashboard.review.PartnerProductOffer
import com.example.ui.dashboard.review.PartnerProvider
import java.net.URLEncoder

data class ResolvedReferralLink(
    val url: String,
    val partnerAgentId: String?,
    val hasReferralAttribution: Boolean,
    val attributionBadge: String,
    val supportsServerEmailDispatch: Boolean
)

object PartnerReferralLinkBuilder {

    const val DEFAULT_FINAM_OPEN_URL = "https://www.finam.ru/open/order/russia/"
    const val DEFAULT_SBER_LIFE_URL = "https://sberbank-insurance.ru/podushka-bezopasnosti"
    const val DEFAULT_NPF_PDS_URL = "https://www.finam.ru/landings/pds/"
    const val DEFAULT_DEPOSIT_URL = "https://www.finam.ru/services/promo/"
    const val DEFAULT_FALLBACK_PARTNER_ID = "10001"

    fun resolvePartnerAgentId(profile: AuthMeResponse?): String? {
        return profile?.effectivePartnerAgentId?.trim()?.takeIf { it.isNotBlank() }
            ?: profile?.partnerAgentId?.trim()?.takeIf { it.isNotBlank() }
    }

    fun resolvePartnerAgentIdOrFallback(profile: AuthMeResponse?): String {
        return resolvePartnerAgentId(profile) ?: DEFAULT_FALLBACK_PARTNER_ID
    }

    fun buildDirectSberLifeUrl(profile: AuthMeResponse?): ResolvedReferralLink {
        val partnerId = resolvePartnerAgentIdOrFallback(profile)
        val finalUrl = appendQueryParams(
            DEFAULT_SBER_LIFE_URL,
            linkedMapOf(
                "utm_source" to "pfp_app",
                "utm_medium" to "mobile_app",
                "utm_campaign" to "pfp_action_steps",
                "utm_content" to "sber_life_nsj",
                "partner_agent_id" to partnerId
            )
        )
        return ResolvedReferralLink(
            url = finalUrl,
            partnerAgentId = partnerId,
            hasReferralAttribution = true,
            attributionBadge = "Персональная ссылка защиты • ID: $partnerId",
            supportsServerEmailDispatch = true
        )
    }

    fun buildDirectFinamUrl(profile: AuthMeResponse?, contentTag: String = "finam_broker_account"): ResolvedReferralLink {
        val partnerId = resolvePartnerAgentIdOrFallback(profile)
        val finalUrl = appendQueryParams(
            DEFAULT_FINAM_OPEN_URL,
            linkedMapOf(
                "utm_source" to "pfp_app",
                "utm_medium" to "mobile_app",
                "utm_campaign" to "pfp_action_steps",
                "utm_content" to contentTag,
                "utm_partner_finam" to partnerId
            )
        )
        return ResolvedReferralLink(
            url = finalUrl,
            partnerAgentId = partnerId,
            hasReferralAttribution = true,
            attributionBadge = "Партнёрская ссылка Финам • ID: $partnerId",
            supportsServerEmailDispatch = true
        )
    }

    fun buildDirectNpfPdsUrl(profile: AuthMeResponse?, contentTag: String = "npf_pds_launch"): ResolvedReferralLink {
        val partnerId = resolvePartnerAgentIdOrFallback(profile)
        val finalUrl = appendQueryParams(
            DEFAULT_NPF_PDS_URL,
            linkedMapOf(
                "utm_source" to "pfp_app",
                "utm_medium" to "mobile_app",
                "utm_campaign" to "pfp_action_steps",
                "utm_content" to contentTag,
                "utm_partner_finam" to partnerId
            )
        )
        return ResolvedReferralLink(
            url = finalUrl,
            partnerAgentId = partnerId,
            hasReferralAttribution = true,
            attributionBadge = "Партнёрская ссылка ПДС • ID: $partnerId",
            supportsServerEmailDispatch = true
        )
    }

    fun buildOfferReferralLink(
        offer: PartnerProductOffer,
        profile: AuthMeResponse?,
        serverOverrideUrl: String? = null
    ): ResolvedReferralLink {
        val partnerId = resolvePartnerAgentId(profile)
        val serverUrl = serverOverrideUrl?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }

        if (serverUrl != null) {
            return ResolvedReferralLink(
                url = serverUrl,
                partnerAgentId = partnerId,
                hasReferralAttribution = serverUrl.contains("utm_partner_finam=", ignoreCase = true) ||
                    serverUrl.contains("partner_agent_id=", ignoreCase = true) ||
                    !partnerId.isNullOrBlank(),
                attributionBadge = if (!partnerId.isNullOrBlank()) {
                    "Реферальная ссылка сервера • ID: $partnerId"
                } else {
                    "Отслеживаемая партнёрская ссылка"
                },
                supportsServerEmailDispatch = offer.provider == PartnerProvider.FINAM ||
                    offer.provider == PartnerProvider.SBER_LIFE
            )
        }

        val baseUrl = when (offer.provider) {
            PartnerProvider.FINAM -> DEFAULT_FINAM_OPEN_URL
            PartnerProvider.SBER_LIFE -> DEFAULT_SBER_LIFE_URL
            PartnerProvider.NPF -> DEFAULT_NPF_PDS_URL
            PartnerProvider.DEPOSIT -> DEFAULT_DEPOSIT_URL
        }

        val params = linkedMapOf<String, String>(
            "utm_source" to "pfp_app",
            "utm_medium" to "mobile_app",
            "utm_campaign" to "pfp_plan",
            "utm_content" to offer.id
        )
        if (!partnerId.isNullOrBlank()) {
            when (offer.provider) {
                PartnerProvider.FINAM, PartnerProvider.NPF, PartnerProvider.DEPOSIT -> {
                    params["utm_partner_finam"] = partnerId
                }
                PartnerProvider.SBER_LIFE -> {
                    params["partner_agent_id"] = partnerId
                }
            }
        }

        val finalUrl = appendQueryParams(baseUrl, params)
        return ResolvedReferralLink(
            url = finalUrl,
            partnerAgentId = partnerId,
            hasReferralAttribution = !partnerId.isNullOrBlank(),
            attributionBadge = if (!partnerId.isNullOrBlank()) {
                "Реферальная ссылка • ID агента: $partnerId"
            } else {
                "Партнёрская ссылка с UTM-меткой"
            },
            supportsServerEmailDispatch = offer.provider == PartnerProvider.FINAM ||
                offer.provider == PartnerProvider.SBER_LIFE
        )
    }

    internal fun appendQueryParams(baseUrl: String, params: Map<String, String>): String {
        if (params.isEmpty()) return baseUrl
        val hashIndex = baseUrl.indexOf('#')
        val withoutHash = if (hashIndex >= 0) baseUrl.substring(0, hashIndex) else baseUrl
        val hashSuffix = if (hashIndex >= 0) baseUrl.substring(hashIndex) else ""

        val existingKeys = extractQueryKeys(withoutHash)
        val additions = params.entries
            .filter { (k, v) -> k.isNotBlank() && v.isNotBlank() && k.lowercase() !in existingKeys }
            .joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }

        if (additions.isBlank()) return baseUrl
        val separator = if ('?' in withoutHash) "&" else "?"
        return "$withoutHash$separator$additions$hashSuffix"
    }

    private fun extractQueryKeys(urlWithoutHash: String): Set<String> {
        val qIdx = urlWithoutHash.indexOf('?')
        if (qIdx < 0 || qIdx == urlWithoutHash.lastIndex) return emptySet()
        return urlWithoutHash.substring(qIdx + 1)
            .split('&')
            .mapNotNull { part -> part.substringBefore('=').trim().lowercase().takeIf { it.isNotBlank() } }
            .toSet()
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
