package com.example.ui.dashboard

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationSummary
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.util.OnboardingFormatters

data class GoalPortfolioSummary(
    val goalName: String,
    val portfolioName: String,
    val expectedYieldPercent: Double?,
    val initialCapital: Double,
    val monthlyReplenishment: Double,
    val initialInstruments: List<PortfolioInstrumentLine>,
    val monthlyInstruments: List<PortfolioInstrumentLine>
)

object PortfolioAnalytics {

    fun isLifeGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("LIFE", ignoreCase = true) || goal.goalTypeId == 5

    fun isRentGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("RENT", ignoreCase = true) || goal.goalTypeId == 8

    fun isPensionGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("PENSION", ignoreCase = true) || goal.goalTypeId == 1

    fun isPassiveIncomeGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("PASSIVE_INCOME", ignoreCase = true) || goal.goalTypeId == 2

    fun isReserveGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("FIN_RESERVE", ignoreCase = true) || goal.goalTypeId == 7

    fun isInheritanceGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("INHERITANCE", ignoreCase = true) || goal.goalTypeId == 11

    fun effectiveInitialCapital(goal: CalculatedGoalResultDto): Double {
        return (goal.summary?.initialCapital ?: goal.financials?.initialCapital ?: 0.0)
            .coerceAtLeast(0.0)
    }

    fun effectiveMonthlyReplenishment(goal: CalculatedGoalResultDto): Double {
        val raw = goal.summary?.monthlyReplenishment
            ?: goal.financials?.recommendedReplenishment
            ?: goal.summary?.annualPremium?.let { it / 12.0 }
            ?: goal.details?.annualPremium?.let { it / 12.0 }
            ?: goal.nsjCalculation?.totalPremium?.let { it / 12.0 }
            ?: 0.0
        return raw.coerceAtLeast(0.0)
    }

    fun effectiveTargetOrProjectedCapital(goal: CalculatedGoalResultDto): Double {
        val raw = goal.summary?.projectedCapitalAtEnd
            ?: goal.summary?.totalCapitalAtEnd
            ?: goal.financials?.costWithInflation
            ?: goal.passiveIncomeCalculation?.requiredCapital
            ?: goal.details?.targetCapitalRequired
            ?: goal.summary?.targetCoverage
            ?: goal.nsjCalculation?.totalLimit
            ?: effectiveInitialCapital(goal)
        return raw.coerceAtLeast(0.0)
    }

    fun effectiveGoalYieldPercent(goal: CalculatedGoalResultDto): Double? {
        return goal.summary?.accumulationYieldPercent
            ?: goal.summary?.portfolioYieldAnnual
            ?: goal.summary?.payoutYieldPercent
            ?: goal.summary?.investmentYieldPercent
            ?: goal.financials?.portfolioYieldAnnualPercent
            ?: goal.passiveIncomeCalculation?.yieldPercent
    }

    fun effectiveTaxAndCofinancing(goal: CalculatedGoalResultDto): Double {
        val tax = goal.summary?.totalTaxBenefit
            ?: goal.summary?.stateBenefit
            ?: goal.details?.totalTaxDeductions
            ?: 0.0
        val cofin = goal.summary?.totalCofinancing
            ?: goal.pdsCofinancing?.totalCofinancingWithInvestment
            ?: goal.pdsCofinancing?.totalCofinancingNominal
            ?: 0.0
        return (tax + cofin).coerceAtLeast(0.0)
    }

    fun sanitizeStrategyText(raw: String?): String? {
        if (raw.isNullOrBlank()) return raw
        return raw
            .replace("Оснвоной", "Основной")
            .replace("оснвоной", "Основной")
            .replace("ОСНВОНОЙ", "ОСНОВНОЙ")
            .trim()
    }

    fun shortTermReserveCapital(goals: List<CalculatedGoalResultDto>): Double =
        goals.filter(::isReserveGoal).sumOf(::effectiveTargetOrProjectedCapital)

    fun longTermInvestmentCapital(goals: List<CalculatedGoalResultDto>): Double =
        goals.filterNot(::isReserveGoal).sumOf(::effectiveTargetOrProjectedCapital)

    fun longTermHorizonLabel(goals: List<CalculatedGoalResultDto>): String? {
        val years = goals
            .filterNot(::isReserveGoal)
            .mapNotNull { g ->
                val months = g.termMonths ?: g.summary?.targetMonths
                months?.takeIf { it > 0 }?.let { ((it + 11) / 12).coerceAtLeast(1) }
            }
        if (years.isEmpty()) return null
        val minY = years.min()
        val maxY = years.max()
        return if (minY == maxY) {
            formatYearsLabel(minY)
        } else {
            "$minY–${formatYearsLabel(maxY)}"
        }
    }

