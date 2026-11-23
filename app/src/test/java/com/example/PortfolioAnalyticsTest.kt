package com.example

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientDashboardData
import com.example.data.model.GoalCalculationDetails
import com.example.data.model.GoalCalculationSummary
import com.example.data.model.GoalFinancialsDto
import com.example.data.model.NestedPortfolioDto
import com.example.data.model.NsjCalculationDetails
import com.example.data.model.PortfolioInstrumentLine
import com.example.data.model.RiskProfileResultDto
import com.example.ui.dashboard.DashboardAthenaAdvisor
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.dashboard.components.buildTrajectoryPoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortfolioAnalyticsTest {

    @Test
    fun buildConsolidatedAllocations_worksEvenWhenInitialCapitalIsZero() {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 1,
                goalName = "Квартира",
                goalType = "INVESTMENT",
                goalTypeId = 3,
                termMonths = 120,
                financials = GoalFinancialsDto(
                    costInitial = 8_000_000.0,
                    costWithInflation = 12_000_000.0,
                    initialCapital = 0.0,
                    recommendedReplenishment = 50_000.0,
                    portfolioYieldAnnualPercent = 15.0
                ),
                details = GoalCalculationDetails(
                    portfolioName = "Сбалансированный Family Office",
                    initialInstruments = listOf(
                        PortfolioInstrumentLine(name = "ОФЗ", share = 0.6, yield = 15.0),
                        PortfolioInstrumentLine(name = "ПДС", share = 0.4, yield = 16.5)
                    ),
                    monthlyInstruments = listOf(
                        PortfolioInstrumentLine(name = "ПДС", share = 0.7, yield = 16.5),
                        PortfolioInstrumentLine(name = "ИИС-3 Акции", share = 0.3, yield = 18.0)
                    )
                )
            )
        )

        val initSlices = PortfolioAnalytics.buildConsolidatedInitialAllocation(summary = null, goals = goals)
        assertEquals(2, initSlices.size)
        assertEquals("ОФЗ", initSlices[0].name)
        assertEquals(60.0, initSlices[0].share ?: 0.0, 0.1)
        assertEquals("ПДС", initSlices[1].name)
        assertEquals(40.0, initSlices[1].share ?: 0.0, 0.1)

        val monthlySlices = PortfolioAnalytics.buildConsolidatedMonthlyAllocation(summary = null, goals = goals)
        assertEquals(2, monthlySlices.size)
        assertEquals("ПДС", monthlySlices[0].name)
        assertEquals(70.0, monthlySlices[0].share ?: 0.0, 0.1)
        assertEquals(35_000.0, monthlySlices[0].amount ?: 0.0, 1.0)
        assertEquals(15_000.0, monthlySlices[1].amount ?: 0.0, 1.0)
    }

    @Test
    fun effectiveMonthlyReplenishment_fallsBackToFinancialsAndNsjPremium() {
        val invGoal = CalculatedGoalResultDto(
            goalId = 1,
            goalName = "Образование",
            goalType = "INVESTMENT",
            financials = GoalFinancialsDto(recommendedReplenishment = 28_000.0)
        )
        val lifeGoal = CalculatedGoalResultDto(
            goalId = 2,
            goalName = "Защита семьи",
            goalType = "LIFE",
            goalTypeId = 5,
            nsjCalculation = NsjCalculationDetails(success = true, totalPremium = 120_000.0, totalLimit = 4_000_000.0)
        )

        assertEquals(28_000.0, PortfolioAnalytics.effectiveMonthlyReplenishment(invGoal), 0.1)
        assertEquals(10_000.0, PortfolioAnalytics.effectiveMonthlyReplenishment(lifeGoal), 0.1)
    }

    @Test
    fun buildTrajectoryPoints_handlesGoalsWithoutSummaryUsingFinancials() {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 1,
                goalName = "Капитал",
                goalType = "INVESTMENT",
                termMonths = 60,
                financials = GoalFinancialsDto(
                    initialCapital = 500_000.0,
                    costWithInflation = 4_500_000.0,
                    recommendedReplenishment = 45_000.0,
                    portfolioYieldAnnualPercent = 15.0
                )
            )
        )

        val pts = buildTrajectoryPoints(goals)
        assertEquals(6, pts.size)
        assertEquals(500_000.0, pts.first().totalCapital, 1.0)
        assertEquals(4_500_000.0, pts.last().totalCapital, 1.0)
    }

    @Test
    fun athenaDashboardAdvisor_producesPersonalizedNarrativeAndInsights() {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 1,
                goalName = "Финансовый резерв",
                goalType = "FIN_RESERVE",
                goalTypeId = 7,
                termMonths = 12,
                summary = GoalCalculationSummary(
                    status = "OK",
                    initialCapital = 300_000.0,
                    monthlyReplenishment = 20_000.0,
                    projectedCapitalAtEnd = 600_000.0,
                    accumulationYieldPercent = 15.0
                )
            ),
            CalculatedGoalResultDto(
                goalId = 2,
                goalName = "Достойная пенсия",
                goalType = "PASSIVE_INCOME",
                goalTypeId = 2,
                termMonths = 180,
                summary = GoalCalculationSummary(
                    status = "OK",
                    initialCapital = 200_000.0,
                    monthlyReplenishment = 40_000.0,
                    projectedCapitalAtEnd = 18_400_000.0,
                    accumulationYieldPercent = 16.0,
                    totalTaxBenefit = 320_000.0
                ),
                details = GoalCalculationDetails(
                    portfolio = NestedPortfolioDto(
                        id = 5,
                        name = "Сбалансированный ПДС",
                        instruments = listOf(
                            PortfolioInstrumentLine(name = "ПДС", share = 55.0, yield = 16.5),
                            PortfolioInstrumentLine(name = "ОФЗ", share = 45.0, yield = 15.0)
                        )
                    )
                )
            )
        )
        val calc = CalculationResponse(
            summary = CalculationSummary(goalsCount = 2, totalCapital = 19_000_000.0, totalStateBenefit = 320_000.0),
            goals = goals
        )
        val dashboard = ClientDashboardData(
            clientId = 12,
            displayName = "Иванов Александр Сергеевич",
            avgMonthlyIncome = 300_000.0,
            hasPlan = true,
            riskProfileResult = RiskProfileResultDto(riskProfile = "BALANCED", riskProfileExtended = "BALANCED"),
            calculation = calc
        )

        val brief = DashboardAthenaAdvisor.buildBrief(dashboard, calc)
        assertTrue(brief.narrative.contains("Александр"))
        assertTrue(brief.narrative.contains("20%"))
        assertTrue(brief.narrative.contains("подушка безопасности"))
        assertTrue(brief.insights.size == 3)
        assertEquals("Портфель", brief.insights[0].badge)
        assertEquals("Денежный поток", brief.insights[1].badge)
        assertEquals("Господдержка", brief.insights[2].badge)
    }

    @Test
    fun plainStocksAndBondsPortfolio_neverCountsCofinancingOrTaxDeductions() {
        val goals = listOf(
            CalculatedGoalResultDto(
                goalId = 10,
                goalName = "Пассивный доход",
                goalType = "PASSIVE_INCOME",
                goalTypeId = 2,
                termMonths = 144,
                summary = GoalCalculationSummary(
                    initialCapital = 200_000.0,
                    monthlyReplenishment = 25_000.0,
                    projectedCapitalAtEnd = 12_000_000.0,
                    totalCofinancing = 360_000.0,
                    totalTaxBenefit = 240_000.0
                ),
                details = GoalCalculationDetails(
                    portfolioName = "Портфель сбалансированный",
                    initialInstruments = listOf(
                        PortfolioInstrumentLine(name = "Портфель Облигаций", productType = "BONDS", share = 50.0, yield = 15.0),
                        PortfolioInstrumentLine(name = "Портфель Акций", productType = "STOCKS", share = 50.0, yield = 19.0)
                    ),
                    monthlyInstruments = listOf(
                        PortfolioInstrumentLine(name = "Портфель Облигаций", productType = "BONDS", share = 40.0, yield = 15.0),
                        PortfolioInstrumentLine(name = "Портфель Акций", productType = "STOCKS", share = 60.0, yield = 19.0)
                    )
                )
            ),
            CalculatedGoalResultDto(
                goalId = 11,
                goalName = "Автомобиль",
                goalType = "OTHER",
                goalTypeId = 4,
                termMonths = 24,
                summary = GoalCalculationSummary(
                    initialCapital = 100_000.0,
                    monthlyReplenishment = 80_000.0,
                    projectedCapitalAtEnd = 2_400_000.0
                ),
                details = GoalCalculationDetails(
                    initialInstruments = listOf(
                        PortfolioInstrumentLine(name = "Портфель Облигаций", productType = "BONDS", share = 100.0, yield = 15.0)
                    ),
                    monthlyInstruments = listOf(
                        PortfolioInstrumentLine(name = "Портфель Облигаций", productType = "BONDS", share = 100.0, yield = 15.0)
                    )
                )
            )
        )

        val summary = CalculationSummary(
            goalsCount = 2,
            totalCapital = 14_400_000.0,
            totalStateBenefit = 600_000.0
        )

        assertTrue(PortfolioAnalytics.hasOnlyClassicMarketInstruments(goals[0]))
        assertEquals(0.0, PortfolioAnalytics.effectivePdsCofinancing(goals[0]), 0.01)
        assertEquals(0.0, PortfolioAnalytics.effectiveTaxDeduction(goals[0]), 0.01)
        assertEquals(0.0, PortfolioAnalytics.effectiveTaxAndCofinancing(goals[0]), 0.01)

        val planBenefits = PortfolioAnalytics.effectivePlanStateBenefits(summary, goals)
        assertEquals(0.0, planBenefits.total, 0.01)
        assertEquals(0.0, planBenefits.pdsCofinancing, 0.01)

        // Consolidated final portfolio rows merge initial + monthly into unified instruments
        val rows = PortfolioAnalytics.buildConsolidatedPortfolioRows(summary, goals)
        assertEquals(2, rows.size)
        val bonds = rows.first { it.name.contains("Облигаций") }
        val stocks = rows.first { it.name.contains("Акций") }
        assertEquals(200_000.0, bonds.initialAmount, 1.0) // 100k from goal 1 + 100k from goal 2
        assertEquals(100_000.0, stocks.initialAmount, 1.0) // 100k from goal 1
        assertEquals(90_000.0, bonds.monthlyAmount, 1.0) // 10k from goal 1 + 80k from goal 2
        assertEquals(15_000.0, stocks.monthlyAmount, 1.0) // 15k from goal 1
    }
}
