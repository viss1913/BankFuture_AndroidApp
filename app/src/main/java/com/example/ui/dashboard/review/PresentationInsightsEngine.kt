package com.example.ui.dashboard.review

import com.example.data.model.CalculationResponse
import com.example.data.model.ClientDashboardData
import com.example.ui.dashboard.PlanStateBenefits
import com.example.ui.dashboard.PortfolioAnalytics
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import com.example.util.OnboardingFormatters
import java.util.Calendar
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class AthenaQuickQuestion(
    val id: String,
    val prompt: String,
    val answer: String
)

data class ReserveComparisonMetrics(
    val initialAmount: Double,
    val projectedReserve: Double,
    val plainAccountProjected: Double,
    val extraGainRub: Double,
    val coverageMonths: Double?,
    val targetMonthsMin: Int = 3,
    val targetMonthsIdeal: Int = 6,
    val termMonths: Int,
    val yieldPercent: Double,
    val monthlyContribution: Double = 0.0,
    val monthlyExpensesBasis: Double? = null,
    val threeMonthsTargetRub: Double? = null,
    val gapToThreeMonthsRub: Double? = null
)

data class LifeLeverageMetrics(
    val monthlyPremium: Double,
    val annualPremium: Double,
    val insuranceLimit: Double,
    val leverageVsMonthly: Int,
    val taxBenefitTotal: Double,
    val termMonths: Int
)

data class CompoundGrowthBreakdown(
    val personalContributions: Double,
    val stateSupport: Double,
    val investmentIncome: Double,
    val totalCapital: Double,
    val personalPct: Int,
    val statePct: Int,
    val marketPct: Int
)

data class GoalCapitalBuildBreakdown(
    val startCapital: Double,
    val monthlyDepositsTotal: Double,
    val stateSupport: Double,
    val investmentIncome: Double,
    val totalCapital: Double,
    val startPct: Int,
    val depositsPct: Int,
    val statePct: Int,
    val incomePct: Int
)

data class MonthlyBudgetBreakdown(
    val householdIncome: Double,
    val fixedExpensesAndCredits: Double,
    val planMonthlyContributions: Double,
    val remainingForLife: Double,
    val fixedPct: Int,
    val planPct: Int,
    val freePct: Int,
    val freeCashflowLoadPct: Int?,
    val isOverloaded: Boolean
)

data class GoalMonthlyShareItem(
    val goalIndex: Int,
    val goalName: String,
    val stepKind: ReviewWizardStep,
    val monthlyAmount: Double,
    val initialAmount: Double,
    val projectedCapital: Double,
    val termMonths: Int,
    val targetYear: Int,
    val shareOfMonthlyPct: Int,
    val isHeaviestBurden: Boolean
)

data class PaymentStepDownPhase(
    val periodLabel: String,
    val monthlyAmount: Double,
    val note: String,
    val dropPercentFromStart: Int
)

data class AdvisorActionItem(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val badge: String,
    val isUrgent: Boolean = false
)

enum class BudgetHealthStatus {
    COMFORTABLE,
    TIGHT,
    DEFICIT,
    UNKNOWN
}

data class PlanMonthlyOverview(
    val totalMonthlyPayment: Double,
    val totalInitialCapital: Double,
    val totalTargetCapital: Double,
    val totalStateBenefit: Double,
    val weightedYieldPercent: Double?,
    val maxHorizonMonths: Int,
    val goalsCount: Int,
    val householdIncome: Double?,
    val fixedExpensesAndCredits: Double,
    val freeBeforePlan: Double?,
    val cashflowBalanceAfterPlan: Double?,
    val loadOfFreeCashflowPct: Int?,
    val budgetStatus: BudgetHealthStatus,
    val goalShares: List<GoalMonthlyShareItem>,
    val heaviestGoal: GoalMonthlyShareItem?,
    val paymentPhases: List<PaymentStepDownPhase>,
    val hasReserveGoal: Boolean,
    val reserveCoverageMonths: Double?,
    val hasLifeGoal: Boolean,
    val actionChecklist: List<AdvisorActionItem>,
    val stateBenefits: PlanStateBenefits = PlanStateBenefits()
)

/**
 * Pure deterministic presentation calculations & contextual Q&A generator for Athena.
 * All numbers come directly from the client's calculated PFP without LLM hallucination risk.
 */
object PresentationInsightsEngine {

    fun currentCalendarYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun targetYearForMonths(termMonths: Int, baseYear: Int = currentCalendarYear()): Int {
        val years = ((termMonths.coerceAtLeast(1) + 5) / 12).coerceAtLeast(1)
        return baseYear + years
    }