    private fun formatYearsLabel(years: Int): String {
        val mod100 = years % 100
        val mod10 = years % 10
        val suffix = when {
            mod100 in 11..14 -> "лет"
            mod10 == 1 -> "год"
            mod10 in 2..4 -> "года"
            else -> "лет"
        }
        return "$years $suffix"
    }

    fun resolvePortfolioTitle(goal: CalculatedGoalResultDto): String {
        val explicit = sanitizeStrategyText(
            goal.details?.portfolioName?.takeIf { it.isNotBlank() }
                ?: goal.details?.portfolio?.name?.takeIf { it.isNotBlank() }
                ?: goal.details?.programName?.takeIf { it.isNotBlank() }
        )
        if (!explicit.isNullOrBlank()) return explicit

        return when {
            isReserveGoal(goal) -> "Консервативный резерв"
            isLifeGoal(goal) -> "Защитная программа НСЖ"
            isInheritanceGoal(goal) -> "Наследственный портфель ИСЖ"
            isRentGoal(goal) -> "Рентный портфель"
            else -> when ((goal.riskProfileExtended ?: goal.riskProfile)?.uppercase()) {
                "CONSERVATIVE" -> "Консервативный портфель"
                "MODERATELY_CONSERVATIVE" -> "Умеренно-консервативный портфель"
                "MODERATELY_AGGRESSIVE" -> "Портфель роста и дохода"
                "AGGRESSIVE" -> "Агрессивный портфель"
                else -> "Сбалансированный портфель"
            }
        }
    }

    fun resolveCategoryForGoal(goal: CalculatedGoalResultDto): GoalCategoryType {
        val name = goal.goalName.orEmpty().lowercase()
        return when {
            isReserveGoal(goal) -> GoalCategoryType.CAPITAL_PRESERVE
            isPensionGoal(goal) -> GoalCategoryType.RETIREMENT
            isPassiveIncomeGoal(goal) -> {
                if ("пенси" in name) GoalCategoryType.RETIREMENT else GoalCategoryType.PASSIVE_INCOME
            }
            isLifeGoal(goal) || isInheritanceGoal(goal) -> GoalCategoryType.LEGACY
            "ипотек" in name || "первый взнос" in name -> GoalCategoryType.MORTGAGE_DOWN_PAYMENT
            "квартир" in name -> GoalCategoryType.APARTMENT
            "дом" in name -> GoalCategoryType.COUNTRY_HOUSE
            "переезд" in name -> GoalCategoryType.RELOCATION
            "образов" in name || "вуз" in name -> GoalCategoryType.CHILD_EDUCATION
            "авто" in name || "машин" in name -> GoalCategoryType.CAR
            "путешеств" in name || "отпуск" in name -> GoalCategoryType.TRAVEL
            "ремонт" in name -> GoalCategoryType.RENOVATION
            "бизнес" in name -> GoalCategoryType.BUSINESS
            "свадьб" in name || "событ" in name -> GoalCategoryType.WEDDING_EVENT
            "сохран" in name -> GoalCategoryType.CAPITAL_PRESERVE
            else -> GoalCategoryType.CAPITAL
        }
    }

    fun goalTypeLabelRu(goalType: String?, goalTypeId: Int?): String {
        return when {
            goalType.equals("FIN_RESERVE", true) || goalTypeId == 7 -> "Финансовый резерв"
            goalType.equals("PASSIVE_INCOME", true) || goalTypeId == 2 -> "Пассивный доход"
            goalType.equals("PENSION", true) || goalTypeId == 1 -> "Пенсионный капитал"
            goalType.equals("LIFE", true) || goalTypeId == 5 -> "Защита жизни (НСЖ)"
            goalType.equals("INHERITANCE", true) || goalTypeId == 11 -> "Наследство"
            goalType.equals("RENT", true) || goalTypeId == 8 -> "Рентный доход"
            goalType.equals("INVESTMENT", true) || goalTypeId == 3 -> "Сохранить и приумножить"
            goalType.equals("OTHER", true) || goalTypeId == 4 -> "Финансовая цель"
            else -> "Финансовая цель"
        }
    }

    fun resolveGoalInitialInstruments(goal: CalculatedGoalResultDto): List<PortfolioInstrumentLine> {
        val raw = goal.details?.initialInstruments?.takeIf { it.isNotEmpty() }
            ?: goal.details?.instruments?.takeIf { it.isNotEmpty() }
            ?: goal.details?.portfolio?.instruments.orEmpty()
        return normalizeInstrumentList(raw, fallbackTotalAmount = effectiveInitialCapital(goal))
    }

