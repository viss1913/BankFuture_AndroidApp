package com.example

import com.example.ui.onboarding.OnboardingFormState
import com.example.ui.onboarding.goals.FinancialReserveAdvisor
import com.example.ui.onboarding.goals.ReserveRuleReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialReserveAdvisorTest {

    @Test
    fun recommendsThreeMonthsExpenses_whenLessThanTwentyPercentOfCapital() {
        // expenses = 100k -> 3m = 300k; capital = 5M -> 20% = 1M; 300k < 1M -> 300k
        val rec = FinancialReserveAdvisor.calculateRecommendation(
            monthlyExpenses = 100_000.0,
            monthlyIncome = 300_000.0,
            totalCapital = 5_000_000.0
        )
        assertEquals(300_000.0, rec.recommendedAmount, 0.01)
        assertEquals(ReserveRuleReason.THREE_MONTHS_EXPENSES, rec.ruleReason)
    }

    @Test
    fun recommendsTwentyPercentOfCapital_whenThreeMonthsExpensesGreaterOrEqualAndWithinSixMonthsIncome() {
        // expenses = 250k -> 3m = 750k; capital = 2M -> 20% = 400k; 6m income = 1.8M -> 400k
        val rec = FinancialReserveAdvisor.calculateRecommendation(
            monthlyExpenses = 250_000.0,
            monthlyIncome = 300_000.0,
            totalCapital = 2_000_000.0
        )
        assertEquals(400_000.0, rec.recommendedAmount, 0.01)
        assertEquals(ReserveRuleReason.TWENTY_PERCENT_CAPITAL, rec.ruleReason)
    }

    @Test
    fun capsReserveAtSixMonthsIncome_whenTwentyPercentCapitalExceedsSixMonthsIncome() {
        // expenses = 700k -> 3m = 2.1M; capital = 10M -> 20% = 2M; income = 200k -> 6m = 1.2M -> capped at 1.2M
        val rec = FinancialReserveAdvisor.calculateRecommendation(
            monthlyExpenses = 700_000.0,
            monthlyIncome = 200_000.0,
            totalCapital = 10_000_000.0
        )
        assertEquals(1_200_000.0, rec.recommendedAmount, 0.01)
        assertEquals(ReserveRuleReason.CAPPED_SIX_MONTHS_INCOME, rec.ruleReason)
    }

    @Test
    fun handlesZeroMonetaryCapitalGracefully() {
        val rec = FinancialReserveAdvisor.calculateRecommendation(
            monthlyExpenses = 100_000.0,
            monthlyIncome = 250_000.0,
            totalCapital = 0.0
        )
        assertEquals(0.0, rec.recommendedAmount, 0.01)
        assertEquals(ReserveRuleReason.NO_CAPITAL, rec.ruleReason)
    }

    @Test
    fun sumsAllThreeMonetaryBucketsIntoTotalCapitalForCalculation() {
        val state = OnboardingFormState(
            firstName = "Александр",
            avgMonthlyIncomeText = "300000",
            expenseOtherText = "100000",
            capitalCashText = "500000",
            capitalDepositsText = "1500000",
            capitalInvestmentsText = "3000000"
        )
        assertEquals(5_000_000.0, state.monetaryCapitalTotal, 0.01)
        assertEquals(2_000_000.0, state.liquidCapitalTotal, 0.01)

        val rec = FinancialReserveAdvisor.calculateRecommendation(state)
        assertEquals(300_000.0, rec.recommendedAmount, 0.01)
        val prompt = FinancialReserveAdvisor.buildAthenaPrompt(state)
        assertTrue(prompt.contains("Александр"))
        assertTrue(prompt.contains("300"))
        assertTrue(!prompt.contains("20%"))
        assertTrue(!prompt.contains("3 месяца"))
        assertTrue(!prompt.contains("6 месяцев"))
    }

    @Test
    fun capitalPreserveGoalInitialCapitalReplacesStep8CapitalTotal() {
        val state = OnboardingFormState(
            avgMonthlyIncomeText = "400000",
            expenseOtherText = "150000",
            goals = listOf(
                com.example.ui.onboarding.DraftGoal(
                    id = 1L,
                    goalCategory = com.example.ui.onboarding.goals.GoalCategoryType.CAPITAL_PRESERVE,
                    targetAmountText = "",
                    initialCapitalText = "10000000",
                    termYearsText = "10"
                )
            )
        )
        assertTrue(state.hasCapitalPreserveGoal)
        assertEquals(10_000_000.0, state.monetaryCapitalTotal, 0.01)
        // expenses * 3 = 450k < 20% of 10M (2M) -> recommends 450k
        val rec = FinancialReserveAdvisor.calculateRecommendation(state)
        assertEquals(450_000.0, rec.recommendedAmount, 0.01)
        assertEquals(ReserveRuleReason.THREE_MONTHS_EXPENSES, rec.ruleReason)
    }
}
