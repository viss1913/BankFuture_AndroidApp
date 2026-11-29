package com.example.ui.dashboard

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientCreditItemDto
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientExpenseItemDto
import com.example.data.model.PortfolioInstrumentLine
import com.example.ui.onboarding.goals.GoalCategoryType
import com.example.util.OnboardingFormatters
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

enum class GoalSemanticGroupKind {
    RESERVE_AND_PROTECTION,
    FUTURE_INCOME,
    OTHER_GOALS,
    INHERITANCE
}

data class IndexedGoalItem(
    val originalIndex: Int,
    val goal: CalculatedGoalResultDto
)

data class SemanticGoalGroup(
    val kind: GoalSemanticGroupKind,
    val title: String,
    val subtitle: String,
    val items: List<IndexedGoalItem>
)

data class GoalPortfolioSummary(
    val goalName: String,
    val portfolioName: String,
    val expectedYieldPercent: Double?,
    val initialCapital: Double,
    val monthlyReplenishment: Double,
    val initialInstruments: List<PortfolioInstrumentLine>,
    val monthlyInstruments: List<PortfolioInstrumentLine>
)

data class ConsolidatedInstrumentRow(
    val name: String,
    val productType: String?,
    val initialAmount: Double,
    val initialSharePercent: Double,
    val monthlyAmount: Double,
    val monthlySharePercent: Double,
    val yieldPercent: Double?
)

data class PlanStateBenefits(
    val pdsCofinancing: Double = 0.0,
    val pdsDeduction: Double = 0.0,
    val iisDeduction: Double = 0.0,
    val nsjDeduction: Double = 0.0,
    val childrenDeduction: Double = 0.0,
    val uncategorizedTaxDeduction: Double = 0.0,
    val year2026Total: Double = 0.0,
    val nextYearTaxDeduction: Double = 0.0,
    val nextYearPdsCofinancing: Double = 0.0
) {
    val totalTaxDeductions: Double
        get() = (pdsDeduction + iisDeduction + nsjDeduction + childrenDeduction + uncategorizedTaxDeduction)
            .coerceAtLeast(0.0)

    val total: Double
        get() = (pdsCofinancing + totalTaxDeductions).coerceAtLeast(0.0)

    val upcomingTaxDeductionAmount: Double
        get() = when {
            nextYearTaxDeduction > 0.0 -> nextYearTaxDeduction
            totalTaxDeductions > 0.0 -> totalTaxDeductions
            else -> 0.0
        }

    val upcomingPdsCofinancingAmount: Double
        get() = when {
            nextYearPdsCofinancing > 0.0 -> nextYearPdsCofinancing
            pdsCofinancing > 0.0 -> pdsCofinancing.coerceAtMost(36_000.0)
            else -> 0.0
        }

    val hasAnyPds: Boolean
        get() = pdsCofinancing > 0.0 || pdsDeduction > 0.0

    fun summaryBadgeTitle(): String = when {
        pdsCofinancing > 0.0 && totalTaxDeductions > 0.0 -> "Вычеты и софинансирование ПДС"
        pdsCofinancing > 0.0 -> "Софинансирование ПДС"
        iisDeduction > 0.0 && pdsDeduction == 0.0 && nsjDeduction == 0.0 && childrenDeduction == 0.0 -> "Налоговый вычет (ИИС)"
        nsjDeduction > 0.0 && pdsDeduction == 0.0 && iisDeduction == 0.0 && childrenDeduction == 0.0 -> "Социальный вычет (НСЖ)"
        childrenDeduction > 0.0 && pdsDeduction == 0.0 && iisDeduction == 0.0 && nsjDeduction == 0.0 -> "Налоговый вычет на детей"
        else -> "Налоговые вычеты"
    }

    fun shortComponentsLabel(): String = buildList {
        if (pdsCofinancing > 0.0) add("софинансирование ПДС")
        if (pdsDeduction > 0.0) add("вычет ПДС")
        if (iisDeduction > 0.0) add("вычет ИИС")
        if (nsjDeduction > 0.0) add("вычет НСЖ")
        if (childrenDeduction > 0.0) add("вычет на детей")
        if (isEmpty() && uncategorizedTaxDeduction > 0.0) add("налоговые вычеты")
    }.joinToString(", ")
}

object PortfolioAnalytics {

    fun isLifeGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("LIFE", ignoreCase = true) || goal.goalTypeId == 5

    fun isRentGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("RENT", ignoreCase = true) || goal.goalTypeId == 8

    fun isPensionGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("PENSION", ignoreCase = true) || goal.goalTypeId == 1

