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
    val yieldPercent: Double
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
        val fixed = (dashboard.expenses.sumOf { it.amount }.coerceAtLeast(0.0) +
            dashboard.liabilities.sumOf { it.monthlyPayment }.coerceAtLeast(0.0))
            .coerceAtLeast(0.0)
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
        val coverageMonths = ReviewWizardCalculator.reserveCoverageMonths(dashboard, init)

        return ReserveComparisonMetrics(
            initialAmount = init,
            projectedReserve = projected,
            plainAccountProjected = plainProjected,
            extraGainRub = extraGain,
            coverageMonths = coverageMonths,
            termMonths = months,
            yieldPercent = draft.effectiveYieldPercent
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

        val fixed = (dashboard.expenses.sumOf { it.amount }.coerceAtLeast(0.0) +
            dashboard.liabilities.sumOf { it.monthlyPayment }.coerceAtLeast(0.0))
            .coerceAtLeast(0.0)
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
        val monthsText = metrics.coverageMonths?.let {
            val rounded = (it * 10.0).roundToInt() / 10.0
            "${String.format(java.util.Locale.US, "%.1f", rounded).replace('.', ',')} мес."
        }
        return listOf(
            AthenaQuickQuestion(
                id = "reserve_urgent",
                prompt = "Что такое фонд денежного рынка?",
                answer = "Это биржевой аналог накопительного счёта: деньги работают под ставку, близкую к ключевой ставке ЦБ (~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} годовых), а доход начисляется ежедневно. Забрать нужную сумму можно за 1 рабочий день без штрафов и без потери накопленных процентов."
            ),
            AthenaQuickQuestion(
                id = "reserve_why_no_stocks",
                prompt = "Почему резерв не в акциях?",
                answer = "Акции отлично растут на горизонте 5–10 лет, но в любой отдельный месяц могут временно просесть на 15–25%. Если деньги понадобятся срочно, придётся фиксировать убыток. Резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} должен быть предсказуемым в любой день."
            ),
            AthenaQuickQuestion(
                id = "reserve_enough",
                prompt = "Достаточно ли моей суммы?",
                answer = if (monthsText != null) {
                    val advice = if ((metrics.coverageMonths ?: 0.0) < 3.0) {
                        " Это ниже комфортного ориентира 3–4 мес. В базовом плане обязательная доплата не заложена (0 ₽/мес), чтобы не перегружать бюджет, но при появлении свободных денег лучше постепенно дополнить подушку."
                    } else {
                        " Это укладывается в комфортный стандарт финансового планирования 3–6 мес."
                    }
                    "Сейчас ваш резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} покрывает около $monthsText обязательных расходов.$advice К концу срока под ~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} он вырастет до ${OnboardingFormatters.formatRub(draft.projectedCapital)}."
                } else {
                    "Ориентир финансовой устойчивости — запас на 3–6 месяцев обязательных расходов семьи. За ${termLabelRu(draft.termMonths)} ваш резерв ${OnboardingFormatters.formatRub(draft.initialCapital)} подрастёт до ${OnboardingFormatters.formatRub(draft.projectedCapital)}."
                }
            )
        )
    }

    private fun buildLifeQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>
    ): List<AthenaQuickQuestion> {
        val leverage = computeLifeLeverage(draft)
        val reserveAmount = allDrafts[ReviewWizardStep.RESERVE]?.initialCapital ?: 0.0
        val startNote = if (draft.initialCapital > 0.0) {
            " Стартовая сумма ${OnboardingFormatters.formatRub(draft.initialCapital)} выделена из вашего стартового капитала как первый годовой взнос по программе."
        } else {
            ""
        }
        return listOf(
            AthenaQuickQuestion(
                id = "life_nothing_happens",
                prompt = "А если ничего не случится?",
                answer = "В накопительном страховании жизни (НСЖ) ваши взносы не «сгорают», как в автостраховке. Если за ${termLabelRu(draft.termMonths)} страховой случай не наступит, вы получаете обратно накопленный капитал с консервативным доходом (~${OnboardingFormatters.formatPercent(draft.effectiveYieldPercent)} год.) — при этом всё время семья под защитой на ${OnboardingFormatters.formatRub(leverage.insuranceLimit)}.$startNote"
            ),
            AthenaQuickQuestion(
                id = "life_tax_deduction",
                prompt = "Как вернуть налоговый вычет?",
                answer = if (leverage.taxBenefitTotal > 0.0) {
                    "По договорам страхования жизни от 5 лет положен социальный вычет 13% НДФЛ (с суммы до 150 000 ₽ взносов в год). В вашем плане за весь срок это около +${OnboardingFormatters.formatRub(leverage.taxBenefitTotal)} — возврат оформляется через ФНС или работодателя."
                } else {
                    "По долгосрочным договорам от 5 лет государство возвращает 13% от ежегодных взносов через социальный налоговый вычет по НДФЛ (при наличии официального налогооблагаемого дохода)."
                }
            ),
            AthenaQuickQuestion(
                id = "life_vs_reserve",
                prompt = "Зачем страховка, если есть резерв?",
                answer = if (reserveAmount > 0.0) {
                    "Резерв (${OnboardingFormatters.formatRub(reserveAmount)}) закрывает бытовые паузы на несколько месяцев. А полис НСЖ за ${OnboardingFormatters.formatRub(leverage.monthlyPremium)}/мес с первого дня открывает страховую защиту на ${OnboardingFormatters.formatRub(leverage.insuranceLimit)} — это в ${leverage.leverageVsMonthly} раз больше одного ежемесячного взноса."
                } else {
                    "Резерв покрывает текущие расходы на несколько месяцев, а страховой щит за ${OnboardingFormatters.formatRub(leverage.monthlyPremium)}/мес мгновенно защищает семью на ${OnboardingFormatters.formatRub(leverage.insuranceLimit)} — сумму, которую иначе пришлось бы копить годами."
                }
            )
        )
    }

    private fun buildPensionQuestions(draft: GoalTuningDraft): List<AthenaQuickQuestion> {
        val breakdown = computeCompoundBreakdown(draft)
        val riskLabel = RiskProfileAdvisor.labelRu(draft.riskProfile)
        return listOf(
            AthenaQuickQuestion(
                id = "pension_how_much_mine",
                prompt = "Сколько из итога я вложу сам?",
                answer = "Из прогнозного капитала ${OnboardingFormatters.formatRub(breakdown.totalCapital)} ваши личные взносы составляют ${OnboardingFormatters.formatRub(breakdown.personalContributions)} (${breakdown.personalPct}%). Остальные ${100 - breakdown.personalPct}% — это инвестиционный доход (${OnboardingFormatters.formatRub(breakdown.investmentIncome)})${if (breakdown.stateSupport > 0.0) " и господдержка (${OnboardingFormatters.formatRub(breakdown.stateSupport)})" else ""}."
            ),
            AthenaQuickQuestion(
                id = "pension_state_money",
                prompt = "А если инфляция будет выше?",
                answer = "В долгосрочный расчёт заложена базовая инфляция ниже текущих пиков, с расчётом на её постепенное снижение на горизонте ${termLabelRu(draft.termMonths)}. Мы не замораживаем цифры навсегда: каждые 3 месяца проводим ребалансировку плана и актуализируем инфляцию, доходность и размер взноса."
            ),
            AthenaQuickQuestion(
                id = "pension_market_drop",
                prompt = "А если рынок временно упадёт?",
                answer = "На горизонте ${termLabelRu(draft.termMonths)} просадки работают на вас: каждый месяц ваш взнос ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)} покупает бумаги дешевле. Профиль «$riskLabel» подбирает доли акций и облигаций под ваш срок."
            )
        )
    }

    private fun buildMainGoalQuestions(
        dashboard: ClientDashboardData,
        draft: GoalTuningDraft,
        allDrafts: Map<ReviewWizardStep, GoalTuningDraft>,
        overview: PlanMonthlyOverview?
    ): List<AthenaQuickQuestion> {
        val budget = computeMonthlyBudgetBreakdown(dashboard, allDrafts)
        val longerTerm = (draft.termMonths + 24).coerceAtLeast(draft.termMonths * 2)
        val reducedMonthly = ReviewWizardCalculator.recalculateMonthlyForTerm(draft, longerTerm)
        return listOf(
            AthenaQuickQuestion(
                id = "main_lower_payment_${draft.goalIndex}",
                prompt = "Как уменьшить ежемесячный платёж?",
                answer = if (draft.monthlyReplenishment > 0.0 && reducedMonthly < draft.monthlyReplenishment * 0.92) {
                    "Самый мягкий рычаг — увеличить срок. Если сдвинуть цель «${draft.goalName}» с ${termLabelRu(draft.termMonths)} до ${termLabelRu(longerTerm)}, платёж снизится с ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)} до примерно ${OnboardingFormatters.formatRub(reducedMonthly)}/мес. Это можно легко пересчитать в дашборде."
                } else {
                    "Платёж по цели «${draft.goalName}» зависит от трёх вещей: срока, стартового капитала и желаемой суммы. В дашборде после презентации вы сможете сдвинуть срок или сумму и сразу увидеть новый платёж."
                }
            ),
            AthenaQuickQuestion(
                id = "main_inflation_${draft.goalIndex}",
                prompt = "Почему итог выше сегодняшней цены?",
                answer = if (draft.targetAmountInitial > 0.0 && draft.projectedCapital > draft.targetAmountInitial * 1.03) {
                    "Сегодня «${draft.goalName}» стоит ${OnboardingFormatters.formatRub(draft.targetAmountInitial)}, но за ${termLabelRu(draft.termMonths)} базовая инфляция поднимет ориентир до ${OnboardingFormatters.formatRub(draft.projectedCapital)}. Каждые 3 месяца на ребалансировке мы сверяем реальные рыночные цены и корректируем план."
                } else {
                    "Мы закладываем базовую инфляцию на весь срок цели, чтобы через ${termLabelRu(draft.termMonths)} накопленная сумма ${OnboardingFormatters.formatRub(draft.projectedCapital)} сохранила реальную покупательную способность, и пересматриваем параметры каждые 3 месяца."
                }
            ),
            AthenaQuickQuestion(
                id = "main_budget_comfort_${draft.goalIndex}",
                prompt = "Потяну ли я это с моим доходом?",
                answer = when {
                    overview?.budgetStatus == BudgetHealthStatus.DEFICIT && overview.cashflowBalanceAfterPlan != null ->
                        "Честный ответ: сейчас суммарный платёж по всем целям (${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес) больше вашего свободного остатка (${OnboardingFormatters.formatRub(overview.freeBeforePlan ?: 0.0)}/мес) на ${OnboardingFormatters.formatRub(kotlin.math.abs(overview.cashflowBalanceAfterPlan))}/мес. После презентации в дашборде стоит увеличить срок самой тяжёлой цели или расставить приоритеты."
                    overview?.cashflowBalanceAfterPlan != null ->
                        "Да, по расчёту бюджет сходится: все цели вместе требуют ${OnboardingFormatters.formatRub(overview.totalMonthlyPayment)}/мес, и после всех расходов и взносов на руках остаётся ещё ${OnboardingFormatters.formatRub(overview.cashflowBalanceAfterPlan)}/мес."
                    budget != null && budget.isOverloaded ->
                        "Сейчас суммарные взносы (${OnboardingFormatters.formatRub(budget.planMonthlyContributions)}/мес) превышают свободный остаток. После презентации в дашборде мы сможем спокойно пересмотреть сроки или приоритеты целей."
                    else ->
                        "Взнос по этой цели — ${OnboardingFormatters.formatRub(draft.monthlyReplenishment)}/мес. В дашборде вы всегда сможете скорректировать параметры под ваш комфортный платёж."
                }
            )
        )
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
