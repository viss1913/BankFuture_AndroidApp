package com.example.ui.dashboard

import com.example.data.model.CalculatedGoalResultDto
import com.example.data.model.CalculationGoalPayload
import com.example.data.model.CalculationRequest
import com.example.data.model.CalculationResponse
import com.example.data.model.CalculationSummary
import com.example.data.model.ClientDashboardData
import com.example.data.model.ClientRawGoalDto
import com.example.data.model.MyPlanClientData
import com.example.ui.onboarding.risk.RiskProfileAdvisor
import kotlin.math.pow
import kotlin.math.roundToLong

data class GoalEditSubmission(
    val goalIndex: Int,
    val goalId: Int?,
    val goalTypeId: Int,
    val name: String,
    val initialCapital: Double,
    val targetAmount: Double?,
    val desiredMonthlyIncome: Double?,
    val termMonths: Int,
    val monthlyReplenishment: Double?,
    val monthlyReplenishmentManuallyEdited: Boolean,
    val riskProfile: String,
    val riskProfileExtended: String?
)

object GoalEditHelper {

    fun resolveGoalTypeId(goal: CalculatedGoalResultDto, rawGoal: ClientRawGoalDto? = null): Int {
        goal.goalTypeId?.takeIf { it > 0 }?.let { return it }
        rawGoal?.goalTypeId?.takeIf { it > 0 }?.let { return it }
        return when (goal.goalType?.trim()?.uppercase()) {
            "PENSION" -> 1
            "PASSIVE_INCOME" -> 2
            "INVESTMENT" -> 3
            "LIFE" -> 5
            "FIN_RESERVE" -> 7
            "RENT" -> 8
            "INHERITANCE" -> 11
            else -> 4
        }
    }

    fun isIncomeGoal(goalTypeId: Int, goalType: String? = null): Boolean =
        goalTypeId == 1 || goalTypeId == 2 ||
            goalType.equals("PENSION", ignoreCase = true) ||
            goalType.equals("PASSIVE_INCOME", ignoreCase = true)

    fun isInvestmentGrowthGoal(goalTypeId: Int, goalType: String? = null): Boolean =
        goalTypeId == 3 || goalType.equals("INVESTMENT", ignoreCase = true)

    fun isLifeGoal(goalTypeId: Int, goalType: String? = null): Boolean =
        goalTypeId == 5 || goalType.equals("LIFE", ignoreCase = true)

    fun isReserveGoal(goalTypeId: Int, goalType: String? = null): Boolean =
        goalTypeId == 7 || goalType.equals("FIN_RESERVE", ignoreCase = true)

    fun isRiskProfileEditable(goalTypeId: Int, goalType: String? = null): Boolean =
        !isLifeGoal(goalTypeId, goalType) && !isReserveGoal(goalTypeId, goalType)

