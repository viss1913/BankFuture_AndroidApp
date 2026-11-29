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
import com.example.ui.dashboard.review.GoalTuningDraft
import com.example.ui.dashboard.review.LifeStoryFormatter
import com.example.ui.dashboard.review.PensionStoryFormatter
import com.example.ui.dashboard.review.PresentationGoalStep
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.ReserveInstrumentChoice
import com.example.ui.dashboard.review.ReserveStoryFormatter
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

    @Test
    fun effectiveMonthlyFixedOutflowDoesNotDoubleCountSyncedMortgageOrCredits() {
        // Exact scenario from user screenshots: 350k income, 70k mortgage + 15k children + 170k other = 255k,
        // plus auto-synced MORTGAGE liability of 70k/mo -> must stay 255k (free cashflow 95k), NOT 325k!
        val syncedDash = ClientDashboardData(
            clientId = 99,
            displayName = "Тест Клиент",
            avgMonthlyIncome = 350_000.0,
            expenses = listOf(
                ClientExpenseItemDto(name = "Ипотека", category = "HOUSING", amount = 70_000.0),
                ClientExpenseItemDto(name = "Обучение детей", category = "CHILDREN", amount = 15_000.0),
                ClientExpenseItemDto(name = "Другое", category = "OTHER", amount = 170_000.0)
            ),
            liabilities = listOf(
                ClientCreditItemDto(
                    name = "Ипотека",
                    type = "MORTGAGE",
                    balance = 5_000_000.0,
                    monthlyPayment = 70_000.0,
                    rate = 12.0
                )
            )
        )
        assertEquals(255_000.0, PortfolioAnalytics.effectiveMonthlyFixedOutflow(syncedDash), 0.01)
        assertEquals(95_000.0, ReviewWizardCalculator.computeFreeCashflowMonthly(syncedDash), 0.01)

        // When user has pure rent (not mortgage) in expenses AND a separate mortgage liability, both are counted
        val rentPlusMortgageDash = syncedDash.copy(
            expenses = listOf(
                ClientExpenseItemDto(name = "Аренда недвижимости", category = "HOUSING", amount = 40_000.0),
                ClientExpenseItemDto(name = "Другое", category = "OTHER", amount = 100_000.0)
            )
        )
        assertEquals(210_000.0, PortfolioAnalytics.effectiveMonthlyFixedOutflow(rentPlusMortgageDash), 0.01)

        // When user adds a second consumer loan beyond what was listed in LOANS expense, only the delta is added
        val extraLoanDash = syncedDash.copy(
            expenses = syncedDash.expenses + ClientExpenseItemDto(name = "Кредиты", category = "LOANS", amount = 30_000.0),
            liabilities = syncedDash.liabilities + listOf(
                ClientCreditItemDto(name = "Кредит 1", type = "CONSUMER_LOAN", balance = 500_000.0, monthlyPayment = 30_000.0, rate = 18.0),
                ClientCreditItemDto(name = "Автокредит", type = "AUTO_LOAN", balance = 600_000.0, monthlyPayment = 15_000.0, rate = 16.0)
            )
        )
        assertEquals(300_000.0, PortfolioAnalytics.effectiveMonthlyFixedOutflow(extraLoanDash), 0.01)
    }

    @Test
    fun storyIntroFormatterComputesGrowthMultiplierBudgetSplitAndPeakDrop() {
        val overview = com.example.ui.dashboard.review.PlanMonthlyOverview(
            totalMonthlyPayment = 73_017.0,
            totalInitialCapital = 2_000_000.0,
            totalTargetCapital = 64_608_850.0,
            totalStateBenefit = 1_505_305.0,
            weightedYieldPercent = 13.5,
            maxHorizonMonths = 288,
            goalsCount = 5,
            householdIncome = 580_000.0,
            fixedExpensesAndCredits = 255_000.0,
            freeBeforePlan = 325_000.0,
            cashflowBalanceAfterPlan = 251_983.0,
            loadOfFreeCashflowPct = 22,
            budgetStatus = com.example.ui.dashboard.review.BudgetHealthStatus.COMFORTABLE,
            goalShares = listOf(
                com.example.ui.dashboard.review.GoalMonthlyShareItem(
                    goalIndex = 0,
                    goalName = "Загородный дом",
                    stepKind = ReviewWizardStep.MAIN_GOAL,
                    monthlyAmount = 48_707.0,
                    initialAmount = 1_000_000.0,
                    projectedCapital = 12_000_000.0,
                    termMonths = 84,
                    targetYear = 2033,
                    shareOfMonthlyPct = 67,
                    isHeaviestBurden = true
                ),
                com.example.ui.dashboard.review.GoalMonthlyShareItem(
                    goalIndex = 1,
                    goalName = "Пенсия",
                    stepKind = ReviewWizardStep.PENSION,
                    monthlyAmount = 24_310.0,
                    initialAmount = 600_000.0,
                    projectedCapital = 52_000_000.0,
                    termMonths = 288,
                    targetYear = 2050,
                    shareOfMonthlyPct = 33,
                    isHeaviestBurden = false
                )
            ),
            heaviestGoal = null,
            paymentPhases = emptyList(),
            hasReserveGoal = true,
            reserveCoverageMonths = 1.6,
            hasLifeGoal = true,
            actionChecklist = emptyList()
        )

        val headline = com.example.ui.dashboard.review.StoryIntroFormatter.buildHeadline(overview)
        assertTrue("Expected '32 раза' in headline: $headline", headline.contains("32 раза"))

        val split = com.example.ui.dashboard.review.StoryIntroFormatter.computeBudgetSplit(overview)
        assertEquals(13, split.goalsPct)
        assertEquals(87, split.lifePct)
        assertEquals(506_983.0, split.lifeAmount, 0.01)

        val insight = com.example.ui.dashboard.review.StoryIntroFormatter.buildPeakDropInsight(overview)
        assertTrue("Expected '7 лет' in insight: ${insight.text}", insight.text.contains("7 лет"))
        assertTrue("Expected 'Загородный дом' in insight: ${insight.text}", insight.text.contains("Загородный дом"))
        assertTrue("Expected 'втрое' in insight: ${insight.text}", insight.text.contains("втрое"))
        assertTrue("Expected 24 310 in highlightAmount: ${insight.highlightAmount}", insight.highlightAmount?.contains("24") == true)
    }

    @Test
    fun reserveStoryFormatterAndMetricsMatchSpecForZeroAndPositiveMonthly() {
        val dashboard = ClientDashboardData(
            clientId = 99,
            displayName = "Иван",
            avgMonthlyIncome = 350_000.0,
            expenses = listOf(
                ClientExpenseItemDto(name = "Расходы семьи", category = "OTHER", amount = 210_000.0)
            )
        )
        val zeroMonthlyDraft = GoalTuningDraft(
            goalIndex = 0,
            goalId = 1,
            goalTypeId = 7,
            step = ReviewWizardStep.RESERVE,
            goalName = "Ликвидный финансовый резерв",
            initialCapital = 400_000.0,
            monthlyReplenishment = 0.0,
            termMonths = 12,
            riskProfile = "CONSERVATIVE",
            targetAmountInitial = 400_000.0,
            originalInitialCapital = 400_000.0,
            originalMonthlyReplenishment = 0.0,
            originalTermMonths = 12,
            originalRiskProfile = "CONSERVATIVE",
            baseYieldPercent = 13.5,
            baseProjectedCapital = 454_000.0,
            baseInsuranceLimit = 0.0,
            baseTaxBenefit = 0.0,
            baseCofinancing = 0.0
        )

        val metrics = PresentationInsightsEngine.computeReserveComparison(dashboard, zeroMonthlyDraft)
        assertEquals(630_000.0, metrics.threeMonthsTargetRub ?: 0.0, 1.0)
        assertEquals(230_000.0, metrics.gapToThreeMonthsRub ?: 0.0, 1.0)
        assertEquals("1,9", ReserveStoryFormatter.formatOneDecimal(metrics.coverageMonths!!))
        assertEquals(41_834.0, metrics.extraGainRub, 5.0)

        val headlineZero = ReserveStoryFormatter.buildHeadline(zeroMonthlyDraft)
        assertTrue(headlineZero.contains("уже закрыт на старте"))

        val positiveMonthlyDraft = zeroMonthlyDraft.copy(monthlyReplenishment = 15_000.0)
        val headlinePos = ReserveStoryFormatter.buildHeadline(positiveMonthlyDraft)
        assertTrue(headlinePos.contains("мягко доведём резерв"))

        val bodyCopy = ReserveStoryFormatter.buildBodyCopy(zeroMonthlyDraft, metrics)
        assertTrue(bodyCopy.prefix.contains("почти на"))
        assertEquals("2 месяца", bodyCopy.boldHighlight)

        val safetyInsight = ReserveStoryFormatter.buildSafetyInsight(metrics)
        assertTrue(safetyInsight.prefix.contains("Подушка уже защищает"))
        assertTrue(safetyInsight.boldAmount?.contains("230") == true)

        val questions = PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.RESERVE,
            dashboard = dashboard,
            draft = zeroMonthlyDraft,
            allDrafts = mapOf(ReviewWizardStep.RESERVE to zeroMonthlyDraft)
        )
        assertEquals(
            listOf(
                "Как быстро можно снять деньги?",
                "Почему резерв не в акциях?",
                "Как увеличить подушку до 3 месяцев?"
            ),
            questions.map { it.prompt }
        )
    }

    @Test
    fun lifeStoryFormatterAndQuestionsMatchRiskInsuranceSpec() {
        val dashboard = ClientDashboardData(
            clientId = 100,
            displayName = "Иван",
            avgMonthlyIncome = 350_000.0
        )
        val lifeDraft = GoalTuningDraft(
            goalIndex = 1,
            goalId = 2,
            goalTypeId = 5,
            step = ReviewWizardStep.LIFE,
            goalName = "Защита жизни и здоровья",
            initialCapital = 17_650.0,
            monthlyReplenishment = 1_600.0,
            termMonths = 228,
            riskProfile = "CONSERVATIVE",
            targetAmountInitial = 2_280_000.0,
            originalInitialCapital = 17_650.0,
            originalMonthlyReplenishment = 1_600.0,
            originalTermMonths = 228,
            originalRiskProfile = "CONSERVATIVE",
            baseYieldPercent = 0.0,
            baseProjectedCapital = 2_280_000.0,
            baseInsuranceLimit = 2_280_000.0,
            baseTaxBenefit = 43_596.0,
            baseCofinancing = 0.0
        )
        val lifeDto = CalculatedGoalResultDto(
            goalId = 2,
            goalName = "Защита жизни и здоровья",
            goalType = "LIFE",
            goalTypeId = 5,
            termMonths = 228,
            summary = GoalCalculationSummary(
                initialCapital = 17_650.0,
                monthlyReplenishment = 1_600.0,
                annualPremium = 17_650.0,
                targetCoverage = 2_280_000.0,
                totalTaxBenefit = 43_596.0
            ),
            details = GoalCalculationDetails(
                insurerName = "СберСтрахование жизни",
                annualPremium = 17_650.0
            )
        )

        val details = LifeStoryFormatter.resolveDetails(lifeDraft, lifeDto)
        assertEquals(1425, details.leverageMultiplier)
        assertEquals(17_650.0, details.annualPremium, 0.01)
        assertTrue(details.paidFromStart)
        assertEquals(19, details.termYears)
        assertEquals(43_596.0, details.taxBenefitTotal, 0.01)
        assertEquals("Рисковое страхование жизни", details.programTitle)
        assertEquals(3, details.coveredRisks.size)

        val contribSub = LifeStoryFormatter.buildContributionSubcaption(details)
        assertTrue(contribSub.contains("17") && contribSub.contains("оплачено из старта"))

        val durationCap = LifeStoryFormatter.buildShieldDurationCaption(details)
        assertTrue(durationCap.contains("на все 19 лет"))

        val programSub = LifeStoryFormatter.buildProgramSubtitle(details)
        assertTrue(programSub.contains("СберСтрахование жизни") && programSub.contains("выделен из стартового капитала"))

        val questions = PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.LIFE,
            dashboard = dashboard,
            draft = lifeDraft,
            allDrafts = mapOf(ReviewWizardStep.LIFE to lifeDraft)
        )
        assertEquals(
            listOf(
                "А если за 19 лет ничего не случится?",
                "Почему выплата приходит быстрее наследства?",
                "Как оформить налоговый вычет 13%?"
            ),
            questions.map { it.prompt }
        )
    }

    @Test
    fun pensionStoryFormatterAndQuestionsMatchSpec() {
        val dashboard = ClientDashboardData(
            clientId = 101,
            displayName = "Иван",
            avgMonthlyIncome = 350_000.0
        )
        val pensionDraft = GoalTuningDraft(
            goalIndex = 2,
            goalId = 3,
            goalTypeId = 1,
            step = ReviewWizardStep.PENSION,
            goalName = "Достойная пенсия",
            initialCapital = 136_082.0,
            monthlyReplenishment = 18_269.0,
            termMonths = 288,
            riskProfile = "CONSERVATIVE",
            targetAmountInitial = 210_000.0,
            originalInitialCapital = 136_082.0,
            originalMonthlyReplenishment = 18_269.0,
            originalTermMonths = 288,
            originalRiskProfile = "CONSERVATIVE",
            baseYieldPercent = 11.0,
            baseProjectedCapital = 44_866_897.0,
            baseInsuranceLimit = 0.0,
            baseTaxBenefit = 1_098_434.0,
            baseCofinancing = 360_000.0,
            hasPdsInstrument = true
        )
        val goalStep = PresentationGoalStep(
            id = "goal_2_pension",
            goalIndex = 2,
            stepKind = ReviewWizardStep.PENSION,
            draft = pensionDraft,
            shortLabel = "Пенсия",
            desiredMonthlyIncomeInitial = 210_000.0,
            inflationRatePercent = 4.0,
            payoutYieldPercent = 10.0,
            statePensionMonthlyToday = 64_137.0,
            pensionGapToday = 145_863.0,
            pensionGapFuture = 373_891.0
        )
        val goalDto = CalculatedGoalResultDto(
            goalId = 3,
            goalName = "Достойная пенсия",
            goalType = "PENSION",
            goalTypeId = 1,
            termMonths = 288,
            summary = GoalCalculationSummary(
                initialCapital = 136_082.0,
                monthlyReplenishment = 18_269.0,
                projectedCapitalAtEnd = 44_866_897.0,
                accumulationYieldPercent = 11.0,
                payoutYieldPercent = 10.0,
                inflationRate = 4.0,
                statePensionMonthlyToday = 64_137.0,
                pensionGapToday = 145_863.0,
                pensionGapFuture = 373_891.0,
                totalTaxBenefit = 1_098_434.0,
                totalCofinancing = 360_000.0
            )
        )

        val details = PensionStoryFormatter.resolveDetails(dashboard, goalStep, goalDto)
        assertTrue(details.isPension)
        assertEquals(24, details.horizonYears)
        assertEquals("24 года", details.horizonPhrase)
        assertEquals(11.0, details.accumulationYieldPct, 0.01)
        assertEquals(10.0, details.payoutYieldPct, 0.01)
        assertEquals(4.0, details.inflationPct, 0.01)
        assertEquals("ПДС • НПФ «Ренессанс Накопления»", details.partnerInstrumentTitle)
        assertTrue(details.usesPdsPartnerCard)

        val ladder = details.ladder
        assertNotNull(ladder)
        assertEquals(210_000.0, ladder!!.desiredNow, 1.0)
        assertEquals(64_137.0, ladder.statePensionToday ?: 0.0, 1.0)
        assertEquals(145_863.0, ladder.gapToday, 1.0)
        assertEquals(373_891.0, ladder.gapFuture, 1.0)

        assertEquals(12, details.breakdown.personalPct)
        assertEquals(3, details.breakdown.statePct)
        assertEquals(85, details.breakdown.marketPct)
        assertEquals(88, details.nonWalletPct)

        val questions = PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.PENSION,
            dashboard = dashboard,
            draft = pensionDraft,
            allDrafts = mapOf(ReviewWizardStep.PENSION to pensionDraft)
        )
        assertEquals(
            listOf(
                "Как работает софинансирование ПДС?",
                "Как проходит пересмотр плана каждые 3 месяца?",
                "Чем пенсия отличается от цели «Пассивный доход»?"
            ),
            questions.map { it.prompt }
        )
    }

    @Test
    fun passiveIncomeStoryFormatterAndQuestionsMatchFreedomAndRiskProfile() {
        val dashboard = ClientDashboardData(
            clientId = 102,
            displayName = "Иван",
            avgMonthlyIncome = 350_000.0
        )
        val passiveDraft = GoalTuningDraft(
            goalIndex = 3,
            goalId = 4,
            goalTypeId = 2,
            step = ReviewWizardStep.PENSION,
            goalName = "Пассивный доход",
            initialCapital = 500_000.0,
            monthlyReplenishment = 45_000.0,
            termMonths = 144,
            riskProfile = "BALANCED",
            targetAmountInitial = 150_000.0,
            originalInitialCapital = 500_000.0,
            originalMonthlyReplenishment = 45_000.0,
            originalTermMonths = 144,
            originalRiskProfile = "BALANCED",
            baseYieldPercent = 16.5,
            baseProjectedCapital = 26_500_000.0,
            baseInsuranceLimit = 0.0,
            baseTaxBenefit = 0.0,
            baseCofinancing = 0.0,
            hasPdsInstrument = false
        )
        val goalStep = PresentationGoalStep(
            id = "goal_3_passive_income",
            goalIndex = 3,
            stepKind = ReviewWizardStep.PENSION,
            draft = passiveDraft,
            shortLabel = "Пассивный доход",
            desiredMonthlyIncomeInitial = 150_000.0,
            inflationRatePercent = 4.0,
            payoutYieldPercent = 11.0,
            statePensionMonthlyToday = 64_137.0, // must be ignored for Passive Income
            pensionGapToday = 150_000.0,
            pensionGapFuture = 240_155.0
        )
        val goalDto = CalculatedGoalResultDto(
            goalId = 4,
            goalName = "Пассивный доход",
            goalType = "PASSIVE_INCOME",
            goalTypeId = 2,
            termMonths = 144,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 500_000.0,
                monthlyReplenishment = 45_000.0,
                projectedCapitalAtEnd = 26_500_000.0,
                accumulationYieldPercent = 16.5,
                payoutYieldPercent = 11.0,
                inflationRate = 4.0
            ),
            details = GoalCalculationDetails(
                portfolioName = "Портфель сбалансированный роста",
                monthlyInstruments = listOf(
                    com.example.data.model.PortfolioInstrumentLine(
                        name = "Портфель акций РФ",
                        productType = "STOCKS",
                        share = 60.0,
                        yield = 19.0
                    ),
                    com.example.data.model.PortfolioInstrumentLine(
                        name = "Облигации федерального займа",
                        productType = "BONDS",
                        share = 40.0,
                        yield = 13.0
                    )
                )
            )
        )

        val details = PensionStoryFormatter.resolveDetails(dashboard, goalStep, goalDto)
        assertFalse(details.isPension)
        assertFalse(details.usesPdsPartnerCard)
        assertEquals(12, details.horizonYears)
        assertEquals("12 лет", details.horizonPhrase)
        assertEquals("BALANCED", details.riskProfileCode)
        assertEquals("Сбалансированный", details.riskProfileLabel)
        assertEquals(2, details.portfolioInstruments.size)
        assertEquals("Портфель сбалансированный роста", details.partnerInstrumentTitle)

        // No state pension deduction in Passive Income ladder
        val ladder = details.ladder
        assertNotNull(ladder)
        assertEquals(null, ladder!!.statePensionToday)
        assertEquals(150_000.0, ladder.desiredNow, 1.0)
        assertEquals(150_000.0, ladder.gapToday, 1.0)

        // Distinct narratives per risk profile
        val conservativeCopy = PensionStoryFormatter.buildPassiveIncomeRiskNarrative(
            riskProfileCode = "CONSERVATIVE",
            riskProfileLabel = "Консервативный",
            horizonPhrase = "12 лет"
        )
        val balancedCopy = PensionStoryFormatter.buildPassiveIncomeRiskNarrative(
            riskProfileCode = "BALANCED",
            riskProfileLabel = "Сбалансированный",
            horizonPhrase = "12 лет"
        )
        val aggressiveCopy = PensionStoryFormatter.buildPassiveIncomeRiskNarrative(
            riskProfileCode = "AGGRESSIVE",
            riskProfileLabel = "Агрессивный",
            horizonPhrase = "12 лет"
        )
        assertTrue(conservativeCopy != balancedCopy && balancedCopy != aggressiveCopy)

        val questions = PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.PENSION,
            dashboard = dashboard,
            draft = passiveDraft,
            allDrafts = mapOf(ReviewWizardStep.PENSION to passiveDraft)
        )
        assertEquals(
            listOf(
                "Можно ли выйти на доход раньше срока?",
                "Как риск-профиль влияет на портфель?",
                "Как проходит пересмотр плана каждые 3 месяца?"
            ),
            questions.map { it.prompt }
        )
    }

    @Test
    fun mainGoalStoryFormatterCoversRealEstateInvestmentRentAndQuestions() {
        val calc = sampleCalculation()
        val dash = sampleDashboard(calc)
        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        val overview = PresentationInsightsEngine.computePlanMonthlyOverview(dash, calc, wizard)

        // 1. Real Estate ("Загородный дом") with inflation bridge
        val houseStep = wizard.presentationGoals.first { it.stepKind == ReviewWizardStep.MAIN_GOAL }
        val houseDto = calc.goals[houseStep.goalIndex]
        val houseDetails = com.example.ui.dashboard.review.MainGoalStoryFormatter.resolveDetails(
            goalStep = houseStep,
            goalDto = houseDto,
            overview = overview
        )
        assertEquals(com.example.ui.dashboard.review.MainGoalStoryCategory.REAL_ESTATE, houseDetails.category)
        assertEquals("АФИНА • СВОЯ НЕДВИЖИМОСТЬ", houseDetails.badgeTag)
        assertTrue(houseDetails.hasInflationBridge)
        assertEquals(4_000_000.0, houseDetails.todayCost, 1.0)
        assertEquals(5_800_000.0, houseDetails.futureTarget, 1.0)
        assertEquals(1_800_000.0, houseDetails.inflationDelta, 1.0)
        assertTrue(houseDetails.portfolioTitle.contains("Основной"))

        val houseQuestions = PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.MAIN_GOAL,
            dashboard = dash,
            draft = houseStep.draft,
            allDrafts = wizard.draftsByStep,
            overview = overview
        )
        assertEquals(3, houseQuestions.size)
        assertEquals("Как уменьшить ежемесячный платёж?", houseQuestions[0].prompt)
        assertTrue(houseQuestions[1].prompt.contains("рынок просядет"))

        // 2. Investment Growth ("Сохранить и приумножить", goalTypeId = 3) — NO artificial inflation bridge
        val investDraft = houseStep.draft.copy(
            goalTypeId = 3,
            goalName = "Сохранить и приумножить",
            initialCapital = 1_000_000.0,
            monthlyReplenishment = 25_000.0,
            termMonths = 120,
            riskProfile = "AGGRESSIVE",
            baseProjectedCapital = 11_200_000.0,
            targetAmountInitial = 1_000_000.0,
            baseYieldPercent = 18.0
        )
        val investDetails = com.example.ui.dashboard.review.MainGoalStoryFormatter.resolveDetails(
            goalStep = houseStep.copy(draft = investDraft),
            goalDto = null,
            overview = overview
        )
        assertEquals(com.example.ui.dashboard.review.MainGoalStoryCategory.INVESTMENT, investDetails.category)
        assertFalse(investDetails.hasInflationBridge)
        assertNotNull(investDetails.growthMultiplier)
        assertTrue(investDetails.growthMultiplier!! > 2.0)

        val investQuestions = PresentationInsightsEngine.buildQuickQuestionsForStep(
            step = ReviewWizardStep.MAIN_GOAL,
            dashboard = dash,
            draft = investDraft,
            allDrafts = wizard.draftsByStep,
            overview = overview
        )
        assertEquals("Как риск-профиль влияет на рост капитала?", investQuestions[0].prompt)

        // 3. Rent goal (goalTypeId = 8) computes monthly rent and tailored prompts
        val rentDraft = houseStep.draft.copy(
            goalTypeId = 8,
            goalName = "Рентный доход",
            initialCapital = 6_000_000.0,
            monthlyReplenishment = 0.0,
            termMonths = 60,
            baseProjectedCapital = 6_000_000.0,
            baseYieldPercent = 14.0
        )
        val rentDetails = com.example.ui.dashboard.review.MainGoalStoryFormatter.resolveDetails(
            goalStep = houseStep.copy(draft = rentDraft),
            goalDto = null,
            overview = overview
        )
        assertEquals(com.example.ui.dashboard.review.MainGoalStoryCategory.RENT, rentDetails.category)
        assertNotNull(rentDetails.estimatedMonthlyRent)
        assertEquals(70_000.0, rentDetails.estimatedMonthlyRent ?: 0.0, 50.0)

        // 4. Category classifier covers Auto, Education, Travel, Inheritance
        assertEquals(
            com.example.ui.dashboard.review.MainGoalStoryCategory.AUTO,
            com.example.ui.dashboard.review.MainGoalStoryFormatter.classifyCategory("Новый автомобиль", 4)
        )
        assertEquals(
            com.example.ui.dashboard.review.MainGoalStoryCategory.EDUCATION,
            com.example.ui.dashboard.review.MainGoalStoryFormatter.classifyCategory("Образование ребёнка", 4)
        )
        assertEquals(
            com.example.ui.dashboard.review.MainGoalStoryCategory.TRAVEL,
            com.example.ui.dashboard.review.MainGoalStoryFormatter.classifyCategory("Семейное путешествие", 4)
        )
        assertEquals(
            com.example.ui.dashboard.review.MainGoalStoryCategory.INHERITANCE,
            com.example.ui.dashboard.review.MainGoalStoryFormatter.classifyCategory("Наследство детям", 11)
        )
    }

    @Test
    fun clientNameResolverExtractsFirstNameNeverSurname() {
        // Explicit firstName always wins
        assertEquals(
            "Александр",
            com.example.util.ClientNameResolver.extractFirstName(
                firstName = "Александр",
                lastName = "Витте",
                displayName = "Витте Александр"
            )
        )
        // Standard Russian "Фамилия Имя" displayName (e.g. PDF loader / dashboard)
        assertEquals(
            "Александр",
            com.example.util.ClientNameResolver.extractFirstName(displayName = "Витте Александр")
        )
        assertEquals(
            "Алексей",
            com.example.util.ClientNameResolver.extractFirstName(displayName = "Иванов Алексей")
        )
        // Standard Russian "Фамилия Имя Отчество"
        assertEquals(
            "Ирина",
            com.example.util.ClientNameResolver.extractFirstName(displayName = "Петрова Ирина Сергеевна")
        )
        // Reversed "Имя Фамилия" when second word is clearly a Russian surname
        assertEquals(
            "Алексей",
            com.example.util.ClientNameResolver.extractFirstName(displayName = "Алексей Иванов")
        )
        assertEquals(
            "Ирина",
            com.example.util.ClientNameResolver.extractFirstName(displayName = "Ирина Петрова")
        )
        // Placeholder or email returns null
        assertEquals(
            null,
            com.example.util.ClientNameResolver.extractFirstName(displayName = "Клиент #42")
        )
        assertEquals(
            null,
            com.example.util.ClientNameResolver.extractFirstName(displayName = "user@example.com")
        )

        // Dashboard greetingFirstName uses explicit firstName when present
        val dash = ClientDashboardData(
            clientId = 1,
            displayName = "Витте Александр",
            firstName = "Александр",
            lastName = "Витте"
        )
        assertEquals("Александр", dash.greetingFirstName)
    }
}