    /**
     * Full human-readable plan diagnosis across ALL goals (mirrors what a senior financial advisor
     * lays out on the table first: how much per month, does it fit the budget, which goal pulls
     * the hardest, when the payment gets lighter, and what to do in month 1).
     */
    fun computePlanMonthlyOverview(
        dashboard: ClientDashboardData,
        calculation: CalculationResponse?,
        wizardState: ReviewWizardState,
        baseYear: Int = currentCalendarYear()
    ): PlanMonthlyOverview {
        val goals = wizardState.presentationGoals.ifEmpty {
            wizardState.activePyramidSteps.mapNotNull { step ->
                wizardState.draftsByStep[step]?.let { draft ->
                    PresentationGoalStep(
                        id = step.analyticsKey,
                        goalIndex = draft.goalIndex,
                        stepKind = step,
                        draft = draft,
                        shortLabel = step.shortTitle
                    )
                }
            }
        }

        val goalsSumMonthly = goals.sumOf { it.draft.monthlyReplenishment.coerceAtLeast(0.0) }
        val totalMonthly = goalsSumMonthly.takeIf { it > 0.0 }
            ?: calculation?.summary?.consolidatedPortfolio?.totalMonthlyReplenishment?.takeIf { it > 0.0 }
            ?: 0.0

        val goalsSumInitial = goals.sumOf { it.draft.initialCapital.coerceAtLeast(0.0) }
        val totalInitial = goalsSumInitial.takeIf { it > 0.0 }
            ?: calculation?.summary?.consolidatedPortfolio?.totalInitialCapital?.takeIf { it > 0.0 }
            ?: 0.0

        val totalTargetCapital = calculation?.summary?.totalCapital?.takeIf { it > 0.0 }
            ?: goals.sumOf { it.draft.projectedCapital.coerceAtLeast(0.0) }

        val stateBenefits = PortfolioAnalytics.effectivePlanStateBenefits(
            summary = calculation?.summary,
            goals = calculation?.goals.orEmpty()
        )
        val totalStateBenefit = stateBenefits.total

        val maxHorizonMonths = goals.maxOfOrNull { it.draft.termMonths } ?: 12

        val weightedYield = run {
            val weights = goals.map { g ->
                val w = (g.draft.projectedCapital).coerceAtLeast(1.0)
                w to g.draft.effectiveYieldPercent
            }.filter { it.second > 0.0 }
            val sumW = weights.sumOf { it.first }
            if (sumW > 0.0) weights.sumOf { it.first * it.second } / sumW else null
        }

        val rawIncome = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
            .coerceAtLeast(0.0)
        val householdIncome = rawIncome.takeIf { it > 0.0 }
        val fixed = PortfolioAnalytics.effectiveMonthlyFixedOutflow(dashboard)
        val freeBeforePlan = householdIncome?.let { it - fixed }
        val balanceAfterPlan = freeBeforePlan?.let { it - totalMonthly }

        val loadPct = when {
            freeBeforePlan == null -> null
            freeBeforePlan > 0.0 -> ((totalMonthly / freeBeforePlan) * 100.0).roundToInt().coerceIn(0, 999)
            totalMonthly > 0.0 -> 999
            else -> 0
        }

        val status = when {
            balanceAfterPlan == null -> BudgetHealthStatus.UNKNOWN
            balanceAfterPlan < -1.0 -> BudgetHealthStatus.DEFICIT
            loadPct != null && loadPct >= 80 -> BudgetHealthStatus.TIGHT
            else -> BudgetHealthStatus.COMFORTABLE
        }

        val maxMonthlyGoalValue = goals.maxOfOrNull { it.draft.monthlyReplenishment } ?: 0.0
        val goalShares = goals
            .map { step ->
                val m = step.draft.monthlyReplenishment.coerceAtLeast(0.0)
                val pct = if (totalMonthly > 0.0 && m > 0.0) {
                    ((m / totalMonthly) * 100.0).roundToInt().coerceIn(1, 100)
                } else {
                    0
                }
                GoalMonthlyShareItem(
                    goalIndex = step.goalIndex,
                    goalName = step.draft.goalName,
                    stepKind = step.stepKind,
                    monthlyAmount = m,
                    initialAmount = step.draft.initialCapital.coerceAtLeast(0.0),
                    projectedCapital = step.draft.projectedCapital.coerceAtLeast(0.0),
                    termMonths = step.draft.termMonths,
                    targetYear = targetYearForMonths(step.draft.termMonths, baseYear),
                    shareOfMonthlyPct = pct,
                    isHeaviestBurden = m > 0.0 && m >= maxMonthlyGoalValue - 0.5 && goals.count { it.draft.monthlyReplenishment > 0.0 } >= 2
                )
            }
            .sortedWith(
                compareByDescending<GoalMonthlyShareItem> { it.monthlyAmount }
                    .thenBy { it.termMonths }
            )

        val heaviestGoal = goalShares.firstOrNull { it.monthlyAmount > 0.0 }

        // Build step-down payment timeline as shorter goals finish
        val paymentPhases = computePaymentStepDownPhases(goals, totalMonthly, baseYear)

        val reserveGoal = goals.firstOrNull { it.stepKind == ReviewWizardStep.RESERVE }
        val reserveCoverage = reserveGoal?.let {
            ReviewWizardCalculator.reserveCoverageMonths(dashboard, it.draft.initialCapital)
        }
        val hasLifeGoal = goals.any { it.stepKind == ReviewWizardStep.LIFE }

        val checklist = buildAdvisorActionChecklist(
            status = status,
            totalMonthly = totalMonthly,
            freeBeforePlan = freeBeforePlan,
            balanceAfterPlan = balanceAfterPlan,
            heaviestGoal = heaviestGoal,
            reserveGoal = reserveGoal,
            reserveCoverageMonths = reserveCoverage,
            hasLifeGoal = hasLifeGoal,
            totalStateBenefit = totalStateBenefit
        )

        return PlanMonthlyOverview(
            totalMonthlyPayment = totalMonthly,
            totalInitialCapital = totalInitial,
            totalTargetCapital = totalTargetCapital,
            totalStateBenefit = totalStateBenefit,
            weightedYieldPercent = weightedYield,
            maxHorizonMonths = maxHorizonMonths,
            goalsCount = goals.size,
            householdIncome = householdIncome,
            fixedExpensesAndCredits = fixed,
            freeBeforePlan = freeBeforePlan,
            cashflowBalanceAfterPlan = balanceAfterPlan,
            loadOfFreeCashflowPct = loadPct,
            budgetStatus = status,
            goalShares = goalShares,
            heaviestGoal = heaviestGoal,
            paymentPhases = paymentPhases,
            hasReserveGoal = reserveGoal != null,
            reserveCoverageMonths = reserveCoverage,
            hasLifeGoal = hasLifeGoal,
            actionChecklist = checklist,
            stateBenefits = stateBenefits
        )
    }