    fun isPassiveIncomeGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("PASSIVE_INCOME", ignoreCase = true) || goal.goalTypeId == 2

    fun isEducationGoal(goal: CalculatedGoalResultDto): Boolean {
        if (isReserveGoal(goal) || isLifeGoal(goal) || isPensionGoal(goal) || isPassiveIncomeGoal(goal)) {
            return false
        }
        val lower = goal.goalName.orEmpty().lowercase()
        return "образов" in lower || "вуз" in lower || "университ" in lower || "обучен" in lower
    }

    fun isReserveGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("FIN_RESERVE", ignoreCase = true) || goal.goalTypeId == 7

    fun isInheritanceGoal(goal: CalculatedGoalResultDto): Boolean =
        goal.goalType.equals("INHERITANCE", ignoreCase = true) ||
            goal.goalTypeId == 11 ||
            goal.goalName?.contains("наследств", ignoreCase = true) == true

    /**
     * Returns true if this expense item already includes mortgage payments
     * (either explicit MORTGAGE category, name mentioning "ипотека", or a generic HOUSING bucket
     * that is not explicitly rent-only).
     */
    fun isMortgageCoveringExpense(expense: ClientExpenseItemDto): Boolean {
        val cat = expense.category.uppercase()
        val name = expense.name.lowercase()
        if (cat == "MORTGAGE" || "ипотек" in name || "mortgage" in name) return true
        val isRentOnly = ("аренд" in name || "rent" in name) && "ипотек" !in name && "mortgage" !in name
        return cat == "HOUSING" && !isRentOnly
    }

    fun isLoanExpense(expense: ClientExpenseItemDto): Boolean {
        if (isMortgageCoveringExpense(expense)) return false
        val cat = expense.category.uppercase()
        val name = expense.name.lowercase()
        return cat in setOf("LOANS", "LOAN", "CREDITS", "CREDIT", "DEBT") ||
            "кредит" in name ||
            "займ" in name ||
            "loan" in name
    }

    fun isMortgageLiability(credit: ClientCreditItemDto): Boolean {
        val type = credit.type.uppercase()
        val name = credit.name.lowercase()
        return type.contains("MORTGAGE") || "ипотек" in name || "mortgage" in name
    }

    /**
     * Monthly debt payments from `dashboard.liabilities` that are NOT already accounted for
     * inside `dashboard.expenses` — preventing double-counting when Mortgage or Loans were
     * entered on Step 4 Expenses and auto-synced onto Step 5 Credits.
     */
    fun extraMonthlyLiabilitiesNotInExpenses(dashboard: ClientDashboardData): Double {
        val mortgageCoveredInExpenses = dashboard.expenses
            .filter(::isMortgageCoveringExpense)
            .sumOf { it.amount.coerceAtLeast(0.0) }
        val loansCoveredInExpenses = dashboard.expenses
            .filter(::isLoanExpense)
            .sumOf { it.amount.coerceAtLeast(0.0) }

        val mortgageLiabilities = dashboard.liabilities
            .filter(::isMortgageLiability)
            .sumOf { it.monthlyPayment.coerceAtLeast(0.0) }
        val otherLoanLiabilities = dashboard.liabilities
            .filterNot(::isMortgageLiability)
            .sumOf { it.monthlyPayment.coerceAtLeast(0.0) }

        val extraMortgage = (mortgageLiabilities - mortgageCoveredInExpenses).coerceAtLeast(0.0)
        val extraLoans = (otherLoanLiabilities - loansCoveredInExpenses).coerceAtLeast(0.0)
        return (extraMortgage + extraLoans).coerceAtLeast(0.0)
    }

    /**
     * Canonical monthly mandatory outflow across living expenses and non-duplicated debt payments.
     */
    fun effectiveMonthlyFixedOutflow(dashboard: ClientDashboardData): Double {
        val expensesSum = dashboard.expenses.sumOf { it.amount.coerceAtLeast(0.0) }
        return (expensesSum + extraMonthlyLiabilitiesNotInExpenses(dashboard)).coerceAtLeast(0.0)
    }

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

    fun effectiveGoalCostInitial(goal: CalculatedGoalResultDto): Double? {
        return (goal.financials?.costInitial
            ?: goal.summary?.targetAmountInitial
            ?: goal.details?.targetAmountInitial)
            ?.takeIf { it > 0.0 }
    }

    fun isIncomeStreamGoal(goal: CalculatedGoalResultDto): Boolean =
        isPensionGoal(goal) || isPassiveIncomeGoal(goal) || isRentGoal(goal)