    fun buildSingleGoalPayload(
        submission: GoalEditSubmission,
        originalGoal: CalculatedGoalResultDto?,
        dashboard: ClientDashboardData?
    ): CalculationGoalPayload {
        val typeId = submission.goalTypeId
        val incomeGoal = isIncomeGoal(typeId, originalGoal?.goalType)
        val investGrowth = isInvestmentGrowthGoal(typeId, originalGoal?.goalType)
        val lifeGoal = isLifeGoal(typeId, originalGoal?.goalType)
        val reserveGoal = isReserveGoal(typeId, originalGoal?.goalType)

        val effectiveRiskThree = if (lifeGoal || reserveGoal) {
            "CONSERVATIVE"
        } else {
            RiskProfileAdvisor.foldToThreeLevels(submission.riskProfile)
        }
        val effectiveRiskExt = if (lifeGoal || reserveGoal) {
            "CONSERVATIVE"
        } else {
            submission.riskProfileExtended?.takeIf { it.isNotBlank() } ?: effectiveRiskThree
        }

        val payloadTarget = when {
            investGrowth -> null
            incomeGoal -> submission.desiredMonthlyIncome?.takeIf { it > 0.0 }
                ?: submission.targetAmount?.takeIf { it > 0.0 }
            else -> submission.targetAmount?.takeIf { it > 0.0 }
        }

        val payloadDesiredIncome = if (incomeGoal) {
            submission.desiredMonthlyIncome?.takeIf { it > 0.0 } ?: payloadTarget
        } else {
            null
        }

        val payloadMonthly = when {
            lifeGoal || investGrowth -> submission.monthlyReplenishment?.takeIf { it >= 0.0 }
            reserveGoal -> submission.monthlyReplenishment?.takeIf { it > 0.0 }
            submission.monthlyReplenishmentManuallyEdited -> submission.monthlyReplenishment?.takeIf { it >= 0.0 }
            else -> null
        }

        return CalculationGoalPayload(
            goalTypeId = typeId,
            name = submission.name.trim().ifBlank { originalGoal?.goalName ?: "Финансовая цель" },
            targetAmount = payloadTarget,
            desiredMonthlyIncome = payloadDesiredIncome,
            termMonths = submission.termMonths.coerceIn(1, 720),
            riskProfile = effectiveRiskThree,
            riskProfileExtended = effectiveRiskExt,
            initialCapital = if (lifeGoal) 0.0 else submission.initialCapital.coerceAtLeast(0.0),
            inflationRate = originalGoal?.summary?.inflationRate
                ?: originalGoal?.financials?.inflationAnnualPercent,
            avgMonthlyIncome = dashboard?.avgMonthlyIncome?.takeIf { it > 0.0 },
            monthlyReplenishment = payloadMonthly,
            paymentVariant = if (lifeGoal) 12 else null,
            program = if (lifeGoal) "base" else null
        )
    }