    private fun computePaymentStepDownPhases(
        goals: List<PresentationGoalStep>,
        totalMonthly: Double,
        baseYear: Int
    ): List<PaymentStepDownPhase> {
        val payingGoals = goals.filter { it.draft.monthlyReplenishment > 1.0 }
        if (payingGoals.isEmpty() || totalMonthly <= 0.0) return emptyList()

        val totalGoalsCount = goals.size
        val startOnlyGoals = goals.filter { it.draft.monthlyReplenishment <= 1.0 }
        val startOnlySuffix = when {
            startOnlyGoals.isEmpty() -> ""
            startOnlyGoals.all { it.stepKind == ReviewWizardStep.RESERVE } ->
                " (резерв сформирован на старте)"
            else ->
                " (остальные — из стартового капитала)"
        }

        val finishPoints = payingGoals
            .map { g -> targetYearForMonths(g.draft.termMonths, baseYear) to g }
            .groupBy { it.first }
            .toSortedMap()

        val distinctYears = finishPoints.keys.toList()
        if (distinctYears.size <= 1) {
            val endYear = distinctYears.first()
            val singleNote = if (startOnlyGoals.isNotEmpty()) {
                "Пополняются ${payingGoals.size} из $totalGoalsCount ${goalsCountWord(totalGoalsCount)}$startOnlySuffix"
            } else {
                "${payingGoals.size} ${goalsCountWord(payingGoals.size)} с регулярным пополнением"
            }
            return listOf(
                PaymentStepDownPhase(
                    periodLabel = "Сейчас — $endYear г.",
                    monthlyAmount = totalMonthly,
                    note = singleNote,
                    dropPercentFromStart = 0
                )
            )
        }

        val phases = mutableListOf<PaymentStepDownPhase>()
        var currentStartLabel = "Сейчас"
        var remainingGoals = payingGoals
        var previousClosedNames: List<String> = emptyList()

        distinctYears.forEachIndexed { idx, endYear ->
            val activeSum = remainingGoals.sumOf { it.draft.monthlyReplenishment }
            val dropPct = if (idx == 0 || totalMonthly <= 0.0) {
                0
            } else {
                (((totalMonthly - activeSum) / totalMonthly) * 100.0).roundToInt().coerceIn(1, 99)
            }
            val note = if (idx == 0) {
                if (startOnlyGoals.isNotEmpty()) {
                    "Пополняются ${remainingGoals.size} из $totalGoalsCount ${goalsCountWord(totalGoalsCount)}$startOnlySuffix"
                } else {
                    "Копятся все ${remainingGoals.size} ${goalsCountWord(remainingGoals.size)}"
                }
            } else {
                val closedStr = previousClosedNames.joinToString(", ")
                "После закрытия: «$closedStr»"
            }
            phases.add(
                PaymentStepDownPhase(
                    periodLabel = "$currentStartLabel — $endYear г.",
                    monthlyAmount = activeSum,
                    note = note,
                    dropPercentFromStart = dropPct
                )
            )
            val closingNow = finishPoints[endYear].orEmpty().map { it.second }
            previousClosedNames = closingNow.map { it.draft.goalName }
            val closingIds = closingNow.map { it.id }.toSet()
            remainingGoals = remainingGoals.filterNot { it.id in closingIds }
            currentStartLabel = "$endYear"
        }

        return phases
    }

    private fun buildAdvisorActionChecklist(
        status: BudgetHealthStatus,
        totalMonthly: Double,
        freeBeforePlan: Double?,
        balanceAfterPlan: Double?,
        heaviestGoal: GoalMonthlyShareItem?,
        reserveGoal: PresentationGoalStep?,
        reserveCoverageMonths: Double?,
        hasLifeGoal: Boolean,
        totalStateBenefit: Double
    ): List<AdvisorActionItem> = buildList {
        var n = 1
        if (status == BudgetHealthStatus.DEFICIT && balanceAfterPlan != null) {
            val deficitAbs = kotlin.math.abs(balanceAfterPlan)
            val focusGoal = heaviestGoal?.let {
                "Начните с цели «${it.goalName}» (${OnboardingFormatters.formatRub(it.monthlyAmount)}/мес) — увеличение её срока или снижение суммы быстрее всего выведет бюджет в плюс."
            } ?: "Пересмотрите сроки или приоритеты целей в дашборде, чтобы ежемесячный платёж укладывался в свободный остаток."
            add(
                AdvisorActionItem(
                    stepNumber = n++,
                    title = "Сначала закрыть дефицит ${OnboardingFormatters.formatRub(deficitAbs)}/мес",
                    description = focusGoal,
                    badge = "Приоритет №1",
                    isUrgent = true
                )
            )
        }

        if (reserveGoal != null) {
            val isThin = reserveCoverageMonths != null && reserveCoverageMonths < 3.0
            val monthsStr = reserveCoverageMonths?.let {
                val r = (it * 10.0).roundToInt() / 10.0
                String.format(java.util.Locale.US, "%.1f", r).replace('.', ',')
            }
            add(
                AdvisorActionItem(
                    stepNumber = n++,
                    title = if (isThin) "Укрепить финансовую подушку" else "Разместить финансовый резерв",
                    description = if (isThin && monthsStr != null) {
                        "Сейчас резерв ${OnboardingFormatters.formatRub(reserveGoal.draft.initialCapital)} покрывает ~$monthsStr мес. расходов. Разместите его в ликвидном инструменте и постепенно доведите до 3–4 мес."
                    } else {
                        "Отделите ${OnboardingFormatters.formatRub(reserveGoal.draft.initialCapital)} от повседневной карты на накопительный счёт или фонд денежного рынка под ~${OnboardingFormatters.formatPercent(reserveGoal.draft.effectiveYieldPercent)}."
                    },
                    badge = "Месяц 1"
                )
            )
        } else {
            add(
                AdvisorActionItem(
                    stepNumber = n++,
                    title = "Сформировать резерв на 3–6 мес. расходов",
                    description = "Перед крупными инвестициями держите подушку безопасности на отдельном ликвидном счёте — так не придётся продавать активы в неудачный момент.",
                    badge = "Фундамент"
                )
            )
        }

        if (hasLifeGoal) {
            add(
                AdvisorActionItem(
                    stepNumber = n++,
                    title = "Активировать страховую защиту семьи",
                    description = "Полис начинает защищать ваши цели с первого дня и даёт право на возврат 13% НДФЛ.",
                    badge = "Защита"
                )
            )
        } else {
            add(
                AdvisorActionItem(
                    stepNumber = n++,
                    title = "Оценить защиту жизни и дохода",
                    description = "В текущем расчёте нет страхового контура — обсудите с консультантом, нужно ли защитить семью и обязательства на период накопления.",
                    badge = "На проверку"
                )
            )
        }

        val benefitNote = if (totalStateBenefit > 0.0) {
            " Плюс подключите оформление налоговых вычетов и господдержки (+${OnboardingFormatters.formatRub(totalStateBenefit)} за срок плана)."
        } else {
            ""
        }
        val paymentText = if (status == BudgetHealthStatus.DEFICIT && freeBeforePlan != null && freeBeforePlan > 0.0) {
            "После корректировки целей настройте автоперевод в день зарплаты в пределах ваших ${OnboardingFormatters.formatRub(freeBeforePlan)}/мес.$benefitNote"
        } else {
            "Настройте регулярный перевод ${OnboardingFormatters.formatRub(totalMonthly)}/мес в день получения дохода, чтобы план работал на автомате.$benefitNote"
        }
        add(
            AdvisorActionItem(
                stepNumber = n,
                title = "Запустить автопополнение по целям",
                description = paymentText,
                badge = "Система"
            )
        )
    }

