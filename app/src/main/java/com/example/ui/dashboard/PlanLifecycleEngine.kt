package com.example.ui.dashboard

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationGoalPayload
import com.example.data.model.CalculationRequest
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientDashboardData
import com.example.data.model.MyPlanClientData
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

data class YearMonthValue(
    val year: Int,
    val month: Int // 1..12
) : Comparable<YearMonthValue> {

    fun toIsoString(): String = String.format(Locale.US, "%04d-%02d", year, month)

    fun monthsUntil(other: YearMonthValue): Int =
        (other.year - year) * 12 + (other.month - month)

    override fun compareTo(other: YearMonthValue): Int =
        monthsUntil(other).let { delta ->
            when {
                delta > 0 -> -1
                delta < 0 -> 1
                else -> 0
            }
        }

    companion object {
        private val ISO_YEAR_MONTH_REGEX = Regex("""(\d{4})-(\d{2})""")

        fun current(): YearMonthValue {
            val cal = Calendar.getInstance()
            return YearMonthValue(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1
            )
        }

        fun parse(raw: String?): YearMonthValue? {
            if (raw.isNullOrBlank()) return null
            val match = ISO_YEAR_MONTH_REGEX.find(raw.trim()) ?: return null
            val y = match.groupValues[1].toIntOrNull() ?: return null
            val m = match.groupValues[2].toIntOrNull() ?: return null
            if (y !in 2000..2100 || m !in 1..12) return null
            return YearMonthValue(year = y, month = m)
        }

        fun maxOfNullable(a: YearMonthValue?, b: YearMonthValue?): YearMonthValue? = when {
            a == null -> b
            b == null -> a
            a >= b -> a
            else -> b
        }
    }
}

data class MonthlyRolloverPlan(
    val monthsElapsed: Int,
    val targetYearMonth: YearMonthValue,
    val capitalDeltaTotal: Double,
    val yieldGainTotal: Double,
    val replenishmentGainTotal: Double,
    val updatedGoals: List<CalculationGoalPayload>,
    val fullCalculationRequest: CalculationRequest,
    val perGoalRecalcPayloads: List<Pair<Int, CalculationGoalPayload>>
)

data class RebalanceGoalRecommendation(
    val goalIndex: Int,
    val goalId: Int?,
    val goalName: String,
    val remainingTermMonths: Int,
    val currentRiskProfile: String,
    val recommendedRiskProfile: String?,
    val summaryNote: String
)

data class RebalancePromptState(
    val monthsSinceLastRebalance: Int,
    val recommendations: List<RebalanceGoalRecommendation>
) {
    val glidePathSuggestionsCount: Int
        get() = recommendations.count { it.recommendedRiskProfile != null }
}

data class PlanLifecycleEvaluation(
    val shouldRunMonthlyRollover: Boolean,
    val rolloverPlan: MonthlyRolloverPlan? = null,
    val rebalancePrompt: RebalancePromptState? = null
)

object PlanLifecycleEngine {

    const val REBALANCE_INTERVAL_MONTHS = 6
    const val GLIDE_PATH_THRESHOLD_MONTHS = 18
    const val MAX_AUTO_ROLLOVER_MONTHS_PER_PASS = 12

    fun evaluate(
        dashboard: ClientDashboardData,
        currentMonth: YearMonthValue = YearMonthValue.current(),
        lastStoredRolloverMonth: String? = null,
        lastRebalanceDismissedMonth: String? = null,
        lastRebalanceCompletedMonth: String? = null,
        openedFromFirstRun: Boolean = false
    ): PlanLifecycleEvaluation {
        val goals = dashboard.calculation?.goals.orEmpty()
        if (goals.isEmpty() || openedFromFirstRun) {
            return PlanLifecycleEvaluation(shouldRunMonthlyRollover = false)
        }

        val generatedMonth = YearMonthValue.parse(dashboard.calculation?.generatedAt)
        val serverRebalanceMonth = YearMonthValue.parse(dashboard.lastRebalanceAt)
        val storedRolloverMonth = YearMonthValue.parse(lastStoredRolloverMonth)
        val storedCompletedRebalance = YearMonthValue.parse(lastRebalanceCompletedMonth)

        val rolloverBaseline = YearMonthValue.maxOfNullable(
            YearMonthValue.maxOfNullable(generatedMonth, serverRebalanceMonth),
            storedRolloverMonth
        )

        val rawMonthsSinceRollover = rolloverBaseline?.monthsUntil(currentMonth) ?: 0
        val rolloverPlan = if (rawMonthsSinceRollover >= 1) {
            val clampedMonths = rawMonthsSinceRollover.coerceAtMost(MAX_AUTO_ROLLOVER_MONTHS_PER_PASS)
            buildMonthlyRolloverPlan(
                dashboard = dashboard,
                monthsElapsed = clampedMonths,
                targetYearMonth = currentMonth
            )
        } else {
            null
        }

        val rebalanceBaseline = YearMonthValue.maxOfNullable(
            serverRebalanceMonth ?: generatedMonth,
            storedCompletedRebalance
        )
        val monthsSinceRebalance = rebalanceBaseline?.monthsUntil(currentMonth) ?: 0
        val dismissedThisMonth = lastRebalanceDismissedMonth == currentMonth.toIsoString()

        val rebalancePrompt = if (monthsSinceRebalance >= REBALANCE_INTERVAL_MONTHS && !dismissedThisMonth) {
            buildRebalancePrompt(
                goals = goals,
                monthsSinceLastRebalance = monthsSinceRebalance,
                defaultRiskProfile = dashboard.riskProfileResult?.riskProfile
            )
        } else {
            null
        }

        return PlanLifecycleEvaluation(
            shouldRunMonthlyRollover = rolloverPlan != null,
            rolloverPlan = rolloverPlan,
            rebalancePrompt = rebalancePrompt
        )
    }