    fun resolveGoalMonthlyInstruments(goal: CalculatedGoalResultDto): List<PortfolioInstrumentLine> {
        val raw = goal.details?.monthlyInstruments?.takeIf { it.isNotEmpty() }
            ?: goal.details?.instruments?.takeIf { it.isNotEmpty() }
            ?: goal.details?.portfolio?.instruments.orEmpty()
        return normalizeInstrumentList(raw, fallbackTotalAmount = effectiveMonthlyReplenishment(goal))
    }

    fun buildConsolidatedInitialAllocation(
        summary: CalculationSummary?,
        goals: List<CalculatedGoalResultDto>
    ): List<PortfolioInstrumentLine> {
        val totalInit = summary?.consolidatedPortfolio?.totalInitialCapital
            ?: goals.sumOf(::effectiveInitialCapital)
        val serverAssets = summary?.consolidatedPortfolio?.assetsAllocation.orEmpty()
        if (serverAssets.isNotEmpty()) {
            return normalizeInstrumentList(serverAssets, fallbackTotalAmount = totalInit)
        }
        return aggregateAcrossGoals(
            goals = goals,
            pickInstruments = ::resolveGoalInitialInstruments,
            pickWeight = { g ->
                effectiveInitialCapital(g).takeIf { totalInit > 0.0 }
                    ?: effectiveTargetOrProjectedCapital(g).coerceAtLeast(1.0)
            },
            includeAmountsInResult = totalInit > 0.0
        )
    }

    fun buildConsolidatedMonthlyAllocation(
        summary: CalculationSummary?,
        goals: List<CalculatedGoalResultDto>
    ): List<PortfolioInstrumentLine> {
        val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment
            ?: goals.sumOf(::effectiveMonthlyReplenishment)
        val serverCashflow = summary?.consolidatedPortfolio?.cashFlowAllocation.orEmpty()
        if (serverCashflow.isNotEmpty()) {
            return normalizeInstrumentList(serverCashflow, fallbackTotalAmount = totalMonthly)
        }
        return aggregateAcrossGoals(
            goals = goals,
            pickInstruments = ::resolveGoalMonthlyInstruments,
            pickWeight = { g ->
                effectiveMonthlyReplenishment(g).takeIf { totalMonthly > 0.0 }
                    ?: effectiveTargetOrProjectedCapital(g).coerceAtLeast(1.0)
            },
            includeAmountsInResult = totalMonthly > 0.0
        )
    }

    fun summarizeGoalPortfolios(goals: List<CalculatedGoalResultDto>): List<GoalPortfolioSummary> {
        return goals.mapIndexed { idx, goal ->
            GoalPortfolioSummary(
                goalName = goal.goalName ?: "Цель #${idx + 1}",
                portfolioName = resolvePortfolioTitle(goal),
                expectedYieldPercent = effectiveGoalYieldPercent(goal),
                initialCapital = effectiveInitialCapital(goal),
                monthlyReplenishment = effectiveMonthlyReplenishment(goal),
                initialInstruments = resolveGoalInitialInstruments(goal),
                monthlyInstruments = resolveGoalMonthlyInstruments(goal)
            )
        }
    }

