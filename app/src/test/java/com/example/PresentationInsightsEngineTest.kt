package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientCreditItemDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.data.model.PassiveIncomeDetails
import com.example.ui.dashboard.review.BudgetHealthStatus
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

    private fun buildClient695Scenario(): Pair<ClientDashboardData, CalculationResponse> {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 10,
                goalName = "Ликвидный финансовый резерв",
                goalType = "FIN_RESERVE",
                goalTypeId = 7,
                termMonths = 12,
                riskProfile = "CONSERVATIVE",
                summary = GoalCalculationSummary(
                    initialCapital = 110_000.0,
                    monthlyReplenishment = 0.0,
                    targetMonths = 12,
                    projectedCapitalAtEnd = 124_850.0,
                    portfolioYieldAnnual = 13.5
                )
            ),
            CalculatedGoalResultDto(
                goalId = 11,
                goalName = "Пассивный доход в будущем",
                goalType = "PASSIVE_INCOME",
                goalTypeId = 2,
                termMonths = 144,
                riskProfile = "AGGRESSIVE",
                summary = GoalCalculationSummary(
                    initialCapital = 125_714.0,
                    monthlyReplenishment = 21_241.0,
                    targetMonths = 144,
                    projectedCapitalAtEnd = 15_369_909.0,
                    portfolioYieldAnnual = 19.9,
                    totalTaxBenefit = 519_000.0
                ),
                passiveIncomeCalculation = PassiveIncomeDetails(
                    desiredMonthlyIncomeInitial = 80_000.0,
                    desiredMonthlyIncomeWithInflation = 128_083.0,
                    requiredCapital = 15_369_909.0,
                    yieldPercent = 19.9
                )
            ),
            CalculatedGoalResultDto(
                goalId = 12,
                goalName = "Автомобиль",
                goalType = "OTHER",
                goalTypeId = 4,
                termMonths = 24,
                riskProfile = "BALANCED",
                summary = GoalCalculationSummary(
                    initialCapital = 220_000.0,
                    monthlyReplenishment = 118_201.0,
                    targetMonths = 24,
                    projectedCapitalAtEnd = 3_800_000.0,
                    portfolioYieldAnnual = 16.33
                ),
                financials = GoalFinancialsDto(
                    costInitial = 3_500_000.0,
                    costWithInflation = 3_800_000.0,
                    initialCapital = 220_000.0,
                    recommendedReplenishment = 118_201.0,
                    portfolioYieldAnnualPercent = 16.33
                )
            ),
            CalculatedGoalResultDto(
                goalId = 13,
                goalName = "Ремонт",
                goalType = "OTHER",
                goalTypeId = 4,
                termMonths = 48,
                riskProfile = "MODERATELY_AGGRESSIVE",
                summary = GoalCalculationSummary(
                    initialCapital = 94_000.0,
                    monthlyReplenishment = 44_039.0,
                    targetMonths = 48,
                    projectedCapitalAtEnd = 3_500_000.0,
                    portfolioYieldAnnual = 17.95
                ),
                financials = GoalFinancialsDto(
                    costInitial = 3_000_000.0,
                    costWithInflation = 3_500_000.0,
                    initialCapital = 94_000.0,
                    recommendedReplenishment = 44_039.0,
                    portfolioYieldAnnualPercent = 17.95
                )
            )
        )
        val calc = CalculationResponse(
            summary = CalculationSummary(
                goalsCount = goals.size,
                totalCapital = 22_794_759.0,
                totalStateBenefit = 519_000.0
            ),
            goals = goals
        )
        val dash = ClientDashboardData(
            clientId = 695,
            displayName = "Клиент 695",
            avgMonthlyIncome = 120_000.0,
            expenses = listOf(ClientExpenseItemDto(name = "Прочее", category = "OTHER", amount = 60_000.0)),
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

    @Test
    fun multiGoalPresentationIncludesAllClientGoalsAndNavigatesWithUniqueFlowKeys() {
        val (dash, calc) = buildClient695Scenario()
        var state = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)

        // All 4 goals must be present — including BOTH "Автомобиль" and "Ремонт"
        assertEquals(4, state.presentationGoals.size)
        assertEquals(
            listOf("Ликвидный финансовый резерв", "Пассивный доход в будущем", "Автомобиль", "Ремонт"),
            state.presentationGoals.map { it.draft.goalName }
        )
        assertEquals(80_000.0, state.presentationGoals[1].desiredMonthlyIncomeInitial!!, 0.1)
        assertEquals(128_083.0, state.presentationGoals[1].desiredMonthlyIncomeWithInflation!!, 0.1)

        // Forward traversal through INTRO -> 4 goals -> FINAL produces 6 unique flow keys
        val seenKeys = mutableListOf(state.currentFlowKey)
        while (true) {
            val next = state.advanceToNext() ?: break
            state = next
            seenKeys.add(state.currentFlowKey)
        }
        assertEquals(6, seenKeys.size)
        assertEquals(6, seenKeys.toSet().size)
        assertEquals("intro", seenKeys.first())
        assertEquals("final", seenKeys.last())

        // Backward traversal returns cleanly to INTRO
        var backSteps = 0
        while (true) {
            val prev = state.stepBack() ?: break
            state = prev
            backSteps++
        }
        assertEquals(5, backSteps)
        assertEquals("intro", state.currentFlowKey)
    }

    @Test
    fun planMonthlyOverviewDiagnosesDeficitHeaviestGoalAndStepDownPhases() {
        val (dash, calc) = buildClient695Scenario()
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        val overview = PresentationInsightsEngine.computePlanMonthlyOverview(
            dashboard = dash,
            calculation = calc,
            wizardState = wizard,
            baseYear = 2026
        )

        // Total monthly payment across ALL goals: 118 201 + 44 039 + 21 241 = 183 481
        assertEquals(183_481.0, overview.totalMonthlyPayment, 1.0)
        assertEquals(549_714.0, overview.totalInitialCapital, 1.0)
        assertEquals(BudgetHealthStatus.DEFICIT, overview.budgetStatus)
        assertEquals(-123_481.0, overview.cashflowBalanceAfterPlan!!, 1.0)
        assertEquals("Автомобиль", overview.heaviestGoal?.goalName)
        assertEquals(64, overview.heaviestGoal?.shareOfMonthlyPct)

        // 3 step-down phases: 2026-2028 (183 481) -> 2028-2030 (65 280) -> 2030-2038 (21 241)
        assertEquals(3, overview.paymentPhases.size)
        assertEquals(183_481.0, overview.paymentPhases[0].monthlyAmount, 1.0)
        assertEquals(65_280.0, overview.paymentPhases[1].monthlyAmount, 1.0)
        assertEquals(21_241.0, overview.paymentPhases[2].monthlyAmount, 1.0)
        assertTrue(overview.paymentPhases[1].dropPercentFromStart > 50)
        assertTrue(overview.paymentPhases[2].dropPercentFromStart > 80)

        // Priority #1 in advisor checklist must address the deficit
        assertTrue(overview.actionChecklist.first().isUrgent)
        assertFalse(overview.hasLifeGoal)

        // Capital build breakdown for Car sums to 100%
        val carDraft = wizard.presentationGoals.first { it.draft.goalName == "Автомобиль" }.draft
        val carBuild = PresentationInsightsEngine.computeGoalCapitalBuildBreakdown(carDraft)
        assertEquals(100, carBuild.startPct + carBuild.depositsPct + carBuild.statePct + carBuild.incomePct)
    }

    @Test
    fun pensionAndPassiveIncome_resolveTrueRequiredCapitalNotMonthlyTargetAmountFuture() {
        val pensionWithoutExplicitCapital = CalculatedGoalResultDto(
            goalId = 1,
            goalName = "Достойная пенсия",
            goalType = "PENSION",
            goalTypeId = 1,
            termMonths = 228,
            summary = GoalCalculationSummary(
                status = "OK",
                targetAmountInitial = 120_000.0,
                targetAmountFuture = 252_822.0, // monthly desired pension with inflation, NOT capital!
                statePensionMonthlyToday = 54_797.0,
                inflationRate = 4.0,
                payoutYieldPercent = 10.0,
                monthlyReplenishment = 11_357.0,
                totalTaxBenefit = 995_758.0
            )
        )
        val passiveWithTargetAmountFuture = CalculatedGoalResultDto(
            goalId = 2,
            goalName = "Пассивный доход в будущем",
            goalType = "PASSIVE_INCOME",
            goalTypeId = 2,
            termMonths = 144,
            summary = GoalCalculationSummary(
                status = "OK",
                targetAmountInitial = 80_000.0,
                targetAmountFuture = 128_083.0, // monthly passive income with inflation, NOT capital!
                monthlyReplenishment = 21_241.0,
                inflationRate = 4.0,
                payoutYieldPercent = 10.0
            ),
            passiveIncomeCalculation = PassiveIncomeDetails(
                desiredMonthlyIncomeInitial = 80_000.0,
                desiredMonthlyIncomeWithInflation = 128_083.0,
                requiredCapital = 15_369_909.0,
                yieldPercent = 10.0
            ),
            financials = GoalFinancialsDto(
                costInitial = 15_369_909.0,
                costWithInflation = 15_369_909.0
            )
        )
        val dash = ClientDashboardData(
            clientId = 695,
            displayName = "Алексей Смирнов",
            avgMonthlyIncome = 200_000.0
        )
        val calc = CalculationResponse(
            summary = CalculationSummary(goalsCount = 2),
            goals = listOf(pensionWithoutExplicitCapital, passiveWithTargetAmountFuture)
        )

        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        assertEquals(2, wizard.presentationGoals.size)

        val pensionStep = wizard.presentationGoals[0]
        assertEquals(120_000.0, pensionStep.desiredMonthlyIncomeInitial ?: 0.0, 1.0)
        assertEquals(252_822.0, pensionStep.desiredMonthlyIncomeWithInflation ?: 0.0, 1.0)
        // Gap ~65,203 today -> ~137,373/mo in 2045 -> ~16.48M capital at 10% payout yield (never 252,822!)
        assertTrue(
            "Expected pension capital ~16.5M, got ${pensionStep.draft.projectedCapital}",
            pensionStep.draft.projectedCapital in 16_400_000.0..16_600_000.0
        )

        val passiveStep = wizard.presentationGoals[1]
        assertEquals(80_000.0, passiveStep.desiredMonthlyIncomeInitial ?: 0.0, 1.0)
        assertEquals(128_083.0, passiveStep.desiredMonthlyIncomeWithInflation ?: 0.0, 1.0)
        assertEquals(15_369_909.0, passiveStep.draft.projectedCapital, 1.0)
    }
}
