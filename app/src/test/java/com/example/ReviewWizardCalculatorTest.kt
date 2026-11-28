package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientCreditItemDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.GoalCalculationDetails
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.ui.dashboard.DashboardAthenaAdvisor
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.review.ReserveInstrumentChoice
import com.example.ui.dashboard.review.ReviewWizardCalculator
import com.example.ui.dashboard.review.ReviewWizardStep
import com.example.util.PfpAnalyticsTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewWizardCalculatorTest {

    private fun sampleCalculation(): CalculationResponse {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 10,
                goalName = "Загородный дом",
                goalType = "OTHER",
                goalTypeId = 4,
                termMonths = 84,
                riskProfile = "BALANCED",
                summary = GoalCalculationSummary(
                    status = "OK",
                    initialCapital = 300_000.0,
                    monthlyReplenishment = 35_000.0,
                    targetMonths = 84,
                    projectedCapitalAtEnd = 5_800_000.0,
                    portfolioYieldAnnual = 15.2
                ),
                financials = GoalFinancialsDto(
                    costInitial = 4_000_000.0,
                    costWithInflation = 5_800_000.0,
                    initialCapital = 300_000.0,
                    recommendedReplenishment = 35_000.0,
                    portfolioYieldAnnualPercent = 15.2
                ),
                details = GoalCalculationDetails(
                    portfolioName = "Портфель оснвоной сбалансированный"
                )
            ),
            CalculatedGoalResultDto(
                goalId = 11,
                goalName = "Пенсионный капитал",
                goalType = "PENSION",
                goalTypeId = 1,
                termMonths = 228,
                riskProfile = "BALANCED",
                summary = GoalCalculationSummary(
                    status = "OK",
                    initialCapital = 100_000.0,
                    monthlyReplenishment = 12_000.0,
                    targetMonths = 228,
                    projectedCapitalAtEnd = 18_000_000.0,
                    portfolioYieldAnnual = 15.5,
                    totalCofinancing = 360_000.0,
                    totalTaxBenefit = 180_000.0
                )
            ),
            CalculatedGoalResultDto(
                goalId = 12,
                goalName = "Защита жизни и здоровья",
                goalType = "LIFE",
                goalTypeId = 5,
                termMonths = 120,
                riskProfile = "CONSERVATIVE",
                summary = GoalCalculationSummary(
                    status = "OK",
                    initialCapital = 0.0,
                    monthlyReplenishment = 3_000.0,
                    targetMonths = 120,
                    targetCoverage = 2_880_000.0,
                    totalTaxBenefit = 46_800.0
                )
            ),
            CalculatedGoalResultDto(
                goalId = 13,
                goalName = "Финансовый резерв",
                goalType = "FIN_RESERVE",
                goalTypeId = 7,
                termMonths = 12,
                riskProfile = "CONSERVATIVE",
                summary = GoalCalculationSummary(
                    status = "OK",
                    initialCapital = 200_000.0,
                    monthlyReplenishment = 0.0,
                    targetMonths = 12,
                    projectedCapitalAtEnd = 229_000.0,
                    portfolioYieldAnnual = 14.5
                )
            )
        )
        return CalculationResponse(
            summary = CalculationSummary(
                goalsCount = goals.size,
                totalCapital = goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital),
                totalStateBenefit = 586_800.0
            ),
            goals = goals
        )
    }

    private fun sampleDashboard(calc: CalculationResponse): ClientDashboardData {
        return ClientDashboardData(
            clientId = 42,
            displayName = "Иванов Алексей",
            avgMonthlyIncome = 250_000.0,
            expenses = listOf(
                ClientExpenseItemDto(name = "Базовые расходы", category = "LIVING", amount = 110_000.0)
            ),
            liabilities = listOf(
                ClientCreditItemDto(
                    name = "Ипотека",
                    type = "MORTGAGE",
                    balance = 3_500_000.0,
                    monthlyPayment = 40_000.0,
                    rate = 11.5
                )
            ),
            calculation = calc
        )
    }

    @Test
    fun pyramidStepsAreOrderedReserveLifePensionMainGoal() {
        val calc = sampleCalculation()
        val dash = sampleDashboard(calc)

        val state = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)

        assertTrue(state.isActive)
        assertEquals(ReviewWizardStep.INTRO, state.currentStep)
        assertEquals(
            listOf(
                ReviewWizardStep.RESERVE,
                ReviewWizardStep.LIFE,
                ReviewWizardStep.PENSION,
                ReviewWizardStep.MAIN_GOAL
            ),
            state.activePyramidSteps
        )
        assertEquals(
            listOf(
                ReviewWizardStep.INTRO,
                ReviewWizardStep.RESERVE,
                ReviewWizardStep.LIFE,
                ReviewWizardStep.PENSION,
                ReviewWizardStep.MAIN_GOAL,
                ReviewWizardStep.FINAL,
                ReviewWizardStep.ACTION_STEPS
            ),
            state.orderedFlow
        )
    }

    @Test
    fun reserveTuningUpdatesProjectedCapitalForHorizonAndInstrument() {
        val calc = sampleCalculation()
        val state = ReviewWizardCalculator.buildInitialState(sampleDashboard(calc), calc, autoOpen = true)
        val reserve = state.draftsByStep[ReviewWizardStep.RESERVE]!!

        val oneYearDeposit = reserve.copy(
            initialCapital = 300_000.0,
            termMonths = 12,
            reserveChoice = ReserveInstrumentChoice.DEPOSIT,
            modified = true
        )
        val twoYearMoneyMarket = oneYearDeposit.copy(
            termMonths = 24,
            reserveChoice = ReserveInstrumentChoice.MONEY_MARKET_FINAM
        )

        assertTrue(oneYearDeposit.projectedCapital > 330_000.0)
        assertTrue(twoYearMoneyMarket.projectedCapital > oneYearDeposit.projectedCapital)
        assertEquals(15.8, twoYearMoneyMarket.effectiveYieldPercent, 0.01)
    }

    @Test
    fun lifeSliderRecalculatesInsuranceLimitAndSocialTaxDeduction() {
        val calc = sampleCalculation()
        val state = ReviewWizardCalculator.buildInitialState(sampleDashboard(calc), calc, autoOpen = true)
        val life = state.draftsByStep[ReviewWizardStep.LIFE]!!

        val doubled = life.copy(monthlyReplenishment = 6_000.0, modified = true)

        assertTrue(doubled.computedInsuranceLimit > life.computedInsuranceLimit)
        assertTrue(doubled.computedTaxBenefit > life.computedTaxBenefit)
    }

    @Test
    fun pensionRiskProfileChangesYieldAndComputesPdsAndIisBenefits() {
        val calc = sampleCalculation()
        val state = ReviewWizardCalculator.buildInitialState(sampleDashboard(calc), calc, autoOpen = true)
        val pension = state.draftsByStep[ReviewWizardStep.PENSION]!!

        val conservative = pension.copy(riskProfile = "CONSERVATIVE", modified = true)
        val aggressive = pension.copy(riskProfile = "AGGRESSIVE", modified = true)

        assertTrue(aggressive.effectiveYieldPercent > conservative.effectiveYieldPercent)
        assertTrue(aggressive.projectedCapital > conservative.projectedCapital)
        assertEquals(36_000.0, aggressive.computedPdsCofinancingAnnual, 0.01)
        assertTrue(aggressive.computedIisAnnualDeduction > 0.0)
    }

    @Test
    fun mainGoalTermShorteningIncreasesMonthlyAndComputesFreeCashflowLoad() {
        val calc = sampleCalculation()
        val dash = sampleDashboard(calc)
        val state = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        val mainGoal = state.draftsByStep[ReviewWizardStep.MAIN_GOAL]!!

        val monthlyAt5Years = ReviewWizardCalculator.recalculateMonthlyForTerm(mainGoal, 60)
        val monthlyAt10Years = ReviewWizardCalculator.recalculateMonthlyForTerm(mainGoal, 120)

        assertTrue(monthlyAt5Years > monthlyAt10Years)

        // Free cashflow = 250k - 110k - 40k = 100k; non-reserve monthly = 35k + 12k + 3k = 50k -> 50%
        val loadPercent = ReviewWizardCalculator.computeFreeCashflowLoadPercent(dash, state.draftsByStep)
        assertEquals(50, loadPercent)
    }

    @Test
    fun applyDraftsUpdatesCalculationResponseSummaryAndGoal() {
        val calc = sampleCalculation()
        val dash = sampleDashboard(calc)
        val state = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        val reserve = state.draftsByStep[ReviewWizardStep.RESERVE]!!
        val updatedReserve = reserve.copy(initialCapital = 500_000.0, termMonths = 24, modified = true)

        val recalculated = ReviewWizardCalculator.applyDraftsToCalculation(
            calculation = calc,
            drafts = state.draftsByStep + (ReviewWizardStep.RESERVE to updatedReserve)
        )

        assertNotNull(recalculated)
        val reserveGoal = recalculated!!.goals.first { PortfolioAnalytics.isReserveGoal(it) }
        assertEquals(24, reserveGoal.termMonths)
        assertEquals(500_000.0, reserveGoal.summary?.initialCapital ?: 0.0, 0.01)
        assertTrue((recalculated.summary?.totalCapital ?: 0.0) > (calc.summary?.totalCapital ?: 0.0))
    }

    @Test
    fun portfolioAnalyticsSanitizesTypoAndSeparatesReserveFromLongTermCapital() {
        val calc = sampleCalculation()
        val mainGoal = calc.goals.first()

        val title = PortfolioAnalytics.resolvePortfolioTitle(mainGoal)
        assertFalse(title.contains("оснвоной", ignoreCase = true))
        assertTrue(title.contains("Основной"))

        val shortReserve = PortfolioAnalytics.shortTermReserveCapital(calc.goals)
        val longCapital = PortfolioAnalytics.longTermInvestmentCapital(calc.goals)
        val horizonLabel = PortfolioAnalytics.longTermHorizonLabel(calc.goals)

        assertEquals(229_000.0, shortReserve, 0.01)
        assertTrue(longCapital > 20_000_000.0)
        assertEquals("7–19 лет", horizonLabel)
    }

    @Test
    fun athenaAdvisorDescribesFreeCashflowInsteadOfGrossFamilyIncome() {
        val calc = sampleCalculation()
        val dash = sampleDashboard(calc)

        val brief = DashboardAthenaAdvisor.buildBrief(dash, calc)

        assertTrue(
            "Expected free cashflow wording in narrative: ${brief.narrative}",
            brief.narrative.contains("свободного денежного потока", ignoreCase = true)
        )
        assertFalse(
            "Should not reference gross family income wording: ${brief.narrative}",
            brief.narrative.contains("дохода семьи", ignoreCase = true)
        )
    }

    @Test
    fun analyticsTrackerRecordsAllRequiredWizardAndProductEvents() {
        PfpAnalyticsTracker.clearForTests()

        PfpAnalyticsTracker.trackWizardStarted(stepsCount = 4, goalsCount = 4)
        PfpAnalyticsTracker.trackStepCompleted(stepName = "reserve", wasModified = true)
        PfpAnalyticsTracker.trackProductSelected("finam", "finam_iis3", 10_000.0, true)
        PfpAnalyticsTracker.trackPdfDownloaded("wizard_final")
        PfpAnalyticsTracker.trackProductCheckoutClicked("sber_life", "sber_life_nsj", 3_000.0)
        PfpAnalyticsTracker.trackWizardSkipped("intro")

        val names = PfpAnalyticsTracker.recordedEvents().map { it.name }
        assertEquals(
            listOf(
                "pfp_wizard_started",
                "pfp_step_completed",
                "pfp_product_selected",
                "pfp_pdf_downloaded",
                "pfp_product_checkout_clicked",
                "pfp_wizard_skipped"
            ),
            names
        )
    }

    @Test
    fun stocksAndBondsGoalsHaveZeroPhantomCofinancingAndTaxBenefit() {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 20,
                goalName = "Пассивный доход",
                goalType = "PASSIVE_INCOME",
                goalTypeId = 2,
                termMonths = 144,
                riskProfile = "BALANCED",
                summary = GoalCalculationSummary(
                    initialCapital = 150_000.0,
                    monthlyReplenishment = 20_000.0,
                    projectedCapitalAtEnd = 10_000_000.0,
                    portfolioYieldAnnual = 17.0
                ),
                details = GoalCalculationDetails(
                    initialInstruments = listOf(
                        com.example.data.model.PortfolioInstrumentLine(name = "Портфель Акций", productType = "STOCKS", share = 60.0, yield = 19.0),
                        com.example.data.model.PortfolioInstrumentLine(name = "Портфель Облигаций", productType = "BONDS", share = 40.0, yield = 15.0)
                    ),
                    monthlyInstruments = listOf(
                        com.example.data.model.PortfolioInstrumentLine(name = "Портфель Акций", productType = "STOCKS", share = 60.0, yield = 19.0),
                        com.example.data.model.PortfolioInstrumentLine(name = "Портфель Облигаций", productType = "BONDS", share = 40.0, yield = 15.0)
                    )
                )
            ),
            CalculatedGoalResultDto(
                goalId = 21,
                goalName = "Автомобиль",
                goalType = "OTHER",
                goalTypeId = 4,
                termMonths = 24,
                riskProfile = "CONSERVATIVE",
                summary = GoalCalculationSummary(
                    initialCapital = 200_000.0,
                    monthlyReplenishment = 90_000.0,
                    projectedCapitalAtEnd = 3_000_000.0,
                    portfolioYieldAnnual = 15.0
                ),
                details = GoalCalculationDetails(
                    monthlyInstruments = listOf(
                        com.example.data.model.PortfolioInstrumentLine(name = "Портфель Облигаций", productType = "BONDS", share = 100.0, yield = 15.0)
                    )
                )
            )
        )
        val calc = CalculationResponse(
            summary = CalculationSummary(goalsCount = 2, totalCapital = 13_000_000.0),
            goals = goals
        )
        val dash = sampleDashboard(calc)
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)

        val pensionDraft = wizard.draftsByStep[ReviewWizardStep.PENSION]!!
        val mainDraft = wizard.draftsByStep[ReviewWizardStep.MAIN_GOAL]!!

        assertEquals(0.0, pensionDraft.computedPdsCofinancing, 0.01)
        assertEquals(0.0, pensionDraft.computedPdsCofinancingAnnual, 0.01)
        assertEquals(0.0, pensionDraft.computedTaxBenefit, 0.01)
        assertEquals(0.0, pensionDraft.computedIisAnnualDeduction, 0.01)

        assertEquals(0.0, mainDraft.computedPdsCofinancing, 0.01)
        assertEquals(0.0, mainDraft.computedTaxBenefit, 0.01)

        // Even when modified, plain stocks/bonds must NOT invent PDS cofinancing or IIS deductions
        val tunedPension = pensionDraft.copy(monthlyReplenishment = 30_000.0, modified = true)
        assertEquals(0.0, tunedPension.computedPdsCofinancing, 0.01)
        assertEquals(0.0, tunedPension.computedTaxBenefit, 0.01)

        // Partner offers should not push PDS or IIS when portfolio is plain stocks & bonds
        val offers = ReviewWizardCalculator.buildPartnerOffers(dash, wizard.draftsByStep)
        assertFalse(offers.any { it.id == ReviewWizardCalculator.PRODUCT_NPF_PDS })
        assertFalse(offers.any { it.id == ReviewWizardCalculator.PRODUCT_FINAM_IIS })
    }

    @Test
    fun finalStepAdvancesToActionStepsAndStepsBackCleanly() {
        val calc = sampleCalculation()
        val dash = sampleDashboard(calc)
        var state = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)

        // Step through INTRO + all 4 goals -> FINAL
        state = state.startPresentation()
        repeat(state.presentationGoals.size) {
            state = state.advanceToNext()!!
        }
        assertEquals(ReviewWizardStep.FINAL, state.currentStep)
        assertEquals("final", state.currentFlowKey)
        assertEquals(ReviewWizardStep.ACTION_STEPS, state.nextStepOrNull())
        assertEquals("Конкретные шаги", state.nextGoalStepLabel())

        // FINAL -> ACTION_STEPS
        val actionState = state.advanceToNext()!!
        assertEquals(ReviewWizardStep.ACTION_STEPS, actionState.currentStep)
        assertEquals("action_steps", actionState.currentFlowKey)
        assertEquals(null, actionState.nextStepOrNull())
        assertEquals(ReviewWizardStep.FINAL, actionState.previousStepOrNull())

        // ACTION_STEPS -> FINAL on back
        val backToFinal = actionState.stepBack()!!
        assertEquals(ReviewWizardStep.FINAL, backToFinal.currentStep)
    }

    @Test
    fun reportHtmlStrategyParserExtractsFinamAutofollowStrategiesAndAssetMix() {
        val sampleHtml = """
            <html><body>
            <section>
              <h2>Стратегии автоследования Финам</h2>
              <table>
                <tr><th>Стратегия</th><th>Доходность</th><th>Описание</th></tr>
                <tr>
                  <td><a href="https://www.comon.ru/strategies/101/">Облигационный Рантье</a></td>
                  <td>+18,4% год.</td>
                  <td>Надёжные ОФЗ и корпоративные облигации с ежемесячным купоном</td>
                </tr>
                <tr>
                  <td><a href="https://www.comon.ru/strategies/202/">Дивидендная Россия</a></td>
                  <td>+24,5% год.</td>
                  <td>Портфель крупнейших дивидендных акций РФ</td>
                </tr>
              </table>
            </section>
            </body></html>
        """.trimIndent()

        val strategies = com.example.ui.dashboard.review.ReportHtmlStrategyParser
            .parseAutofollowStrategies(sampleHtml)

        assertEquals(2, strategies.size)
        assertEquals("Облигационный Рантье", strategies[0].title)
        assertTrue(strategies[0].yieldText?.contains("18,4%") == true)
        assertEquals("Облигации", strategies[0].categoryTag)
        assertEquals("https://www.comon.ru/strategies/101/", strategies[0].url)
        assertTrue(strategies[0].isFromReportHtml)

        assertEquals("Дивидендная Россия", strategies[1].title)
        assertEquals("Акции", strategies[1].categoryTag)

        // Verify direct partner links always include partner IDs even without agent profile
        val lifeLink = com.example.ui.dashboard.PartnerReferralLinkBuilder.buildDirectSberLifeUrl(null)
        assertTrue(lifeLink.url.contains("partner_agent_id=10001"))
        val finamLink = com.example.ui.dashboard.PartnerReferralLinkBuilder.buildDirectFinamUrl(null)
        assertTrue(finamLink.url.contains("utm_partner_finam=10001"))

        // Verify asset-class balance sums to 100%
        val mix = com.example.ui.dashboard.review.ReportHtmlStrategyParser.computeAssetClassMix(
            summary = null,
            goals = emptyList(),
            riskProfileCode = "BALANCED"
        )
        assertEquals(100, mix.bondsPct + mix.equitiesPct + mix.protectivePct)
    }
}