    fun effectiveDesiredMonthlyIncomeToday(goal: CalculatedGoalResultDto): Double? {
        val explicit = (goal.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
            ?: goal.summary?.desiredMonthlyIncome)
            ?.takeIf { it > 0.0 }
        if (explicit != null) return explicit

        if (isIncomeStreamGoal(goal)) {
            val summaryInitial = (goal.summary?.targetAmountInitial ?: goal.details?.targetAmountInitial)
                ?.takeIf { it > 0.0 }
            if (summaryInitial != null) return summaryInitial
        }

        val projected = goal.summary?.projectedMonthlyIncome?.takeIf { it > 0.0 }
        if (projected != null) return projected

        if (isPensionGoal(goal) || isRentGoal(goal)) {
            val initialCost = effectiveGoalCostInitial(goal)
            if (initialCost != null) return initialCost
        }
        return null
    }

    /**
     * Future inflation-adjusted monthly income for Pension / Passive Income goals (₽/month).
     * On PENSION / PASSIVE_INCOME goals, backend `summary.target_amount_future` commonly carries
     * the inflation-adjusted monthly income rather than the required capital.
     */
    fun effectiveDesiredMonthlyIncomeFuture(goal: CalculatedGoalResultDto): Double? {
        val explicit = (goal.passiveIncomeCalculation?.desiredMonthlyIncomeWithInflation
            ?: goal.summary?.projectedMonthlyIncome)
            ?.takeIf { it > 0.0 }
        if (explicit != null) return explicit

        if (isPensionGoal(goal) || isPassiveIncomeGoal(goal)) {
            val targetFuture = goal.summary?.targetAmountFuture?.takeIf { it > 0.0 }
            val desiredToday = effectiveDesiredMonthlyIncomeToday(goal)
            if (targetFuture != null) {
                val looksLikeMonthly = desiredToday == null || targetFuture <= desiredToday * 15.0
                if (looksLikeMonthly) return targetFuture
            }
        }
        return null
    }

    fun isReserveAchieved(goal: CalculatedGoalResultDto): Boolean {
        return isReserveGoal(goal) && effectiveMonthlyReplenishment(goal) <= 0.0
    }

    fun effectiveReserveCurrentAmount(goal: CalculatedGoalResultDto): Double {
        return effectiveInitialCapital(goal)
            .takeIf { it > 0.0 }
            ?: effectiveGoalCostInitial(goal)
            ?: effectiveTargetOrProjectedCapital(goal)
    }

