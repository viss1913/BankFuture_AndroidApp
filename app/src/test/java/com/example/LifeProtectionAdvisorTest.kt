package com.example

import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.goals.LifeProtectionAdvisor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeProtectionAdvisorTest {

    @Test
    fun notEligible_whenAgeIs55OrOlder_orUnknown() {
        val age55 = LifeProtectionAdvisor.calculateRecommendation(
            age = 55,
            monthlyIncome = 500_000.0,
            monthlyExpenses = 100_000.0,
            assetsTotal = 1_000_000.0
        )
        assertFalse(age55.isEligible)

        val age62 = LifeProtectionAdvisor.calculateRecommendation(
            age = 62,
            monthlyIncome = 500_000.0,
            monthlyExpenses = 100_000.0,
            assetsTotal = 1_000_000.0
        )
        assertFalse(age62.isEligible)

        val ageNull = LifeProtectionAdvisor.calculateRecommendation(
            age = null,
            monthlyIncome = 500_000.0,
            monthlyExpenses = 100_000.0,
            assetsTotal = 1_000_000.0
        )
        assertFalse(ageNull.isEligible)

        val femaleAge51 = LifeProtectionAdvisor.calculateRecommendation(
            age = 51,
            monthlyIncome = 500_000.0,
            monthlyExpenses = 100_000.0,
            gender = "female",
            assetsTotal = 1_000_000.0
        )
        assertFalse(femaleAge51.isEligible)

        val femaleAge50 = LifeProtectionAdvisor.calculateRecommendation(
            age = 50,
            monthlyIncome = 500_000.0,
            monthlyExpenses = 100_000.0,
            gender = "female",
            assetsTotal = 1_000_000.0
        )
        assertTrue(femaleAge50.isEligible)
    }

    @Test
    fun notEligible_whenAssetsBelow500k_andEligibleAt500k() {
        val zeroAssets = LifeProtectionAdvisor.calculateRecommendation(
            age = 35,
            monthlyIncome = 400_000.0,
            monthlyExpenses = 100_000.0,
            assetsTotal = 0.0
        )
        assertFalse(zeroAssets.isEligible)

        val belowThreshold = LifeProtectionAdvisor.calculateRecommendation(
            age = 35,
            monthlyIncome = 400_000.0,
            monthlyExpenses = 100_000.0,
            assetsTotal = 499_999.0
        )
        assertFalse(belowThreshold.isEligible)

        val atThreshold = LifeProtectionAdvisor.calculateRecommendation(
            age = 35,
            monthlyIncome = 400_000.0,
            monthlyExpenses = 100_000.0,
            assetsTotal = 500_000.0
        )
        assertTrue(atThreshold.isEligible)
    }

    @Test
    fun notEligible_whenCalculatedLimitBelow300k_orSurplusNegative() {
        // surplus = 10 000/mo -> 10% * 12 * 20 = 240 000 < 300 000
        val lowSurplus = LifeProtectionAdvisor.calculateRecommendation(
            age = 35,
            monthlyIncome = 100_000.0,
            monthlyExpenses = 90_000.0,
            assetsTotal = 1_000_000.0
        )
        assertFalse(lowSurplus.isEligible)
        assertEquals(240_000.0, lowSurplus.rawCalculatedLimit, 0.01)

        val deficit = LifeProtectionAdvisor.calculateRecommendation(
            age = 35,
            monthlyIncome = 100_000.0,
            monthlyExpenses = 140_000.0,
            assetsTotal = 1_000_000.0
        )
        assertFalse(deficit.isEligible)
        assertEquals(0.0, deficit.rawCalculatedLimit, 0.01)
    }

    @Test
    fun exactMinThreshold300k_andMidRangeSurplus_areCalculatedCorrectly() {
        // surplus = 12 500/mo -> 12 500 * 0.1 * 12 * 20 = 300 000 exact
        val minRec = LifeProtectionAdvisor.calculateRecommendation(
            age = 40,
            monthlyIncome = 112_500.0,
            monthlyExpenses = 100_000.0,
            assetsTotal = 1_000_000.0
        )
        assertTrue(minRec.isEligible)
        assertEquals(300_000.0, minRec.recommendedLimit, 0.01)
        assertFalse(minRec.wasCappedAtMax)

        // income 300k, expenses 150k -> surplus 150k -> 3 600 000
        val state = OnboardingFormState(
            age = 38,
            avgMonthlyIncomeText = "300000",
            expenseOtherText = "150000",
            capitalDepositsText = "1000000"
        )
        val midRec = LifeProtectionAdvisor.calculateRecommendation(state)
        assertTrue(midRec.isEligible)
        assertEquals(150_000.0, midRec.monthlySurplus, 0.01)
        assertEquals(3_600_000.0, midRec.recommendedLimit, 0.01)
        assertFalse(midRec.wasCappedAtMax)
    }

    @Test
    fun highSurplus_capsRecommendedLimitAt5Million() {
        // income 600k, expenses 200k -> surplus 400k -> raw 9 600 000 -> capped 5 000 000
        val cappedRec = LifeProtectionAdvisor.calculateRecommendation(
            age = 42,
            monthlyIncome = 600_000.0,
            monthlyExpenses = 200_000.0,
            assetsTotal = 2_000_000.0
        )
        assertTrue(cappedRec.isEligible)
        assertEquals(9_600_000.0, cappedRec.rawCalculatedLimit, 0.01)
        assertEquals(5_000_000.0, cappedRec.recommendedLimit, 0.01)
        assertTrue(cappedRec.wasCappedAtMax)
    }
}
