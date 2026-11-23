package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientCreditItemDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.ReviewWizardCalculator
import com.example.ui.dashboard.review.ReviewWizardStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresentationInsightsEngineTest {

    private fun buildSampleData(): Pair<ClientDashboardData, CalculationResponse> {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 1,
                goalName = "Финансовый резерв",
                goalType = "FIN_RESERVE",
                goalTypeId = 7,
                termMonths = 12,
                riskProfile = "CONSERVATIVE",
                summary = GoalCalculationSummary(
                    initialCapital = 300_000.0,
                    monthlyReplenishment = 0.0,
                    targetMonths = 12,
                    projectedCapitalAtEnd = 345_000.0,
                    portfolioYieldAnnual = 15.0
                )
            ),
            CalculatedGoalResultDto(
                goalId = 2,
                goalName = "Защита жизни и здоровья",
                goalType = "LIFE",
                goalTypeId = 5,
                termMonths = 120,
                riskProfile = "CONSERVATIVE",
                summary = GoalCalculationSummary(
                    initialCapital = 0.0,
                    monthlyReplenishment = 3_000.0,
                    targetMonths = 120,
                    targetCoverage = 2_880_000.0,
                    totalTaxBenefit = 46_800.0
                )
            ),
            CalculatedGoalResultDto(
                goalId = 3,
                goalName = "Пенсионный капитал",
                goalType = "PENSION",
                goalTypeId = 1,
                termMonths = 240,
                riskProfile = "BALANCED",
                summary = GoalCalculationSummary(
                    initialCapital = 100_000.0,
                    monthlyReplenishment = 10_000.0,
                    targetMonths = 240,
                    projectedCapitalAtEnd = 16_000_000.0,
                    portfolioYieldAnnual = 15.2,
                    totalCofinancing = 360_000.0,
                    totalTaxBenefit = 312_000.0
                )
            ),
            CalculatedGoalResultDto(
                goalId = 4,
                goalName = "Загородный дом",
                goalType = "OTHER",
                goalTypeId = 4,
                termMonths = 84,
                riskProfile = "BALANCED",
                summary = GoalCalculationSummary(
                    initialCapital = 400_000.0,
                    monthlyReplenishment = 32_000.0,
                    targetMonths = 84,
                    projectedCapitalAtEnd = 5_900_000.0,
                    portfolioYieldAnnual = 15.2
                ),
                financials = GoalFinancialsDto(
                    costInitial = 4_000_000.0,
                    costWithInflation = 5_900_000.0,
                    initialCapital = 400_000.0,
                    recommendedReplenishment = 32_000.0,
                    portfolioYieldAnnualPercent = 15.2
                )
            )
        )
        val calc = CalculationResponse(
            summary = CalculationSummary(goalsCount = goals.size),
            goals = goals
        )
        val dash = ClientDashboardData(
            clientId = 77,
            displayName = "Смирнов Дмитрий",
            avgMonthlyIncome = 240_000.0,
            expenses = listOf(ClientExpenseItemDto(name = "Семья", category = "LIVING", amount = 100_000.0)),
            liabilities = listOf(
                ClientCreditItemDto(
                    name = "Ипотека",
                    type = "MORTGAGE",
                    balance = 3_000_000.0,
                    monthlyPayment = 40_000.0,
                    rate = 11.0
                )
            ),
            calculation = calc
        )
        return dash to calc
    }

    @Test
    fun reserveComparisonComputesMonthsAndExtraGainOverPlainAccount() {
        val (dash, calc) = buildSampleData()
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        val reserve = wizard.draftsByStep[ReviewWizardStep.RESERVE]!!

        val metrics = PresentationInsightsEngine.computeReserveComparison(dash, reserve)

        assertNotNull(metrics.coverageMonths)
        // 300k / (100k + 40k) = ~2.14 months
        assertTrue(metrics.coverageMonths!! in 2.0..2.3)
        assertTrue(metrics.projectedReserve > metrics.plainAccountProjected)
        assertTrue(metrics.extraGainRub > 30_000.0)
    }

    @Test
    fun lifeLeverageComputesDayOneMultiplierAndTaxBenefit() {
        val (dash, calc) = buildSampleData()
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        val life = wizard.draftsByStep[ReviewWizardStep.LIFE]!!

        val leverage = PresentationInsightsEngine.computeLifeLeverage(life)

        // 2_880_000 / 3_000 = 960x
        assertEquals(960, leverage.leverageVsMonthly)
        assertEquals(46_800.0, leverage.taxBenefitTotal, 0.01)
    }

    @Test
    fun compoundBreakdownSplitsCapitalIntoThreeLayersSummingTo100Percent() {
        val (dash, calc) = buildSampleData()
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        val pension = wizard.draftsByStep[ReviewWizardStep.PENSION]!!

        val breakdown = PresentationInsightsEngine.computeCompoundBreakdown(pension)

        assertEquals(100, breakdown.personalPct + breakdown.statePct + breakdown.marketPct)
        assertEquals(2_500_000.0, breakdown.personalContributions, 1.0) // 100k + 10k * 240
        assertEquals(672_000.0, breakdown.stateSupport, 1.0) // 360k + 312k
        assertTrue(breakdown.investmentIncome > 12_000_000.0)
        assertTrue(breakdown.marketPct > 70)
    }

    @Test
    fun monthlyBudgetBreakdownComputesHealthyAndOverloadedStates() {
        val (dash, calc) = buildSampleData()
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)

        val budget = PresentationInsightsEngine.computeMonthlyBudgetBreakdown(dash, wizard.draftsByStep)
        assertNotNull(budget)
        assertFalse(budget!!.isOverloaded)
        assertEquals(100, budget.fixedPct + budget.planPct + budget.freePct)
        // Non-reserve monthly = 3k + 10k + 32k = 45k; free cashflow = 240k - 140k = 100k -> 45%
        assertEquals(45, budget.freeCashflowLoadPct)
        assertEquals(55_000.0, budget.remainingForLife, 1.0)

        // Edge case: no income provided -> null gracefully
        val noIncomeDash = dash.copy(avgMonthlyIncome = 0.0, spouseAvgMonthlyIncome = null)
        assertNull(PresentationInsightsEngine.computeMonthlyBudgetBreakdown(noIncomeDash, wizard.draftsByStep))
    }

    @Test
    fun quickQuestionsGeneratorReturnsThreePersonalizedQuestionsPerPyramidStep() {
        val (dash, calc) = buildSampleData()
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)

        for (step in wizard.activePyramidSteps) {
            val draft = wizard.draftsByStep[step]!!
            val qa = PresentationInsightsEngine.buildQuickQuestionsForStep(
                step = step,
                dashboard = dash,
                draft = draft,
                allDrafts = wizard.draftsByStep
            )
            assertEquals("Expected 3 Q&A chips for $step", 3, qa.size)
            assertTrue(qa.all { it.prompt.isNotBlank() && it.answer.length > 40 })
        }
    }
}