    fun computeGoalCapitalBuildBreakdown(draft: GoalTuningDraft): GoalCapitalBuildBreakdown {
        val months = draft.termMonths.coerceAtLeast(1)
        val startRaw = draft.initialCapital.coerceAtLeast(0.0)
        val depositsRaw = draft.monthlyReplenishment.coerceAtLeast(0.0) * months
        val stateRaw = (draft.computedPdsCofinancing.coerceAtLeast(0.0) +
            draft.computedTaxBenefit.coerceAtLeast(0.0))
        val total = draft.projectedCapital.coerceAtLeast(startRaw + depositsRaw + stateRaw)
        val start = startRaw.coerceAtMost(total)
        val deposits = depositsRaw.coerceAtMost((total - start).coerceAtLeast(0.0))
        val state = stateRaw.coerceAtMost((total - start - deposits).coerceAtLeast(0.0))
        val income = (total - start - deposits - state).coerceAtLeast(0.0)

        if (total <= 0.0) {
            return GoalCapitalBuildBreakdown(0.0, 0.0, 0.0, 0.0, 0.0, 0, 100, 0, 0)
        }

        val startPct = ((start / total) * 100.0).roundToInt().coerceIn(0, 100)
        val depPct = ((deposits / total) * 100.0).roundToInt().coerceIn(0, 100 - startPct)
        val stPct = ((state / total) * 100.0).roundToInt().coerceIn(0, 100 - startPct - depPct)
        val incPct = (100 - startPct - depPct - stPct).coerceAtLeast(0)

        return GoalCapitalBuildBreakdown(
            startCapital = start,
            monthlyDepositsTotal = deposits,
            stateSupport = state,
            investmentIncome = income,
            totalCapital = total,
            startPct = startPct,
            depositsPct = depPct,
            statePct = stPct,
            incomePct = incPct
        )
    }

    fun computeReserveComparison(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft
    ): ReserveComparisonMetrics {
        val months = draft.termMonths.coerceAtLeast(1)
        val init = draft.initialCapital.coerceAtLeast(0.0)
        val monthly = draft.monthlyReplenishment.coerceAtLeast(0.0)
        val projected = draft.projectedCapital.coerceAtLeast(init + monthly * months)
        // Baseline ordinary bank account (~3% annual) for visual contrast
        val plainRateMonthly = 0.03 / 12.0
        val plainGrowth = (1.0 + plainRateMonthly).pow(months.toDouble())
        val plainFvInit = init * plainGrowth
        val plainFvMonthly = if (monthly > 0.0) {
            monthly * ((plainGrowth - 1.0) / plainRateMonthly)
        } else {
            0.0
        }
        val plainProjected = (plainFvInit + plainFvMonthly).roundToLong().toDouble()
        val extraGain = (projected - plainProjected).coerceAtLeast(0.0)
        val expensesBasis = PortfolioAnalytics.effectiveMonthlyFixedOutflow(dashboard)
            .takeIf { it > 0.0 }
            ?: ((dashboard.avgMonthlyIncome ?: 0.0) * 0.6).takeIf { it > 0.0 }
        val coverageMonths = expensesBasis?.let { (init / it).coerceAtLeast(0.0) }
        val threeMonthsTarget = expensesBasis?.let { (it * 3.0).roundToLong().toDouble() }
        val gapToThreeMonths = threeMonthsTarget?.let { (it - init).coerceAtLeast(0.0) }

        return ReserveComparisonMetrics(
            initialAmount = init,
            projectedReserve = projected,
            plainAccountProjected = plainProjected,
            extraGainRub = extraGain,
            coverageMonths = coverageMonths,
            termMonths = months,
            yieldPercent = draft.effectiveYieldPercent,
            monthlyContribution = monthly,
            monthlyExpensesBasis = expensesBasis,
            threeMonthsTargetRub = threeMonthsTarget,
            gapToThreeMonthsRub = gapToThreeMonths
        )
    }

