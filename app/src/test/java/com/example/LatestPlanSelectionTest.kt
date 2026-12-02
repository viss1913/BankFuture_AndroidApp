package com.example

import com.example.data.model.AgentClientRow
import com.example.ui.onboarding.OnboardingViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LatestPlanSelectionTest {

    @Test
    fun selectLatestPlanClient_picksLatestCreatedOrRecalculatedPlanAcrossFormats() {
        val planA = AgentClientRow(
            id = 10,
            firstName = "Первый",
            hasPlan = true,
            createdAt = "2026-11-20T10:00:00Z",
            updatedAt = "2026-11-20T10:00:00Z"
        )
        val planB = AgentClientRow(
            id = 11,
            firstName = "Второй",
            hasPlan = true,
            createdAt = "2026-11-25 10:00:00",
            updatedAt = "2026-11-25 10:00:00"
        )
        val draftOnly = AgentClientRow(
            id = 99,
            firstName = "Черновик",
            hasPlan = false,
            updatedAt = "2026-12-01T10:00:00Z"
        )

        assertEquals(11, OnboardingViewModel.selectLatestPlanClient(listOf(planA, planB, draftOnly))?.id)

        // Recalculated older planA beats planB
        assertEquals(
            10,
            OnboardingViewModel.selectLatestPlanClient(
                clients = listOf(planA, planB, draftOnly),
                preferredLatestClientId = 10,
                preferredSavedAtIso = "2026-11-29T12:00:00.000Z"
            )?.id
        )

        // Newer server planC beats earlier local recalc of planA
        val planC = AgentClientRow(
            id = 12,
            firstName = "Третий",
            hasPlan = true,
            createdAt = "2026-11-30T09:00:00Z",
            updatedAt = "2026-11-30T09:00:00Z"
        )
        assertEquals(
            12,
            OnboardingViewModel.selectLatestPlanClient(
                clients = listOf(planA, planB, planC),
                preferredLatestClientId = 10,
                preferredSavedAtIso = "2026-11-29T12:00:00.000Z"
            )?.id
        )

        assertNull(OnboardingViewModel.selectLatestPlanClient(listOf(draftOnly)))
    }

    @Test
    fun timestampHelpers_compareUtcSpaceAndMillisecondsAccurately() {
        assertNotNull(OnboardingViewModel.parseTimestampEpochMillis(OnboardingViewModel.nowUtcIso()))
        assertTrue(OnboardingViewModel.isTimestampNewer("2026-11-29T12:00:00.000Z", "2026-11-29 11:59:59"))
        assertFalse(OnboardingViewModel.isTimestampNewer("2026-11-29T11:00:00Z", "2026-11-29T12:00:00.000Z"))
        assertTrue(OnboardingViewModel.isTimestampNewer("2026-11-29T12:00:00Z", null))
        assertEquals(
            "2026-11-29T12:00:01Z",
            OnboardingViewModel.latestTimestampOf("2026-11-29 12:00:00", "2026-11-29T12:00:01Z", null)
        )
    }

    @Test
    fun selectLatestPlanClient_newerHigherIdPlanWithoutServerTimestampsBeatsOlderRebalancedPlan() {
        val oldRebalancedPlan = AgentClientRow(
            id = 680,
            firstName = "Старый",
            hasPlan = true,
            lastRebalanceAt = "2026-11-29T10:00:00Z"
        )
        val newestCreatedPlanWithoutTimestamps = AgentClientRow(
            id = 705,
            firstName = "Новый",
            hasPlan = true,
            createdAt = null,
            updatedAt = null,
            lastRebalanceAt = null
        )

        // Exact bug reproduction: old plan has last_rebalance_at, newly created plan has null timestamps -> newest (705) MUST win!
        assertEquals(
            705,
            OnboardingViewModel.selectLatestPlanClient(
                listOf(oldRebalancedPlan, newestCreatedPlanWithoutTimestamps)
            )?.id
        )

        // If user explicitly recalculated 680 while 705 already existed (knownMaxClientId = 705), 680 wins
        assertEquals(
            680,
            OnboardingViewModel.selectLatestPlanClient(
                clients = listOf(oldRebalancedPlan, newestCreatedPlanWithoutTimestamps),
                preferredLatestClientId = 680,
                preferredSavedAtIso = "2026-11-30T08:00:00.000Z",
                preferredKnownMaxClientId = 705
            )?.id
        )

        // If a brand-new 706 (> knownMaxClientId = 705) appears on server without timestamps, 706 wins
        val brandNewPlan = AgentClientRow(
            id = 706,
            firstName = "Самый новый",
            hasPlan = true
        )
        assertEquals(
            706,
            OnboardingViewModel.selectLatestPlanClient(
                clients = listOf(oldRebalancedPlan, newestCreatedPlanWithoutTimestamps, brandNewPlan),
                preferredLatestClientId = 680,
                preferredSavedAtIso = "2026-11-30T08:00:00.000Z",
                preferredKnownMaxClientId = 705
            )?.id
        )
    }

    @Test
    fun selectLatestPlanClient_usesLastRebalanceAtAndIgnoresTouchedCardUpdatedAt() {
        // Exact backend GET /api/pfp/clients contract (attachCrmClientDates):
        // Old card 680 was saved/touched at 09:30 (updated_at), but its last_rebalance_at is from yesterday.
        // New card 705 had first-run today at 08:47:12.000Z.
        val touchedOldClient = AgentClientRow(
            id = 680,
            firstName = "Старый клиент",
            hasPlan = true,
            createdAt = "2026-11-20T10:00:00.000Z",
            lastRebalanceAt = "2026-11-29T10:00:00.000Z",
            updatedAt = "2026-11-30T09:30:00.000Z"
        )
        val newlyCalculatedClient = AgentClientRow(
            id = 705,
            firstName = "Новый клиент",
            hasPlan = true,
            createdAt = "2026-11-30T08:47:12.000Z",
            lastRebalanceAt = "2026-11-30T08:47:12.000Z",
            updatedAt = "2026-11-30T08:47:12.000Z"
        )
        val draftCardTouchedLater = AgentClientRow(
            id = 710,
            firstName = "Черновик без плана",
            hasPlan = false,
            createdAt = "2026-11-30T10:00:00.000Z",
            lastRebalanceAt = null,
            updatedAt = "2026-11-30T10:05:00.000Z"
        )

        assertEquals(
            705,
            OnboardingViewModel.selectLatestPlanClient(
                listOf(touchedOldClient, newlyCalculatedClient, draftCardTouchedLater)
            )?.id
        )

        // When old client 680 is actually recalculated at 10:15, its last_rebalance_at moves forward -> 680 wins!
        val recalculatedOldClient = touchedOldClient.copy(
            lastRebalanceAt = "2026-11-30T10:15:00.000Z",
            updatedAt = "2026-11-30T10:15:00.000Z"
        )
        assertEquals(
            680,
            OnboardingViewModel.selectLatestPlanClient(
                listOf(recalculatedOldClient, newlyCalculatedClient, draftCardTouchedLater)
            )?.id
        )
    }

    @Test
    fun timestampHelpers_handleMicrosecondsAndShortTimezoneOffsets() {
        val microA = OnboardingViewModel.parseTimestampEpochMillis("2026-11-30T08:47:12.123456Z")
        val microB = OnboardingViewModel.parseTimestampEpochMillis("2026-11-30T08:47:13.000000Z")
        assertNotNull(microA)
        assertNotNull(microB)
        assertTrue(microB!! > microA!!)
        assertTrue(
            OnboardingViewModel.isTimestampNewer(
                "2026-11-30T08:47:13.000Z",
                "2026-11-30T08:47:12.999999Z"
            )
        )
        assertNotNull(OnboardingViewModel.parseTimestampEpochMillis("2026-11-30 08:47:12.5+00"))
        assertNotNull(OnboardingViewModel.parseTimestampEpochMillis("2026-11-30T11:47:12+03:00"))
    }
}

