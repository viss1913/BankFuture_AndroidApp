package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientDashboardData
import com.example.data.model.ConsolidatedPortfolioDto
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.ui.dashboard.GoalEditHelper
import com.example.ui.dashboard.GoalEditSubmission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalEditHelperTest {

    private fun sampleDashboard(): ClientDashboardData {
        val reserveGoal = CalculatedGoalResultDto(
            goalId = 101,
            goalName = "Финансовый резерв",
            goalType = "FIN_RESERVE",
            goalTypeId = 7,
            termMonths = 12,
            riskProfile = "CONSERVATIVE",
            summary = GoalCalculationSummary(
                initialCapital = 200_000.0,
                monthlyReplenishment = 10_000.0,
                targetAmountInitial = 320_000.0,
                projectedCapitalAtEnd = 340_000.0,
                accumulationYieldPercent = 13.5
            )
        )
        val apartmentGoal = CalculatedGoalResultDto(
            goalId = 102,
            goalName = "Квартира",
            goalType = "OTHER",
            goalTypeId = 4,
            termMonths = 60,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 500_000.0,
                monthlyReplenishment = 45_000.0,
                targetAmountInitial = 4_000_000.0,
                projectedCapitalAtEnd = 4_800_000.0,
                accumulationYieldPercent = 14.5
            ),
            financials = GoalFinancialsDto(
                costInitial = 4_000_000.0,
                costWithInflation = 4_800_000.0,
                initialCapital = 500_000.0,
                recommendedReplenishment = 45_000.0
            )
        )
        val pensionGoal = CalculatedGoalResultDto(
            goalId = 103,
            goalName = "Пенсия",
            goalType = "PENSION",
            goalTypeId = 1,
            termMonths = 240,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 100_000.0,
                monthlyReplenishment = 20_000.0,
                desiredMonthlyIncome = 120_000.0,
                projectedCapitalAtEnd = 18_000_000.0,
                accumulationYieldPercent = 15.0
            )
        )
        return ClientDashboardData(
            clientId = 777,
            displayName = "Иванов Иван",
            avgMonthlyIncome = 250_000.0,
            calculation = CalculationResponse(
                summary = CalculationSummary(
                    goalsCount = 3,
                    totalCapital = 23_140_000.0,
                    consolidatedPortfolio = ConsolidatedPortfolioDto(
                        totalInitialCapital = 800_000.0,
                        totalMonthlyReplenishment = 75_000.0
                    )
                ),
                goals = listOf(reserveGoal, apartmentGoal, pensionGoal)
            )
        )
    }

    @Test
    fun buildFullPlanCalculationRequest_preservesOtherGoalsAndUpdatesEditedGoal() {
        val dashboard = sampleDashboard()
        val submission = GoalEditSubmission(
            goalIndex = 1,
            goalId = 102,
            goalTypeId = 4,
            name = "Квартира в Москве",
            initialCapital = 1_000_000.0,
            targetAmount = 6_000_000.0,
            desiredMonthlyIncome = null,
            termMonths = 84,
            monthlyReplenishment = null,
            monthlyReplenishmentManuallyEdited = false,
            riskProfile = "AGGRESSIVE",
            riskProfileExtended = "AGGRESSIVE"
        )

        val request = GoalEditHelper.buildFullPlanCalculationRequest(dashboard, submission)
        assertEquals(3, request.goals.size)

        // Goal 0 preserved
        assertEquals("Финансовый резерв", request.goals[0].name)
        assertEquals(200_000.0, request.goals[0].initialCapital, 0.01)
        assertEquals("CONSERVATIVE", request.goals[0].riskProfile)

        // Goal 1 updated; monthlyReplenishment is null so backend recalculates optimal amount
        val edited = request.goals[1]
        assertEquals("Квартира в Москве", edited.name)
        assertEquals(1_000_000.0, edited.initialCapital, 0.01)
        assertEquals(6_000_000.0, edited.targetAmount ?: 0.0, 0.01)
        assertEquals(84, edited.termMonths)
        assertEquals("AGGRESSIVE", edited.riskProfile)
        assertNull(edited.monthlyReplenishment)

        // Goal 2 (pension) preserved with desired_monthly_income
        val pension = request.goals[2]
        assertEquals(1, pension.goalTypeId)
        assertEquals(120_000.0, pension.desiredMonthlyIncome ?: 0.0, 0.01)
    }

    @Test
    fun buildSingleGoalPayload_setsDesiredMonthlyIncomeForPensionGoal() {
        val dashboard = sampleDashboard()
        val pensionGoal = dashboard.calculation!!.goals[2]
        val submission = GoalEditSubmission(
            goalIndex = 2,
            goalId = 103,
            goalTypeId = 1,
            name = "Пенсия 150к",
            initialCapital = 250_000.0,
            targetAmount = null,
            desiredMonthlyIncome = 150_000.0,
            termMonths = 180,
            monthlyReplenishment = null,
            monthlyReplenishmentManuallyEdited = false,
            riskProfile = "BALANCED",
            riskProfileExtended = "BALANCED"
        )

        val payload = GoalEditHelper.buildSingleGoalPayload(submission, pensionGoal, dashboard)
        assertEquals(150_000.0, payload.desiredMonthlyIncome ?: 0.0, 0.01)
        assertEquals(150_000.0, payload.targetAmount ?: 0.0, 0.01)
        assertEquals(250_000.0, payload.initialCapital, 0.01)
        assertEquals(180, payload.termMonths)
    }

    @Test
    fun applyLocalPreviewRecalculation_recalculatesEditedGoalAndAggregatesSummary() {
        val dashboard = sampleDashboard()
        val calc = dashboard.calculation!!
        val submission = GoalEditSubmission(
            goalIndex = 1,
            goalId = 102,
            goalTypeId = 4,
            name = "Квартира обновленная",
            initialCapital = 1_500_000.0,
            targetAmount = 5_000_000.0,
            desiredMonthlyIncome = null,
            termMonths = 72,
            monthlyReplenishment = null,
            monthlyReplenishmentManuallyEdited = false,
            riskProfile = "BALANCED",
            riskProfileExtended = "BALANCED"
        )

        val recalc = GoalEditHelper.applyLocalPreviewRecalculation(calc, submission)
        assertEquals(3, recalc.goals.size)
        assertEquals("Квартира обновленная", recalc.goals[1].goalName)
        assertEquals(1_500_000.0, recalc.goals[1].summary?.initialCapital ?: 0.0, 0.01)
        assertEquals(72, recalc.goals[1].termMonths)
        assertNotNull(recalc.summary?.consolidatedPortfolio)
        assertEquals(1_800_000.0, recalc.summary?.consolidatedPortfolio?.totalInitialCapital ?: 0.0, 0.01)
        assertTrue((recalc.goals[1].summary?.monthlyReplenishment ?: 0.0) > 0.0)
    }

    @Test
    fun buildAddGoalCalculationRequest_appendsNewGoalAndPreservesExisting() {
        val dashboard = sampleDashboard()
        val newGoal = GoalEditSubmission(
            goalIndex = 3,
            goalId = null,
            goalTypeId = 4,
            name = "Автомобиль",
            initialCapital = 300_000.0,
            targetAmount = 2_500_000.0,
            desiredMonthlyIncome = null,
            termMonths = 36,
            monthlyReplenishment = null,
            monthlyReplenishmentManuallyEdited = false,
            riskProfile = "BALANCED",
            riskProfileExtended = "BALANCED"
        )

        val request = GoalEditHelper.buildAddGoalCalculationRequest(dashboard, newGoal)
        assertEquals(4, request.goals.size)
        assertEquals("Автомобиль", request.goals.last().name)
        assertEquals(300_000.0, request.goals.last().initialCapital, 0.01)
        assertEquals(2_500_000.0, request.goals.last().targetAmount ?: 0.0, 0.01)
    }

    @Test
    fun buildDeleteGoalCalculationRequest_omitsTargetGoalAndRefusesLastGoal() {
        val dashboard = sampleDashboard()
        val req = GoalEditHelper.buildDeleteGoalCalculationRequest(dashboard, deleteIndex = 1)
        assertNotNull(req)
        assertEquals(2, req!!.goals.size)
        assertEquals("Финансовый резерв", req.goals[0].name)
        assertEquals("Пенсия", req.goals[1].name)

        // Single-goal plan cannot delete the last remaining goal
        val calc = dashboard.calculation!!
        val singleGoalDashboard = dashboard.copy(
            calculation = calc.copy(goals = listOf(calc.goals.first()))
        )
        assertNull(GoalEditHelper.buildDeleteGoalCalculationRequest(singleGoalDashboard, deleteIndex = 0))
    }

    @Test
    fun applyLocalPreviewAddAndDeleteGoal_updatesGoalsAndSummaryTotals() {
        val calc = sampleDashboard().calculation!!
        val added = GoalEditHelper.applyLocalPreviewAddGoal(
            calc,
            GoalEditSubmission(
                goalIndex = 3,
                goalId = null,
                goalTypeId = 4,
                name = "Обучение",
                initialCapital = 100_000.0,
                targetAmount = 1_200_000.0,
                desiredMonthlyIncome = null,
                termMonths = 48,
                monthlyReplenishment = null,
                monthlyReplenishmentManuallyEdited = false,
                riskProfile = "BALANCED",
                riskProfileExtended = "BALANCED"
            )
        )
        assertEquals(4, added.goals.size)
        assertEquals(4, added.summary?.goalsCount)
        assertEquals(900_000.0, added.summary?.consolidatedPortfolio?.totalInitialCapital ?: 0.0, 0.01)

        val deleted = GoalEditHelper.applyLocalPreviewDeleteGoal(added, deleteIndex = 3)
        assertEquals(3, deleted.goals.size)
        assertEquals(3, deleted.summary?.goalsCount)
        assertEquals(800_000.0, deleted.summary?.consolidatedPortfolio?.totalInitialCapital ?: 0.0, 0.01)
    }

    @Test
    fun manualMonthlyReplenishment_sendsValueInPayloadAndUpdatesPlanTotalsAndGap() {
        val dashboard = sampleDashboard()
        val calc = dashboard.calculation!!
        val loweredMonthly = GoalEditSubmission(
            goalIndex = 1,
            goalId = 102,
            goalTypeId = 4,
            name = "Квартира",
            initialCapital = 500_000.0,
            targetAmount = 4_000_000.0,
            desiredMonthlyIncome = null,
            termMonths = 60,
            monthlyReplenishment = 20_000.0,
            monthlyReplenishmentManuallyEdited = true,
            riskProfile = "BALANCED",
            riskProfileExtended = "BALANCED"
        )

        val fullReq = GoalEditHelper.buildFullPlanCalculationRequest(dashboard, loweredMonthly)
        assertEquals(20_000.0, fullReq.goals[1].monthlyReplenishment ?: 0.0, 0.01)

        val localRecalc = GoalEditHelper.applyLocalPreviewRecalculation(calc, loweredMonthly)
        assertEquals(20_000.0, localRecalc.goals[1].summary?.monthlyReplenishment ?: 0.0, 0.01)
        assertEquals("GAP", localRecalc.goals[1].summary?.status)
        assertTrue((localRecalc.goals[1].financials?.capitalGap ?: 0.0) > 0.0)
        // Total monthly across all 3 goals updated: 10_000 + 20_000 + 20_000 = 50_000
        assertEquals(50_000.0, localRecalc.summary?.consolidatedPortfolio?.totalMonthlyReplenishment ?: 0.0, 0.01)
    }
}