    fun computeLifeLeverage(draft: GoalTuningDraft): LifeLeverageMetrics {
        val monthly = draft.monthlyReplenishment.coerceAtLeast(0.0)
        val annual = monthly * 12.0
        val limit = draft.computedInsuranceLimit.coerceAtLeast(0.0)
        val multiplier = if (monthly > 0.0) {
            (limit / monthly).roundToInt().coerceAtLeast(1)
        } else {
            0
        }
        return LifeLeverageMetrics(
            monthlyPremium = monthly,
            annualPremium = annual,
            insuranceLimit = limit,
            leverageVsMonthly = multiplier,
            taxBenefitTotal = draft.computedTaxBenefit.coerceAtLeast(0.0),
            termMonths = draft.termMonths.coerceAtLeast(12)
        )
    }

    fun computeCompoundBreakdown(draft: GoalTuningDraft): CompoundGrowthBreakdown {
        val months = draft.termMonths.coerceAtLeast(1)
        val personalRaw = (draft.initialCapital.coerceAtLeast(0.0) +
            draft.monthlyReplenishment.coerceAtLeast(0.0) * months)
        val stateRaw = (draft.computedPdsCofinancing.coerceAtLeast(0.0) +
            draft.computedTaxBenefit.coerceAtLeast(0.0))
        val total = draft.projectedCapital.coerceAtLeast(personalRaw + stateRaw)
        val personal = personalRaw.coerceAtMost(total)
        val state = stateRaw.coerceAtMost((total - personal).coerceAtLeast(0.0))
        val market = (total - personal - state).coerceAtLeast(0.0)

        if (total <= 0.0) {
            return CompoundGrowthBreakdown(
                personalContributions = 0.0,
                stateSupport = 0.0,
                investmentIncome = 0.0,
                totalCapital = 0.0,
                personalPct = 100,
                statePct = 0,
                marketPct = 0
            )
        }

        val pPct = ((personal / total) * 100.0).roundToInt().coerceIn(0, 100)
        val sPct = ((state / total) * 100.0).roundToInt().coerceIn(0, 100 - pPct)
        val mPct = (100 - pPct - sPct).coerceAtLeast(0)

        return CompoundGrowthBreakdown(
            personalContributions = personal,
            stateSupport = state,
            investmentIncome = market,
            totalCapital = total,
            personalPct = pPct,
            statePct = sPct,
            marketPct = mPct
        )
    }

    fun computeMonthlyBudgetBreakdown(
        dashboard: ClientDashboardData,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): MonthlyBudgetBreakdown? {
        val income = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
            .coerceAtLeast(0.0)
        if (income <= 0.0) return null

        val fixed = PortfolioAnalytics.effectiveMonthlyFixedOutflow(dashboard)
        val planMonthly = allDrafts.values
            .filter { it.step != ReviewWizardStep.RESERVE }
            .sumOf { it.monthlyReplenishment.coerceAtLeast(0.0) }

        val freeCashflow = (income - fixed).coerceAtLeast(0.0)
        val remaining = (income - fixed - planMonthly).coerceAtLeast(0.0)
        val loadPct = if (freeCashflow > 0.0) {
            ((planMonthly / freeCashflow) * 100.0).roundToInt().coerceIn(0, 999)
        } else if (planMonthly > 0.0) {
            999
        } else {
            0
        }
        val overloaded = (fixed + planMonthly) > income + 1.0

        val denominator = maxOf(income, fixed + planMonthly).coerceAtLeast(1.0)
        val fixedPct = ((fixed / denominator) * 100.0).roundToInt().coerceIn(0, 100)
        val planPct = ((planMonthly / denominator) * 100.0).roundToInt().coerceIn(0, 100 - fixedPct)
        val freePct = (100 - fixedPct - planPct).coerceAtLeast(0)

        return MonthlyBudgetBreakdown(
            householdIncome = income,
            fixedExpensesAndCredits = fixed,
            planMonthlyContributions = planMonthly,
            remainingForLife = remaining,
            fixedPct = fixedPct,
            planPct = planPct,
            freePct = freePct,
            freeCashflowLoadPct = loadPct,
            isOverloaded = overloaded
        )
    }

    fun buildQuickQuestionsForStep(
        step: ReviewWizardStep,
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
        overview: PlanMonthlyOverview? = null
    ): List<AthenaQuickQuestion> {
        return when (step) {
            ReviewWizardStep.RESERVE -> buildReserveQuestions(dashboard, draft)
            ReviewWizardStep.LIFE -> buildLifeQuestions(dashboard, draft, allDrafts)
            ReviewWizardStep.PENSION -> buildPensionQuestions(draft)
            ReviewWizardStep.MAIN_GOAL -> buildMainGoalQuestions(dashboard, draft, allDrafts, overview)
            else -> emptyList()
        }
    }