    /**
     * Rolls every goal forward by [monthsElapsed]:
     *   capital(t+1) = capital(t) * (1 + r_annual / 12) + monthly_replenishment
     *   term_months = max(1, term_months - monthsElapsed)
     * Target goal cost remains unchanged so the backend recalculates the updated plan cleanly.
     */
    fun buildMonthlyRolloverPlan(
        dashboard: ClientDashboardData,
        monthsElapsed: Int,
        targetYearMonth: YearMonthValue
    ): MonthlyRolloverPlan {
        val goals = dashboard.calculation?.goals.orEmpty()
        val rawGoals = dashboard.rawGoals

        var totalYieldGain = 0.0
        var totalReplenishmentGain = 0.0
        val updatedPayloads = mutableListOf<CalculationGoalPayload>()
        val perGoalRecalcs = mutableListOf<Pair<Int, CalculationGoalPayload>>()

        goals.forEachIndexed { idx, goal ->
            val matchingRaw = rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
                ?: rawGoals.getOrNull(idx)
            val basePayload = GoalEditHelper.buildPayloadFromExistingGoal(goal, matchingRaw, dashboard)
            val isLife = GoalEditHelper.isLifeGoal(basePayload.goalTypeId, goal.goalType)
            val isRent = PortfolioAnalytics.isRentGoal(goal)

            val newTerm = if (isRent) {
                basePayload.termMonths
            } else {
                (basePayload.termMonths - monthsElapsed).coerceAtLeast(1)
            }

            val rolledPayload = if (isLife) {
                basePayload.copy(termMonths = newTerm)
            } else {
                val startCapital = basePayload.initialCapital.coerceAtLeast(0.0)
                val monthlyContribution = PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
                val annualYield = PortfolioAnalytics.effectiveGoalYieldPercent(goal)
                    ?: defaultAnnualYieldPercent(basePayload.goalTypeId, basePayload.riskProfile)
                val monthlyRate = (annualYield / 100.0) / 12.0

                var runningCapital = startCapital
                var goalYieldGain = 0.0
                var goalReplenishmentGain = 0.0

                repeat(monthsElapsed) {
                    val yieldThisMonth = runningCapital * monthlyRate
                    goalYieldGain += yieldThisMonth
                    goalReplenishmentGain += monthlyContribution
                    runningCapital += yieldThisMonth + monthlyContribution
                }

                totalYieldGain += goalYieldGain
                totalReplenishmentGain += goalReplenishmentGain

                basePayload.copy(
                    initialCapital = runningCapital.roundToLong().toDouble(),
                    termMonths = newTerm
                )
            }

            updatedPayloads += rolledPayload
            val resolvedId = goal.goalId ?: matchingRaw?.id
            if (resolvedId != null) {
                perGoalRecalcs += resolvedId to rolledPayload
            }
        }

        val totalInitialSum = updatedPayloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        val request = CalculationRequest(
            goals = updatedPayloads,
            client = MyPlanClientData(
                birthDate = dashboard.birthDate,
                sex = dashboard.gender,
                fio = dashboard.displayName.takeIf { it.isNotBlank() },
                phone = dashboard.phone,
                email = dashboard.email,
                avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
                totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 }
                    ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
            )
        )