    private fun resolveIncomeStreamCapital(goal: CalculatedGoalResultDto): Double {
        val desiredToday = effectiveDesiredMonthlyIncomeToday(goal)
        val desiredFuture = effectiveDesiredMonthlyIncomeFuture(goal)
        val monthlyMarkers = listOfNotNull(
            goal.summary?.targetAmountFuture?.takeIf { it > 0.0 && (desiredToday == null || it <= desiredToday * 15.0) },
            goal.passiveIncomeCalculation?.desiredMonthlyIncomeWithInflation?.takeIf { it > 0.0 },
            goal.summary?.projectedMonthlyIncome?.takeIf { it > 0.0 },
            desiredToday
        )
        fun isPlausibleCapital(candidate: Double?): Boolean {
            if (candidate == null || candidate <= 0.0) return false
            if (isRentGoal(goal)) return true
            // Guard against monthly income figures accidentally leaking into a capital field
            if (monthlyMarkers.any { marker -> abs(candidate - marker) < 1.0 }) return false
            return true
        }

        val explicitCapital = goal.summary?.projectedCapitalAtEnd?.takeIf(::isPlausibleCapital)
            ?: goal.summary?.totalCapitalAtEnd?.takeIf(::isPlausibleCapital)
            ?: goal.summary?.requiredCapitalAtEnd?.takeIf(::isPlausibleCapital)
            ?: goal.passiveIncomeCalculation?.requiredCapital?.takeIf(::isPlausibleCapital)
            ?: goal.details?.targetCapitalRequired?.takeIf(::isPlausibleCapital)
            ?: goal.details?.monthlySchedule?.lastOrNull()?.totalCapital?.takeIf(::isPlausibleCapital)
            ?: goal.financials?.costWithInflation?.takeIf(::isPlausibleCapital)
        if (explicitCapital != null) return explicitCapital.coerceAtLeast(0.0)

        if (isRentGoal(goal)) {
            return effectiveInitialCapital(goal).coerceAtLeast(0.0)
        }

        // Exact payout-capital fallback when backend omitted explicit capital fields:
        // required_capital = (target_monthly_income_future * 12) / (payout_yield / 100)
        val termMonths = (goal.termMonths ?: goal.summary?.targetMonths ?: 120).coerceAtLeast(12)
        val termYears = termMonths / 12.0
        val impliedInflation = if (desiredToday != null && desiredFuture != null && desiredFuture > desiredToday * 1.02) {
            ((desiredFuture / desiredToday).pow(1.0 / termYears) - 1.0) * 100.0
        } else {
            null
        }
        val inflationPct = (goal.summary?.inflationRate ?: goal.financials?.inflationAnnualPercent ?: impliedInflation)
            ?.takeIf { it in 0.5..30.0 }
            ?: 4.0
        val inflFactor = (1.0 + inflationPct / 100.0).pow(termYears)
        val payoutYieldPct = (goal.summary?.payoutYieldPercent ?: goal.passiveIncomeCalculation?.yieldPercent)
            ?.takeIf { it in 2.0..30.0 }
            ?: 10.0

        val monthlyFutureToFund = if (isPensionGoal(goal)) {
            goal.summary?.pensionGapFuture?.takeIf { it > 0.0 }
                ?: goal.summary?.pensionGapToday?.takeIf { it > 0.0 }?.let { it * inflFactor }
                ?: run {
                    val spToday = goal.summary?.statePensionMonthlyToday?.takeIf { it > 0.0 }
                    if (desiredToday != null && spToday != null && desiredToday > spToday) {
                        (desiredToday - spToday) * inflFactor
                    } else null
                }
                ?: run {
                    val spFuture = goal.summary?.statePensionMonthlyFuture?.takeIf { it > 0.0 }
                    if (desiredFuture != null && spFuture != null && desiredFuture > spFuture) {
                        desiredFuture - spFuture
                    } else null
                }
                ?: desiredFuture
                ?: desiredToday?.let { it * inflFactor }
        } else {
            desiredFuture ?: desiredToday?.let { it * inflFactor }
        }

        if (monthlyFutureToFund != null && monthlyFutureToFund > 0.0) {
            return ((monthlyFutureToFund * 12.0) / (payoutYieldPct / 100.0))
                .roundToLong()
                .toDouble()
                .coerceAtLeast(0.0)
        }

        return effectiveInitialCapital(goal).coerceAtLeast(0.0)
    }

    fun effectiveTargetOrProjectedCapital(goal: CalculatedGoalResultDto): Double {
        if (isIncomeStreamGoal(goal)) {
            return resolveIncomeStreamCapital(goal)
        }
        val raw = goal.summary?.projectedCapitalAtEnd?.takeIf { it > 0.0 }
            ?: goal.summary?.totalCapitalAtEnd?.takeIf { it > 0.0 }
            ?: goal.summary?.requiredCapitalAtEnd?.takeIf { it > 0.0 }
            ?: goal.financials?.costWithInflation?.takeIf { it > 0.0 }
            ?: goal.summary?.targetAmountFuture?.takeIf { it > 0.0 }
            ?: goal.details?.targetCapitalRequired?.takeIf { it > 0.0 }
            ?: goal.details?.monthlySchedule?.lastOrNull()?.totalCapital?.takeIf { it > 0.0 }
            ?: goal.summary?.targetCoverage?.takeIf { it > 0.0 }
            ?: goal.nsjCalculation?.totalLimit?.takeIf { it > 0.0 }
            ?: effectiveInitialCapital(goal)
        return raw.coerceAtLeast(0.0)
    }

    fun effectiveFutureCapital(goal: CalculatedGoalResultDto): Double {
        return effectiveTargetOrProjectedCapital(goal)
    }

