package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientDashboardData
import com.example.data.model.ConsolidatedPortfolioDto
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.ui.dashboard.PlanLifecycleEngine
import com.example.ui.dashboard.YearMonthValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanLifecycleEngineTest {

    private fun sampleDashboard(
        generatedAt: String?,
        lastRebalanceAt: String? = generatedAt,
        apartmentTermMonths: Int = 60
    ): ClientDashboardData {
        val apartment = CalculatedGoalResultDto(
            goalId = 201,
            goalName = "Квартира",
            goalType = "OTHER",
            goalTypeId = 4,
            termMonths = apartmentTermMonths,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 1_000_000.0,
                monthlyReplenishment = 40_000.0,
                targetAmountInitial = 6_000_000.0,
                projectedCapitalAtEnd = 7_500_000.0,
                accumulationYieldPercent = 12.0
            ),
            financials = GoalFinancialsDto(
                costInitial = 6_000_000.0,
                initialCapital = 1_000_000.0,
                recommendedReplenishment = 40_000.0
            )
        )
        val life = CalculatedGoalResultDto(
            goalId = 202,
            goalName = "Защита жизни",
            goalType = "LIFE",
            goalTypeId = 5,
            termMonths = 120,
            riskProfile = "CONSERVATIVE",
            summary = GoalCalculationSummary(
                initialCapital = 0.0,
                monthlyReplenishment = 3_000.0,
                targetCoverage = 3_000_000.0
            )
        )
        return ClientDashboardData(
            clientId = 695,
            displayName = "Тестов Тест",
            avgMonthlyIncome = 200_000.0,
            lastRebalanceAt = lastRebalanceAt,
            calculation = CalculationResponse(
                generatedAt = generatedAt,
                summary = CalculationSummary(
                    goalsCount = 2,
                    totalCapital = 10_500_000.0,
                    consolidatedPortfolio = ConsolidatedPortfolioDto(
                        totalInitialCapital = 1_000_000.0,
                        totalMonthlyReplenishment = 43_000.0
                    )
                ),
                goals = listOf(apartment, life)
            )
        )
    }

    @Test
    fun evaluate_triggersAutoRolloverAfterOneMonthWithExactCompoundFormula() {
        val dashboard = sampleDashboard(generatedAt = "2026-10-15T10:00:00Z")
        val eval = PlanLifecycleEngine.evaluate(
            dashboard = dashboard,
            currentMonth = YearMonthValue(2026, 11),
            lastStoredRolloverMonth = null,
            openedFromFirstRun = false
        )

        assertTrue(eval.shouldRunMonthlyRollover)
        val plan = eval.rolloverPlan
        assertNotNull(plan)
        assertEquals(1, plan!!.monthsElapsed)

        // 1,000,000 * (1 + 0.12/12) + 40,000 = 1,000,000 + 10,000 + 40,000 = 1,050,000
        val updatedApt = plan.updatedGoals[0]
        assertEquals(1_050_000.0, updatedApt.initialCapital, 1.0)
        assertEquals(59, updatedApt.termMonths)
        // Goal cost remains untouched
        assertEquals(6_000_000.0, updatedApt.targetAmount ?: 0.0, 0.01)

        // Life goal keeps initialCapital = 0 and decrements term by 1
        val updatedLife = plan.updatedGoals[1]
        assertEquals(0.0, updatedLife.initialCapital, 0.01)
        assertEquals(119, updatedLife.termMonths)

        assertEquals(10_000.0, plan.yieldGainTotal, 1.0)
        assertEquals(40_000.0, plan.replenishmentGainTotal, 1.0)
        assertEquals(50_000.0, plan.capitalDeltaTotal, 1.0)
        assertNull(eval.rebalancePrompt)
    }

    @Test
    fun evaluate_isIdempotentWhenAlreadyRolledOverInCurrentMonth() {
        val dashboard = sampleDashboard(generatedAt = "2026-10-15T10:00:00Z")
        val eval = PlanLifecycleEngine.evaluate(
            dashboard = dashboard,
            currentMonth = YearMonthValue(2026, 11),
            lastStoredRolloverMonth = "2026-11",
            openedFromFirstRun = false
        )

        assertFalse(eval.shouldRunMonthlyRollover)
        assertNull(eval.rolloverPlan)
    }

    @Test
    fun evaluate_doesNotTriggerOnFreshlyCreatedFirstRunPlan() {
        val dashboard = sampleDashboard(generatedAt = "2026-09-01T10:00:00Z")
        val eval = PlanLifecycleEngine.evaluate(
            dashboard = dashboard,
            currentMonth = YearMonthValue(2026, 11),
            openedFromFirstRun = true
        )

        assertFalse(eval.shouldRunMonthlyRollover)
        assertNull(eval.rebalancePrompt)
    }

    @Test
    fun evaluate_showsOptionalSemiAnnualRebalanceWithGlidePathAfterSixMonths() {
        val dashboard = sampleDashboard(
            generatedAt = "2026-05-10T10:00:00Z",
            lastRebalanceAt = "2026-05-10T10:00:00Z",
            apartmentTermMonths = 15
        )
        val eval = PlanLifecycleEngine.evaluate(
            dashboard = dashboard,
            currentMonth = YearMonthValue(2026, 11),
            lastStoredRolloverMonth = "2026-11",
            lastRebalanceDismissedMonth = null,
            lastRebalanceCompletedMonth = null,
            openedFromFirstRun = false
        )

        assertFalse(eval.shouldRunMonthlyRollover)
        val prompt = eval.rebalancePrompt
        assertNotNull(prompt)
        assertEquals(6, prompt!!.monthsSinceLastRebalance)
        assertEquals(1, prompt.glidePathSuggestionsCount)
        assertEquals("CONSERVATIVE", prompt.recommendations[0].recommendedRiskProfile)
        assertNull(prompt.recommendations[1].recommendedRiskProfile)
    }

    @Test
    fun evaluate_respectsSnoozeAndCompletedRebalanceCheck() {
        val dashboard = sampleDashboard(generatedAt = "2026-05-10T10:00:00Z")

        val snoozedEval = PlanLifecycleEngine.evaluate(
            dashboard = dashboard,
            currentMonth = YearMonthValue(2026, 11),
            lastStoredRolloverMonth = "2026-11",
            lastRebalanceDismissedMonth = "2026-11"
        )
        assertNull(snoozedEval.rebalancePrompt)

        val completedEval = PlanLifecycleEngine.evaluate(
            dashboard = dashboard,
            currentMonth = YearMonthValue(2026, 11),
            lastStoredRolloverMonth = "2026-11",
            lastRebalanceCompletedMonth = "2026-11"
        )
        assertNull(completedEval.rebalancePrompt)
    }
}