        return MonthlyRolloverPlan(
            monthsElapsed = monthsElapsed,
            targetYearMonth = targetYearMonth,
            capitalDeltaTotal = (totalYieldGain + totalReplenishmentGain).roundToLong().toDouble(),
            yieldGainTotal = totalYieldGain.roundToLong().toDouble(),
            replenishmentGainTotal = totalReplenishmentGain.roundToLong().toDouble(),
            updatedGoals = updatedPayloads,
            fullCalculationRequest = request,
            perGoalRecalcPayloads = perGoalRecalcs
        )
    }

    fun buildRebalancePrompt(
        goals: List<CalculatedGoalResultDto>,
        monthsSinceLastRebalance: Int,
        defaultRiskProfile: String?
    ): RebalancePromptState {
        val recommendations = goals.mapIndexed { idx, goal ->
            val typeId = GoalEditHelper.resolveGoalTypeId(goal, null)
            val term = (goal.termMonths ?: goal.summary?.targetMonths ?: 12).coerceAtLeast(1)
            val canEditRisk = GoalEditHelper.isRiskProfileEditable(typeId, goal.goalType)
            val riskThree = if (!canEditRisk) {
                "CONSERVATIVE"
            } else {
                RiskProfileAdvisor.foldToThreeLevels(goal.riskProfile ?: defaultRiskProfile ?: "BALANCED")
            }

            val shouldDeRisk = canEditRisk &&
                term <= GLIDE_PATH_THRESHOLD_MONTHS &&
                !riskThree.equals("CONSERVATIVE", ignoreCase = true)

            val note = when {
                shouldDeRisk -> "До цели осталось меньше 1,5 лет — рекомендуем снизить риск до консервативного"
                term <= 12 -> "Финальный год цели — проверьте актуальность стоимости"
                else -> "Идёт по графику — правки только по вашему желанию"
            }

            RebalanceGoalRecommendation(
                goalIndex = idx,
                goalId = goal.goalId,
                goalName = goal.goalName?.takeIf { it.isNotBlank() } ?: "Цель #${idx + 1}",
                remainingTermMonths = term,
                currentRiskProfile = riskThree,
                recommendedRiskProfile = if (shouldDeRisk) "CONSERVATIVE" else null,
                summaryNote = note
            )
        }

        return RebalancePromptState(
            monthsSinceLastRebalance = monthsSinceLastRebalance,
            recommendations = recommendations
        )
    }

    /**
     * Builds a full recalculation request for semi-annual rebalancing, optionally applying
     * glide-path de-risking recommendations for goals nearing their horizon.
     */
    fun buildRebalanceCalculationRequest(
        dashboard: ClientDashboardData,
        prompt: RebalancePromptState,
        applyGlidePath: Boolean
    ): CalculationRequest {
        val goals = dashboard.calculation?.goals.orEmpty()
        val rawGoals = dashboard.rawGoals
        val recByIdx = prompt.recommendations.associateBy { it.goalIndex }

        val payloads = goals.mapIndexed { idx, goal ->
            val matchingRaw = rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
                ?: rawGoals.getOrNull(idx)
            val base = GoalEditHelper.buildPayloadFromExistingGoal(goal, matchingRaw, dashboard)
            val recommendedRisk = if (applyGlidePath) recByIdx[idx]?.recommendedRiskProfile else null
            if (recommendedRisk != null) {
                base.copy(
                    riskProfile = recommendedRisk,
                    riskProfileExtended = recommendedRisk
                )
            } else {
                base
            }
        }

        val totalInitialSum = payloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        return CalculationRequest(
            goals = payloads,
            client = MyPlanClientData(
                birthDate = dashboard.birthDate,
                sex = dashboard.gender,
                fio = dashboard.displayName.takeIf { it.isNotBlank() },
                phone = dashboard.phone,
                email = dashboard.email,
                avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
                totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 }
                    ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
            )
        )
    }

    fun applyLocalPreviewRollover(
        calculation: CalculationResponse,
        plan: MonthlyRolloverPlan
    ): CalculationResponse {
        var working = calculation
        plan.updatedGoals.forEachIndexed { idx, payload ->
            val goal = working.goals.getOrNull(idx) ?: return@forEachIndexed
            val submission = GoalEditSubmission(
                goalIndex = idx,
                goalId = goal.goalId,
                goalTypeId = payload.goalTypeId,
                name = payload.name,
                initialCapital = payload.initialCapital,
                targetAmount = payload.targetAmount,
                desiredMonthlyIncome = payload.desiredMonthlyIncome,
                termMonths = payload.termMonths,
                monthlyReplenishment = payload.monthlyReplenishment,
                monthlyReplenishmentManuallyEdited = payload.monthlyReplenishment != null,
                riskProfile = payload.riskProfile,
                riskProfileExtended = payload.riskProfileExtended
            )
            working = GoalEditHelper.applyLocalPreviewRecalculation(working, submission)
        }
        val totalCapital = working.goals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
        val totalInitial = working.goals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
        val totalMonthly = working.goals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val summary = working.summary ?: CalculationSummary()
        return working.copy(
            generatedAt = "${plan.targetYearMonth.toIsoString()}-01T00:00:00Z",
            summary = summary.copy(
                goalsCount = working.goals.size,
                totalCapital = totalCapital,
                consolidatedPortfolio = summary.consolidatedPortfolio?.copy(
                    totalInitialCapital = totalInitial,
                    totalMonthlyReplenishment = totalMonthly
                )
            )
        )
    }

    private fun defaultAnnualYieldPercent(goalTypeId: Int, riskProfile: String): Double = when {
        goalTypeId == 7 -> 13.5
        goalTypeId == 5 -> 5.0
        riskProfile.equals("CONSERVATIVE", ignoreCase = true) -> 12.5
        riskProfile.equals("AGGRESSIVE", ignoreCase = true) -> 17.5
        else -> 14.5
    }
}
