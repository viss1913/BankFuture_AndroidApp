package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.ConsolidatedPortfolioDto
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.ui.dashboard.review.BudgetBalanceMode
import com.example.ui.dashboard.review.BudgetBalancerScenarioKind
import com.example.ui.dashboard.review.PlanBudgetBalancerEngine
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.ReviewWizardCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanBudgetBalancerEngineTest {

    private fun buildPlanFixture(
        income: Double,
        expenses: Double,
        goals: List<CalculatedGoalResultDto>
    ): Triple<ClientDashboardData, CalculationResponse, com.example.ui.dashboard.review.PlanMonthlyOverview> {
        val totalMonthly = goals.sumOf { it.summary?.monthlyReplenishment ?: 0.0 }
        val totalInitial = goals.sumOf { it.summary?.initialCapital ?: 0.0 }
        val totalCapital = goals.sumOf { it.summary?.projectedCapitalAtEnd ?: 0.0 }
        val calc = CalculationResponse(
            summary = CalculationSummary(
                goalsCount = goals.size,
                totalCapital = totalCapital,
                consolidatedPortfolio = ConsolidatedPortfolioDto(
                    totalInitialCapital = totalInitial,
                    totalMonthlyReplenishment = totalMonthly
                )
            ),
            goals = goals
        )
        val dashboard = ClientDashboardData(
            clientId = 101,
            displayName = "Иван Петров",
            email = "ivan.petrov@example.com",
            phone = "+79991112233",
            birthDate = "1988-05-10",
            gender = "male",
            avgMonthlyIncome = income,
            expenses = listOf(ClientExpenseItemDto(name = "Жизнь", category = "Жизнь", amount = expenses)),
            calculation = calc
        )
        val wizard = ReviewWizardCalculator.buildInitialState(dashboard, calc, autoOpen = true)
        val overview = PresentationInsightsEngine.computePlanMonthlyOverview(dashboard, calc, wizard, baseYear = 2026)
        return Triple(dashboard, calc, overview)
    }

    private fun reserveGoal(initial: Double = 200_000.0, monthly: Double = 0.0) = CalculatedGoalResultDto(
        goalId = 10,
        goalName = "Финансовый резерв",
        goalType = "FIN_RESERVE",
        goalTypeId = 7,
        termMonths = 12,
        riskProfile = "CONSERVATIVE",
        summary = GoalCalculationSummary(
            initialCapital = initial,
            monthlyReplenishment = monthly,
            targetMonths = 12,
            targetAmountInitial = initial,
            projectedCapitalAtEnd = initial * 1.14,
            accumulationYieldPercent = 14.0
        )
    )

    private fun lifeGoal(monthly: Double = 8_000.0) = CalculatedGoalResultDto(
        goalId = 20,
        goalName = "Защита жизни НСЖ",
        goalType = "LIFE",
        goalTypeId = 5,
        termMonths = 180,
        riskProfile = "CONSERVATIVE",
        summary = GoalCalculationSummary(
            initialCapital = 0.0,
            monthlyReplenishment = monthly,
            targetMonths = 180,
            targetCoverage = 3_000_000.0,
            projectedCapitalAtEnd = 1_800_000.0,
            accumulationYieldPercent = 8.0
        )
    )

    private fun pensionGoal(monthly: Double = 15_000.0, desiredIncome: Double = 120_000.0, termMonths: Int = 240) =
        CalculatedGoalResultDto(
            goalId = 30,
            goalName = "Достойная пенсия",
            goalType = "PENSION",
            goalTypeId = 1,
            termMonths = termMonths,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 100_000.0,
                monthlyReplenishment = monthly,
                targetMonths = termMonths,
                desiredMonthlyIncome = desiredIncome,
                projectedCapitalAtEnd = 16_000_000.0,
                requiredCapitalAtEnd = 16_000_000.0,
                accumulationYieldPercent = 14.0,
                inflationRate = 4.0
            )
        )

    private fun houseGoal(monthly: Double = 80_000.0, costToday: Double = 6_000_000.0, termMonths: Int = 72) =
        CalculatedGoalResultDto(
            goalId = 40,
            goalName = "Загородный дом",
            goalType = "OTHER",
            goalTypeId = 4,
            termMonths = termMonths,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 200_000.0,
                monthlyReplenishment = monthly,
                targetMonths = termMonths,
                targetAmountInitial = costToday,
                targetAmountFuture = costToday * 1.4,
                projectedCapitalAtEnd = costToday * 1.4,
                accumulationYieldPercent = 14.5,
                inflationRate = 5.6
            ),
            financials = GoalFinancialsDto(
                costInitial = costToday,
                costWithInflation = costToday * 1.4,
                initialCapital = 200_000.0,
                recommendedReplenishment = monthly
            )
        )

    private fun educationGoal(monthly: Double = 25_000.0, costToday: Double = 2_000_000.0, termMonths: Int = 84) =
        CalculatedGoalResultDto(
            goalId = 50,
            goalName = "Образование ребёнка в ВУЗе",
            goalType = "OTHER",
            goalTypeId = 4,
            termMonths = termMonths,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 0.0,
                monthlyReplenishment = monthly,
                targetMonths = termMonths,
                targetAmountInitial = costToday,
                projectedCapitalAtEnd = costToday * 1.4,
                accumulationYieldPercent = 14.0,
                inflationRate = 5.6
            ),
            financials = GoalFinancialsDto(costInitial = costToday)
        )

    @Test
    fun `deficit mode targets 100pct free cashflow and excludes LIFE from stateless preview`() {
        // Income 200k, Expenses 120k -> Free = 80k. Plan = 8k LIFE + 15k Pension + 80k House = 103k (Deficit 23k)
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 200_000.0,
            expenses = 120_000.0,
            goals = listOf(reserveGoal(), lifeGoal(8_000.0), pensionGoal(15_000.0), houseGoal(80_000.0))
        )

        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        assertEquals(BudgetBalanceMode.DEFICIT, assessment.mode)
        assertTrue(assessment.canOfferBalancer)
        assertEquals(80_000.0, assessment.targetTotalMonthly, 1.0)
        assertTrue(assessment.hasLifeGoalsExcluded)
        assertEquals(8_000.0, assessment.excludedLifeMonthly, 1.0)

        val proposals = PlanBudgetBalancerEngine.buildCandidateProposals(assessment, dashboard, calc)
        assertTrue("Expected at least 2 deficit proposals", proposals.size >= 2)

        for (proposal in proposals) {
            val previewGoals = proposal.statelessRequestWithoutLife.goals
            // CRITICAL RULE: NO LIFE / НСЖ in stateless preview requests!
            assertTrue(
                "LIFE goal must NEVER be sent in stateless preview request",
                previewGoals.none { it.goalTypeId == 5 }
            )
            // CRITICAL RULE: Pension term_months is NEVER changed!
            val pensionPayload = previewGoals.first { it.goalTypeId == 1 }
            assertEquals(240, pensionPayload.termMonths)
            // CRITICAL RULE: Reserve is NEVER shrunk in deficit!
            val reservePayload = previewGoals.first { it.goalTypeId == 7 }
            assertEquals(200_000.0, reservePayload.initialCapital, 1.0)
            assertEquals(null, reservePayload.monthlyReplenishment)
        }
    }

    @Test
    fun `education goal term is never modified in extend term scenario`() {
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 180_000.0,
            expenses = 120_000.0,
            goals = listOf(pensionGoal(20_000.0), educationGoal(25_000.0, termMonths = 84), houseGoal(50_000.0, termMonths = 60))
        )

        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        assertEquals(BudgetBalanceMode.DEFICIT, assessment.mode)

        val proposals = PlanBudgetBalancerEngine.buildCandidateProposals(assessment, dashboard, calc)
        for (proposal in proposals) {
            val edu = proposal.statelessRequestWithoutLife.goals.first { "Образование" in it.name }
            assertEquals("Education term must stay fixed at 84 months", 84, edu.termMonths)
        }
    }

    @Test
    fun `optimal zone 80 to 100 percent does not offer rebalancer`() {
        // Free = 100k, Plan = 88k -> 88% load -> OPTIMAL
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 200_000.0,
            expenses = 100_000.0,
            goals = listOf(reserveGoal(600_000.0), pensionGoal(18_000.0), houseGoal(70_000.0))
        )
        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        assertEquals(BudgetBalanceMode.OPTIMAL, assessment.mode)
        assertFalse(assessment.canOfferBalancer)
    }

    @Test
    fun `no free cashflow returns honest non-actionable assessment`() {
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 120_000.0,
            expenses = 130_000.0,
            goals = listOf(pensionGoal(15_000.0))
        )
        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        assertEquals(BudgetBalanceMode.NO_FREE_CASHFLOW, assessment.mode)
        assertFalse(assessment.canOfferBalancer)
    }

    @Test
    fun `surplus mode triggers below 80 percent and offers reserve boost plus shorten term plus increase goals`() {
        // Income 300k, Expenses 100k -> Free = 200k. Target 80% = 160k.
        // Current plan = 20k Pension + 30k House = 50k (25% load), Reserve only 150k (1.5 mo < 3.5 mo)
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 300_000.0,
            expenses = 100_000.0,
            goals = listOf(reserveGoal(initial = 150_000.0), lifeGoal(5_000.0), pensionGoal(20_000.0), houseGoal(30_000.0, termMonths = 96))
        )
        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        assertEquals(BudgetBalanceMode.SURPLUS, assessment.mode)
        assertTrue(assessment.canOfferBalancer)
        assertEquals(160_000.0, assessment.targetTotalMonthly, 1.0)

        val proposals = PlanBudgetBalancerEngine.buildCandidateProposals(assessment, dashboard, calc)
        assertEquals(3, proposals.size)

        val reserveProp = proposals.firstOrNull { it.kind == BudgetBalancerScenarioKind.BOOST_RESERVE }
        assertNotNull("Expected BOOST_RESERVE scenario when reserve < 6 months", reserveProp)
        assertTrue("BOOST_RESERVE should be recommended when coverage < 3.5 months", reserveProp!!.recommended)

        val shortenProp = proposals.firstOrNull { it.kind == BudgetBalancerScenarioKind.SHORTEN_TERM }
        assertNotNull("Expected SHORTEN_TERM scenario for flexible 96-month goal", shortenProp)
        val shortenedHouse = shortenProp!!.statelessRequestWithoutLife.goals.first { it.name == "Загородный дом" }
        assertTrue("House term should shorten below 96 months", shortenedHouse.termMonths < 96)
        val pensionInShorten = shortenProp.statelessRequestWithoutLife.goals.first { it.goalTypeId == 1 }
        assertEquals("Pension term must never shorten", 240, pensionInShorten.termMonths)

        // All surplus preview requests exclude LIFE
        proposals.forEach { p ->
            assertTrue(p.statelessRequestWithoutLife.goals.none { it.goalTypeId == 5 })
        }
    }

    @Test
    fun `materializeScenarioFromServer uses exact server numbers plus excluded LIFE monthly`() {
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 200_000.0,
            expenses = 120_000.0,
            goals = listOf(reserveGoal(), lifeGoal(8_000.0), pensionGoal(15_000.0), houseGoal(80_000.0))
        )
        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        val proposals = PlanBudgetBalancerEngine.buildCandidateProposals(assessment, dashboard, calc)
        val extendProposal = proposals.first { it.kind == BudgetBalancerScenarioKind.EXTEND_TERM }

        // Simulated authoritative server response for the 3 non-LIFE goals: Reserve 0, Pension 15k, House 54 123
        val serverResp = CalculationResponse(
            goals = listOf(
                reserveGoal(monthly = 0.0),
                pensionGoal(monthly = 15_000.0),
                houseGoal(monthly = 54_123.0, termMonths = extendProposal.statelessRequestWithoutLife.goals.last().termMonths)
            )
        )

        val materialized = PlanBudgetBalancerEngine.materializeScenarioFromServer(
            proposal = extendProposal,
            serverResponse = serverResp,
            assessment = assessment
        )
        assertNotNull(materialized)
        // Exact total = 0 + 15 000 + 54 123 + 8 000 (excluded LIFE) = 77 123
        assertEquals(77_123.0, materialized!!.afterTotalMonthly, 0.5)
        // Exact remaining balance = 80 000 - 77 123 = +2 877
        assertEquals(2_877.0, materialized.afterBalance, 0.5)
        assertTrue(materialized.closesDeficit)
        assertEquals(1, materialized.diffs.size)
        assertEquals(54_123.0, materialized.diffs.first().afterMonthly, 0.5)
    }

    @Test
    fun `refinement pass triggers when server pass1 still leaves deficit`() {
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 200_000.0,
            expenses = 120_000.0,
            goals = listOf(reserveGoal(), pensionGoal(15_000.0), houseGoal(80_000.0))
        )
        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        val allMetas = PlanBudgetBalancerEngine.extractGoalMetas(dashboard, calc)
        val proposals = PlanBudgetBalancerEngine.buildCandidateProposals(assessment, dashboard, calc)
        val reduceCost = proposals.first { it.kind == BudgetBalancerScenarioKind.REDUCE_COST }

        // Pretend server Pass 1 returned 72 000 for House -> total = 87 000 > target 80 000 (still 7k deficit!)
        val pass1ServerResp = CalculationResponse(
            goals = listOf(
                reserveGoal(monthly = 0.0),
                pensionGoal(monthly = 15_000.0),
                houseGoal(monthly = 72_000.0)
            )
        )

        val refined = PlanBudgetBalancerEngine.buildRefinedProposalIfNeeded(
            proposal = reduceCost,
            pass1Response = pass1ServerResp,
            assessment = assessment,
            dashboard = dashboard,
            allMetas = allMetas
        )
        assertNotNull("Expected Pass 2 refinement when Pass 1 still has 7k deficit", refined)
        val pass1Target = reduceCost.statelessRequestWithoutLife.goals.last().targetAmount!!
        val pass2Target = refined!!.statelessRequestWithoutLife.goals.last().targetAmount!!
        assertTrue("Refined target ($pass2Target) should be lower than Pass 1 target ($pass1Target)", pass2Target < pass1Target)
    }

    @Test
    fun statelessRequest_omitsRegisteredEmailAndPhone() {
        val (dashboard, calc, overview) = buildPlanFixture(
            income = 200_000.0,
            expenses = 120_000.0,
            goals = listOf(reserveGoal(), pensionGoal(15_000.0), houseGoal(80_000.0))
        )
        val assessment = PlanBudgetBalancerEngine.assess(overview, dashboard, calc)
        val proposals = PlanBudgetBalancerEngine.buildCandidateProposals(assessment, dashboard, calc)
        assertTrue(proposals.isNotEmpty())
        proposals.forEach { proposal ->
            val client = proposal.statelessRequestWithoutLife.client
            assertNotNull(client)
            assertEquals(null, client?.email)
            assertEquals(null, client?.phone)
            assertEquals("1988-05-10", client?.birthDate)
            assertEquals("male", client?.sex)
            assertEquals(200_000.0, client?.avgMonthlyIncome)
        }
    }
}
