package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.ConsolidatedPortfolioDto
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.ui.dashboard.review.PostCalcBalancerScenario
import com.example.ui.dashboard.review.PostCalcBalancerStage
import com.example.ui.dashboard.review.PostCalcGoalBalancerEngine
import com.example.ui.dashboard.review.PresentationInsightsEngine
import com.example.ui.dashboard.review.ReviewWizardCalculator
import com.example.ui.dashboard.review.TunableGoalKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostCalcGoalBalancerEngineTest {

    private fun buildFixture(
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
            clientId = 501,
            displayName = "Анна Смирнова",
            firstName = "Анна",
            birthDate = "1989-03-14",
            gender = "female",
            avgMonthlyIncome = income,
            expenses = listOf(ClientExpenseItemDto(name = "Расходы", category = "Жизнь", amount = expenses)),
            calculation = calc
        )
        val wizard = ReviewWizardCalculator.buildInitialState(dashboard, calc, autoOpen = true)
        val overview = PresentationInsightsEngine.computePlanMonthlyOverview(dashboard, calc, wizard, baseYear = 2026)
        return Triple(dashboard, calc, overview)
    }

    private fun reserveGoal(initial: Double = 300_000.0, monthly: Double = 5_000.0) = CalculatedGoalResultDto(
        goalId = 1,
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
            projectedCapitalAtEnd = initial * 1.14
        )
    )

    private fun lifeGoal(monthly: Double = 7_000.0) = CalculatedGoalResultDto(
        goalId = 2,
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
            projectedCapitalAtEnd = 1_500_000.0
        )
    )

    private fun pensionGoal(monthly: Double = 18_000.0, desiredIncome: Double = 120_000.0, termMonths: Int = 264) =
        CalculatedGoalResultDto(
            goalId = 3,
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
                projectedCapitalAtEnd = 18_000_000.0
            )
        )

    private fun passiveIncomeGoal(monthly: Double = 30_000.0, desiredIncome: Double = 100_000.0, termMonths: Int = 180) =
        CalculatedGoalResultDto(
            goalId = 4,
            goalName = "Пассивный доход",
            goalType = "PASSIVE_INCOME",
            goalTypeId = 2,
            termMonths = termMonths,
            riskProfile = "BALANCED",
            summary = GoalCalculationSummary(
                initialCapital = 100_000.0,
                monthlyReplenishment = monthly,
                targetMonths = termMonths,
                desiredMonthlyIncome = desiredIncome,
                projectedCapitalAtEnd = 14_000_000.0
            )
        )

    private fun educationGoal(
        id: Int,
        name: String,
        monthly: Double,
        costToday: Double = 2_500_000.0,
        termMonths: Int = 120
    ) = CalculatedGoalResultDto(
        goalId = id,
        goalName = name,
        goalType = "OTHER",
        goalTypeId = 4,
        termMonths = termMonths,
        riskProfile = "BALANCED",
        summary = GoalCalculationSummary(
            initialCapital = 0.0,
            monthlyReplenishment = monthly,
            targetMonths = termMonths,
            targetAmountInitial = costToday,
            projectedCapitalAtEnd = costToday * 1.4
        ),
        financials = GoalFinancialsDto(costInitial = costToday)
    )

    private fun otherGoal(
        id: Int,
        name: String,
        monthly: Double,
        costToday: Double,
        termMonths: Int
    ) = CalculatedGoalResultDto(
        goalId = id,
        goalName = name,
        goalType = "OTHER",
        goalTypeId = 4,
        termMonths = termMonths,
        riskProfile = "BALANCED",
        summary = GoalCalculationSummary(
            initialCapital = 0.0,
            monthlyReplenishment = monthly,
            targetMonths = termMonths,
            targetAmountInitial = costToday,
            projectedCapitalAtEnd = costToday * 1.2
        ),
        financials = GoalFinancialsDto(costInitial = costToday)
    )

    @Test
    fun `corridor 80 to 100 percent skips balancing screen completely`() {
        // Free = 100k, total monthly = 5k + 7k + 18k + 60k = 90k -> 90% (inside 80..100%)
        val (dash, calc, overview) = buildFixture(
            income = 200_000.0,
            expenses = 100_000.0,
            goals = listOf(
                reserveGoal(monthly = 5_000.0),
                lifeGoal(monthly = 7_000.0),
                pensionGoal(monthly = 18_000.0),
                otherGoal(id = 6, name = "Квартира", monthly = 60_000.0, costToday = 5_000_000.0, termMonths = 72)
            )
        )

        val state = PostCalcGoalBalancerEngine.buildInitialState(dash, calc, overview)
        assertEquals(PostCalcBalancerStage.NONE, state.stage)
        assertEquals(PostCalcBalancerScenario.IN_CORRIDOR, state.entryScenario)
        assertFalse(state.isActive)
    }

    @Test
    fun `overload above 100 percent enters decision, excludes reserve and life, keeps separate child cards, and sorts descending by monthly`() {
        // Free = 100k, total = 5k (Reserve) + 7k (Life) + 18k (Pension) + 22k (Edu1) + 14k (Edu2) + 55k (House) = 121k (121%)
        val (dash, calc, overview) = buildFixture(
            income = 200_000.0,
            expenses = 100_000.0,
            goals = listOf(
                reserveGoal(monthly = 5_000.0),
                lifeGoal(monthly = 7_000.0),
                pensionGoal(monthly = 18_000.0, termMonths = 240),
                educationGoal(id = 11, name = "Образование: Миша", monthly = 22_000.0, costToday = 2_500_000.0, termMonths = 96),
                educationGoal(id = 12, name = "Образование: Анна", monthly = 14_000.0, costToday = 2_500_000.0, termMonths = 144),
                otherGoal(id = 13, name = "Загородный дом", monthly = 55_000.0, costToday = 6_000_000.0, termMonths = 84)
            )
        )

        val state = PostCalcGoalBalancerEngine.buildInitialState(dash, calc, overview)
        assertEquals(PostCalcBalancerStage.DECISION, state.stage)
        assertEquals(PostCalcBalancerScenario.OVERLOAD, state.entryScenario)
        assertEquals(121, state.loadOfFreeCashflowPct)
        assertEquals(12_000.0, state.excludedFixedMonthly, 0.5)
        assertTrue(state.hasExcludedReserveOrLife)

        // Strictly excludes Reserve & Life; keeps both child education cards separately; sorted descending by monthly!
        assertEquals(
            listOf("Загородный дом", "Образование: Миша", "Достойная пенсия", "Образование: Анна"),
            state.items.map { it.goalName }
        )

        val house = state.items[0]
        val misha = state.items[1]
        val pension = state.items[2]
        val anna = state.items[3]

        assertFalse("House term must be editable", house.isTermFixed)
        assertTrue("Misha education term must be fixed", misha.isTermFixed)
        assertTrue("Pension term must be fixed", pension.isTermFixed)
        assertTrue("Anna education term must be fixed", anna.isTermFixed)
    }

    @Test
    fun `surplus below 80 percent enters decision with SURPLUS scenario`() {
        // Free = 200k, total = 0k Reserve + 30k Passive + 20k Car = 50k (25% < 80%)
        val (dash, calc, overview) = buildFixture(
            income = 300_000.0,
            expenses = 100_000.0,
            goals = listOf(
                reserveGoal(monthly = 0.0),
                passiveIncomeGoal(monthly = 30_000.0, desiredIncome = 100_000.0, termMonths = 180),
                otherGoal(id = 20, name = "Автомобиль", monthly = 20_000.0, costToday = 900_000.0, termMonths = 48)
            )
        )

        val state = PostCalcGoalBalancerEngine.buildInitialState(dash, calc, overview)
        assertEquals(PostCalcBalancerStage.DECISION, state.stage)
        assertEquals(PostCalcBalancerScenario.SURPLUS, state.entryScenario)
        assertEquals(25, state.loadOfFreeCashflowPct)
        assertEquals(listOf("Пассивный доход", "Автомобиль"), state.items.map { it.goalName })
        assertFalse("Passive income term must be editable", state.items[0].isTermFixed)
        assertFalse("Car term must be editable", state.items[1].isTermFixed)
    }

    @Test
    fun `stepper increments and decrements follow exact spec rules and protect fixed terms`() {
        val (dash, calc, overview) = buildFixture(
            income = 300_000.0,
            expenses = 100_000.0,
            goals = listOf(
                pensionGoal(monthly = 25_000.0, desiredIncome = 120_000.0, termMonths = 240),
                otherGoal(id = 31, name = "Автомобиль", monthly = 20_000.0, costToday = 950_000.0, termMonths = 48),
                educationGoal(id = 32, name = "Образование: Илья", monthly = 15_000.0, costToday = 1_200_000.0, termMonths = 108)
            )
        )
        val state = PostCalcGoalBalancerEngine.buildInitialState(dash, calc, overview)
        val pension = state.items.first { it.kind == TunableGoalKind.PENSION }
        val car = state.items.first { it.goalName == "Автомобиль" }
        val edu = state.items.first { it.kind == TunableGoalKind.CHILD_EDUCATION }

        // Pension: step 10 000 ₽, fixed term cannot change
        val pensionUp = PostCalcGoalBalancerEngine.stepAmount(pension, +1)
        assertEquals(130_000L, pensionUp.amountValue)
        val pensionTermAttempt = PostCalcGoalBalancerEngine.stepTermYears(pension, +2)
        assertEquals(20, pensionTermAttempt.termYears)

        // Car at 950 000 ₽ (< 1 000 000 ₽): +50 000 ₽ -> 1 000 000 ₽; next +100 000 ₽ -> 1 100 000 ₽
        val carAt1M = PostCalcGoalBalancerEngine.stepAmount(car, +1)
        assertEquals(1_000_000L, carAt1M.amountValue)
        val carAt1_1M = PostCalcGoalBalancerEngine.stepAmount(carAt1M, +1)
        assertEquals(1_100_000L, carAt1_1M.amountValue)
        // Going back down symmetrically: 1 100 000 -> 1 000 000 -> 950 000
        assertEquals(1_000_000L, PostCalcGoalBalancerEngine.stepAmount(carAt1_1M, -1).amountValue)
        assertEquals(950_000L, PostCalcGoalBalancerEngine.stepAmount(carAt1M, -1).amountValue)

        // Car variable term: step 1 year
        assertEquals(5, PostCalcGoalBalancerEngine.stepTermYears(car, +1).termYears)
        assertEquals(3, PostCalcGoalBalancerEngine.stepTermYears(car, -1).termYears)

        // Education at 1 200 000 ₽ (>= 1 000 000 ₽): step 100 000 ₽, fixed term cannot change
        assertEquals(1_300_000L, PostCalcGoalBalancerEngine.stepAmount(edu, +1).amountValue)
        assertEquals(1_100_000L, PostCalcGoalBalancerEngine.stepAmount(edu, -1).amountValue)
        assertEquals(9, PostCalcGoalBalancerEngine.stepTermYears(edu, -3).termYears)
    }

    @Test
    fun `stateless recalc excludes LIFE and applies recalculated monthly payments and descending re-sort`() {
        val (dash, calc, overview) = buildFixture(
            income = 200_000.0,
            expenses = 100_000.0,
            goals = listOf(
                reserveGoal(monthly = 0.0),
                lifeGoal(monthly = 10_000.0),
                pensionGoal(monthly = 35_000.0, desiredIncome = 150_000.0, termMonths = 240),
                otherGoal(id = 40, name = "Квартира", monthly = 75_000.0, costToday = 6_000_000.0, termMonths = 60)
            )
        )
        val initialState = PostCalcGoalBalancerEngine.buildInitialState(dash, calc, overview)
        assertEquals(120, initialState.loadOfFreeCashflowPct)
        assertEquals(listOf("Квартира", "Достойная пенсия"), initialState.items.map { it.goalName })

        // User reduces Квартира and extends its term
        val editedItems = initialState.items.map { item ->
            if (item.goalName == "Квартира") {
                PostCalcGoalBalancerEngine.stepTermYears(PostCalcGoalBalancerEngine.stepAmount(item, -1), +3)
            } else {
                item
            }
        }
        val editedState = initialState.copy(items = editedItems)
        assertTrue(editedState.hasPendingRecalc)

        val (includedIndices, statelessReq) = PostCalcGoalBalancerEngine.buildStatelessRecalcRequest(
            dashboard = dash,
            calculation = calc,
            items = editedItems
        )
        // LIFE (goalTypeId = 5) must NEVER be sent in stateless preview request
        assertTrue(statelessReq.goals.none { it.goalTypeId == 5 })
        assertEquals(listOf(0, 2, 3), includedIndices)

        // Simulate recalculated response where Квартира drops to 30k (below Pension 35k) -> total = 0 + 35k + 30k + 10k LIFE = 75k -> 75%
        val resp = CalculationResponse(
            goals = listOf(
                reserveGoal(monthly = 0.0),
                pensionGoal(monthly = 35_000.0),
                otherGoal(id = 40, name = "Квартира", monthly = 30_000.0, costToday = 5_900_000.0, termMonths = 96)
            )
        )
        val after = PostCalcGoalBalancerEngine.applyRecalculatedResponse(
            state = editedState,
            requestGoalIndices = includedIndices,
            recalculatedResponse = resp,
            excludedLifeMonthlyOnly = 10_000.0
        )

        assertEquals(75_000.0, after.totalMonthlyPayment, 0.5)
        assertEquals(75, after.loadOfFreeCashflowPct)
        assertFalse(after.hasPendingRecalc)
        assertEquals(1, after.recalcCount)
        // Re-sorted descending: Pension (35k) now above Квартира (30k)!
        assertEquals(listOf("Достойная пенсия", "Квартира"), after.items.map { it.goalName })
    }

    @Test
    fun `standard presentation enforces strict 5-section order Reserve, Life, Pension, Children Education, Other Goals`() {
        val (dash, calc, _) = buildFixture(
            income = 250_000.0,
            expenses = 100_000.0,
            goals = listOf(
                // Intentionally shuffled, with Car having a SHORTER term (36m) than Education (120m)!
                otherGoal(id = 91, name = "Автомобиль", monthly = 25_000.0, costToday = 1_500_000.0, termMonths = 36),
                educationGoal(id = 92, name = "Образование: Анна", monthly = 12_000.0, costToday = 2_500_000.0, termMonths = 144),
                pensionGoal(monthly = 20_000.0, termMonths = 240),
                lifeGoal(monthly = 8_000.0),
                otherGoal(id = 93, name = "Квартира", monthly = 40_000.0, costToday = 5_000_000.0, termMonths = 84),
                educationGoal(id = 94, name = "Образование: Миша", monthly = 18_000.0, costToday = 2_500_000.0, termMonths = 96),
                reserveGoal(monthly = 0.0)
            )
        )

        val wizard = ReviewWizardCalculator.buildInitialState(dash, calc, autoOpen = true)
        assertEquals(
            listOf(
                "Финансовый резерв",
                "Защита жизни НСЖ",
                "Достойная пенсия",
                "Образование: Миша",
                "Образование: Анна",
                "Автомобиль",
                "Квартира"
            ),
            wizard.presentationGoals.map { it.draft.goalName }
        )
    }

    @Test
    fun `dynamic amount step scales across goal tiers with symmetric boundary transitions`() {
        val (dash, calc, overview) = buildFixture(
            income = 500_000.0,
            expenses = 100_000.0,
            goals = listOf(
                passiveIncomeGoal(monthly = 40_000.0, desiredIncome = 200_000.0, termMonths = 180),
                otherGoal(id = 71, name = "Автомобиль", monthly = 30_000.0, costToday = 3_500_000.0, termMonths = 60),
                otherGoal(id = 72, name = "Квартира", monthly = 60_000.0, costToday = 8_000_000.0, termMonths = 84),
                otherGoal(id = 73, name = "Загородный дом", monthly = 120_000.0, costToday = 24_600_000.0, termMonths = 60)
            )
        )
        val state = PostCalcGoalBalancerEngine.buildInitialState(dash, calc, overview)
        val passive = state.items.first { it.kind == TunableGoalKind.PASSIVE_INCOME }
        val car = state.items.first { it.goalName == "Автомобиль" }
        val flat = state.items.first { it.goalName == "Квартира" }
        val house = state.items.first { it.goalName == "Загородный дом" }

        // 3.5M (3M..<5M) -> ±250k
        assertEquals(250_000L, PostCalcGoalBalancerEngine.amountStepFor(car.kind, 3_500_000L, isIncrement = true))
        assertEquals(3_750_000L, PostCalcGoalBalancerEngine.stepAmount(car, +1).amountValue)
        assertEquals(3_250_000L, PostCalcGoalBalancerEngine.stepAmount(car, -1).amountValue)

        // 8M (5M..<15M) -> ±500k
        assertEquals(500_000L, PostCalcGoalBalancerEngine.amountStepFor(flat.kind, 8_000_000L, isIncrement = true))
        assertEquals(8_500_000L, PostCalcGoalBalancerEngine.stepAmount(flat, +1).amountValue)
        assertEquals(7_500_000L, PostCalcGoalBalancerEngine.stepAmount(flat, -1).amountValue)

        // 24.6M (>= 15M) -> ±1M; term still ±1 year
        assertEquals(1_000_000L, PostCalcGoalBalancerEngine.amountStepFor(house.kind, 24_600_000L, isIncrement = true))
        assertEquals(25_600_000L, PostCalcGoalBalancerEngine.stepAmount(house, +1).amountValue)
        assertEquals(23_600_000L, PostCalcGoalBalancerEngine.stepAmount(house, -1).amountValue)
        assertEquals(6, PostCalcGoalBalancerEngine.stepTermYears(house, +1).termYears)
        assertEquals(4, PostCalcGoalBalancerEngine.stepTermYears(house, -1).termYears)

        // Symmetric boundary transitions at 3M, 5M, 15M
        val at3M = car.copy(amountValue = 3_000_000L)
        assertEquals(3_250_000L, PostCalcGoalBalancerEngine.stepAmount(at3M, +1).amountValue)
        assertEquals(2_900_000L, PostCalcGoalBalancerEngine.stepAmount(at3M, -1).amountValue)

        val at5M = flat.copy(amountValue = 5_000_000L)
        assertEquals(5_500_000L, PostCalcGoalBalancerEngine.stepAmount(at5M, +1).amountValue)
        assertEquals(4_750_000L, PostCalcGoalBalancerEngine.stepAmount(at5M, -1).amountValue)

        val at15M = house.copy(amountValue = 15_000_000L)
        assertEquals(16_000_000L, PostCalcGoalBalancerEngine.stepAmount(at15M, +1).amountValue)
        assertEquals(14_500_000L, PostCalcGoalBalancerEngine.stepAmount(at15M, -1).amountValue)

        // Income tiers: 200k boundary (+25k / -10k) and 500k boundary (+50k / -25k)
        assertEquals(225_000L, PostCalcGoalBalancerEngine.stepAmount(passive, +1).amountValue)
        assertEquals(190_000L, PostCalcGoalBalancerEngine.stepAmount(passive, -1).amountValue)
        val at500kIncome = passive.copy(amountValue = 500_000L)
        assertEquals(550_000L, PostCalcGoalBalancerEngine.stepAmount(at500kIncome, +1).amountValue)
        assertEquals(475_000L, PostCalcGoalBalancerEngine.stepAmount(at500kIncome, -1).amountValue)
    }
}