    fun formatTargetMonthYearRu(termMonths: Int?): String {
        val months = (termMonths ?: 0).coerceAtLeast(0)
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.MONTH, months)
        val monthNames = arrayOf(
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
        )
        val monthName = monthNames[cal.get(java.util.Calendar.MONTH).coerceIn(0, 11)]
        val year = cal.get(java.util.Calendar.YEAR)
        return "$monthName $year"
    }

    /**
     * Target month & year shown on Dashboard goal cards for every goal EXCEPT
     * Liquid Reserve (FIN_RESERVE) and Life & Health Protection (LIFE).
     */
    fun resolveTargetMonthYearForDisplay(goal: CalculatedGoalResultDto): String? {
        if (isReserveGoal(goal) || isLifeGoal(goal)) return null
        val termMonths = goal.termMonths ?: goal.summary?.targetMonths
        return when {
            termMonths != null && termMonths > 0 -> formatTargetMonthYearRu(termMonths)
            isRentGoal(goal) -> "Бессрочно"
            else -> null
        }
    }

    /**
     * Groups plan goals into clear Private Banking semantic blocks:
     * 1. Резерв и защита (финансовый резерв + защита жизни)
     * 2. Достойная пенсия / Пассивный доход в будущем (динамическое название по составу)
     * 3. Остальные цели
     * 4. Наследство (отдельный блок при наличии)
     */
    fun groupGoalsSemantically(goals: List<CalculatedGoalResultDto>): List<SemanticGoalGroup> {
        if (goals.isEmpty()) return emptyList()
        val indexed = goals.mapIndexed { idx, goal -> IndexedGoalItem(idx, goal) }

        val reserveAndLife = buildList {
            indexed.filter { isReserveGoal(it.goal) }.forEach(::add)
            indexed.filter { isLifeGoal(it.goal) && it !in this }.forEach(::add)
        }
        val futureIncome = buildList {
            indexed.filter { isPensionGoal(it.goal) && it !in reserveAndLife }.forEach(::add)
            indexed.filter {
                (isPassiveIncomeGoal(it.goal) || isRentGoal(it.goal)) &&
                    it !in reserveAndLife &&
                    it !in this
            }.forEach(::add)
        }
        val inheritance = indexed.filter {
            isInheritanceGoal(it.goal) && it !in reserveAndLife && it !in futureIncome
        }
        val usedIndices = (reserveAndLife + futureIncome + inheritance).map { it.originalIndex }.toSet()
        val others = indexed.filter { it.originalIndex !in usedIndices }

        return buildList {
            if (reserveAndLife.isNotEmpty()) {
                val hasReserve = reserveAndLife.any { isReserveGoal(it.goal) }
                val hasLife = reserveAndLife.any { isLifeGoal(it.goal) }
                val title = when {
                    hasReserve && hasLife -> "Резерв и защита"
                    hasReserve -> "Резерв"
                    else -> "Защита жизни"
                }
                val subtitle = when {
                    hasReserve && hasLife -> "Финансовая подушка и страховая защита"
                    hasReserve -> "Ликвидная финансовая подушка"
                    else -> "Защита жизни и здоровья семьи"
                }
                add(
                    SemanticGoalGroup(
                        kind = GoalSemanticGroupKind.RESERVE_AND_PROTECTION,
                        title = title,
                        subtitle = subtitle,
                        items = reserveAndLife
                    )
                )
            }

            if (futureIncome.isNotEmpty()) {
                val hasPension = futureIncome.any { isPensionGoal(it.goal) }
                val hasPassive = futureIncome.any { isPassiveIncomeGoal(it.goal) || isRentGoal(it.goal) }
                val title = when {
                    hasPension && hasPassive -> "Будущая пенсия и пассивный доход"
                    hasPension -> "Достойная пенсия"
                    else -> "Пассивный доход в будущем"
                }
                val subtitle = when {
                    hasPension && hasPassive -> "Рентный капитал и пенсионное обеспечение"
                    hasPension -> "Сохранение уровня жизни на пенсии"
                    else -> "Капитал для регулярного дохода"
                }
                add(
                    SemanticGoalGroup(
                        kind = GoalSemanticGroupKind.FUTURE_INCOME,
                        title = title,
                        subtitle = subtitle,
                        items = futureIncome
                    )
                )
            }

            if (others.isNotEmpty()) {
                add(
                    SemanticGoalGroup(
                        kind = GoalSemanticGroupKind.OTHER_GOALS,
                        title = "Остальные цели",
                        subtitle = "Крупные покупки, капитал и жизненные задачи",
                        items = others
                    )
                )
            }

            if (inheritance.isNotEmpty()) {
                add(
                    SemanticGoalGroup(
                        kind = GoalSemanticGroupKind.INHERITANCE,
                        title = "Наследство",
                        subtitle = "Передача и сохранение капитала для семьи",
                        items = inheritance
                    )
                )
            }
        }
    }

    fun effectiveGoalYieldPercent(goal: CalculatedGoalResultDto): Double? {
        val direct = goal.summary?.accumulationYieldPercent
            ?: goal.summary?.portfolioYieldAnnual
            ?: goal.summary?.payoutYieldPercent
            ?: goal.summary?.investmentYieldPercent
            ?: goal.financials?.portfolioYieldAnnualPercent
            ?: goal.passiveIncomeCalculation?.yieldPercent
        if (direct != null && direct > 0.0) return direct

        val instruments = resolveGoalInitialInstruments(goal)
            .ifEmpty { resolveGoalMonthlyInstruments(goal) }
        val weighted = instruments.mapNotNull { inst ->
            val y = inst.yield?.takeIf { it > 0.0 } ?: return@mapNotNull null
            val w = (inst.share ?: inst.amount ?: 1.0).coerceAtLeast(0.01)
            w to y
        }
        val totalW = weighted.sumOf { it.first }
        return if (totalW > 0.0) weighted.sumOf { it.first * it.second } / totalW else null
    }

    fun allGoalInstruments(goal: CalculatedGoalResultDto): List<PortfolioInstrumentLine> {
        val raw = buildList {
            goal.details?.initialInstruments?.let(::addAll)
            goal.details?.monthlyInstruments?.let(::addAll)
            goal.details?.instruments?.let(::addAll)
            goal.details?.portfolio?.instruments?.let(::addAll)
        }
        return raw
    }

    fun hasPdsInstrument(goal: CalculatedGoalResultDto): Boolean {
        val portfolioName = (goal.details?.portfolioName ?: goal.details?.portfolio?.name).orEmpty().lowercase()
        if (containsPdsMarker(portfolioName)) return true
        return allGoalInstruments(goal).any { inst ->
            containsPdsMarker((inst.productType ?: "").lowercase()) ||
                containsPdsMarker((inst.name ?: "").lowercase())
        }
    }

    fun hasIisInstrument(goal: CalculatedGoalResultDto): Boolean {
        val portfolioName = (goal.details?.portfolioName ?: goal.details?.portfolio?.name).orEmpty().lowercase()
        if (containsIisMarker(portfolioName)) return true
        return allGoalInstruments(goal).any { inst ->
            containsIisMarker((inst.productType ?: "").lowercase()) ||
                containsIisMarker((inst.name ?: "").lowercase())
        }
    }

    fun hasNsjInstrument(goal: CalculatedGoalResultDto): Boolean {
        if (isLifeGoal(goal)) return true
        val program = (goal.details?.programName ?: goal.details?.portfolioName).orEmpty().lowercase()
        if (containsNsjMarker(program)) return true
        return allGoalInstruments(goal).any { inst ->
            containsNsjMarker((inst.productType ?: "").lowercase()) ||
                containsNsjMarker((inst.name ?: "").lowercase())
        }
    }

    /**
     * True when the goal explicitly lists instruments and NONE of them are PDS, IIS, or NSJ
     * (e.g. strictly plain stocks, bonds, deposits, or money-market funds).
     */
    fun hasOnlyClassicMarketInstruments(goal: CalculatedGoalResultDto): Boolean {
        val instruments = allGoalInstruments(goal)
        if (instruments.isEmpty()) return false
        return !hasPdsInstrument(goal) && !hasIisInstrument(goal) && !hasNsjInstrument(goal)
    }

    private fun rawGoalTax(goal: CalculatedGoalResultDto): Double {
        return (goal.summary?.totalTaxBenefit
            ?: goal.summary?.stateBenefit
            ?: goal.details?.totalTaxDeductions
            ?: 0.0).coerceAtLeast(0.0)
    }

    private fun rawGoalCofinancing(goal: CalculatedGoalResultDto): Double {
        return (goal.summary?.totalCofinancing
            ?: goal.pdsCofinancing?.totalCofinancingWithInvestment
            ?: goal.pdsCofinancing?.totalCofinancingNominal
            ?: 0.0).coerceAtLeast(0.0)
    }

    fun effectivePdsCofinancing(goal: CalculatedGoalResultDto): Double {
        val instruments = allGoalInstruments(goal)
        if (instruments.isNotEmpty() && !hasPdsInstrument(goal)) {
            return 0.0
        }
        return rawGoalCofinancing(goal)
    }

    fun effectiveTaxDeduction(goal: CalculatedGoalResultDto): Double {
        if (hasOnlyClassicMarketInstruments(goal)) {
            return 0.0
        }
        return rawGoalTax(goal)
    }

    fun effectiveTaxAndCofinancing(goal: CalculatedGoalResultDto): Double {
        return (effectiveTaxDeduction(goal) + effectivePdsCofinancing(goal)).coerceAtLeast(0.0)
    }

    /**
     * Computes verified state benefits across the plan without fabricating PDS cofinancing or
     * tax deductions for plain stock/bond/deposit portfolios.
     */
    fun effectivePlanStateBenefits(
        summary: CalculationSummary?,
        goals: List<CalculatedGoalResultDto>
    ): PlanStateBenefits {
        val allHaveExplicitClassicOnly = goals.isNotEmpty() && goals.all(::hasOnlyClassicMarketInstruments)
        val allowPds = goals.isEmpty() || goals.any { g ->
            hasPdsInstrument(g) || (allGoalInstruments(g).isEmpty() && rawGoalCofinancing(g) > 0.0)
        }
        val allowIis = goals.isEmpty() || goals.any { g ->
            hasIisInstrument(g) || (allGoalInstruments(g).isEmpty() && rawGoalTax(g) > 0.0)
        }
        val allowNsj = goals.isEmpty() || goals.any(::hasNsjInstrument)

        val taxSummary = summary?.taxBenefitsSummary
        if (taxSummary != null) {
            val pdsCofin = if (allowPds) (taxSummary.pdsBenefits?.totalCofinancing ?: 0.0).coerceAtLeast(0.0) else 0.0
            val pdsDed = if (allowPds) (taxSummary.pdsBenefits?.totalDeductions ?: 0.0).coerceAtLeast(0.0) else 0.0
            val iisDed = if (allowIis) (taxSummary.iisBenefits?.totalDeductions ?: 0.0).coerceAtLeast(0.0) else 0.0
            val nsjDed = if (allowNsj) (taxSummary.nsjBenefits?.totalDeductions ?: 0.0).coerceAtLeast(0.0) else 0.0
            val childDed = (taxSummary.childrenBenefits?.totalDeductions ?: 0.0).coerceAtLeast(0.0)

            val nextYearPdsCofin = if (allowPds) (taxSummary.pdsBenefits?.cofinancing2026 ?: 0.0).coerceAtLeast(0.0) else 0.0
            val nextYearTaxDed = (
                (if (allowPds) (taxSummary.pdsBenefits?.deduction2026 ?: 0.0) else 0.0) +
                    (if (allowIis) (taxSummary.iisBenefits?.deduction2026 ?: 0.0) else 0.0) +
                    (if (allowNsj) (taxSummary.nsjBenefits?.deduction2026 ?: 0.0) else 0.0) +
                    (taxSummary.childrenBenefits?.deduction2026 ?: 0.0)
                ).coerceAtLeast(0.0)
            val y2026 = (nextYearPdsCofin + nextYearTaxDed).coerceAtLeast(0.0)

            return PlanStateBenefits(
                pdsCofinancing = pdsCofin,
                pdsDeduction = pdsDed,
                iisDeduction = iisDed,
                nsjDeduction = nsjDed,
                childrenDeduction = childDed,
                year2026Total = y2026,
                nextYearTaxDeduction = nextYearTaxDed,
                nextYearPdsCofinancing = nextYearPdsCofin
            )
        }

        if (allHaveExplicitClassicOnly) {
            return PlanStateBenefits()
        }

        val goalsPdsCofin = goals.sumOf(::effectivePdsCofinancing)
        val goalsTaxDed = goals.sumOf(::effectiveTaxDeduction)
        val pdsDed = goals.filter { hasPdsInstrument(it) && !hasIisInstrument(it) && !hasNsjInstrument(it) }
            .sumOf(::effectiveTaxDeduction)
        val iisDed = goals.filter { hasIisInstrument(it) && !hasPdsInstrument(it) && !hasNsjInstrument(it) }
            .sumOf(::effectiveTaxDeduction)
        val nsjDed = goals.filter { hasNsjInstrument(it) }
            .sumOf(::effectiveTaxDeduction)
        val categorizedTax = pdsDed + iisDed + nsjDed
        val uncategorized = (goalsTaxDed - categorizedTax).coerceAtLeast(0.0)

        val goalsCombined = goalsPdsCofin + goalsTaxDed
        if (goalsCombined > 0.0) {
            return PlanStateBenefits(
                pdsCofinancing = goalsPdsCofin,
                pdsDeduction = pdsDed,
                iisDeduction = iisDed,
                nsjDeduction = nsjDed,
                uncategorizedTaxDeduction = uncategorized
            )
        }

        val summaryTotal = (summary?.totalStateBenefit ?: 0.0).coerceAtLeast(0.0)
        return if (summaryTotal > 0.0 && (allowPds || allowIis || allowNsj)) {
            PlanStateBenefits(uncategorizedTaxDeduction = summaryTotal)
        } else {
            PlanStateBenefits()
        }
    }

    private fun containsPdsMarker(text: String): Boolean {
        if (text.isBlank()) return false
        return Regex("(^|[^a-zа-яё])(pds|пдс|нпф)([^a-zа-яё]|$)").containsMatchIn(text) ||
            "долгосрочн" in text
    }

    private fun containsIisMarker(text: String): Boolean {
        if (text.isBlank()) return false
        return Regex("(^|[^a-zа-яё])(iis|iis3|iis_3|иис|иис-3|иис3)([^a-zа-яё]|$)").containsMatchIn(text) ||
            "индивидуальн" in text
    }

    private fun containsNsjMarker(text: String): Boolean {
        if (text.isBlank()) return false
        return Regex("(^|[^a-zа-яё])(nsj|нсж|исж)([^a-zа-яё]|$)").containsMatchIn(text) ||
            "страхован" in text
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
        if (!explicit.isNullOrBlank()) {
            if (explicit.equals("Основной", ignoreCase = true)) {
                return "Основной инвестиционный счёт"
            }
            if (isLifeGoal(goal) && explicit.contains("подушка безопасности", ignoreCase = true)) {
                return "Накопительное страхование жизни (НСЖ)"
            }
            return explicit
        }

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

    /**
     * Merges consolidated initial capital allocation and monthly cashflow allocation into a single
     * unified Final Portfolio table across all goals (one row per instrument).
     */
    fun buildConsolidatedPortfolioRows(
        summary: CalculationSummary?,
        goals: List<CalculatedGoalResultDto>
    ): List<ConsolidatedInstrumentRow> {
        val initialList = buildConsolidatedInitialAllocation(summary, goals)
        val monthlyList = buildConsolidatedMonthlyAllocation(summary, goals)
        if (initialList.isEmpty() && monthlyList.isEmpty()) return emptyList()

        val totalInit = summary?.consolidatedPortfolio?.totalInitialCapital
            ?: goals.sumOf(::effectiveInitialCapital)
        val totalMonthly = summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
            ?: goals.sumOf(::effectiveMonthlyReplenishment)

        data class RowAcc(
            val displayName: String,
            var productType: String? = null,
            var initialAmount: Double = 0.0,
            var initialShare: Double = 0.0,
            var monthlyAmount: Double = 0.0,
            var monthlyShare: Double = 0.0,
            var yieldSum: Double = 0.0,
            var yieldWeight: Double = 0.0
        )

        val rows = linkedMapOf<String, RowAcc>()

        initialList.forEach { inst ->
            val name = sanitizeStrategyText(inst.name)?.takeIf { it.isNotBlank() }
                ?: sanitizeStrategyText(inst.productType)?.takeIf { it.isNotBlank() }
                ?: "Инструмент"
            val key = name.lowercase()
            val share = (inst.share ?: 0.0).coerceAtLeast(0.0)
            val amt = inst.amount?.takeIf { it > 0.0 }
                ?: if (totalInit > 0.0 && share > 0.0) totalInit * share / 100.0 else 0.0
            val acc = rows.getOrPut(key) { RowAcc(displayName = name, productType = inst.productType) }
            acc.initialAmount += amt
            acc.initialShare += share
            inst.yield?.takeIf { it > 0.0 }?.let { y ->
                val w = amt.takeIf { it > 0.0 } ?: share.coerceAtLeast(1.0)
                acc.yieldSum += y * w
                acc.yieldWeight += w
            }
        }

        monthlyList.forEach { inst ->
            val name = sanitizeStrategyText(inst.name)?.takeIf { it.isNotBlank() }
                ?: sanitizeStrategyText(inst.productType)?.takeIf { it.isNotBlank() }
                ?: "Инструмент"
            val key = name.lowercase()
            val share = (inst.share ?: 0.0).coerceAtLeast(0.0)
            val amt = inst.amount?.takeIf { it > 0.0 }
                ?: if (totalMonthly > 0.0 && share > 0.0) totalMonthly * share / 100.0 else 0.0
            val acc = rows.getOrPut(key) { RowAcc(displayName = name, productType = inst.productType) }
            if (acc.productType.isNullOrBlank()) acc.productType = inst.productType
            acc.monthlyAmount += amt
            acc.monthlyShare += share
            inst.yield?.takeIf { it > 0.0 }?.let { y ->
                val w = (amt * 12.0).takeIf { it > 0.0 } ?: share.coerceAtLeast(1.0)
                acc.yieldSum += y * w
                acc.yieldWeight += w
            }
        }

        return rows.values.map { acc ->
            ConsolidatedInstrumentRow(
                name = acc.displayName,
                productType = acc.productType,
                initialAmount = acc.initialAmount,
                initialSharePercent = acc.initialShare,
                monthlyAmount = acc.monthlyAmount,
                monthlySharePercent = acc.monthlyShare,
                yieldPercent = if (acc.yieldWeight > 0.0) acc.yieldSum / acc.yieldWeight else null
            )
        }.sortedByDescending { row ->
            (row.monthlyAmount * 12.0) + row.initialAmount + row.monthlySharePercent + row.initialSharePercent
        }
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