    fun buildPayloadFromExistingGoal(
        goal: CalculatedGoalResultDto,
        rawGoal: ClientRawGoalDto?,
        dashboard: ClientDashboardData
    ): CalculationGoalPayload {
        val typeId = resolveGoalTypeId(goal, rawGoal)
        val incomeGoal = isIncomeGoal(typeId, goal.goalType)
        val investGrowth = isInvestmentGrowthGoal(typeId, goal.goalType)
        val lifeGoal = isLifeGoal(typeId, goal.goalType)
        val reserveGoal = isReserveGoal(typeId, goal.goalType)

        val defaultRisk = dashboard.riskProfileResult?.riskProfile ?: "BALANCED"
        val rawRisk = goal.riskProfile ?: rawGoal?.riskProfile ?: defaultRisk
        val riskThree = if (lifeGoal || reserveGoal) "CONSERVATIVE" else RiskProfileAdvisor.foldToThreeLevels(rawRisk)
        val riskExt = if (lifeGoal || reserveGoal) {
            "CONSERVATIVE"
        } else {
            goal.riskProfileExtended ?: dashboard.riskProfileResult?.riskProfileExtended ?: riskThree
        }

        val desiredIncome = (goal.summary?.desiredMonthlyIncome
            ?: goal.passiveIncomeCalculation?.desiredMonthlyIncomeInitial
            ?: rawGoal?.targetAmount?.takeIf { incomeGoal })
            ?.takeIf { it > 0.0 }

        val targetCost = when {
            investGrowth -> null
            incomeGoal -> desiredIncome
            lifeGoal -> (goal.summary?.targetCoverage
                ?: goal.nsjCalculation?.totalLimit
                ?: rawGoal?.targetAmount
                ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal))
                .takeIf { it > 0.0 }
            reserveGoal -> (PortfolioAnalytics.effectiveGoalCostInitial(goal)
                ?: rawGoal?.targetAmount
                ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal))
                .takeIf { it > 0.0 }
            else -> (PortfolioAnalytics.effectiveGoalCostInitial(goal)
                ?: rawGoal?.targetAmount
                ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal))
                .takeIf { it > 0.0 }
        }

        val initialCap = if (lifeGoal) {
            0.0
        } else {
            PortfolioAnalytics.effectiveInitialCapital(goal)
                .takeIf { it > 0.0 }
                ?: (rawGoal?.initialCapital ?: 0.0)
        }

        val monthly = when {
            lifeGoal || investGrowth -> PortfolioAnalytics.effectiveMonthlyReplenishment(goal)
                .takeIf { it > 0.0 } ?: rawGoal?.monthlyReplenishment
            reserveGoal -> rawGoal?.monthlyReplenishment?.takeIf { it > 0.0 }
            else -> null
        }

        return CalculationGoalPayload(
            goalTypeId = typeId,
            name = goal.goalName?.takeIf { it.isNotBlank() } ?: rawGoal?.name ?: "Цель",
            targetAmount = targetCost,
            desiredMonthlyIncome = if (incomeGoal) desiredIncome else null,
            termMonths = (goal.termMonths ?: goal.summary?.targetMonths ?: rawGoal?.termMonths ?: 12)
                .coerceIn(1, 720),
            riskProfile = riskThree,
            riskProfileExtended = riskExt,
            initialCapital = initialCap.coerceAtLeast(0.0),
            inflationRate = goal.summary?.inflationRate ?: goal.financials?.inflationAnnualPercent,
            avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
            monthlyReplenishment = monthly,
            paymentVariant = if (lifeGoal) 12 else null,
            program = if (lifeGoal) "base" else null
        )
    }

    /**
     * Builds a full multi-goal [CalculationRequest] preserving every other goal in the client's
     * plan while replacing the edited goal at [submission.goalIndex].
     */
    fun buildFullPlanCalculationRequest(
        dashboard: ClientDashboardData,
        submission: GoalEditSubmission
    ): CalculationRequest {
        val currentGoals = dashboard.calculation?.goals.orEmpty()
        val rawGoals = dashboard.rawGoals

        val payloads = currentGoals.mapIndexed { idx, goal ->
            val matchingRaw = rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
                ?: rawGoals.getOrNull(idx)
            if (idx == submission.goalIndex) {
                buildSingleGoalPayload(submission, goal, dashboard)
            } else {
                buildPayloadFromExistingGoal(goal, matchingRaw, dashboard)
            }
        }

        val totalInitialSum = payloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        val clientData = MyPlanClientData(
            birthDate = dashboard.birthDate,
            sex = dashboard.gender,
            fio = dashboard.displayName.takeIf { it.isNotBlank() },
            phone = dashboard.phone,
            email = dashboard.email,
            avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
            totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 } ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
        )

        return CalculationRequest(
            goals = payloads,
            client = clientData
        )
    }

    /**
     * Recalculates the plan locally for Local Preview Mode, updating the edited goal and
     * re-aggregating total summary metrics across ALL goals.
     */
    fun applyLocalPreviewRecalculation(
        calculation: CalculationResponse,
        submission: GoalEditSubmission
    ): CalculationResponse {
        val updatedGoals = calculation.goals.mapIndexed { idx, goal ->
            if (idx != submission.goalIndex) return@mapIndexed goal
            val typeId = submission.goalTypeId
            val isLife = isLifeGoal(typeId, goal.goalType)
            val isIncome = isIncomeGoal(typeId, goal.goalType)
            val isInvest = isInvestmentGrowthGoal(typeId, goal.goalType)
            val months = submission.termMonths.coerceIn(1, 720)
            val years = months / 12.0
            val annualYield = when {
                isLife -> 5.0
                isReserveGoal(typeId, goal.goalType) -> 13.5
                submission.riskProfile.equals("CONSERVATIVE", ignoreCase = true) -> 12.5
                submission.riskProfile.equals("AGGRESSIVE", ignoreCase = true) -> 17.5
                else -> PortfolioAnalytics.effectiveGoalYieldPercent(goal) ?: 14.5
            }
            val monthlyRate = (annualYield / 100.0) / 12.0
            val inflationRate = (goal.summary?.inflationRate ?: goal.financials?.inflationAnnualPercent ?: 5.6)
            val inflationFactor = (1.0 + inflationRate / 100.0).pow(years)
            val initial = if (isLife) 0.0 else submission.initialCapital.coerceAtLeast(0.0)

            val newMonthly: Double
            val newEndCapital: Double
            val newCostInitial: Double?
            val newCostFuture: Double?

            if (isLife) {
                newMonthly = (submission.monthlyReplenishment ?: PortfolioAnalytics.effectiveMonthlyReplenishment(goal))
                    .coerceAtLeast(500.0)
                newEndCapital = (submission.targetAmount?.takeIf { it > 0.0 } ?: (newMonthly * months * 4.0))
                    .roundToLong().toDouble()
                newCostInitial = newEndCapital
                newCostFuture = newEndCapital
            } else if (isInvest) {
                newMonthly = (submission.monthlyReplenishment ?: PortfolioAnalytics.effectiveMonthlyReplenishment(goal))
                    .coerceAtLeast(0.0)
                newEndCapital = futureValue(initial, newMonthly, monthlyRate, months).roundToLong().toDouble()
                newCostInitial = null
                newCostFuture = newEndCapital
            } else if (isIncome) {
                val desired = (submission.desiredMonthlyIncome
                    ?: goal.summary?.desiredMonthlyIncome
                    ?: 100_000.0).coerceAtLeast(10_000.0)
                val desiredFuture = desired * inflationFactor
                val payoutYield = (goal.summary?.payoutYieldPercent ?: 10.0).coerceAtLeast(4.0)
                val requiredCap = (desiredFuture * 12.0 / (payoutYield / 100.0)).roundToLong().toDouble()
                newMonthly = if (submission.monthlyReplenishmentManuallyEdited && submission.monthlyReplenishment != null) {
                    submission.monthlyReplenishment.coerceAtLeast(0.0)
                } else {
                    requiredMonthlyContribution(initial, requiredCap, monthlyRate, months).roundToLong().toDouble()
                }
                newEndCapital = futureValue(initial, newMonthly, monthlyRate, months).roundToLong().toDouble()
                newCostInitial = requiredCap
                newCostFuture = requiredCap
            } else {
                val costToday = (submission.targetAmount
                    ?: PortfolioAnalytics.effectiveGoalCostInitial(goal)
                    ?: PortfolioAnalytics.effectiveTargetOrProjectedCapital(goal)).coerceAtLeast(10_000.0)
                val costFuture = if (isReserveGoal(typeId, goal.goalType)) {
                    costToday
                } else {
                    (costToday * inflationFactor).roundToLong().toDouble()
                }
                newMonthly = if (submission.monthlyReplenishmentManuallyEdited && submission.monthlyReplenishment != null) {
                    submission.monthlyReplenishment.coerceAtLeast(0.0)
                } else {
                    requiredMonthlyContribution(initial, costFuture, monthlyRate, months).roundToLong().toDouble()
                }
                newEndCapital = futureValue(initial, newMonthly, monthlyRate, months).roundToLong().toDouble()
                newCostInitial = costToday
                newCostFuture = costFuture
            }

            val targetNeeded = newCostFuture ?: newEndCapital
            val computedGap = if (!isLife && !isInvest && targetNeeded > newEndCapital + 1_000.0) {
                (targetNeeded - newEndCapital).roundToLong().toDouble()
            } else {
                0.0
            }
            val computedStatus = if (computedGap > 0.0) "GAP" else "OK"

            goal.copy(
                goalName = submission.name.trim().ifBlank { goal.goalName },
                termMonths = months,
                riskProfile = submission.riskProfile,
                riskProfileExtended = submission.riskProfileExtended ?: submission.riskProfile,
                summary = (goal.summary ?: com.example.data.model.GoalCalculationSummary()).copy(
                    status = computedStatus,
                    initialCapital = initial,
                    monthlyReplenishment = newMonthly,
                    targetMonths = months,
                    targetAmountInitial = newCostInitial ?: goal.summary?.targetAmountInitial,
                    targetAmountFuture = newCostFuture ?: goal.summary?.targetAmountFuture,
                    projectedCapitalAtEnd = newEndCapital,
                    totalCapitalAtEnd = newEndCapital,
                    requiredCapitalAtEnd = if (isIncome) newCostFuture else goal.summary?.requiredCapitalAtEnd,
                    desiredMonthlyIncome = if (isIncome) submission.desiredMonthlyIncome else goal.summary?.desiredMonthlyIncome,
                    targetCoverage = if (isLife) newEndCapital else goal.summary?.targetCoverage,
                    annualPremium = if (isLife) newMonthly * 12.0 else goal.summary?.annualPremium,
                    accumulationYieldPercent = annualYield,
                    portfolioYieldAnnual = annualYield
                ),
                financials = goal.financials?.copy(
                    costInitial = newCostInitial ?: goal.financials.costInitial,
                    costWithInflation = newCostFuture ?: goal.financials.costWithInflation,
                    initialCapital = initial,
                    capitalGap = computedGap,
                    recommendedReplenishment = newMonthly,
                    portfolioYieldAnnualPercent = annualYield
                )
            )
        }

        val totalCapital = updatedGoals.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
        val totalInitial = updatedGoals.sumOf(PortfolioAnalytics::effectiveInitialCapital)
        val totalMonthly = updatedGoals.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val oldSummary = calculation.summary ?: CalculationSummary()
        val updatedConsolidated = oldSummary.consolidatedPortfolio?.copy(
            totalInitialCapital = totalInitial,
            totalMonthlyReplenishment = totalMonthly
        )

        return calculation.copy(
            goals = updatedGoals,
            summary = oldSummary.copy(
                goalsCount = updatedGoals.size,
                totalCapital = totalCapital,
                consolidatedPortfolio = updatedConsolidated
            )
        )
    }

    /**
     * Builds a full [CalculationRequest] appending a newly created goal to all existing goals.
     */
    fun buildAddGoalCalculationRequest(
        dashboard: ClientDashboardData,
        newGoal: GoalEditSubmission
    ): CalculationRequest {
        val currentGoals = dashboard.calculation?.goals.orEmpty()
        val rawGoals = dashboard.rawGoals
        val existingPayloads = currentGoals.mapIndexed { idx, goal ->
            val matchingRaw = rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
                ?: rawGoals.getOrNull(idx)
            buildPayloadFromExistingGoal(goal, matchingRaw, dashboard)
        }
        val appendedPayload = buildSingleGoalPayload(newGoal, null, dashboard)
        val allPayloads = existingPayloads + appendedPayload
        val totalInitialSum = allPayloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        return CalculationRequest(
            goals = allPayloads,
            client = MyPlanClientData(
                birthDate = dashboard.birthDate,
                sex = dashboard.gender,
                fio = dashboard.displayName.takeIf { it.isNotBlank() },
                phone = dashboard.phone,
                email = dashboard.email,
                avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
                totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 } ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
            )
        )
    }

    /**
     * Builds a full [CalculationRequest] omitting the goal at [deleteIndex].
     * Returns null if removing would leave zero goals.
     */
    fun buildDeleteGoalCalculationRequest(
        dashboard: ClientDashboardData,
        deleteIndex: Int
    ): CalculationRequest? {
        val currentGoals = dashboard.calculation?.goals.orEmpty()
        if (currentGoals.size <= 1 || deleteIndex !in currentGoals.indices) return null
        val rawGoals = dashboard.rawGoals
        val remainingPayloads = currentGoals.mapIndexedNotNull { idx, goal ->
            if (idx == deleteIndex) return@mapIndexedNotNull null
            val matchingRaw = rawGoals.firstOrNull { it.id != null && it.id == goal.goalId }
                ?: rawGoals.getOrNull(idx)
            buildPayloadFromExistingGoal(goal, matchingRaw, dashboard)
        }
        val totalInitialSum = remainingPayloads.sumOf { it.initialCapital.coerceAtLeast(0.0) }
        return CalculationRequest(
            goals = remainingPayloads,
            client = MyPlanClientData(
                birthDate = dashboard.birthDate,
                sex = dashboard.gender,
                fio = dashboard.displayName.takeIf { it.isNotBlank() },
                phone = dashboard.phone,
                email = dashboard.email,
                avgMonthlyIncome = dashboard.avgMonthlyIncome?.takeIf { it > 0.0 },
                totalLiquidCapital = totalInitialSum.takeIf { it > 0.0 } ?: dashboard.assetsTotal?.takeIf { it > 0.0 }
            )
        )
    }

    fun applyLocalPreviewAddGoal(
        calculation: CalculationResponse,
        newGoal: GoalEditSubmission
    ): CalculationResponse {
        val placeholderType = when (newGoal.goalTypeId) {
            1 -> "PENSION"
            2 -> "PASSIVE_INCOME"
            3 -> "INVESTMENT"
            5 -> "LIFE"
            7 -> "FIN_RESERVE"
            8 -> "RENT"
            11 -> "INHERITANCE"
            else -> "OTHER"
        }
        val nextId = (calculation.goals.mapNotNull { it.goalId }.maxOrNull() ?: 900) + 1
        val stubGoal = CalculatedGoalResultDto(
            goalId = nextId,
            goalName = newGoal.name,
            goalType = placeholderType,
            goalTypeId = newGoal.goalTypeId,
            termMonths = newGoal.termMonths,
            riskProfile = newGoal.riskProfile,
            riskProfileExtended = newGoal.riskProfileExtended,
            summary = com.example.data.model.GoalCalculationSummary(
                initialCapital = newGoal.initialCapital,
                monthlyReplenishment = newGoal.monthlyReplenishment ?: 0.0,
                targetMonths = newGoal.termMonths,
                targetAmountInitial = newGoal.targetAmount,
                desiredMonthlyIncome = newGoal.desiredMonthlyIncome
            ),
            financials = com.example.data.model.GoalFinancialsDto(
                costInitial = newGoal.targetAmount,
                initialCapital = newGoal.initialCapital
            )
        )
        val appendedCalc = calculation.copy(goals = calculation.goals + stubGoal)
        return applyLocalPreviewRecalculation(
            calculation = appendedCalc,
            submission = newGoal.copy(goalIndex = appendedCalc.goals.lastIndex, goalId = nextId)
        )
    }

    fun applyLocalPreviewDeleteGoal(
        calculation: CalculationResponse,
        deleteIndex: Int
    ): CalculationResponse {
        if (calculation.goals.size <= 1 || deleteIndex !in calculation.goals.indices) return calculation
        val remaining = calculation.goals.filterIndexed { idx, _ -> idx != deleteIndex }
        val totalCapital = remaining.sumOf(PortfolioAnalytics::effectiveTargetOrProjectedCapital)
        val totalInitial = remaining.sumOf(PortfolioAnalytics::effectiveInitialCapital)
        val totalMonthly = remaining.sumOf(PortfolioAnalytics::effectiveMonthlyReplenishment)
        val oldSummary = calculation.summary ?: CalculationSummary()
        return calculation.copy(
            goals = remaining,
            summary = oldSummary.copy(
                goalsCount = remaining.size,
                totalCapital = totalCapital,
                consolidatedPortfolio = oldSummary.consolidatedPortfolio?.copy(
                    totalInitialCapital = totalInitial,
                    totalMonthlyReplenishment = totalMonthly
                )
            )
        )
    }

    private fun futureValue(initial: Double, monthly: Double, monthlyRate: Double, months: Int): Double {
        if (months <= 0) return initial
        if (monthlyRate <= 0.0) return initial + monthly * months
        val compound = (1.0 + monthlyRate).pow(months.toDouble())
        return initial * compound + monthly * ((compound - 1.0) / monthlyRate)
    }

    private fun requiredMonthlyContribution(
        initial: Double,
        targetFuture: Double,
        monthlyRate: Double,
        months: Int
    ): Double {
        if (months <= 0) return 0.0
        if (monthlyRate <= 0.0) return ((targetFuture - initial) / months).coerceAtLeast(0.0)
        val compound = (1.0 + monthlyRate).pow(months.toDouble())
        val fvInitial = initial * compound
        val gap = (targetFuture - fvInitial).coerceAtLeast(0.0)
        if (gap <= 0.0) return 0.0
        val factor = (compound - 1.0) / monthlyRate
        return if (factor > 0.0) gap / factor else 0.0
    }
}
