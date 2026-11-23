package com.example

import com.example.data.model.AuthMeResponse
import com.example.ui.dashboard.PartnerReferralLinkBuilder
import com.example.ui.dashboard.review.PartnerProductOffer
import com.example.ui.dashboard.review.PartnerProvider
import com.example.ui.dashboard.review.ReviewWizardStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartnerReferralLinkBuilderTest {

    private fun sampleOffer(
        id: String,
        provider: PartnerProvider
    ) = PartnerProductOffer(
        id = id,
        provider = provider,
        step = ReviewWizardStep.PENSION,
        title = "Продукт $id",
        subtitle = "Описание",
        highlightBadge = "15% год.",
        amount = 25_000.0,
        isMonthlyAmount = true,
        ctaLabel = "Открыть"
    )

    @Test
    fun finamOffer_usesEffectivePartnerAgentIdAsUtmPartnerFinam() {
        val profile = AuthMeResponse(
            partnerAgentId = "raw_123",
            effectivePartnerAgentId = "eff_9988"
        )
        val link = PartnerReferralLinkBuilder.buildOfferReferralLink(
            offer = sampleOffer("finam_iis", PartnerProvider.FINAM),
            profile = profile
        )

        assertTrue(link.hasReferralAttribution)
        assertEquals("eff_9988", link.partnerAgentId)
        assertTrue(link.url.startsWith(PartnerReferralLinkBuilder.DEFAULT_FINAM_OPEN_URL))
        assertTrue(link.url.contains("utm_partner_finam=eff_9988"))
        assertTrue(link.url.contains("utm_source=pfp_app"))
        assertTrue(link.url.contains("utm_content=finam_iis"))
        assertTrue(link.supportsServerEmailDispatch)
    }

    @Test
    fun sberLifeOffer_usesPartnerAgentIdQueryParam() {
        val profile = AuthMeResponse(partnerAgentId = "agent_55")
        val link = PartnerReferralLinkBuilder.buildOfferReferralLink(
            offer = sampleOffer("sber_nsj", PartnerProvider.SBER_LIFE),
            profile = profile
        )

        assertTrue(link.hasReferralAttribution)
        assertEquals("agent_55", link.partnerAgentId)
        assertTrue(link.url.startsWith(PartnerReferralLinkBuilder.DEFAULT_SBER_LIFE_URL))
        assertTrue(link.url.contains("partner_agent_id=agent_55"))
        assertFalse(link.url.contains("utm_partner_finam="))
        assertTrue(link.supportsServerEmailDispatch)
    }

    @Test
    fun serverOverrideUrl_isPreservedVerbatimsWithAttributionDetected() {
        val profile = AuthMeResponse(effectivePartnerAgentId = "777444")
        val serverUrl = "https://www.finam.ru/open/order/russia/?utm_source=pfp&utm_partner_finam=777444"
        val link = PartnerReferralLinkBuilder.buildOfferReferralLink(
            offer = sampleOffer("finam_broker", PartnerProvider.FINAM),
            profile = profile,
            serverOverrideUrl = serverUrl
        )

        assertEquals(serverUrl, link.url)
        assertTrue(link.hasReferralAttribution)
        assertTrue(link.attributionBadge.contains("777444"))
    }

    @Test
    fun offerWithoutPartnerId_stillIncludesUtmWithoutAttributionFlag() {
        val link = PartnerReferralLinkBuilder.buildOfferReferralLink(
            offer = sampleOffer("npf_pds", PartnerProvider.NPF),
            profile = AuthMeResponse()
        )

        assertFalse(link.hasReferralAttribution)
        assertTrue(link.url.contains("utm_source=pfp_app"))
        assertFalse(link.url.contains("utm_partner_finam="))
        assertFalse(link.supportsServerEmailDispatch)
    }

    @Test
    fun appendQueryParams_doesNotDuplicateExistingKeysAndPreservesHash() {
        val result = PartnerReferralLinkBuilder.appendQueryParams(
            baseUrl = "https://example.com/path?utm_source=existing#section",
            params = linkedMapOf(
                "utm_source" to "pfp_app",
                "utm_partner_finam" to "42"
            )
        )

        assertEquals("https://example.com/path?utm_source=existing&utm_partner_finam=42#section", result)
    }
}