    private fun buildReserveQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft
    ): List<AthenaQuickQuestion> {
        val metrics = computeReserveComparison(dashboard, draft)
        val months = metrics.coverageMonths
        val monthsText = months?.let {
            val rounded = (it * 10.0).roundToInt() / 10.0
            "${String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')} мес."
        }
        val gapRub = metrics.gapToThreeMonthsRub ?: 0.0
        val threeMonthTarget = metrics.threeMonthsTargetRub

        val growAnswer = when {
            months != null && months >= 3.0 -> {
                "Ваш резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} уже закрывает $monthsText расходов — это золотой стандарт (3+ месяца). Дальше увеличивать подушку обязательно не нужно: свободные деньги выгоднее направлять на долгосрочные цели с более высокой доходностью."
            }
            threeMonthTarget != null && gapRub >= 1_000.0 -> {
                val perMonthHalfYear = ((gapRub / 6.0) / 1_000.0).roundToLong().coerceAtLeast(1L) * 1_000.0
                "Ориентир на 3 месяца расходов для вашей семьи — около ${OnboardingFormatters.formatRub(threeMonthTarget)}, то есть до него остаётся +${OnboardingFormatters.formatRub(gapRub)}. Удобнее всего добрать эту сумму без стресса: направить часть премии, налоговый вычет или откладывать по ${OnboardingFormatters.formatRub(perMonthHalfYear)}/мес после закрытия ближайшей цели."
            }
            else -> {
                "Удобнее всего постепенно усиливать подушку за счёт премий, налоговых вычетов или свободного остатка после закрытия ближайшей крупной цели — без перегрузки ежемесячного бюджета."
            }
        }

        return listOf(
            AthenaQuickQuestion(
                id = "reserve_fast_withdraw",
                prompt = "Как быстро можно снять деньги?",
                answer = "Фонд денежного рынка продаётся на бирже в любой рабочий день, а деньги выводятся на банковскую карту за 1 рабочий день. Проценты начисляются ежедневно по ставке, близкой к ключевой (~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} годовых), поэтому при снятии вы ничего не теряете."
            ),
            AthenaQuickQuestion(
                id = "reserve_why_no_stocks",
                prompt = "Почему резерв не в акциях?",
                answer = "Акции отлично работают на горизонте 5–10 лет, но в любой отдельный месяц могут временно просесть на 15–25%. Если деньги понадобятся срочно, пришлось бы фиксировать убыток. Резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} должен быть спокойным и предсказуемым в любой день."
            ),
            AthenaQuickQuestion(
                id = "reserve_grow_to_3m",
                prompt = "Как увеличить подушку до 3 месяцев?",
                answer = growAnswer
            )
        )
    }

    private fun buildLifeQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): List<AthenaQuickQuestion> {
        val leverage = computeLifeLeverage(draft)
        val termYears = (draft.termMonths / 12.0).roundToInt().coerceAtLeast(1)
        val yearsLabel = lifeYearsPhrase(termYears)
        val income = ((dashboard.avgMonthlyIncome ?: 0.0) + (dashboard.spouseAvgMonthlyIncome ?: 0.0))
        val incomeShareNote = if (income > 0.0 && leverage.monthlyPremium > 0.0) {
            val pct = ((leverage.monthlyPremium / income) * 100.0).coerceAtLeast(0.1)
            val pctStr = String.format(java.util.Locale.US, "%.1f", pct).replace('.', ',')
            " (всего ~$pctStr% дохода семьи)"
        } else {
            ""
        }

        val taxAnswer = if (leverage.taxBenefitTotal > 0.0) {
            "По договорам страхования жизни сроком от 5 лет положен социальный налоговый вычет 13% НДФЛ со взносов до 150 000 ₽ в год. В вашем плане возврат составит около +${OnboardingFormatters.formatRub(leverage.taxBenefitTotal)} за весь срок — его можно оформить онлайн в личном кабинете ФНС (декларация 3-НДФЛ) или через работодателя."
        } else {
            "По долгосрочным договорам страхования жизни сроком от 5 лет государство возвращает 13% от годовых взносов (в пределах лимита 150 000 ₽ в год) через социальный налоговый вычет в личном кабинете ФНС или через работодателя."
        }

        return listOf(
            AthenaQuickQuestion(
                id = "life_nothing_happens",
                prompt = "А если за $yearsLabel ничего не случится?",
                answer = "Это самый лучший сценарий: значит, с вами всё в порядке и вы спокойно реализовали все финансовые цели. Рисковый полис работает как надёжная охрана: вы платите ${OnboardingFormatters.formatRub(leverage.monthlyPremium)}/мес$incomeShareNote за защиту семьи на ${OnboardingFormatters.formatRub(leverage.insuranceLimit)}, но не переплачиваете за дорогую инвестиционную оболочку — основные деньги работают под высокую доходность в других целях плана."
            ),
            AthenaQuickQuestion(
                id = "life_faster_than_inheritance",
                prompt = "Почему выплата приходит быстрее наследства?",
                answer = "Страховая выплата по полису жизни не входит в наследственную массу. По закону вступление в наследство занимает минимум 6 месяцев, а деньги по полису страховая компания переводит указанным выгодоприобретателям напрямую — обычно за 15–30 дней после подачи документов. Кроме того, эти средства защищены от раздела и притязаний кредиторов."
            ),
            AthenaQuickQuestion(
                id = "life_tax_deduction",
                prompt = "Как оформить налоговый вычет 13%?",
                answer = taxAnswer
            )
        )
    }

    private fun lifeYearsPhrase(years: Int): String = when {
        years % 100 in 11..14 -> "$years лет"
        years % 10 == 1 -> "$years год"
        years % 10 in 2..4 -> "$years года"
        else -> "$years лет"
    }

    private fun buildPensionQuestions(draft: GoalTuningDraft): List<AthenaQuickQuestion> {
        val isPassiveIncome = draft.goalTypeId == 2 ||
            (!draft.goalName.contains("пенси", ignoreCase = true) && draft.goalTypeId != 1)
        val breakdown = computeCompoundBreakdown(draft)
        val annualContrib = (draft.monthlyReplenishment * 12.0).roundToLong().toDouble()

        if (isPassiveIncome) {
            val riskLabel = RiskProfileAdvisor.labelRu(draft.riskProfile)
            val targetYear = targetYearForMonths(draft.termMonths)
            val accumYield = OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)
            return listOf(
                AthenaQuickQuestion(
                    id = "passive_early_exit",
                    prompt = "Можно ли выйти на доход раньше срока?",
                    answer = "Да, в этом и есть главная свобода этой цели: здесь нет привязки к пенсионному возрасту или законам. Как только капитал достигнет ориентира (или раньше — за счёт премий, допвзносов или высокой доходности рынка), вы можете перевести портфель в выплаты и начать жить на проценты хоть в 40 лет."
                ),
                AthenaQuickQuestion(
                    id = "passive_risk_profile",
                    prompt = "Как риск-профиль влияет на портфель?",
                    answer = "Ваш профиль «$riskLabel» определяет баланс акций и облигаций на этапе накопления (прогноз ~$accumYield год.) и размер комфортного взноса ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес. Чем выше готовность к временным колебаниям рынка, тем быстрее растёт капитал, а к $targetYear году мы плавно переведём его в спокойные доходные инструменты."
                ),
                AthenaQuickQuestion(
                    id = "passive_rebalancing_3m",
                    prompt = "Как проходит пересмотр плана каждые 3 месяца?",
                    answer = "Раз в квартал я сверяю фактическую доходность портфеля, ставки и реальную инфляцию с вашим маршрутом к финансовой свободе. Если рынок идёт с опережением — вы выйдете на пассивный доход раньше; если условия меняются — я заранее предложу мягкую настройку взноса (${OnboardingFormatters.formatRub(annualContrib)}/год) без стресса."
                )
            )
        }

        val stateSupportText = if (breakdown.stateSupport > 0.0) {
            " В вашем плане государство и налоговые вычеты добавляют к капиталу около +${OnboardingFormatters.formatRub(breakdown.stateSupport)}."
        } else {
            ""
        }
        return listOf(
            AthenaQuickQuestion(
                id = "pension_pds_cofinancing",
                prompt = "Как работает софинансирование ПДС?",
                answer = "По Программе долгосрочных сбережений государство доплачивает на ваш счёт до 36 000 ₽ в год в течение первых 10 лет (до 360 000 ₽ суммарно) в зависимости от вашего официального дохода, плюс вы можете ежегодно возвращать налоговый вычет 13–22% со взносов до 400 000 ₽ в год.$stateSupportText Все бонусы сразу работают на сложный процент."
            ),
            AthenaQuickQuestion(
                id = "pension_rebalancing_3m",
                prompt = "Как проходит пересмотр плана каждые 3 месяца?",
                answer = "Раз в квартал я сравниваю фактическую доходность портфеля, ключевую ставку ЦБ и реальную инфляцию с вашим прогнозом. Если рынок дал больше — цель приблизится быстрее; если условия изменились — я заранее предложу мягкую корректировку взноса (сейчас ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес, или ${OnboardingFormatters.formatRub(annualContrib)}/год) без резких рывков для бюджета."
            ),
            AthenaQuickQuestion(
                id = "pension_vs_passive_income",
                prompt = "Чем пенсия отличается от цели «Пассивный доход»?",
                answer = "«Достойная пенсия» — это ваш базовый защищённый фундамент на старший возраст: в расчёте учитывается государственная пенсия, используется консервативная стратегия с госгарантией АСВ до 2,8 млн ₽ и льготами ПДС. А цель «Пассивный доход» позволяет выйти на жизнь с капитала раньше пенсионного возраста — с гибким сроком и более рыночным портфелем."
            )
        )
    }

    private fun buildMainGoalQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
        overview: PlanMonthlyOverview?
    ): List<AthenaQuickQuestion> {
        val category = MainGoalStoryFormatter.classifyCategory(
            goalName = draft.goalName,
            goalTypeId = draft.goalTypeId
        )
        val riskLabel = RiskProfileAdvisor.labelRu(draft.riskProfile)
        val targetYear = targetYearForMonths(draft.termMonths)
        val yieldStr = OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)

        return when (category) {
            MainGoalStoryCategory.INVESTMENT -> listOf(
                AthenaQuickQuestion(
                    id = "invest_risk_profile_${draft.goalIndex}",
                    prompt = "Как риск-профиль влияет на рост капитала?",
                    answer = "Ваш профиль «$riskLabel» определяет соотношение акций и облигаций (ориентир доходности ~$yieldStr год.). Чем выше допустимый риск, тем быстрее работает сложный процент к $targetYear году, а при более спокойном профиле колебания портфеля заметно мягче."
                ),
                AthenaQuickQuestion(
                    id = "invest_early_withdraw_${draft.goalIndex}",
                    prompt = "Можно ли забрать часть капитала раньше?",
                    answer = "Да, капитал находится на вашем личном инвестиционном счёте. Вы можете вывести часть средств или изменить сумму пополнения в любой момент — а я сразу пересчитаю обновлённый прогноз к $targetYear году."
                ),
                AthenaQuickQuestion(
                    id = "invest_rebalance_3m_${draft.goalIndex}",
                    prompt = "Как проходит пересмотр плана каждые 3 месяца?",
                    answer = "Раз в квартал я сверяю фактическую доходность портфеля и рыночные ставки с вашим маршрутом. Если рынок обгоняет прогноз — капитал ${OnboardingFormatters.formatRub(draft.projectedCapital)} соберётся быстрее; если условия меняются — я заранее предложу мягкую корректировку."
                )
            )

            MainGoalStoryCategory.RENT -> listOf(
                AthenaQuickQuestion(
                    id = "rent_source_${draft.goalIndex}",
                    prompt = "Откуда берётся ежемесячная рента?",
                    answer = "Рентный поток формируется за счёт купонов по облигациям, дивидендов и процентного дохода вашего портфеля (прогноз ~$yieldStr год.). Мы подбираем инструменты так, чтобы выплаты поступали регулярно."
                ),
                AthenaQuickQuestion(
                    id = "rent_preserve_principal_${draft.goalIndex}",
                    prompt = "Сохраняется ли сам капитал при выплатах?",
                    answer = "Да, ключевой принцип рентного портфеля — вы тратите доход, который генерируют активы, а тело капитала остаётся работать на вас и может при необходимости реинвестироваться для защиты от инфляции."
                ),
                AthenaQuickQuestion(
                    id = "rent_grow_${draft.goalIndex}",
                    prompt = "Как увеличить размер ренты?",
                    answer = "Размер ежемесячной ренты растёт двумя путями: если добавить стартовый капитал или временно реинвестировать часть выплат обратно в портфель. В дашборде вы можете сразу смоделировать любой вариант."
                )
            )

            MainGoalStoryCategory.INHERITANCE -> listOf(
                AthenaQuickQuestion(
                    id = "legacy_protection_${draft.goalIndex}",
                    prompt = "Как защищён семейный капитал?",
                    answer = "Капитал формируется в диверсифицированном портфеле под профиль «$riskLabel» с регулярным контролем каждые 3 месяца — это защищает деньги от инфляции и резких рыночных просадок на дистанции ${termLabelRu(draft.termMonths)}."
                ),
                AthenaQuickQuestion(
                    id = "legacy_adjust_${draft.goalIndex}",
                    prompt = "Можно ли изменить срок или сумму цели?",
                    answer = "Да, после презентации в дашборде вы в любой момент сможете поменять целевую сумму ${OnboardingFormatters.formatRub(draft.projectedCapital)}, срок или размер ежемесячного взноса — план мгновенно пересчитает новый маршрут."
                ),
                AthenaQuickQuestion(
                    id = "legacy_risk_${draft.goalIndex}",
                    prompt = "Как риск-профиль влияет на портфель?",
                    answer = "Профиль «$riskLabel» задаёт баланс защитных облигаций и акций роста (ориентир ~$yieldStr год.). Ближе к $targetYear году мы постепенно увеличиваем долю консервативных активов, чтобы зафиксировать накопленный результат."
                )
            )

            else -> {
                val budget = computeMonthlyBudgetBreakdown(dashboard, allDrafts)
                val longerTerm = (draft.termMonths + 24).coerceAtLeast(draft.termMonths * 2)
                val reducedMonthly = ReviewWizardCalculator.recalculateMonthlyForTerm(draft, longerTerm)
                listOf(
                    AthenaQuickQuestion(
                        id = "main_lower_payment_${draft.goalIndex}",
                        prompt = "Как уменьшить ежемесячный платёж?",
                        answer = if (draft.monthlyReplenishment > 0.0 && reducedMonthly < draft.monthlyReplenishment * 0.92) {
                            "Самый мягкий рычаг — немного сдвинуть срок. Если перенести «${draft.goalName}» с ${termLabelRu(draft.termMonths)} на ${termLabelRu(longerTerm)}, платёж снизится с ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)} до примерно ${OnboardingFormatters.formatRub(reducedMonthly)}/мес. Это легко пересчитать в дашборде."
                        } else {
                            "Платёж по цели «${draft.goalName}» зависит от срока, стартового капитала и бюджета покупки. В дашборде после презентации вы сможете подвинуть любой параметр и сразу увидеть обновлённый расчёт."
                        }
                    ),
                    AthenaQuickQuestion(
                        id = "main_market_drop_${draft.goalIndex}",
                        prompt = "Что если к $targetYear году рынок просядет?",
                        answer = "Именно для этого работает правило защитного спуска: за 6–12 месяцев до $targetYear года мы плавно переводим капитал из акций в облигации, вклады и фонды денежного рынка. Плюс я проверяю план каждые 3 месяца, чтобы к дате покупки нужная сумма ${OnboardingFormatters.formatRub(draft.projectedCapital)} была защищена от просадок."
                    ),
                    AthenaQuickQuestion(
                        id = "main_budget_comfort_${draft.goalIndex}",
                        prompt = "Потяну ли я это с моим доходом?",
                        answer = when {
                            overview?.budgetStatus == BudgetHealthStatus.DEFICIT && overview.cashflowBalanceAfterPlan != null ->
                                "Честный ответ: сейчас суммарный платёж по всем целям (${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес) выше вашего свободного остатка (${OnboardingFormatters.formatRub(overview.freeBeforePlan ?: 0.0)}/мес) на ${OnboardingFormatters.formatRub(kotlin.math.abs(overview.cashflowBalanceAfterPlan))}/мес. После презентации в дашборде можно спокойно сбалансировать сроки целей."
                            overview?.cashflowBalanceAfterPlan != null ->
                                "Да, бюджет сходится комфортно: все цели вместе требуют ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес, и после всех расходов и взносов на руках остаётся ещё ${OnboardingFormatters.formatRub(overview.cashflowBalanceAfterPlan)}/мес."
                            budget != null && budget.isOverloaded ->
                                "Сейчас суммарные взносы (${OnboardingFormatters.formatRub(budget.planMonthlyContributions)}/мес) превышают свободный остаток. После презентации в дашборде мы сможем мягко раздвинуть сроки без потери главных целей."
                            else ->
                                "Взнос по цели «${draft.goalName}» — ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес. В дашборде вы всегда сможете настроить комфортный темп пополнений."
                        }
                    )
                )
            }
        }
    }

    private fun goalsCountWord(count: Int): String {
        val mod100 = count % 100
        val mod10 = count % 10
        return when {
            mod100 in 11..14 -> "целей"
            mod10 == 1 -> "цель"
            mod10 in 2..4 -> "цели"
            else -> "целей"
        }
    }
}