    fun normalizeInstrumentList(
        items: List<PortfolioInstrumentLine>,
        fallbackTotalAmount: Double = 0.0
    ): List<PortfolioInstrumentLine> {
        if (items.isEmpty()) return emptyList()

        val rawShareSum = items.sumOf { (it.share ?: 0.0).coerceAtLeast(0.0) }
        val sharesAreFractions = rawShareSum in 0.001..1.05
        val totalAmount = items.sumOf { (it.amount ?: 0.0).coerceAtLeast(0.0) }
            .takeIf { it > 0.0 } ?: fallbackTotalAmount

        data class Acc(
            var representative: PortfolioInstrumentLine,
            var weight: Double = 0.0,
            var amountSum: Double = 0.0,
            var hasExplicitAmount: Boolean = false,
            var yieldWeightedSum: Double = 0.0,
            var yieldWeight: Double = 0.0
        )

        val grouped = linkedMapOf<String, Acc>()
        for ((idx, item) in items.withIndex()) {
            val cleanName = sanitizeStrategyText(item.name)?.takeIf { it.isNotEmpty() }
                ?: sanitizeStrategyText(item.productType)?.takeIf { it.isNotEmpty() }
                ?: "Инструмент #${idx + 1}"
            val normalizedShare = when {
                (item.share ?: 0.0) > 0.0 -> if (sharesAreFractions) item.share!! * 100.0 else item.share!!
                (item.amount ?: 0.0) > 0.0 && totalAmount > 0.0 -> (item.amount!! / totalAmount) * 100.0
                else -> 0.0
            }
            val effectiveAmount = when {
                (item.amount ?: 0.0) > 0.0 -> item.amount!!
                normalizedShare > 0.0 && totalAmount > 0.0 -> totalAmount * normalizedShare / 100.0
                else -> 0.0
            }
            val weight = when {
                normalizedShare > 0.0 -> normalizedShare
                effectiveAmount > 0.0 -> effectiveAmount
                else -> 1.0
            }
            val key = cleanName.lowercase()
            val acc = grouped.getOrPut(key) {
                Acc(representative = item.copy(name = cleanName))
            }
            acc.weight += weight
            if (effectiveAmount > 0.0) {
                acc.amountSum += effectiveAmount
                acc.hasExplicitAmount = true
            }
            item.yield?.takeIf { it > 0.0 }?.let { y ->
                acc.yieldWeightedSum += y * weight
                acc.yieldWeight += weight
            }
        }

        val grandWeight = grouped.values.sumOf { it.weight }.coerceAtLeast(0.0001)
        return grouped.values.map { acc ->
            val sharePct = (acc.weight / grandWeight) * 100.0
            val avgYield = if (acc.yieldWeight > 0.0) acc.yieldWeightedSum / acc.yieldWeight else acc.representative.yield
            acc.representative.copy(
                share = sharePct,
                amount = if (acc.hasExplicitAmount) acc.amountSum else acc.representative.amount,
                yield = avgYield
            )
        }.sortedByDescending { it.share ?: 0.0 }
    }

    private fun aggregateAcrossGoals(
        goals: List<CalculatedGoalResultDto>,
        pickInstruments: (CalculatedGoalResultDto) -> List<PortfolioInstrumentLine>,
        pickWeight: (CalculatedGoalResultDto) -> Double,
        includeAmountsInResult: Boolean
    ): List<PortfolioInstrumentLine> {
        if (goals.isEmpty()) return emptyList()

        data class Acc(
            var representative: PortfolioInstrumentLine,
            var weightSum: Double = 0.0,
            var amountSum: Double = 0.0,
            var yieldWeightedSum: Double = 0.0,
            var yieldWeight: Double = 0.0
        )

        val grouped = linkedMapOf<String, Acc>()
        var grandWeight = 0.0

        for (goal in goals) {
            val instruments = pickInstruments(goal)
            if (instruments.isEmpty()) continue
            val goalWeight = pickWeight(goal).coerceAtLeast(0.0)
            if (goalWeight <= 0.0) continue

            val goalShareSum = instruments.sumOf { (it.share ?: 0.0).coerceAtLeast(0.0) }
                .takeIf { it > 0.0 } ?: instruments.size.toDouble()

            for (inst in instruments) {
                val shareFrac = ((inst.share ?: 0.0).takeIf { it > 0.0 } ?: 1.0) / goalShareSum
                val contribWeight = goalWeight * shareFrac
                val contribAmount = inst.amount?.takeIf { it > 0.0 }
                    ?: if (includeAmountsInResult) contribWeight else 0.0

                grandWeight += contribWeight
                val name = inst.name?.trim()?.takeIf { it.isNotEmpty() } ?: inst.productType ?: "Инструмент"
                val key = name.lowercase()
                val acc = grouped.getOrPut(key) {
                    Acc(representative = inst.copy(name = name))
                }
                acc.weightSum += contribWeight
                acc.amountSum += contribAmount
                inst.yield?.takeIf { it > 0.0 }?.let { y ->
                    acc.yieldWeightedSum += y * contribWeight
                    acc.yieldWeight += contribWeight
                }
            }
        }

        if (grouped.isEmpty() || grandWeight <= 0.0) return emptyList()
        return grouped.values.map { acc ->
            val sharePct = (acc.weightSum / grandWeight) * 100.0
            val avgYield = if (acc.yieldWeight > 0.0) acc.yieldWeightedSum / acc.yieldWeight else acc.representative.yield
            acc.representative.copy(
                share = sharePct,
                amount = if (includeAmountsInResult && acc.amountSum > 0.0) acc.amountSum else null,
                yield = avgYield
            )
        }.sortedByDescending { it.share ?: 0.0 }
    }

    fun formatCompactRub(value: Double): String = OnboardingFormatters.formatRub(value)
}
